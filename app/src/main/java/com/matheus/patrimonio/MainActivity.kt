package com.matheus.patrimonio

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import com.matheus.patrimonio.ui.screens.HomeScreen
import com.matheus.patrimonio.ui.screens.LoadingScreen
import com.matheus.patrimonio.ui.screens.LockScreen
import com.matheus.patrimonio.ui.screens.SettingsScreen
import com.matheus.patrimonio.ui.screens.SetupScreen
import com.matheus.patrimonio.ui.screens.SourcesScreen
import com.matheus.patrimonio.ui.theme.AppTheme
import com.matheus.patrimonio.ui.components.BoilProvider

// FragmentActivity (subclasse de ComponentActivity) é exigida pelo BiometricPrompt.
class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))

        setContent {
            AppTheme { BoilProvider {
              // Surface raiz: define a cor de texto padrão (onBackground) para o tema claro e o escuro.
              Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                if (!AppLock.unlocked) {
                    LockScreen(onUnlock = { AppLock.requestUnlock(this@MainActivity) })
                } else {
                    val vm: AppViewModel = viewModel()
                    val ui by vm.ui.collectAsStateWithLifecycle()

                    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.autoRefresh() }
                    BackHandler(enabled = ui.hasCredentials && ui.screen != Screen.HOME) { vm.go(Screen.HOME) }

                    when {
                        ui.loading -> LoadingScreen()
                        !ui.hasCredentials -> SetupScreen(ui, vm)
                        else -> AnimatedContent(
                            targetState = ui.screen,
                            transitionSpec = {
                                val forward = targetState != Screen.HOME
                                (slideInHorizontally(tween(320)) { w -> if (forward) w / 3 else -w / 3 } + fadeIn(tween(320)))
                                    .togetherWith(fadeOut(tween(160)))
                            },
                            label = "screens",
                        ) { screen -> when (screen) {
                            Screen.HOME -> HomeScreen(
                                ui = ui,
                                onRefresh = { vm.refresh(force = true) },
                                onToggleHide = vm::toggleHide,
                                onNavigate = vm::go,
                                onDismissError = vm::dismissError,
                            )
                            Screen.GOALS -> GoalsScreen(ui, vm) { vm.go(Screen.HOME) }
                            Screen.SOURCES -> SourcesScreen(ui, vm) { vm.go(Screen.HOME) }
                            Screen.SETTINGS -> SettingsScreen(ui, vm) { vm.go(Screen.HOME) }
                        } }
                    }
                }
              }
            } }
        }
    }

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
