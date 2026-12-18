import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import kotlinx.coroutines.await
import kotlinx.coroutines.withTimeoutOrNull
import org.khronos.webgl.ArrayBuffer
import org.khronos.webgl.Int8Array
import org.khronos.webgl.get
import kotlin.js.Promise

private val FALLBACK_FONTS = listOf("emoji", "symbols-0", "symbols-1", "symbols-2")

@JsFun("(url) => fetch(url).then(r => { if (!r.ok) throw new Error(r.status); return r.arrayBuffer(); })")
private external fun fetchBytes(url: String): Promise<ArrayBuffer>

private suspend fun load(name: String): ByteArray? = runCatching {
    val arr = Int8Array(fetchBytes("fonts/$name.ttf").await<ArrayBuffer>())
    ByteArray(arr.length) { arr[it] }
}.getOrNull()

/**
 * Carrega as fontes de emoji e símbolos antes de mostrar as telas, para não aparecerem quadradinhos.
 * Se demorar ou falhar, abre o app assim mesmo.
 */
@Composable
fun WithFallbackFonts(content: @Composable () -> Unit) {
    val resolver = LocalFontFamilyResolver.current
    var ready by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        withTimeoutOrNull(8_000) {
            FALLBACK_FONTS.forEach { name ->
                val bytes = load(name) ?: return@forEach
                runCatching { resolver.preload(FontFamily(Font(name, bytes))) }
            }
        }
        ready = true
    }
    if (ready) content()
}
