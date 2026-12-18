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
            kotlin.srcDir(appSrc.resolve("ui"))
            kotlin.exclude { el ->
                val f = el.file
                // Format.kt já vem do web/core; a tela de bloqueio usa biometria do Android;
                // TextEntryField.kt tem a versão web em web/src (campo do navegador, com Colar nativo).
                f.path.startsWith(appSrc.path) &&
                    (f.name == "Format.kt" || f.name == "LockScreen.kt" || f.name == "TextEntryField.kt")
            }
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
