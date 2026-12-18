plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.1.0" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.1.0" apply false
    // Só para a versão web (pasta web/). O app Android não usa.
    id("org.jetbrains.kotlin.multiplatform") version "2.1.0" apply false
    id("org.jetbrains.compose") version "1.7.3" apply false
}

// Versão web: o Kotlin/Wasm baixa Node.js, Yarn e Binaryen. Por padrão ele adiciona
// esses endereços como repositórios do projeto, o que o settings.gradle.kts proíbe
// (FAIL_ON_PROJECT_REPOS). Aqui isso é desligado e os endereços ficam declarados no settings.
allprojects {
    plugins.withType<org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin> {
        extensions.getByType<org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec>().downloadBaseUrl.apply { convention(null as String?); set(null as String?) }
    }
    plugins.withType<org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsRootPlugin> {
        extensions.getByType<org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec>().downloadBaseUrl.apply { convention(null as String?); set(null as String?) }
    }
    plugins.withType<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin> {
        extensions.getByType<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootEnvSpec>().downloadBaseUrl.apply { convention(null as String?); set(null as String?) }
    }
    plugins.withType<org.jetbrains.kotlin.gradle.targets.js.binaryen.BinaryenRootPlugin> {
        extensions.getByType<org.jetbrains.kotlin.gradle.targets.js.binaryen.BinaryenRootEnvSpec>().downloadBaseUrl.apply { convention(null as String?); set(null as String?) }
    }
}
