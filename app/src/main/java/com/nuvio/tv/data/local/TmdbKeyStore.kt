package com.nuvio.tv.data.local

import android.content.Context
import android.util.Log
import com.nuvio.tv.BuildConfig
import com.nuvio.tv.core.profile.ProfileManager
import com.nuvio.tv.core.profile.ProfileScopedCredentialStore
import com.nuvio.tv.core.profile.ProtectedProfilePreferences
import dagger.Binds
import dagger.Lazy
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

/**
 * The TMDB key of each profile: written by its owner or taken from the Nuvio account, where the
 * phone app leaves it. It is kept encrypted by the device and never goes to the log.
 */
@Singleton
class TmdbKeyStore @Inject constructor(
    @ApplicationContext context: Context,
    // Lazy: the profiles know every store of keys, to empty them when a profile is deleted.
    private val profileManager: Lazy<ProfileManager>
) : ProfileScopedCredentialStore {
    private val protected = ProtectedProfilePreferences(context, "nuvio_tmdb_key", "com.nuvio.tv.lite.tmdb.v1")
    private val known = MutableStateFlow<Map<Int, String>>(emptyMap())

    /** Reads the storage the first time, so not for the main thread. */
    fun of(profileId: Int): String {
        known.value[profileId]?.let { return it }
        val saved = runCatching { protected.read(profileId) }.getOrNull().orEmpty()
        synchronized(known) {
            known.value[profileId]?.let { return it }
            known.value += profileId to saved
        }
        return saved
    }

    fun observe(profileId: Int): Flow<String> = known.map { it[profileId] ?: of(profileId) }.distinctUntilChanged()

    fun set(profileId: Int, key: String) {
        val value = key.trim()
        if (value == of(profileId)) return
        // A TV that cannot encrypt keeps it only until the app closes, never in the open.
        runCatching { protected.write(profileId, value.ifEmpty { null }) }
            .onFailure { Log.w("TmdbKeyStore", "The key could not be saved: ${it.javaClass.simpleName}") }
        synchronized(known) { known.value += profileId to value }
    }

    override fun removeProfile(profileId: Int) {
        protected.write(profileId, null)
        synchronized(known) { known.value += profileId to "" }
    }

    override fun clearAllProfiles() {
        protected.clear()
        synchronized(known) { known.value = known.value.mapValues { "" } }
    }

    /** The key to use now: the one of the profile, else the one of the main profile, else the one of the app. */
    fun current(): String =
        of(profileManager.get().activeProfileId.value).ifBlank { of(MAIN_PROFILE) }.ifBlank { BuildConfig.TMDB_API_KEY }

    companion object {
        private const val MAIN_PROFILE = 1
        private val SHORT = Regex("(?<![0-9a-zA-Z])[0-9a-fA-F]{32}(?![0-9a-zA-Z])")
        private val LONG = Regex("eyJ[\\w-]+\\.[\\w-]+\\.[\\w-]+")

        /** The key inside of what was pasted: TMDB gives a short one and a long one, and both work. */
        fun find(text: String): String? = LONG.find(text)?.value ?: SHORT.find(text)?.value?.lowercase()

        fun isLong(key: String): Boolean = key.startsWith("eyJ")
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class TmdbKeyModule {
    @Binds
    @IntoSet
    abstract fun credentialStore(store: TmdbKeyStore): ProfileScopedCredentialStore
}
