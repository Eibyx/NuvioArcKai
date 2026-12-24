package com.nuvio.tv.core.tmdb

import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.data.local.TmdbKeyStore
import com.nuvio.tv.data.local.TmdbSettingsDataStore
import com.nuvio.tv.data.remote.api.TmdbApi
import com.nuvio.tv.data.trailer.TrailerService
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class TmdbKeyResult { SAVED, NOT_A_KEY, REFUSED, OFFLINE }

/** Checks with TMDB the key somebody writes or pastes and, when it works, keeps it and turns TMDB on. */
class TmdbKeySetup @Inject constructor(
    private val keys: TmdbKeyStore,
    private val api: TmdbApi,
    private val settings: TmdbSettingsDataStore,
    private val profileManager: ProfileManager,
    private val trailers: TrailerService
) {
    suspend fun save(text: String): TmdbKeyResult = withContext(Dispatchers.IO) {
        val key = TmdbKeyStore.find(text) ?: return@withContext TmdbKeyResult.NOT_A_KEY
        val code = try {
            api.checkKey(key).code()
        } catch (stop: CancellationException) {
            throw stop
        } catch (_: Exception) {
            return@withContext TmdbKeyResult.OFFLINE
        }
        when {
            code == 401 -> TmdbKeyResult.REFUSED
            code !in 200..299 -> TmdbKeyResult.OFFLINE
            else -> {
                keys.set(profileManager.activeProfileId.value, key)
                settings.turnOnForNewKey()
                trailers.clearCache()
                TmdbKeyResult.SAVED
            }
        }
    }

    suspend fun hasKey(): Boolean = withContext(Dispatchers.IO) { keys.current().isNotBlank() }
}
