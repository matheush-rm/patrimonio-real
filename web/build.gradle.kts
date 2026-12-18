import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Versão web (para abrir no iPhone pelo Safari). Usa as MESMAS telas em Compose do app Android
// (app/src/main/java/.../ui) e as contas do módulo web/core. O app Android continua sendo o
// principal e não depende de nada daqui.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val appSrc = projectDir.resolve("../app/src/main/java/com/matheus/patrimonio").normalize()

// As telas do app Android, copiadas para build/ antes de compilar. Na cópia só muda uma coisa:
// statusBarsPadding/navigationBarsPadding passam a vir de web/src (SafeArea.kt), porque no
// navegador os do Compose valem zero e o topo das telas ficava embaixo da barra de horas do iPhone.
// Os arquivos do Android não são alterados.
val appUi = tasks.register<Sync>("copyAppUi") {
    from(appSrc.resolve("ui")) {
        // Format.kt já vem do web/core; a tela de bloqueio usa biometria do Android;
        // TextEntryField.kt tem a versão web em web/src (com o botão Colar).
        exclude("**/Format.kt", "**/LockScreen.kt", "**/TextEntryField.kt")
    }
    into(layout.buildDirectory.dir("appUi"))
    filter { line: String ->
        when (line.trim()) {
            "import androidx.compose.foundation.layout.statusBarsPadding" ->
                "import com.matheus.patrimonio.web.statusBarsPadding"
            "import androidx.compose.foundation.layout.navigationBarsPadding" ->
                "import com.matheus.patrimonio.web.navigationBarsPadding"
            else -> line
        }
    }
}

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        moduleName = "patrimonio"
        browser {
            commonWebpackConfig { outputFileName = "patrimonio.js" }
            testTask { enabled = false }
        }
        binaries.executable()
    }

    sourceSets {
        val wasmJsMain by getting {
            kotlin.srcDir(appUi)
            dependencies {
                implementation(project(":web:core"))
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation("org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
            }
        }
    }
}
