package com.matheus.patrimonio.ui.screens

import java.time.LocalDate
import com.matheus.patrimonio.ui.components.Fmt
import com.matheus.patrimonio.domain.CardBills
import com.matheus.patrimonio.domain.PersonName
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.matheus.patrimonio.ui.UiState
import com.matheus.patrimonio.ui.components.BubbleIcon
import com.matheus.patrimonio.ui.components.HeaderDoodles
import com.matheus.patrimonio.ui.components.LocalBoil
import com.matheus.patrimonio.ui.components.READABLE_CONTENT
import com.matheus.patrimonio.ui.components.ScribbleUnderline
import com.matheus.patrimonio.ui.components.WIDE_CONTENT
import com.matheus.patrimonio.ui.components.contentWidth
import com.matheus.patrimonio.ui.components.enterAnim
import com.matheus.patrimonio.ui.components.roughCircle
import com.matheus.patrimonio.ui.components.scribbleStroke
import com.matheus.patrimonio.ui.theme.Brand

/**
 * Fundo na cor escolhida com rabiscos e cantos de baixo arredondados, igual em todas as telas.
 * A cor vai de ponta a ponta; o conteúdo para em [maxWidth], alinhado com os cartões de baixo.
 */
@Composable
internal fun BrandHeader(maxWidth: Dp = WIDE_CONTENT, content: @Composable ColumnScope.() -> Unit) {
    Box(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(Brush.verticalGradient(Brand.gradient))
    ) {
        HeaderDoodles(Modifier.matchParentSize())
        Column(Modifier.contentWidth(maxWidth).statusBarsPadding().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 22.dp), content = content)
    }
}

/** Avatar com contorno rabiscado; abre o Perfil. */
@Composable
internal fun Avatar(initial: String?, size: Dp = 42.dp, onClick: (() -> Unit)? = null) {
    val boil = LocalBoil.current
    val ink = Brand.on
    Box(
        Modifier.size(size).clip(CircleShape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            drawCircle(ink.copy(alpha = 0.18f), radius = this.size.minDimension / 2 - 2.dp.toPx())
            scribbleStroke(roughCircle(center, this.size.minDimension / 2 - 2.dp.toPx(), boil.value, 1.3f, 808), ink.copy(alpha = 0.6f), 1.6.dp.toPx())
        }
        // Sem nome do banco ainda: um bonequinho no lugar das iniciais.
        if (initial.isNullOrBlank()) Icon(Icons.Filled.Person, contentDescription = null, tint = Brand.on, modifier = Modifier.size(size * 0.5f))
        else Text(initial, color = Brand.on, style = if (size > 56.dp) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleMedium)
    }
}

/** Botão redondo translúcido do topo colorido. */
@Composable
internal fun TopIcon(icon: ImageVector, label: String, enabled: Boolean = true, rotation: Float = 0f, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Brand.on.copy(alpha = 0.12f)).clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, label, tint = Brand.on.copy(alpha = if (enabled) 1f else 0.5f), modifier = Modifier.size(20.dp).rotate(rotation)) }
}

/**
 * Linha do topo das abas: avatar (→ Perfil), saudação e os botões de ocultar, atualizar e ajustes.
 */
@Composable
internal fun TopBar(
    ui: UiState,
    title: String,
    onProfile: () -> Unit,
    onToggleHide: () -> Unit,
    onRefresh: () -> Unit,
    onSettings: () -> Unit,
) {
    val hide = ui.local.hideValues
    Row(verticalAlignment = Alignment.CenterVertically) {
        Avatar(PersonName.initials(ui.local.lastSync?.ownerName), onClick = onProfile)
        Spacer(Modifier.width(12.dp))
        Text(title, color = Brand.on, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
        TopIcon(if (hide) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, "Ocultar valores", onClick = onToggleHide)
        Spacer(Modifier.width(8.dp))
        val t = rememberInfiniteTransition(label = "spin")
        val a by t.animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "a")
        TopIcon(Icons.Filled.Refresh, "Atualizar", enabled = !ui.syncing, rotation = if (ui.syncing) a else 0f, onClick = onRefresh)
        Spacer(Modifier.width(8.dp))
        TopIcon(Icons.Filled.Settings, "Ajustes", onClick = onSettings)
    }
}

