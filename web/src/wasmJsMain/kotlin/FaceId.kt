package com.matheus.patrimonio.web

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Face
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.utf16CodePoint
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.data.LocalStore
import com.matheus.patrimonio.ui.APP_NAME
import com.matheus.patrimonio.ui.components.BubbleIcon
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.ScribbleUnderline
import com.matheus.patrimonio.ui.theme.Brand

// Entrar com Face ID no iPhone (Touch ID no Mac, Windows Hello no PC, a trava do celular no Android)
// ou com um PIN de 4 dígitos. Os dois abrem o cofre (resources/vault.js), que cifra tudo que o app salva:
// sem um deles não há chave, e os dados nem chegam a ser lidos.

@JsFun("""(onResult) => {
  try {
    if (!window.PublicKeyCredential || !PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable) { onResult(false); return; }
    PublicKeyCredential.isUserVerifyingPlatformAuthenticatorAvailable().then(ok => onResult(!!ok), () => onResult(false));
  } catch (e) { onResult(false); }
}""")
private external fun checkAvailable(onResult: (Boolean) -> Unit)

@JsFun("() => WaddlesVault.exists()")
private external fun vaultExists(): Boolean

@JsFun("() => WaddlesVault.hasPin()")
private external fun vaultHasPin(): Boolean

@JsFun("() => WaddlesVault.hasFace()")
private external fun vaultHasFace(): Boolean

@JsFun("() => WaddlesVault.noFace()")
private external fun vaultNoFace(): Boolean

@JsFun("() => WaddlesVault.has('credenciais')")
private external fun vaultHasCredentials(): Boolean

@JsFun("() => WaddlesVault.lock()")
private external fun vaultLock()

// Os resultados possíveis de cada um estão em vault.js.
@JsFun("(pin, onResult) => { WaddlesVault.createPin(pin).then(onResult, () => onResult('error')); }")
private external fun vaultCreatePin(pin: String, onResult: (String) -> Unit)

@JsFun("(pin, onResult) => { WaddlesVault.unlockPin(pin).then(onResult, () => onResult('error')); }")
private external fun vaultUnlockPin(pin: String, onResult: (String) -> Unit)

@JsFun("(onResult) => { WaddlesVault.enableFace().then(onResult, () => onResult('error')); }")
private external fun vaultEnableFace(onResult: (String) -> Unit)

