package com.matheus.patrimonio.ui.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Density

// Versão web de app/.../ui/components/TextEntryField.kt.
//
// No navegador o Compose desenha tudo num canvas, então o campo dele não é um <input> de verdade
// e o navegador não mostra o "Colar" nativo (segurar no iPhone, clique direito no computador).
// Aqui o campo do Compose continua desenhando a borda e o rótulo, e ao tocar nele aparece por
// cima um <input> do navegador, no mesmo lugar, com o texto. Ao sair do campo o <input> some.

@JsFun("""(password, onInput, onBlur) => {
  const el = document.createElement('input');
  el.type = password ? 'password' : 'text';
  el.setAttribute('autocomplete', password ? 'new-password' : 'off');
  el.setAttribute('autocapitalize', 'off');
  el.setAttribute('autocorrect', 'off');
  el.setAttribute('spellcheck', 'false');
  el.setAttribute('enterkeyhint', 'done');
  const s = el.style;
  s.position = 'fixed'; s.display = 'none'; s.zIndex = '10';
  s.margin = '0'; s.padding = '0'; s.border = 'none'; s.outline = 'none';
  s.background = 'transparent'; s.boxSizing = 'border-box';
  s.fontFamily = 'system-ui, -apple-system, Roboto, sans-serif';
  el.addEventListener('input', () => onInput(el.value));
  el.addEventListener('blur', () => onBlur());
  el.addEventListener('keydown', (e) => { if (e.key === 'Enter' || e.key === 'Escape') el.blur(); });
  el.dataset.patrimonioCampo = '1';
  if (!window.__patrimonioCampos) {
    // O canvas do Compose cancela o toque, então tocar fora não tira o foco do campo sozinho.
    window.__patrimonioCampos = true;
    const sair = (e) => {
      const a = document.activeElement;
      if (a && a.dataset && a.dataset.patrimonioCampo && e.target !== a) a.blur();
    };
    document.addEventListener('touchstart', sair, { capture: true, passive: true });
    document.addEventListener('mousedown', sair, { capture: true });
  }
  document.body.appendChild(el);
  return el;
}""")
private external fun createInput(password: Boolean, onInput: (String) -> Unit, onBlur: () -> Unit): JsAny

@JsFun("(el, v) => { if (el.value !== v) el.value = v; }")
private external fun setInputValue(el: JsAny, value: String)

@JsFun("""(el, left, top, width, height, clipTop, clipRight, clipBottom, clipLeft, fontPx, color, caret) => {
  const c = document.querySelector('canvas');
  const r = c ? c.getBoundingClientRect() : { left: 0, top: 0 };
  const s = el.style;
  s.left = (r.left + left) + 'px'; s.top = (r.top + top) + 'px';
  s.width = width + 'px'; s.height = height + 'px';
  s.fontSize = fontPx + 'px'; s.color = color; s.caretColor = caret;
  s.clipPath = 'inset(' + clipTop + 'px ' + clipRight + 'px ' + clipBottom + 'px ' + clipLeft + 'px)';
  s.visibility = (clipTop + clipBottom >= height || clipLeft + clipRight >= width) ? 'hidden' : 'visible';
}""")
private external fun placeInput(
    el: JsAny, left: Double, top: Double, width: Double, height: Double,
    clipTop: Double, clipRight: Double, clipBottom: Double, clipLeft: Double,
    fontPx: Double, color: String, caret: String,
)

@JsFun("(el) => { el.style.display = 'block'; el.focus(); const n = el.value.length; try { el.setSelectionRange(n, n); } catch (e) {} }")
private external fun showAndFocus(el: JsAny)

@JsFun("(el) => { el.style.display = 'none'; }")
private external fun hideInput(el: JsAny)

@JsFun("(el) => { el.remove(); }")
private external fun removeInput(el: JsAny)

private fun Color.css(): String =
    "rgba(${(red * 255).toInt()},${(green * 255).toInt()},${(blue * 255).toInt()},$alpha)"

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
    val density = LocalDensity.current
    val focusManager = LocalFocusManager.current
    val onChange by rememberUpdatedState(onValueChange)
    var editing by remember { mutableStateOf(false) }
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val holder = remember { InputHolder() }

    val textColor = textStyle.color.takeIf { it != Color.Unspecified } ?: MaterialTheme.colorScheme.onSurface
    val caretColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
    val fontPx = textStyle.fontSize.takeIf { it.isSp }?.value?.times(density.fontScale)?.toDouble() ?: 16.0

    DisposableEffect(password) {
        val el = createInput(
            password,
            onInput = { onChange(it) },
            onBlur = {
                holder.el?.let(::hideInput)
                editing = false
                holder.focusManager?.clearFocus()
            },
        )
        holder.el = el
        onDispose {
            holder.el = null
            removeInput(el)
        }
    }
    holder.focusManager = focusManager
    holder.place = { c -> holder.el?.let { place(it, c, density, fontPx, textColor.css(), caretColor.css()) } }
    SideEffect { holder.el?.let { setInputValue(it, value) } }

    OutlinedTextField(
        value = value,
        onValueChange = {},
        readOnly = true,
        label = { Text(label) },
        placeholder = placeholder?.let { p -> { Text(p) } },
        singleLine = true,
        isError = isError,
        supportingText = supportingText,
        // Enquanto o campo do navegador está por cima, o texto aparece só nele.
        textStyle = if (editing) textStyle.copy(color = Color.Transparent) else textStyle,
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        shape = shape,
        modifier = modifier
            .onGloballyPositioned { c ->
                coords = c
                if (editing) holder.place(c)
            }
            .pointerInput(Unit) {
                // O <input> precisa receber o foco ainda dentro do toque; senão o iPhone não abre o teclado.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val up = waitForUpOrCancellation(PointerEventPass.Initial)
                    val el = holder.el
                    val c = coords
                    val moved = up != null && (up.position - down.position).getDistance() > viewConfiguration.touchSlop
                    if (up != null && !moved && el != null && c != null) {
                        holder.place(c)
                        editing = true
                        showAndFocus(el)
                    }
                }
            },
    )
}

private class InputHolder {
    var el: JsAny? = null
    var focusManager: FocusManager? = null
    var place: (LayoutCoordinates) -> Unit = {}
}

// O campo do Compose tem 8 dp em cima para o rótulo, 56 dp de caixa e 16 dp de margem dos lados.
private fun place(el: JsAny, c: LayoutCoordinates, density: Density, fontPx: Double, color: String, caret: String) {
    val d = density.density.toDouble()
    val pos = c.positionInWindow()
    val left = pos.x / d + 16.0
    val top = pos.y / d + 8.0
    val width = (c.size.width / d - 32.0).coerceAtLeast(0.0)
    val height = 56.0
    val vis = c.boundsInWindow()
    val clipTop = (vis.top / d - top).coerceAtLeast(0.0)
    val clipLeft = (vis.left / d - left).coerceAtLeast(0.0)
    val clipBottom = (top + height - vis.bottom / d).coerceAtLeast(0.0)
    val clipRight = (left + width - vis.right / d).coerceAtLeast(0.0)
    placeInput(el, left, top, width, height, clipTop, clipRight, clipBottom, clipLeft, fontPx, color, caret)
}
