// Cofre da versão web. Tudo que o app salva é cifrado com AES-256-GCM por uma chave aleatória (DEK).
// A DEK nunca é gravada aberta; fica embrulhada de duas formas:
//   - Face ID: chave derivada da passkey (extensão PRF do WebAuthn);
//   - PIN: chave derivada do PIN + segredo deste aparelho + metade guardada no Worker, que apaga
//     essa metade depois de 5 erros seguidos. Sem ela, testar PINs fora do app não serve para nada.
// Aberta, a DEK existe só na memória, até o app bloquear.
globalThis.WaddlesVault = (() => {
  const META = "waddles.cofre";
  const DATA = "waddles.dados.";
  const enc = new TextEncoder();
  const dec = new TextDecoder();
  let raw = null; // DEK aberta
  let key = null; // a mesma DEK, como CryptoKey
  let epoch = 0; // muda ao apagar tudo, para gravação atrasada não ressuscitar dados
  let tail = Promise.resolve(); // gravações em fila, na ordem em que foram pedidas

  const random = (n) => crypto.getRandomValues(new Uint8Array(n));
  const hex = (b) => Array.from(b, (x) => x.toString(16).padStart(2, "0")).join("");
  const unhex = (s) => Uint8Array.from(s.match(/../g), (x) => parseInt(x, 16));
  const b64 = (b) => {
    let s = "";
    for (let i = 0; i < b.length; i += 8192) s += String.fromCharCode(...b.subarray(i, i + 8192));
    return btoa(s);
  };
  const unb64 = (s) => Uint8Array.from(atob(s), (c) => c.charCodeAt(0));

  const meta = () => {
    try { return JSON.parse(localStorage.getItem(META)) || {}; } catch (e) { return {}; }
  };
  const saveMeta = (m) => localStorage.setItem(META, JSON.stringify(m));

  const aes = (bytes) => crypto.subtle.importKey("raw", bytes, "AES-GCM", false, ["encrypt", "decrypt"]);
  // O rótulo é autenticado junto: um bloco não pode ser trocado por outro.
  const seal = async (k, label, bytes) => {
    const iv = random(12);
    const ct = await crypto.subtle.encrypt({ name: "AES-GCM", iv, additionalData: enc.encode(label) }, k, bytes);
    const out = new Uint8Array(12 + ct.byteLength);
    out.set(iv);
    out.set(new Uint8Array(ct), 12);
    return b64(out);
  };
  const open = async (k, label, text) => {
    const b = unb64(text);
    return new Uint8Array(await crypto.subtle.decrypt(
      { name: "AES-GCM", iv: b.subarray(0, 12), additionalData: enc.encode(label) }, k, b.subarray(12)));
  };
  const hkdf = async (bytes, salt, info) => {
    const k = await crypto.subtle.importKey("raw", bytes, "HKDF", false, ["deriveBits"]);
    return new Uint8Array(await crypto.subtle.deriveBits(
      { name: "HKDF", hash: "SHA-256", salt, info: enc.encode(info) }, k, 256));
  };

  const pinKeys = async (pin, secret) => {
    const k = await crypto.subtle.importKey("raw", enc.encode(pin), "PBKDF2", false, ["deriveBits"]);
    const base = new Uint8Array(await crypto.subtle.deriveBits(
      { name: "PBKDF2", hash: "SHA-256", salt: secret, iterations: 600000 }, k, 256));
    return {
      auth: hex(await hkdf(base, secret, "waddles/pin/auth")),
      wrap: async (half) => aes(await hkdf(base, half, "waddles/pin/wrap")),
    };
  };
  const faceKey = async (prf) => aes(await hkdf(new Uint8Array(prf), new Uint8Array(32), "waddles/face/wrap"));

  const api = (method, id, body) => fetch("/api/pin/" + id, {
    method,
    headers: { "Content-Type": "application/json" },
    body: body && JSON.stringify(body),
    cache: "no-store",
    credentials: "omit",
    signal: AbortSignal.timeout(15000),
  });

  const use = async (bytes) => {
    key = await aes(bytes);
    raw = bytes;
  };

  // Pede a passkey. Precisa ser chamado direto do toque, sem nada assíncrono antes.
  const askFace = (id, salt) => navigator.credentials.get({ publicKey: {
    challenge: random(32),
    allowCredentials: [{ type: "public-key", id: unb64(id) }],
    userVerification: "required",
    timeout: 60000,
    extensions: { prf: { eval: { first: unb64(salt) } } },
  } }).then((a) => a.getClientExtensionResults().prf?.results?.first);

  const failure = (e) => (e && e.name === "NotAllowedError" ? "cancel" : "error");

  let pending = null; // passkey criada, falta confirmar para receber a chave
  const addFace = async (id, salt, prf) => {
    const wrap = await seal(await faceKey(prf), "face", raw);
    saveMeta({ ...meta(), face: { id, salt, wrap }, noFace: undefined });
    pending = null;
    return "ok";
  };

  return {
    hasPin: () => !!meta().pin,
    hasFace: () => !!meta().face,
    noFace: () => !!meta().noFace,
    has: (name) => localStorage.getItem(DATA + name) !== null,

    /** Cria o PIN (e o cofre, se ainda não existir). "ok", "offline" ou "error". */
    async createPin(pin) {
      const old = meta();
      if (!raw && (old.pin || old.face || old.pinGone)) return "error"; // cofre fechado: não sobrescreve
      const dek = raw || random(32);
      const id = hex(random(16)), secret = random(32), half = random(32);
      const k = await pinKeys(pin, secret);
      const wrap = await seal(await k.wrap(half), "pin", dek);
      try {
        const r = await api("PUT", id, { auth: k.auth, half: hex(half) });
        if (r.status !== 201) return "offline";
      } catch (e) { return "offline"; }
      if (!raw) await use(dek);
      saveMeta({ ...old, pin: { id, secret: b64(secret), wrap }, pinGone: undefined });
      return "ok";
    },

    /** "ok", "wrong:N" (N tentativas restantes), "gone", "offline" ou "error". */
    async unlockPin(pin) {
      const m = meta();
      if (!m.pin) return "gone";
      const k = await pinKeys(pin, unb64(m.pin.secret));
      let status, body;
      try {
        const r = await api("POST", m.pin.id, { auth: k.auth });
        status = r.status;
        body = await r.json();
      } catch (e) { return "offline"; }
      if (status === 401) return "wrong:" + body.left;
      if (status === 410) {
        delete m.pin;
        // Sem Face ID, mantém o registro do cofre para o app não achar que é a primeira vez.
        saveMeta({ ...m, pinGone: true });
        return "gone";
      }
      if (status !== 200) return "offline";
      await use(await open(await k.wrap(unhex(body.half)), "pin", m.pin.wrap));
      return "ok";
    },

    /** Ativa o Face ID. "ok", "again" (tocar de novo), "unsupported", "cancel" ou "error". */
    async enableFace() {
      try {
        if (pending) {
          const { id, salt } = pending;
          const prf = await askFace(id, salt);
          if (prf) return await addFace(id, salt, prf);
        } else {
          const salt = random(32);
          const cred = await navigator.credentials.create({ publicKey: {
            challenge: random(32),
            rp: { name: document.title },
            user: { id: random(16), name: document.title, displayName: document.title },
            pubKeyCredParams: [{ type: "public-key", alg: -7 }, { type: "public-key", alg: -257 }],
            authenticatorSelection: { authenticatorAttachment: "platform", residentKey: "preferred", userVerification: "required" },
            timeout: 60000,
            extensions: { prf: { eval: { first: salt } } },
          } });
          const id = b64(new Uint8Array(cred.rawId));
          const prf = cred.getClientExtensionResults().prf;
          if (prf?.results?.first) return await addFace(id, b64(salt), prf.results.first);
          if (prf?.enabled) {
            // Alguns aparelhos só entregam a chave ao entrar, não ao criar: pede mais um toque.
            pending = { id, salt: b64(salt) };
            return "again";
          }
        }
        pending = null;
        saveMeta({ ...meta(), noFace: true });
        return "unsupported";
      } catch (e) { return failure(e); }
    },

    /** "ok", "cancel" ou "error". */
    async unlockFace() {
      try {
        const { id, salt, wrap } = meta().face;
        const prf = await askFace(id, salt);
        if (!prf) return "error";
        await use(await open(await faceKey(prf), "face", wrap));
        return "ok";
      } catch (e) { return failure(e); }
    },

    lock() {
      if (raw) raw.fill(0);
      raw = key = pending = null;
    },

    async get(name) {
      const text = localStorage.getItem(DATA + name);
      if (text === null) return null;
      if (!key) throw new Error("Cofre fechado");
      return dec.decode(await open(key, name, text));
    },

    set(name, text) {
      const k = key, at = epoch;
      if (!k) return Promise.reject(new Error("Cofre fechado"));
      const job = tail.then(async () => {
        const sealed = await seal(k, name, enc.encode(text));
        if (at === epoch) localStorage.setItem(DATA + name, sealed);
      });
      tail = job.catch(() => {});
      return job;
    },

    /** Apaga dados, chaves e, se der, a metade do PIN no Worker (sozinha ela não abre nada). */
    wipe() {
      const id = meta().pin?.id;
      epoch++;
      this.lock();
      Object.keys(localStorage)
        .filter((k) => k === META || k.startsWith(DATA))
        .forEach((k) => localStorage.removeItem(k));
      if (id) api("DELETE", id).catch(() => {});
    },

    exists() {
      const m = meta();
      return !!(m.pin || m.face || m.pinGone);
    },
  };
})();