@JsFun("(onResult) => { WaddlesVault.unlockFace().then(onResult, () => onResult('error')); }")
private external fun vaultUnlockFace(onResult: (String) -> Unit)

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
    /** NEW_PIN cria o PIN (obrigatório); ASK_FACE oferece o Face ID logo depois. */
    enum class State { CHECKING, NEW_PIN, ASK_FACE, LOCKED, UNLOCKED }

    var state by mutableStateOf(State.CHECKING)
        private set
    var message by mutableStateOf<String?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var hasFace by mutableStateOf(false)
        private set
    var hasPin by mutableStateOf(false)
        private set
    /** Primeira digitação do PIN novo, esperando a confirmação. */
    var firstPin by mutableStateOf<String?>(null)
        private set
    private var faceAvailable = false
    /** A ativação falhou antes neste aparelho: não oferece sozinho, só se a pessoa pedir. */
    var canRetryFace by mutableStateOf(false)
        private set
    /** Pediu para tentar ativar de novo: oferece logo depois do PIN. */
    var retryFace by mutableStateOf(false)
        private set
    private var hiddenAt: Double? = null

    /** Tempo fora do app que volta a pedir o desbloqueio. */
    private const val RELOCK_MS = 60_000.0

    private val unlockName get() = Unlock.short.replaceFirstChar { it.uppercase() }

    fun start() {
        LocalStore.onWipe = ::reset
        checkAvailable { ok ->
            faceAvailable = ok
            reset()
        }
    }

    /** Volta para a entrada: criar o PIN, se não há cofre, ou desbloquear. */
    private fun reset() {
        message = null
        firstPin = null
        retryFace = false
        busy = false
        go(if (vaultExists()) State.LOCKED else State.NEW_PIN)
    }

    private fun go(next: State) {
        hasFace = vaultHasFace()
        hasPin = vaultHasPin()
        canRetryFace = faceAvailable && !hasFace && vaultNoFace()
        state = next
    }

    fun onHidden() {
        hiddenAt = nowMs()
    }

    fun onVisible() {
        val h = hiddenAt ?: return
        hiddenAt = null
        // Antes de conectar não há o que proteger, e bloquear apagaria o que está sendo digitado
        // enquanto a pessoa copia os dados no site da Pluggy.
        if (state == State.UNLOCKED && vaultHasCredentials() && nowMs() - h > RELOCK_MS) {
            vaultLock()
            reset()
        }
    }

    private fun run(call: ((String) -> Unit) -> Unit, done: (String) -> Unit) {
        if (busy) return
        busy = true
        message = null
        call { r ->
            busy = false
            done(r)
        }
    }

    /** Chamar direto do toque: o iPhone só abre o Face ID dentro de um toque. */
    fun unlockFace() = run(::vaultUnlockFace) { r ->
        when (r) {
            // Se o PIN foi bloqueado por erros, cria outro antes de seguir.
            "ok" -> go(if (vaultHasPin()) State.UNLOCKED else State.NEW_PIN)
            "cancel" -> message = "Não deu para confirmar. Tente de novo."
            else -> message = "$unlockName não abriu o app." + if (hasPin) " Tente de novo ou use o PIN." else " Tente de novo."
        }
    }

    fun unlockPin(pin: String) = run({ vaultUnlockPin(pin, it) }) { r ->
        when {
            r == "ok" -> afterPin()
            r.startsWith("wrong:") -> {
                val left = r.substringAfter(':')
                message = "PIN errado. " + (if (left == "1") "Resta 1 tentativa." else "Restam $left tentativas.") +
                    if (hasFace) "" else " Depois disso, só apagando tudo e configurando de novo."
            }
            r == "gone" -> {
                go(State.LOCKED)
                message = if (hasFace) "PIN bloqueado. Entre com ${Unlock.short} para criar outro."
                else "PIN bloqueado por excesso de erros. Só resta apagar e configurar de novo."
            }
            r == "offline" -> message = "Sem conexão para conferir o PIN. Verifique a internet e espere um minuto."
            else -> message = "Não deu para abrir com o PIN. Tente de novo."
        }
    }

    /** Duas digitações: a primeira guarda, a segunda confere e cria. */
    fun newPin(pin: String) {
        val first = firstPin
        when {
            first == null && isWeak(pin) -> message = "Esse é fácil de adivinhar. Escolha outro."
            first == null -> {
                message = null
                firstPin = pin
            }
            first != pin -> {
                firstPin = null
                message = "Os PINs não são iguais. Comece de novo."
            }
            else -> run({ vaultCreatePin(pin, it) }) { r ->
                firstPin = null
                if (r == "ok") afterPin()
                else message = "Não deu para criar o PIN. Verifique a internet e tente de novo."
            }
        }
    }

    private fun isWeak(pin: String): Boolean =
        pin.toSet().size == 1 || pin in "0123456789" || pin in "9876543210"

    private fun afterPin() {
        val offer = retryFace || !vaultNoFace()
        retryFace = false
        go(if (faceAvailable && !vaultHasFace() && offer) State.ASK_FACE else State.UNLOCKED)
    }

    fun enableFace() = run(::vaultEnableFace) { r ->
        when (r) {
            "ok" -> go(State.UNLOCKED)
            "again" -> message = "Quase lá: toque de novo para confirmar."
            "cancel" -> message = "Ativação cancelada. Tente de novo ou deixe para depois."
            "unsupported" -> message = "Seu gerenciador de senhas ou navegador não suporta proteger os dados com passkey (falta a extensão PRF). " +
                "Tente salvar em outro lugar ou continue só com o PIN."
            else -> message = "Não foi possível ativar ${Unlock.short} neste navegador."
        }
    }

    fun toggleRetryFace() {
        retryFace = !retryFace
    }

    fun skipFace() {
        message = null
        go(State.UNLOCKED)
    }
}

private const val PIN_LENGTH = 4

