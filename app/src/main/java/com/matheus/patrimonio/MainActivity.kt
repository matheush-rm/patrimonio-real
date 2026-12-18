package com.matheus.patrimonio

import android.content.res.Configuration
import android.os.Bundle
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.matheus.patrimonio.security.AppLock
import com.matheus.patrimonio.ui.AppViewModel
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.screens.GoalsScreen
import com.matheus.patrimonio.ui.screens.MainTabs
import com.matheus.patrimonio.ui.screens.LoadingScreen
import com.matheus.patrimonio.ui.screens.LockScreen
import com.matheus.patrimonio.ui.screens.SettingsScreen
import com.matheus.patrimonio.ui.screens.SetupScreen
import com.matheus.patrimonio.ui.screens.SourcesScreen
import com.matheus.patrimonio.ui.theme.AppearancePrefs
import com.matheus.patrimonio.ui.theme.AppAccent
import com.matheus.patrimonio.ui.theme.AppTheme
import com.matheus.patrimonio.ui.components.BoilProvider

// FragmentActivity (subclasse de ComponentActivity) é exigida pelo BiometricPrompt.
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppearancePrefs.load(this)
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        enableEdgeToEdge(
            statusBarStyle = statusBarStyle(AppearancePrefs.accent),
            navigationBarStyle = navigationBarStyle(AppearancePrefs.themeMode.isDark(systemDark)),
        )

        setContent {
            val accent = AppearancePrefs.accent
            val dark = AppearancePrefs.themeMode.isDark(isSystemInDarkTheme())
            // Cores claras (amarelo, rosa, azul bebê) têm texto escuro no topo: ícones da barra de status também.
            // A barra de navegação segue o tema do app, que pode ser diferente do celular.
            LaunchedEffect(accent, dark) {
                enableEdgeToEdge(statusBarStyle = statusBarStyle(accent), navigationBarStyle = navigationBarStyle(dark))
            }
            AppTheme(accent, dark) { BoilProvider {
              // Surface raiz: define a cor de texto padrão (onBackground) para o tema claro e o escuro.
              Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                if (!AppLock.unlocked) {
                    LockScreen(onUnlock = { AppLock.requestUnlock(this@MainActivity) })
                } else {
                    val vm: AppViewModel = viewModel()
                    val ui by vm.ui.collectAsStateWithLifecycle()

                    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.autoRefresh() }
                    BackHandler(enabled = ui.hasCredentials && ui.screen != Screen.HOME) { vm.back() }

                    when {
                        ui.loading -> LoadingScreen()
                        !ui.hasCredentials -> SetupScreen(ui, vm)
                        // As duas abas são uma tela só (com o menu flutuante); detalhes abrem por cima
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
              }
            } }
        }
    }

    private fun statusBarStyle(accent: AppAccent) =
        if (accent.darkHeaderText) SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)

    private fun navigationBarStyle(dark: Boolean) =
        if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)

    override fun onStart() {
        super.onStart()
        AppLock.onStart()
    }

    override fun onResume() {
        super.onResume()
        AppLock.onResume(this)
    }

    override fun onStop() {
        super.onStop()
        AppLock.onStop(this)
    }
}
