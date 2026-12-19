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

// As telas do app Android, copiadas para build/ antes de compilar. Na cópia só mudam estes imports,
// que passam a vir de web/src:
// - statusBarsPadding/navigationBarsPadding (SafeArea.kt), porque no navegador os do Compose valem
//   zero e o topo das telas ficava embaixo da barra de horas do iPhone;
// - o que é clicável ou rola de lado (Pointer.kt), para ter cursor de mãozinha e arrastar com o mouse.
// Os arquivos do Android não são alterados.
val webImports = listOf(
    "androidx.compose.foundation.layout.statusBarsPadding",
    "androidx.compose.foundation.layout.navigationBarsPadding",
    "androidx.compose.foundation.clickable",
    "androidx.compose.foundation.horizontalScroll",
    "androidx.compose.foundation.selection.selectable",
    "androidx.compose.material3.Button",
    "androidx.compose.material3.OutlinedButton",
    "androidx.compose.material3.TextButton",
    "androidx.compose.material3.IconButton",
    "androidx.compose.material3.Switch",
).associate { "import $it" to "import com.matheus.patrimonio.web.${it.substringAfterLast('.')}" }

val appUi = tasks.register<Sync>("copyAppUi") {
    from(appSrc.resolve("ui")) {
        // Format.kt já vem do web/core; a tela de bloqueio usa biometria do Android;
        // TextEntryField.kt tem a versão web em web/src (com o botão Colar).
        exclude("**/Format.kt", "**/LockScreen.kt", "**/TextEntryField.kt")
    }
    into(layout.buildDirectory.dir("appUi"))
    inputs.property("webImports", webImports)
    filter { line: String -> webImports[line.trim()] ?: line }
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

// Nome do app (gradle.properties) no título e no manifest. Ícones e o resto passam sem mudar.
tasks.named<ProcessResources>("wasmJsProcessResources") {
    val appName = providers.gradleProperty("appName").get()
    inputs.property("appName", appName)
    filesMatching(listOf("index.html", "manifest.webmanifest")) {
        filter { line: String -> line.replace("\${appName}", appName) }
    }
}