/** Tela de criar o PIN, ativar o Face ID ou entrar. Nenhum valor aparece aqui. */
@Composable
fun FaceIdScreen(onWipe: () -> Unit) {
    val t = rememberInfiniteTransition(label = "faceid")
    val pulse by t.animateFloat(1f, 1.08f, infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "p")
    var confirmWipe by remember { mutableStateOf(false) }
    val lock = FaceIdLock
    val state = lock.state
    var choosePin by remember(state) { mutableStateOf(false) }
    val creating = state == FaceIdLock.State.NEW_PIN
    val locked = state == FaceIdLock.State.LOCKED
    val pinPad = creating || (locked && lock.hasPin && (choosePin || !lock.hasFace))
    val face = state == FaceIdLock.State.ASK_FACE || (locked && lock.hasFace && !pinPad)
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(Brand.gradient))) {
        HeaderDoodles(Modifier.fillMaxSize())
        Column(
            Modifier.fillMaxSize().padding(horizontal = 32.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.scale(pulse)) {
                BubbleIcon(if (locked || creating) Icons.Filled.Lock else Unlock.icon, seed = 5, size = if (pinPad) 64.dp else 96.dp, tint = Brand.on, bg = Brand.on.copy(alpha = 0.14f))
            }
            Spacer(Modifier.height(if (pinPad) 14.dp else 24.dp))
            Text(APP_NAME, style = MaterialTheme.typography.headlineMedium, color = Brand.on)
            ScribbleUnderline(Brand.on.copy(alpha = 0.6f), width = 110.dp)
            Spacer(Modifier.height(10.dp))
            Text(
                when {
                    creating && lock.firstPin != null -> "Digite o mesmo PIN de novo"
                    creating -> "Crie um PIN de 4 dígitos. Ele protege seus dados neste aparelho e não dá para recuperar."
                    state == FaceIdLock.State.ASK_FACE -> "Use ${Unlock.phrase} para abrir o app. O PIN continua valendo como reserva."
                    pinPad && lock.retryFace -> "Digite seu PIN para ativar ${Unlock.short}"
                    pinPad -> "Digite seu PIN"
                    face -> "Entre com ${Unlock.short}"
                    else -> "Não há mais como abrir os dados deste aparelho."
                },
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = Brand.on.copy(alpha = 0.85f),
            )
            lock.message?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, color = Brand.on)
            }
            Spacer(Modifier.height(if (pinPad) 20.dp else 36.dp))
            if (pinPad) PinPad(lock.busy) { if (creating) lock.newPin(it) else lock.unlockPin(it) }
            if (face) {
                Button(
                    onClick = { if (locked) lock.unlockFace() else lock.enableFace() },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = Brand.on, contentColor = Brand.end),
                    modifier = Modifier.height(54.dp),
                ) {
                    Icon(Unlock.icon, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(if (locked) "Entrar" else Unlock.activate, style = MaterialTheme.typography.titleSmall)
                }
            }
            Spacer(Modifier.height(12.dp))
            if (state == FaceIdLock.State.ASK_FACE) {
                TextButton(onClick = { lock.skipFace() }) { Text("Continuar só com o PIN", color = Brand.on) }
            }
            if (locked) {
                if (lock.hasFace && lock.hasPin) {
                    TextButton(onClick = { choosePin = !choosePin }) {
                        Text(if (choosePin) "Usar ${Unlock.short}" else "Usar o PIN", color = Brand.on)
                    }
                }
                if (pinPad && lock.canRetryFace) {
                    TextButton(onClick = { lock.toggleRetryFace() }) {
                        Text(if (lock.retryFace) "Entrar só com o PIN" else Unlock.activate, color = Brand.on)
                    }
                }
                if (lock.message != null || (!pinPad && !face)) {
                    TextButton(onClick = { confirmWipe = true }) { Text("Não consigo entrar", color = Brand.on) }
                }
            }
        }
    }
    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Apagar e configurar de novo?") },
            text = { Text("Os dados deste aparelho estão cifrados e só abrem com ${Unlock.short} ou o PIN. Posso apagar tudo para você conectar a Pluggy de novo.") },
            confirmButton = { TextButton(onClick = { confirmWipe = false; onWipe() }) { Text("Apagar tudo") } },
            dismissButton = { TextButton(onClick = { confirmWipe = false }) { Text("Cancelar") } },
        )
    }
}

/** Teclado numérico próprio (o campo de texto abriria o teclado do iPhone). Também aceita o teclado do PC. */
@Composable
private fun PinPad(busy: Boolean, onDone: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    fun press(c: Char) {
        if (busy) return
        pin += c
        if (pin.length == PIN_LENGTH) {
            val typed = pin
            pin = ""
            onDone(typed)
        }
    }
    fun erase() {
        if (!busy) pin = pin.dropLast(1)
    }
    Column(
        Modifier.focusRequester(focus).onKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onKeyEvent false
            val c = e.utf16CodePoint.toChar()
            when {
                e.key == Key.Backspace -> { erase(); true }
                c in '0'..'9' -> { press(c); true }
                else -> false
            }
        }.focusable(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            repeat(PIN_LENGTH) { i ->
                val on = busy || i < pin.length
                Box(Modifier.size(14.dp).background(Brand.on.copy(alpha = if (on) 1f else 0.3f), CircleShape))
            }
        }
        Spacer(Modifier.height(18.dp))
        listOf("123", "456", "789", " 0<").forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(vertical = 5.dp)) {
                line.forEach { c ->
                    if (c == ' ') Spacer(Modifier.size(64.dp))
                    else Box(
                        Modifier.size(64.dp).clip(CircleShape).background(Brand.on.copy(alpha = 0.14f))
                            .clickable(enabled = !busy) { if (c == '<') erase() else press(c) },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (c == '<') Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Apagar", tint = Brand.on)
                        else Text(c.toString(), style = MaterialTheme.typography.headlineSmall, color = Brand.on)
                    }
                }
            }
        }
    }
}
