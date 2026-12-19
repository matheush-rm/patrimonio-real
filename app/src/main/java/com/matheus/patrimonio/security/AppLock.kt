package com.matheus.patrimonio.security

import com.matheus.patrimonio.ui.APP_NAME
import android.os.Build
import android.os.SystemClock
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Trava do app: pede digital (ou rosto) ou a senha/PIN/padrão do celular
 * ao abrir o app e ao voltar depois de [GRACE_MS] em segundo plano.
 *
 * O estado vive no processo: girar a tela não trava de novo; o app fechado
 * pelo sistema volta travado.
 */
object AppLock {
    /** Tempo em segundo plano que ainda não pede desbloqueio (ex.: abrir outro app rapidinho). */
    private const val GRACE_MS = 30_000L

    var unlocked by mutableStateOf(false)
        private set

    private var backgroundedAt = 0L
    private var authenticating = false
    private var autoPromptPending = true

    // Android 11+: digital/rosto forte ou credencial do aparelho. Antes disso a combinação
    // forte + credencial não é suportada, então usa biometria comum + credencial.
    private val authenticators: Int
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) BIOMETRIC_STRONG or DEVICE_CREDENTIAL
        else BIOMETRIC_WEAK or DEVICE_CREDENTIAL

    fun onStart() {
        if (authenticating) return // voltando da tela de PIN do sistema
        if (unlocked && backgroundedAt > 0 && SystemClock.elapsedRealtime() - backgroundedAt >= GRACE_MS) {
            unlocked = false
        }
        backgroundedAt = 0
        if (!unlocked) autoPromptPending = true
    }

    fun onStop(activity: FragmentActivity) {
        if (authenticating || activity.isChangingConfigurations) return
        if (unlocked) backgroundedAt = SystemClock.elapsedRealtime()
    }

    /** Abre o pedido automaticamente uma vez por entrada no app (cancelar não reabre em loop). */
    fun onResume(activity: FragmentActivity) {
        if (!unlocked && autoPromptPending) {
            autoPromptPending = false
            requestUnlock(activity)
        }
    }

    fun requestUnlock(activity: FragmentActivity) {
        if (unlocked || authenticating) return

        val result = BiometricManager.from(activity).canAuthenticate(authenticators)
        if (result != BiometricManager.BIOMETRIC_SUCCESS) {
            // Celular sem nenhum bloqueio de tela configurado: não há o que pedir.
            // Liberar é melhor que deixar o app inacessível para sempre.
            unlocked = true
            return
        }

        authenticating = true
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) {
                    authenticating = false
                    unlocked = true
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    // Cancelado, muitas tentativas etc.: continua travado; o botão tenta de novo.
                    authenticating = false
                }
                // onAuthenticationFailed (digital não reconhecida): o próprio diálogo deixa tentar de novo.
            },
        )
        prompt.authenticate(
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(APP_NAME)
                .setSubtitle("Use a digital ou a senha do celular")
                .setAllowedAuthenticators(authenticators)
                .build(),
        )
    }
}
