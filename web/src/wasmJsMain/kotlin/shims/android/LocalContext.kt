package androidx.compose.ui.platform

import android.content.Context
import android.content.WebContext
import androidx.compose.runtime.staticCompositionLocalOf

val LocalContext = staticCompositionLocalOf<Context> { WebContext }
