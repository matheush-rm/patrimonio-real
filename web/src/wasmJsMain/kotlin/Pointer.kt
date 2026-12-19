package com.matheus.patrimonio.web

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable as baseClickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.horizontalScroll as baseHorizontalScroll
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.selection.selectable as baseSelectable
import androidx.compose.material3.Button as BaseButton
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton as BaseIconButton
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.OutlinedButton as BaseOutlinedButton
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.Switch as BaseSwitch
import androidx.compose.material3.TextButton as BaseTextButton
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.semantics.Role

// Mouse no computador. O Compose desenha tudo num canvas, então não existe cursor de mãozinha nem
// arrastar com o mouse por conta própria. O build troca os imports das telas por estas versões,
// que só acrescentam isso às originais (ver web/build.gradle.kts). No toque nada muda.

private fun Modifier.hand(enabled: Boolean = true): Modifier =
    if (enabled) pointerHoverIcon(PointerIcon.Hand) else this

/** Realce mais forte ao passar o mouse: o padrão do Material (8%) quase não aparece nestas cores. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WithMouseHover(content: @Composable () -> Unit) {
    val config = RippleConfiguration(
        rippleAlpha = RippleAlpha(draggedAlpha = 0.16f, focusedAlpha = 0.10f, hoveredAlpha = 0.12f, pressedAlpha = 0.14f),
    )
    CompositionLocalProvider(LocalRippleConfiguration provides config, content = content)
}

fun Modifier.clickable(enabled: Boolean = true, onClick: () -> Unit): Modifier =
    hand(enabled).baseClickable(enabled = enabled, onClick = onClick)

fun Modifier.selectable(selected: Boolean, role: Role? = null, onClick: () -> Unit): Modifier =
    hand().baseSelectable(selected = selected, role = role, onClick = onClick)

/** Rolagem lateral que também aceita arrastar com o mouse (o dedo continua com a rolagem normal). */
@Composable
fun Modifier.horizontalScroll(state: ScrollState): Modifier =
    draggable(rememberDraggableState { state.dispatchRawDelta(-it) }, Orientation.Horizontal).baseHorizontalScroll(state)

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    content: @Composable RowScope.() -> Unit,
) = BaseButton(onClick, modifier.hand(enabled), enabled, shape, colors, content = content)

@Composable
fun OutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.outlinedShape,
    colors: ButtonColors = ButtonDefaults.outlinedButtonColors(),
    content: @Composable RowScope.() -> Unit,
) = BaseOutlinedButton(onClick, modifier.hand(enabled), enabled, shape, colors, content = content)

@Composable
fun TextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) = BaseTextButton(onClick, modifier.hand(enabled), enabled, content = content)

@Composable
fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) = BaseIconButton(onClick, modifier.hand(enabled), enabled, content = content)

@Composable
fun Switch(checked: Boolean, onCheckedChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier, enabled: Boolean = true) =
    BaseSwitch(checked, onCheckedChange, modifier.hand(enabled), enabled = enabled)
