package com.matheus.patrimonio.web

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.ui.components.BubbleIcon
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.ScribbleUnderline
import com.matheus.patrimonio.ui.theme.Brand

// Entrar com Face ID no iPhone (Touch ID no Mac, Windows Hello no PC, a trava do celular no Android)
// na versão web, com uma passkey do próprio aparelho.
// A passkey só confirma que é você: nada vai para servidor nenhum, e o app continua guardando
// os dados no navegador como antes. Faz o papel da tela de bloqueio por biometria do Android.

private const val PASSKEY_KEY = "patrimonio.passkey"

@JsFun("""(onResult) => {
  try {
    if (!window.PublicKeyCredential || !PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable) { onResult(false); return; }
    PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable().then(ok => onResult(!!ok), () => onResult(false));
  } catch (e) { onResult(false); }
}""")
private external fun checkAvailable(onResult: (Boolean) -> Unit)

@JsFun("(key) => localStorage.getItem(key) !== null")
private external fun hasPasskey(key: String): Boolean

@JsFun("(key) => localStorage.removeItem(key)")
private external fun forgetPasskey(key: String)

// Resultado: 1 deu certo, 0 cancelado ou recusado, -1 erro.
@JsFun("""(key, onResult) => {
  try {
    const rnd = (n) => crypto.getRandomValues(new Uint8Array(n));
    navigator.credentials.create({ publicKey: {
      challenge: rnd(32),
      rp: { name: 'Patrimônio Real' },
      user: { id: rnd(16), name: 'Patrimônio Real', displayName: 'Patrimônio Real' },
      pubKeyCredParams: [{ type: 'public-key', alg: -7 }, { type: 'public-key', alg: -257 }],
      authenticatorSelection: { authenticatorAttachment: 'platform', residentKey: 'preferred', userVerification: 'required' },
      timeout: 60000,
    } }).then(cred => {
      const id = btoa(String.fromCharCode(...new Uint8Array(cred.rawId)));
      localStorage.setItem(key, id);
      onResult(1);
    }, e => onResult(e && e.name === 'NotAllowedError' ? 0 : -1));
  } catch (e) { onResult(-1); }
}""")
private external fun registerPasskey(key: String, onResult: (Int) -> Unit)

@JsFun("""(key, onResult) => {
  try {
    const saved = localStorage.getItem(key);
    if (!saved) { onResult(-1); return; }
    const id = Uint8Array.from(atob(saved), c => c.charCodeAt(0));
    navigator.credentials.get({ publicKey: {
      challenge: crypto.getRandomValues(new Uint8Array(32)),
      allowCredentials: [{ type: 'public-key', id: id }],
      userVerification: 'required',
      timeout: 60000,
    } }).then(a => {
      // Bit UV (0x04) dos flags: o aparelho confirmou que é você (rosto, digital ou senha)
      const flags = new Uint8Array(a.response.authenticatorData)[32];
      onResult((flags & 4) ? 1 : 0);
    }, e => onResult(e && e.name === 'NotAllowedError' ? 0 : -1));
  } catch (e) { onResult(-1); }
}""")
private external fun verifyPasskey(key: String, onResult: (Int) -> Unit)

@JsFun("() => Date.now()")
private external fun nowMs(): Double

// Nome do desbloqueio de cada sistema, para não falar em Face ID num Android ou num PC.
@JsFun("""() => {
  const ua = navigator.userAgent || '';
  const touch = navigator.maxTouchPoints > 1;
  if (/iPhone|iPod/.test(ua)) return 'iphone';
  if (/iPad/.test(ua) || (/Macintosh/.test(ua) && touch)) return 'ipad';
  if (/Android/.test(ua)) return 'android';
  if (/Macintosh/.test(ua)) return 'mac';
  if (/Windows/.test(ua)) return 'windows';
  return 'other';
}""")
private external fun platformName(): String

/** Como chamar o desbloqueio neste aparelho: "o Face ID", "a trava do celular"… */
private object Unlock {
    private val p = platformName()
    /** Nome curto para botões: "Face ID", "Touch ID", "Windows Hello" ou null (genérico). */
    val name: String? = when (p) {
        "iphone", "ipad" -> "Face ID"
        "mac" -> "Touch ID"
        "windows" -> "Windows Hello"
        else -> null
    }
    /** Com artigo, para frases: "o Face ID", "a trava do celular". */
    val phrase: String = when (p) {
        "iphone", "ipad" -> "o Face ID"
        "mac" -> "o Touch ID"
        "windows" -> "o Windows Hello"
        "android" -> "a trava do celular (digital, rosto ou o seu app de senhas)"
        else -> "a trava do aparelho"
    }
    val short: String = name?.let { "o $it" } ?: if (p == "android") "a trava do celular" else "a trava do aparelho"
    val activate: String = name?.let { "Ativar $it" } ?: "Ativar trava"
    /** Rosto no iPhone e no iPad; digital nos outros. */
    val icon get() = if (p == "iphone" || p == "ipad") Icons.Filled.Face else Icons.Filled.Fingerprint
}

