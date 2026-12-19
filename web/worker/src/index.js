import { DurableObject } from "cloudflare:workers";

// Guarda metade da chave do PIN e só a entrega para quem acerta. Depois de MAX_TRIES erros
// seguidos a metade é apagada e o PIN deixa de abrir qualquer coisa.
// Nunca recebe o PIN, as credenciais da Pluggy nem o extrato: só um verificador derivado do PIN
// com um segredo aleatório que não sai do aparelho.
const MAX_TRIES = 5;

export class PinGuard extends DurableObject {
  // Métodos sem await entre ler e gravar: tentativas em paralelo não furam o limite.
  create(verifier, half) {
    const kv = this.ctx.storage.kv;
    if (kv.get("pin")) return false;
    kv.put("pin", { verifier, half, tries: 0 });
    return true;
  }

  open(verifier) {
    const kv = this.ctx.storage.kv;
    const pin = kv.get("pin");
    if (!pin) return { status: 410 };
    if (pin.verifier === verifier) {
      if (pin.tries) kv.put("pin", { ...pin, tries: 0 });
      return { status: 200, half: pin.half };
    }
    const left = MAX_TRIES - pin.tries - 1;
    if (left <= 0) {
      kv.delete("pin");
      return { status: 410 };
    }
    kv.put("pin", { ...pin, tries: pin.tries + 1 });
    return { status: 401, left };
  }

  async destroy() {
    await this.ctx.storage.deleteAll();
  }
}

const reply = (status, body = {}) =>
  Response.json(body, { status, headers: { "Cache-Control": "no-store" } });

const isKey = (v) => typeof v === "string" && /^[0-9a-f]{64}$/.test(v);

const sha256 = async (text) => {
  const hash = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(hash)].map((b) => b.toString(16).padStart(2, "0")).join("");
};

export default {
  async fetch(request, env) {
    const id = new URL(request.url).pathname.match(/^\/api\/pin\/([0-9a-f]{32})$/)?.[1];
    if (!id) return reply(404);
    const ip = request.headers.get("CF-Connecting-IP") ?? "local";
    if (!(await env.LIMIT.limit({ key: ip })).success) return reply(429);

    const guard = env.PIN.get(env.PIN.idFromName(id));
    if (request.method === "DELETE") {
      await guard.destroy();
      return reply(200);
    }
    if (request.method !== "PUT" && request.method !== "POST") return reply(405);
    // JSON obrigatório: outro site não consegue mandar isso sem o navegador barrar (CORS).
    if (!request.headers.get("Content-Type")?.startsWith("application/json")) return reply(415);
    const body = await request.json().catch(() => null);
    if (!isKey(body?.auth)) return reply(400);
    const verifier = await sha256(body.auth);

    if (request.method === "PUT") {
      if (!isKey(body.half)) return reply(400);
      return reply((await guard.create(verifier, body.half)) ? 201 : 409);
    }
    const { status, ...rest } = await guard.open(verifier);
    return reply(status, rest);
  },
};
