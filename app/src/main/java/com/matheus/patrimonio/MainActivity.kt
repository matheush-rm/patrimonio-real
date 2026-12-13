package com.matheus.patrimonio

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.matheus.patrimonio.ui.AppViewModel
import com.matheus.patrimonio.ui.Screen
import com.matheus.patrimonio.ui.screens.GoalsScreen
import com.matheus.patrimonio.ui.screens.HomeScreen
import com.matheus.patrimonio.ui.screens.LoadingScreen
import com.matheus.patrimonio.ui.screens.SettingsScreen
import com.matheus.patrimonio.ui.screens.SetupScreen
import com.matheus.patrimonio.ui.screens.SourcesScreen
import com.matheus.patrimonio.ui.theme.AppTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))

        setContent {
            AppTheme {
              // Surface raiz: define a cor de texto padrão (onBackground) para o tema claro e o escuro.
              Surface(color = MaterialTheme.colorScheme.background, contentColor = MaterialTheme.colorScheme.onBackground) {
                val vm: AppViewModel = viewModel()
                val ui by vm.ui.collectAsStateWithLifecycle()

                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.autoRefresh() }
                BackHandler(enabled = ui.hasCredentials && ui.screen != Screen.HOME) { vm.go(Screen.HOME) }

                when {
                    ui.loading -> LoadingScreen()
                    !ui.hasCredentials -> SetupScreen(ui, vm)
                    else -> when (ui.screen) {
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
                    }
                }
              }
            }
        }
    }
}
