package com.example.data

import android.content.Context
import android.util.Base64
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.playXoDataStore by preferencesDataStore(name = "playxo_prefs")

data class PlayXoPreferences(
    val languageCode: String = "en",
    val defaultSpeed: Float = 1.0f,
    val autoResume: Boolean = true,
    val isGridView: Boolean = false,
    val sortOption: SortOption = SortOption.RECENT,
    val musicSortOption: MusicSortOption = MusicSortOption.RECENT,
    val hideShortAudio: Boolean = false,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatModeOption = RepeatModeOption.OFF,
    val crossfadeSeconds: Int = 0,
    val musicVibeId: String = MusicVibe.STUDIO.id,
    val eqEnabled: Boolean = false,
    val eqPresetId: String = EqPreset.FLAT.id,
    val eqBands: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoost: Float = 0f,
    val hasVaultPin: Boolean = false,
    val hasPromptedPermission: Boolean = false
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val DEFAULT_SPEED = floatPreferencesKey("default_speed")
        val AUTO_RESUME = booleanPreferencesKey("auto_resume")
        val GRID_VIEW = booleanPreferencesKey("grid_view")
        val SORT_OPTION = stringPreferencesKey("sort_option")
        val MUSIC_SORT = stringPreferencesKey("music_sort_option")
        val HIDE_SHORT_AUDIO = booleanPreferencesKey("hide_short_audio")
        val SHUFFLE_ENABLED = booleanPreferencesKey("shuffle_enabled")
        val REPEAT_MODE = stringPreferencesKey("repeat_mode")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_seconds")
        val MUSIC_VIBE = stringPreferencesKey("music_vibe_id")
        val EQ_ENABLED = booleanPreferencesKey("eq_enabled")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val VAULT_PIN_HASH = stringPreferencesKey("vault_pin_hash")
        val VAULT_PIN_SALT = stringPreferencesKey("vault_pin_salt")
        val PROMPTED_PERM = booleanPreferencesKey("prompted_media_perm")
    }

    val preferencesFlow: Flow<PlayXoPreferences> = context.playXoDataStore.data.map { prefs ->
        val rawBands = prefs[Keys.EQ_BANDS]
        val parsedBands = rawBands?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 5 }
            ?: listOf(0f, 0f, 0f, 0f, 0f)

        val sortId = prefs[Keys.SORT_OPTION] ?: SortOption.RECENT.id
        val musicSortId = prefs[Keys.MUSIC_SORT] ?: MusicSortOption.RECENT.id
        val repeatId = prefs[Keys.REPEAT_MODE] ?: RepeatModeOption.OFF.id
        PlayXoPreferences(
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            defaultSpeed = prefs[Keys.DEFAULT_SPEED] ?: 1.0f,
            autoResume = prefs[Keys.AUTO_RESUME] ?: true,
            isGridView = prefs[Keys.GRID_VIEW] ?: false,
            sortOption = SortOption.entries.firstOrNull { it.id == sortId } ?: SortOption.RECENT,
            musicSortOption = MusicSortOption.entries.firstOrNull { it.id == musicSortId } ?: MusicSortOption.RECENT,
            hideShortAudio = prefs[Keys.HIDE_SHORT_AUDIO] ?: false,
            shuffleEnabled = prefs[Keys.SHUFFLE_ENABLED] ?: false,
            repeatMode = RepeatModeOption.entries.firstOrNull { it.id == repeatId } ?: RepeatModeOption.OFF,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 0,
            musicVibeId = prefs[Keys.MUSIC_VIBE] ?: MusicVibe.STUDIO.id,
            eqEnabled = prefs[Keys.EQ_ENABLED] ?: false,
            eqPresetId = prefs[Keys.EQ_PRESET] ?: EqPreset.FLAT.id,
            eqBands = parsedBands,
            bassBoost = prefs[Keys.BASS_BOOST] ?: 0f,
            hasVaultPin = !prefs[Keys.VAULT_PIN_HASH].isNullOrEmpty(),
            hasPromptedPermission = prefs[Keys.PROMPTED_PERM] ?: false
        )
    }

    suspend fun setPromptedPermission(prompted: Boolean = true) {
        context.playXoDataStore.edit { it[Keys.PROMPTED_PERM] = prompted }
    }

    suspend fun setLanguage(code: String) {
        context.playXoDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setDefaultSpeed(speed: Float) {
        context.playXoDataStore.edit { it[Keys.DEFAULT_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setAutoResume(enabled: Boolean) {
        context.playXoDataStore.edit { it[Keys.AUTO_RESUME] = enabled }
    }

    suspend fun setGridView(isGrid: Boolean) {
        context.playXoDataStore.edit { it[Keys.GRID_VIEW] = isGrid }
    }

    suspend fun setSortOption(option: SortOption) {
        context.playXoDataStore.edit { it[Keys.SORT_OPTION] = option.id }
    }

    suspend fun setMusicSortOption(option: MusicSortOption) {
        context.playXoDataStore.edit { it[Keys.MUSIC_SORT] = option.id }
    }

    suspend fun setHideShortAudio(hide: Boolean) {
        context.playXoDataStore.edit { it[Keys.HIDE_SHORT_AUDIO] = hide }
    }

    suspend fun setShuffleEnabled(enabled: Boolean) {
        context.playXoDataStore.edit { it[Keys.SHUFFLE_ENABLED] = enabled }
    }

    suspend fun setRepeatMode(mode: RepeatModeOption) {
        context.playXoDataStore.edit { it[Keys.REPEAT_MODE] = mode.id }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.playXoDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 8) }
    }

    suspend fun setMusicVibe(vibeId: String) {
        context.playXoDataStore.edit { it[Keys.MUSIC_VIBE] = vibeId }
    }

    suspend fun saveEqState(enabled: Boolean, presetId: String, bands: List<Float>, bassBoost: Float) {
        context.playXoDataStore.edit {
            it[Keys.EQ_ENABLED] = enabled
            it[Keys.EQ_PRESET] = presetId
            it[Keys.EQ_BANDS] = bands.joinToString(",")
            it[Keys.BASS_BOOST] = bassBoost.coerceIn(0f, 1f)
        }
    }

    suspend fun saveVaultPin(pin: String) {
        val saltBytes = ByteArray(16)
        SecureRandom().nextBytes(saltBytes)
        val salt = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hash = hashPin(pin, salt)
        context.playXoDataStore.edit {
            it[Keys.VAULT_PIN_SALT] = salt
            it[Keys.VAULT_PIN_HASH] = hash
        }
    }

    suspend fun verifyVaultPin(pin: String): Boolean {
        val prefs = context.playXoDataStore.data.first()
        val salt = prefs[Keys.VAULT_PIN_SALT] ?: return false
        val storedHash = prefs[Keys.VAULT_PIN_HASH] ?: return false
        return MessageDigest.isEqual(
            storedHash.toByteArray(Charsets.UTF_8),
            hashPin(pin, salt).toByteArray(Charsets.UTF_8)
        )
    }

    private fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val combined = "$salt:$pin".toByteArray(Charsets.UTF_8)
        return Base64.encodeToString(digest.digest(combined), Base64.NO_WRAP)
    }
}