/** Estado do bloqueio da versão web. */
object FaceIdLock {
    enum class State { CHECKING, OFF, ASK_SETUP, LOCKED, UNLOCKED }

    var state by mutableStateOf(State.CHECKING)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    private var hiddenAt: Double? = null

    /** Tempo fora do app que volta a pedir o desbloqueio. */
    private const val RELOCK_MS = 60_000.0

    fun start() {
        checkAvailable { ok ->
            state = when {
                !ok -> State.OFF
                hasPasskey(PASSKEY_KEY) -> State.LOCKED
                else -> State.ASK_SETUP
            }
        }
    }

    fun onHidden() {
        hiddenAt = nowMs()
    }

    fun onVisible() {
        val h = hiddenAt ?: return
        hiddenAt = null
        if (state == State.UNLOCKED && hasPasskey(PASSKEY_KEY) && nowMs() - h > RELOCK_MS) {
            message = null
            state = State.LOCKED
        }
    }

    /** Chamar direto do toque: o iPhone só abre o Face ID dentro de um toque. */
    fun unlock() {
        message = null
        verifyPasskey(PASSKEY_KEY) { r ->
            when (r) {
                1 -> state = State.UNLOCKED
                0 -> message = "Não deu para confirmar. Tente de novo."
                else -> message = "${Unlock.short.replaceFirstChar { it.uppercase() }} não respondeu. Tente de novo."
            }
        }
    }

    fun setup() {
        message = null
        registerPasskey(PASSKEY_KEY) { r ->
            when (r) {
                1 -> state = State.UNLOCKED
                0 -> message = "Ativação cancelada. Tente de novo ou deixe para depois."
                else -> message = "Não consegui ativar ${Unlock.short} neste navegador."
            }
        }
    }

    fun skipForNow() {
        message = null
        state = State.UNLOCKED
    }

    /** Esqueceu ou apagou a passkey: só resta apagar os dados deste aparelho e configurar de novo. */
    fun forget() {
        forgetPasskey(PASSKEY_KEY)
        message = null
        state = State.ASK_SETUP
    }
}

/** Tela de entrar (Face ID, Touch ID, trava do celular…) ou de ativar. Nenhum valor aparece aqui. */
@Composable
fun FaceIdScreen(setup: Boolean, onWipe: () -> Unit) {
    val t = rememberInfiniteTransition(label = "faceid")
    val pulse by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    var confirmWipe by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(Brand.gradient))) {
        HeaderDoodles(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.scale(pulse)) {
                BubbleIcon(if (setup) Unlock.icon else Icons.Filled.Lock, seed = 5, size = 96.dp, tint = Brand.on, bg = Brand.on.copy(alpha = 0.14f))
            }
            Spacer(Modifier.height(24.dp))
            Text("Patrimônio Real", style = MaterialTheme.typography.headlineMedium, color = Brand.on)
            ScribbleUnderline(Brand.on.copy(alpha = 0.6f), width = 110.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                if (setup) "Use ${Unlock.phrase} para abrir o app. Seus valores ficam escondidos até você confirmar."
                else "Entre com ${Unlock.short}",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Brand.on.copy(alpha = 0.85f),
            )
            FaceIdLock.message?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Brand.on)
            }
            Spacer(Modifier.height(36.dp))
            Button(
                onClick = { if (setup) FaceIdLock.setup() else FaceIdLock.unlock() },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = Brand.on, contentColor = Brand.end),
                modifier = Modifier.height(54.dp),
            ) {
                Icon(Unlock.icon, contentDescription = null)
                Spacer(Modifier.width(10.dp))
                Text(if (setup) Unlock.activate else "Entrar", style = MaterialTheme.typography.titleSmall)
            }
            Spacer(Modifier.height(12.dp))
            if (setup) {
                TextButton(onClick = { FaceIdLock.skipForNow() }) { Text("Agora não", color = Brand.on) }
            } else if (FaceIdLock.message != null) {
                TextButton(onClick = { confirmWipe = true }) { Text("Não consigo entrar", color = Brand.on) }
            }
        }
    }
    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Apagar e configurar de novo?") },
            text = { Text("Sem ${Unlock.short} não dá para abrir. Posso apagar os dados deste aparelho para você conectar a Pluggy de novo.") },
            confirmButton = {
                TextButton(onClick = { confirmWipe = false; onWipe(); FaceIdLock.forget() }) { Text("Apagar tudo") }
            },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancelar") } },
        )
    }
}