/** Atalho em cartão: bolha com ícone, título e uma linha de contexto. */
@Composable
internal fun RowScope.ShortcutTile(icon: ImageVector, title: String, subtitle: String, seed: Int, index: Int, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.weight(1f).enterAnim(index).clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(start = 14.dp, end = 10.dp, top = 14.dp, bottom = 12.dp)) {
            BubbleIcon(icon, seed = seed, size = 38.dp)
            Spacer(Modifier.height(10.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/**
 * Esqueleto das telas abertas por cima das abas (Perfil, Metas, Ajustes): topo colorido com voltar,
 * título, subtítulo e um espaço opcional para conteúdo extra no topo.
 */
@Composable
internal fun DetailScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)?,
    avatar: String? = null,
    top: (@Composable ColumnScope.() -> Unit)? = null,
    overlay: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding()) {
            BrandHeader(READABLE_CONTENT) {
                if (onBack != null) TopIcon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar", onClick = onBack)
                else Spacer(Modifier.height(16.dp))
                Spacer(Modifier.height(16.dp))
                Column(Modifier.padding(horizontal = 4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (avatar != null) {
                            Avatar(avatar, size = 64.dp)
                            Spacer(Modifier.width(14.dp))
                        }
                        Column(Modifier.weight(1f)) {
                            Text(title, color = Brand.on, style = MaterialTheme.typography.headlineMedium)
                            ScribbleUnderline(Brand.on.copy(alpha = 0.55f), width = 90.dp)
                        }
                    }
                    subtitle?.let {
                        Spacer(Modifier.height(6.dp))
                        Text(it, color = Brand.on.copy(alpha = 0.85f), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (top != null) { Spacer(Modifier.height(14.dp)); top.invoke(this) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Column(Modifier.contentWidth(READABLE_CONTENT), content = content)
            Spacer(Modifier.navigationBarsPadding().height(96.dp))
        }
        overlay?.invoke(this)
    }
}

/**
 * Situação da última fatura de cada cartão: paga (quando e quanto) ou quanto falta.
 * @param recentOnly só avisa de pagamento feito nos últimos 10 dias (Patrimônio).
 */
@Composable
internal fun BillPaymentStatus(bills: CardBills, today: LocalDate, hide: Boolean, recentOnly: Boolean = false) {
    bills.byCard.forEach { cb ->
        val c = cb.closed
        val name = if (bills.byCard.size > 1) "Fatura ${cb.card.institution}" else "Fatura"
        if (c != null) {
            val month = Fmt.monthYear(c.dueMonth).substringBefore(" ").lowercase()
            val paidOn = c.paidOn
            when {
                c.settled && paidOn != null -> if (!recentOnly || !paidOn.isBefore(today.minusDays(10))) {
                    StatusLine(
                        "✅", "$name de $month paga",
                        "${Fmt.money(c.paid, hide)} em ${Fmt.shortDate(paidOn.toString())}. Saiu da conta e da dívida do cartão, então o patrimônio não muda.",
                    )
                }
                c.remaining > 0.01 -> StatusLine(
                    "🗓️", "$name de $month a pagar",
                    (if (c.paid > 0.01) "Falta ${Fmt.money(c.remaining, hide)} de ${Fmt.money(c.total, hide)}" else Fmt.money(c.remaining, hide)) +
                        (c.dueDate?.let { ", vence ${Fmt.shortDate(it.toString())}" } ?: "") + ". Já descontada do patrimônio.",
                )
            }
        }
        if (cb.prepaid > 0.5) StatusLine("✅", "$name aberta: pagamento adiantado", "${Fmt.money(cb.prepaid, hide)} já abatidos da dívida do cartão.")
    }
}

@Composable
private fun StatusLine(emoji: String, title: String, detail: String) {
    Surface(
        Modifier.fillMaxWidth().padding(top = 8.dp),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
