package com.nuvio.tv.core.artwork

import android.content.Context
import com.nuvio.tv.core.profile.ProtectedProfilePreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/** The user's own Fanart.tv key, encrypted with the Android Keystore and never synced or logged. */
@Singleton
class FanartKeyStore @Inject constructor(@ApplicationContext context: Context) {
    private val preferences = ProtectedProfilePreferences(context, "kai_fanart", "com.nuvio.tv.fanart.v1")
    private val _hasKey = MutableStateFlow(false)

    val hasKey: StateFlow<Boolean> = _hasKey.asStateFlow()

    suspend fun key(): String? = withContext(Dispatchers.IO) {
        runCatching { preferences.read(DEVICE) }.getOrNull().also { _hasKey.value = it != null }
    }

    /** False when [value] does not look like a Fanart.tv key. An empty value removes the saved one. */
    suspend fun save(value: String): Boolean = withContext(Dispatchers.IO) {
        val key = normalizeFanartKey(value)
        if (value.isNotBlank() && key == null) return@withContext false
        val saved = runCatching { preferences.write(DEVICE, key) }.isSuccess
        if (saved) _hasKey.value = key != null
        saved
    }

    private companion object {
        const val DEVICE = 0
    }
}

/** Fanart.tv keys are 32 hexadecimal characters; what surrounds them when pasting is dropped. */
internal fun normalizeFanartKey(value: String): String? =
    Regex("(?<![0-9a-fA-F])[0-9a-fA-F]{32}(?![0-9a-fA-F])").find(value)?.value?.lowercase()
