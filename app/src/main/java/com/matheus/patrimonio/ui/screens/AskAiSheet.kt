package com.matheus.patrimonio.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.domain.AiPrompt
import com.matheus.patrimonio.domain.AiTopic
import com.matheus.patrimonio.ui.components.LocalBoil
import com.matheus.patrimonio.ui.components.roughPath
import com.matheus.patrimonio.ui.components.scribbleStroke
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.matheus.patrimonio.ui.components.BubbleIcon
import com.matheus.patrimonio.ui.components.InfoSheet
import com.matheus.patrimonio.ui.components.Pill
import com.matheus.patrimonio.ui.theme.InterOrange
import com.matheus.patrimonio.ui.theme.InterOrangeDeep
import kotlinx.coroutines.delay

/**
 * Folha "Perguntar à IA". Cada aba passa o seu [topic] (especialidade e sugestões) e o [build]
 * que monta o texto com os números daquela aba.
 */
@Composable
fun AskAiSheet(
    topic: AiTopic,
    hide: Boolean,
    onDismiss: () -> Unit,
    build: (question: String, round: Boolean) -> String,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var question by remember(topic) { mutableStateOf("") }
    var round by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    LaunchedEffect(copied) { if (copied) { delay(2000); copied = false } }

    // Montar o texto nunca pode derrubar o app: se algo falhar, mostra o aviso no lugar.
    fun text(): String = runCatching { build(question, round) }
        .getOrElse { "Não consegui montar o texto com seus números (${it.javaClass.simpleName}). Atualize os dados e tente de novo." }

    InfoSheet(topic.title, onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            BubbleIcon(Icons.Filled.AutoAwesome, seed = topic.ordinal + 90, size = 36.dp)
            Spacer(Modifier.width(10.dp))
            Text(topic.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Escolha ou escreva uma pergunta. Os números desta aba vão junto, e você manda para a IA que quiser.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            topic.suggestions.forEach { s ->
                val on = question == s
                Pill(
                    s,
                    color = if (on) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    bg = if (on) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.clip(RoundedCornerShape(50)).clickable { question = s },
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            question, { question = it },
            label = { Text("Sua pergunta") },
            placeholder = { Text(topic.placeholder) },
            minLines = 2, maxLines = 4,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Arredondar valores", style = MaterialTheme.typography.bodyLarge)
                Text("manda R$ 34.400 em vez de R$ 34.397,25", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(round, { round = it })
        }
        Spacer(Modifier.height(6.dp))
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { preview = !preview }.padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Ver o que será enviado", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
            Icon(if (preview) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
        }
        AnimatedVisibility(preview) {
            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(18.dp)) {
                Text(
                    // Com o olho fechado a prévia também esconde os valores; o texto enviado é o real.
                    if (hide) AiPrompt.maskValues(text()) else text(),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    modifier = Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState()).padding(14.dp),
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = { clipboard.setText(AnnotatedString(text())); copied = true },
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (copied) "Copiado" else "Copiar")
            }
            Button(
                onClick = {
                    val send = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, text())
                    }
                    runCatching { context.startActivity(Intent.createChooser(send, "Mandar para qual IA?")) }
                },
                shape = RoundedCornerShape(50),
                modifier = Modifier.weight(1.4f).height(52.dp),
            ) {
                Icon(Icons.Filled.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Compartilhar")
            }
        }
        Text(
            "Nada sai do celular até você tocar em um dos botões. Credenciais e IDs de conta nunca vão no texto.",
            style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 10.dp),
        )
    }
}
