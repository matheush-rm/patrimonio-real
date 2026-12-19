// Roda o cofre de verdade (vault.js) contra o Worker de verdade (wrangler dev, só local).
// Só a passkey e o localStorage são simulados. Precisa do site compilado.
import { after, before, beforeEach, test } from "node:test";
import assert from "node:assert/strict";
import { spawn } from "node:child_process";
import { mkdtempSync, readFileSync, rmSync } from "node:fs";
import { createHmac, randomBytes } from "node:crypto";
import { tmpdir } from "node:os";
import { join } from "node:path";
import vm from "node:vm";

const PORT = 8799;
const BASE = `http://127.0.0.1:${PORT}`;
const dir = join(import.meta.dirname, "..");
const source = readFileSync(join(dir, "../src/wasmJsMain/resources/vault.js"), "utf8");
const state = mkdtempSync(join(tmpdir(), "waddles-"));
let server;

before(async () => {
  server = spawn("npx", ["--yes", "wrangler@4.166.0", "dev", "--ip", "127.0.0.1", "--port", PORT, "--persist-to", state],
    { cwd: dir, detached: true, stdio: "ignore", env: { ...process.env, CI: "1", WRANGLER_SEND_METRICS: "false" } });
  for (let i = 0; i < 120; i++) {
    if (await fetch(`${BASE}/api/x`).then((r) => r.status === 404, () => false)) return;
    await new Promise((r) => setTimeout(r, 500));
  }
  throw new Error("wrangler dev não subiu");
});
after(() => {
  process.kill(-server.pid);
  rmSync(state, { recursive: true, force: true });
});

const storage = () => {
  const s = {};
  for (const [k, f] of Object.entries({
    getItem: (key) => (Object.hasOwn(s, key) ? s[key] : null),
    setItem: (key, v) => { s[key] = String(v); },
    removeItem: (key) => { delete s[key]; },
  })) Object.defineProperty(s, k, { value: f });
  return s;
};

// Passkey simulada: PRF é um HMAC com segredo que só o "aparelho" conhece.
const authenticator = ({ prf = true, onCreate = true } = {}) => {
  const secret = randomBytes(32), rawId = new Uint8Array(randomBytes(16)).buffer;
  const result = (o) => ({ results: { first: new Uint8Array(createHmac("sha256", secret).update(o.publicKey.extensions.prf.eval.first).digest()).buffer } });
  const cred = (ext) => ({ rawId, getClientExtensionResults: () => ext });
  return {
    create: async (o) => cred(!prf ? {} : { prf: { enabled: true, ...(onCreate ? result(o) : {}) } }),
    get: async (o) => cred(prf ? { prf: result(o) } : {}),
  };
};

let store, credentials, offline;
/** Nova página com o mesmo navegador: o que estava na memória some. */
const page = () => {
  const ctx = vm.createContext({
    crypto, TextEncoder, TextDecoder, Uint8Array, atob, btoa, AbortSignal, localStorage: store,
    navigator: { credentials }, document: { title: "Waddles" },
    fetch: (url, o) => (offline ? Promise.reject(new TypeError("offline")) : fetch(BASE + url, o)),
  });
  vm.runInContext(source, ctx);
  return ctx.WaddlesVault;
};
beforeEach(() => { store = storage(); credentials = authenticator(); offline = false; });

test("PIN abre depois de recarregar e nada fica em texto puro", async () => {
  const text = JSON.stringify({ clientSecret: "segredo-da-pluggy", extrato: "ção ✨".repeat(50000) });
  let v = page();
  assert.equal(v.exists(), false);
  assert.equal(await v.createPin("4821"), "ok");
  await v.set("credenciais", text);
  assert.ok(!JSON.stringify(store).includes("segredo"));
  v = page();
  await assert.rejects(v.get("credenciais"));
  assert.equal(await v.unlockPin("4821"), "ok");
  assert.equal(await v.get("credenciais"), text);
  v.lock();
  await assert.rejects(v.get("credenciais"));
  await assert.rejects(v.set("credenciais", "x"));
});

test("5 erros queimam o PIN; o Face ID continua e cria outro", async () => {
  let v = page();
  await v.createPin("4821");
  assert.equal(await v.enableFace(), "ok");
  await v.set("estado", "dados");
  v = page();
  for (const left of [4, 3, 2, 1]) assert.equal(await v.unlockPin("0000"), "wrong:" + left);
  assert.equal(await v.unlockPin("0000"), "gone");
  assert.equal(await v.unlockPin("4821"), "gone");
  assert.equal(v.hasPin(), false);
  assert.equal(await v.createPin("7319"), "error"); // fechado não troca o PIN
  assert.equal(await v.unlockFace(), "ok");
  assert.equal(await v.createPin("7319"), "ok");
  v = page();
  assert.equal(await v.unlockPin("7319"), "ok");
  assert.equal(await v.get("estado"), "dados");
});

test("tentativas em paralelo não furam o limite", async () => {
  await page().createPin("4821");
  const v = page();
  const all = await Promise.all(["1", "2", "3", "4", "5", "6", "7"].map((n) => v.unlockPin("000" + n)));
  assert.equal(all.filter((r) => r.startsWith("wrong")).length, 4);
  assert.equal(await page().unlockPin("4821"), "gone");
});

test("passkey que só entrega a chave no segundo toque", async () => {
  credentials = authenticator({ onCreate: false });
  let v = page();
  await v.createPin("4821");
  assert.equal(await v.enableFace(), "again");
  assert.equal(await v.enableFace(), "ok");
  v = page();
  assert.equal(await v.unlockFace(), "ok");
});

test("sem PRF fica só o PIN; outra passkey não abre", async () => {
  credentials = authenticator({ prf: false });
  let v = page();
  await v.createPin("4821");
  assert.equal(await v.enableFace(), "unsupported");
  assert.equal(v.noFace(), true);
  credentials = authenticator();
  v = page();
  await v.unlockPin("4821");
  await v.enableFace();
  credentials = authenticator();
  assert.equal(await page().unlockFace(), "error");
});

test("sem internet não cria nem gasta tentativa", async () => {
  offline = true;
  assert.equal(await page().createPin("4821"), "offline");
  assert.equal(page().exists(), false);
  offline = false;
  await page().createPin("4821");
  offline = true;
  assert.equal(await page().unlockPin("0000"), "offline");
  offline = false;
  assert.equal(await page().unlockPin("0000"), "wrong:4");
});

test("apagar tudo não deixa gravação atrasada voltar", async () => {
  const v = page();
  await v.createPin("4821");
  const late = v.set("estado", "dados");
  v.wipe();
  await late;
  assert.deepEqual(Object.keys(store), []);
  assert.equal(v.exists(), false);
});
