import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl

// Contas e regras do app (as mesmas do Android) compiladas para WebAssembly, sem telas.
// Os arquivos vêm direto de app/src/main/java; aqui ficam só as versões web do que é do Java/Android.
// Os testes de cálculo do Android também rodam aqui, no Node, para provar que o resultado é o mesmo.
plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val appSrc = projectDir.resolve("../../app/src/main/java/com/matheus/patrimonio").normalize()
val appTest = projectDir.resolve("../../app/src/test/java/com/matheus/patrimonio").normalize()

kotlin {
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser { testTask { enabled = false } }
        nodejs()
    }

    sourceSets {
        val wasmJsMain by getting {
            kotlin.srcDir(appSrc.resolve("domain"))
            kotlin.srcDir(appSrc.resolve("data"))
            kotlin.srcDir(appSrc.resolve("ui/components"))
            kotlin.exclude { el ->
                val f = el.file
                // Só do Android: a versão web fica em web/core/src/wasmJsMain.
                f.name == "PluggyClient.kt" || f.name == "SecureStorage.kt" ||
                    // Das telas, só a formatação (Fmt) é usada pelas contas.
                    (f.path.startsWith(appSrc.resolve("ui").path) && f.name != "Format.kt")
            }
            dependencies {
                api("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
                api("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.9.0")
                api("org.jetbrains.kotlinx:kotlinx-browser:0.3")
                implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.6.1")
            }
        }
        val wasmJsTest by getting {
            kotlin.srcDir(appTest.resolve("domain"))
            kotlin.srcDir(appTest.resolve("data"))
            dependencies { implementation(kotlin("test")) }
        }
    }
}
