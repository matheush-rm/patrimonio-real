package androidx.lifecycle

import android.app.Application

/** No navegador não há Application de verdade; o ViewModel comum basta. */
open class AndroidViewModel(private val application: Application) : ViewModel() {
    @Suppress("UNCHECKED_CAST")
    fun <T : Application> getApplication(): T = application as T
}
