import android.app.WebApplication
import android.content.WebContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.matheus.patrimonio.ui.AppViewModel
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.components.BoilProvider
import com.matheus.patrimonio.ui.screens.GoalsScreen
import com.matheus.patrimonio.ui.screens.LoadingScreen
import com.matheus.patrimonio.ui.screens.MainTabs
import com.matheus.patrimonio.ui.screens.SettingsScreen
import com.matheus.patrimonio.ui.screens.SetupScreen
import com.matheus.patrimonio.ui.screens.SourcesScreen
import com.matheus.patrimonio.ui.theme.AppTheme
import com.matheus.patrimonio.ui.theme.AppearancePrefs
import com.matheus.patrimonio.web.FaceIdLock
import com.matheus.patrimonio.web.FaceIdScreen
import com.matheus.patrimonio.web.WithMouseHover
import kotlinx.browser.document
import org.w3c.dom.events.Event

/**
 * Versão web do MainActivity: mesma navegação e mesmas telas do Android.
 * Sem tela de bloqueio (a biometria do Android não existe aqui; o iPhone já pede Face ID para desbloquear).
 */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    AppearancePrefs.load(WebContext)
    com.matheus.patrimonio.web.SafeArea.start()
    FaceIdLock.start()
    ComposeViewport(document.body!!) {
        WithFallbackFonts {
            LaunchedEffect(Unit) { hideSplash() }
            App()
        }
    }
}

@Composable
private fun App() {
    val accent = AppearancePrefs.accent
    val dark = AppearancePrefs.themeMode.isDark(isSystemInDarkTheme())
    LaunchedEffect(accent, dark) { setThemeColor(if (accent.darkHeaderText) "light" else "dark") }

    AppTheme(accent, dark) { WithMouseHover { BoilProvider {
        Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
            val vm = remember { AppViewModel(WebApplication) }
            val ui by vm.ui.collectAsState()

            // No Android isso roda no ON_RESUME; aqui, ao abrir e ao voltar para a aba.
            LaunchedEffect(ui.loading) { if (!ui.loading) vm.autoRefresh() }
            DisposableEffect(vm) {
                val onVisible: (Event) -> Unit = {
                    if (pageVisible()) {
                        FaceIdLock.onVisible()
                        vm.autoRefresh()
                    } else {
                        FaceIdLock.onHidden()
                    }
                }
                document.addEventListener("visibilitychange", onVisible)
                onDispose { document.removeEventListener("visibilitychange", onVisible) }
            }

            val lock = FaceIdLock.state
            when {
                ui.loading || lock == FaceIdLock.State.CHECKING -> LoadingScreen()
                !ui.hasCredentials -> SetupScreen(ui, vm)
                // Depois de conectar: pede para ativar o Face ID; depois disso, pede para entrar
                lock == FaceIdLock.State.ASK_SETUP -> FaceIdScreen(setup = true, onWipe = vm::wipeAll)
                lock == FaceIdLock.State.LOCKED -> FaceIdScreen(setup = false, onWipe = vm::wipeAll)
                else -> AnimatedContent(
                    targetState = if (ui.screen.isTab) Screen.HOME else ui.screen,
                    transitionSpec = {
                        val forward = targetState != Screen.HOME
                        (slideInHorizontally(tween(320)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(320)))
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "screens",
                ) { screen -> when (screen) {
                    Screen.HOME, Screen.FINANCE -> MainTabs(ui, vm)
                    Screen.GOALS -> GoalsScreen(ui, vm) { vm.back() }
                    Screen.SOURCES -> SourcesScreen(ui, vm) { vm.back() }
                    Screen.SETTINGS -> SettingsScreen(ui, vm) { vm.back() }
                } }
            }
        }
    } } }
}

@JsFun("() => { const s = document.getElementById('splash'); if (s) s.remove(); }")
private external fun hideSplash()

@JsFun("(mode) => { document.documentElement.dataset.header = mode; }")
private external fun setThemeColor(mode: String)

@JsFun("() => document.visibilityState === 'visible'")
private external fun pageVisible(): Boolean
