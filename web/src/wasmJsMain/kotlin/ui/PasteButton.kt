package com.matheus.patrimonio.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import kotlin.js.Promise

// Versão web de app/.../ui/components/PasteButton.kt.
// Os campos de texto do Compose no navegador não têm menu de colar (clique direito ou segurar),
// então os campos das credenciais ganham um botão que lê a área de transferência.

@JsFun("() => (navigator.clipboard && navigator.clipboard.readText) ? navigator.clipboard.readText() : Promise.reject(new Error('sem acesso'))")
private external fun readClipboard(): Promise<JsString>

// Plano B: a caixa nativa do navegador, onde colar sempre funciona (inclusive segurar → Colar no iPhone).
@JsFun("(msg) => { const v = window.prompt(msg, ''); return v == null ? null : v; }")
private external fun askText(msg: String): String?

fun pasteButton(onPaste: (String) -> Unit): (@Composable () -> Unit)? = { PasteIconButton(onPaste) }

@Composable
private fun PasteIconButton(onPaste: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    IconButton(onClick = {
        // A leitura começa ainda dentro do toque, que é quando o navegador deixa ler.
        val reading = runCatching { readClipboard() }.getOrNull()
        scope.launch {
            val text = try {
                reading?.await<JsString>()?.toString()
            } catch (e: Throwable) {
                null
            }?.takeIf { it.isNotBlank() } ?: askText("Cole aqui:")
            text?.trim()?.takeIf { it.isNotEmpty() }?.let(onPaste)
        }
    }) {
        Icon(Icons.Filled.ContentPaste, contentDescription = "Colar")
    }
}
