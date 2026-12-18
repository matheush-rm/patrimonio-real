package com.matheus.patrimonio.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.await
import kotlinx.coroutines.launch
import kotlin.js.Promise

// Versão web de app/.../ui/components/TextEntryField.kt.
// No navegador o Compose desenha tudo num canvas, então o campo não tem o menu nativo de colar
// (segurar ou clique direito). Por isso o campo ganha um botão "Colar", no mesmo estilo das
// pílulas do app, que lê a área de transferência.

@JsFun("() => (navigator.clipboard && navigator.clipboard.readText) ? navigator.clipboard.readText() : Promise.reject(new Error('sem acesso'))")
private external fun readClipboard(): Promise<JsString>

// Plano B: a caixa de texto do próprio navegador, onde colar sempre funciona.
@JsFun("(msg) => { const v = window.prompt(msg, ''); return v == null ? null : v; }")
private external fun askText(msg: String): String?

@Composable
fun TextEntryField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    password: Boolean = false,
    placeholder: String? = null,
    isError: Boolean = false,
    supportingText: (@Composable () -> Unit)? = null,
    textStyle: TextStyle = LocalTextStyle.current,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    shape: Shape = OutlinedTextFieldDefaults.shape,
) {
    val onChange by rememberUpdatedState(onValueChange)
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = placeholder?.let { p -> { Text(p) } },
        singleLine = true,
        isError = isError,
        supportingText = supportingText,
        textStyle = textStyle,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        shape = shape,
        trailingIcon = { PastePill(label) { onChange(it) } },
        modifier = modifier,
    )
}

@Composable
private fun PastePill(label: String, onPaste: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val accent = MaterialTheme.colorScheme.primary
    Surface(
        onClick = {
            // A leitura começa ainda dentro do toque, que é quando o navegador deixa ler.
            val reading = runCatching { readClipboard() }.getOrNull()
            scope.launch {
                val text = try {
                    reading?.await<JsString>()?.toString()
                } catch (e: Throwable) {
                    null
                }?.takeIf { it.isNotBlank() } ?: askText("Cole aqui o $label:")
                text?.trim()?.takeIf { it.isNotEmpty() }?.let(onPaste)
            }
        },
        color = accent.copy(alpha = 0.12f),
        contentColor = accent,
        shape = RoundedCornerShape(50),
        modifier = Modifier.padding(end = 8.dp),
    ) {
        Text(
            "Colar",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
    }
}
