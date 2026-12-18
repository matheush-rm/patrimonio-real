package com.matheus.patrimonio.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.ItemRef
import java.util.concurrent.atomic.AtomicLong

/** Uma linha do formulário de conexões: nome livre + Item ID da Pluggy. */
data class ItemDraft(val key: Long = nextKey(), val name: String = "", val id: String = "")

private val keys = AtomicLong(0)
private fun nextKey() = keys.incrementAndGet()

private val UUID_RE = Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

fun isValidItemId(s: String) = UUID_RE.matches(s.trim())

fun draftsFrom(items: List<ItemRef>, defaults: List<String> = emptyList()): List<ItemDraft> =
    if (items.isNotEmpty()) items.map { ItemDraft(name = it.label, id = it.id) }
    else defaults.map { ItemDraft(name = it) }.ifEmpty { listOf(ItemDraft()) }

/**
 * Converte o formulário em conexões. Linhas sem ID são ignoradas (o nome pode vir pré-preenchido).
 * Retorna erro se algum ID preenchido for inválido.
 */
fun draftsToItems(drafts: List<ItemDraft>): Result<List<ItemRef>> {
    val filled = drafts.filter { it.id.isNotBlank() }
    val bad = filled.indexOfFirst { !isValidItemId(it.id) }
    if (bad >= 0) {
        val name = filled[bad].name.ifBlank { "linha ${drafts.indexOf(filled[bad]) + 1}" }
        return Result.failure(IllegalArgumentException("Item ID inválido em \"$name\"."))
    }
    return Result.success(
        filled.map { ItemRef(it.id.trim().lowercase(), it.name.trim()) }.distinctBy { it.id }
    )
}

@Composable
fun ItemsEditor(drafts: List<ItemDraft>, onChange: (List<ItemDraft>) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        drafts.forEachIndexed { index, d ->
            key(d.key) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                ) {
                    Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 12.dp), verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = d.name,
                                onValueChange = { v -> onChange(drafts.map { if (it.key == d.key) it.copy(name = v) else it }) },
                                label = { Text("Nome") },
                                placeholder = { Text(if (index == 0) "Nubank" else "Inter") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Spacer(Modifier.height(6.dp))
                            val invalid = d.id.isNotBlank() && !isValidItemId(d.id)
                            val support: (@Composable () -> Unit)? =
                                if (invalid) { { Text("Formato esperado: 8-4-4-4-12 caracteres") } } else null
                            val setId: (String) -> Unit = { v ->
                                // Colou um texto com o ID no meio? Fica só com o ID.
                                val clean = UUID_RE.find(v)?.value?.lowercase() ?: v.trim()
                                onChange(drafts.map { if (it.key == d.key) it.copy(id = clean) else it })
                            }
                            OutlinedTextField(
                                value = d.id,
                                onValueChange = setId,
                                label = { Text("Item ID") },
                                placeholder = { Text("cole aqui") },
                                singleLine = true,
                                isError = invalid,
                                supportingText = support,
                                trailingIcon = pasteButton(setId),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                textStyle = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        IconButton(onClick = {
                            val rest = drafts.filterNot { it.key == d.key }
                            onChange(rest.ifEmpty { listOf(ItemDraft()) })
                        }) {
                            Icon(Icons.Filled.Close, "Remover", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        TextButton(onClick = { onChange(drafts + ItemDraft()) }) {
            Icon(Icons.Filled.Add, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Adicionar banco")
        }
    }
}
