package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AmbientLightingConfig
import com.example.domain.model.AppIconVariant
import com.example.domain.model.AudioModePreferences
import com.example.domain.model.EqualizerConfig
import com.example.domain.model.GesturePreferencesConfig
import com.example.domain.model.GlassThemeConfig
import com.example.domain.model.GlassThemePreset
import com.example.domain.model.LastWatchedMediaSnapshot
import com.example.domain.model.LibraryPreferences
import com.example.domain.model.LuminaSettingsSnapshot
import com.example.domain.model.NavBarConfig
import com.example.domain.model.PerformancePreferences
import com.example.domain.model.PlaybackActionBarConfig
import com.example.domain.model.PlayerPreferences
import com.example.domain.model.StartupAnimationConfig
import com.example.domain.model.SubtitleStyleConfig
import com.example.domain.model.SystemUiPreferences
import com.example.domain.model.VideoPlayerCustomizationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.luminaDataStore: DataStore<Preferences> by preferencesDataStore(name = "lumina_settings")

class SettingsRepository(private val context: Context) {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    private object Keys {
        val THEME = stringPreferencesKey("theme_json")
        val AMBIENT = stringPreferencesKey("ambient_json")
        val NAV_BAR = stringPreferencesKey("nav_bar_json")
        val SUBTITLE_STYLE = stringPreferencesKey("subtitle_style_json")
        val PLAYER_PREFS = stringPreferencesKey("player_prefs_json")
        val AUDIO_MODE_PREFS = stringPreferencesKey("audio_mode_prefs_json")
        val EQUALIZER = stringPreferencesKey("equalizer_json")
        val PERFORMANCE = stringPreferencesKey("performance_json")
        val APP_ICON = stringPreferencesKey("app_icon_variant")
        val LIBRARY_PREFS = stringPreferencesKey("library_prefs_json")
        val SYSTEM_UI = stringPreferencesKey("system_ui_prefs_json")
        val ACTION_BAR = stringPreferencesKey("action_bar_json")
        val GESTURES = stringPreferencesKey("gestures_json")
        val VIDEO_PLAYER_CUSTOM = stringPreferencesKey("video_player_customization_json")
        val STARTUP_ANIM = stringPreferencesKey("startup_animation_json")
        val LAST_WATCHED = stringPreferencesKey("last_watched_json")
        val OPENSUBTITLES_KEY = stringPreferencesKey("opensubtitles_api_key")
        val DRIVE_EMAIL = stringPreferencesKey("drive_account_email")
    }

    val settingsFlow: Flow<LuminaSettingsSnapshot> = context.luminaDataStore.data.map { prefs ->
        LuminaSettingsSnapshot(
            theme = decodeOrDefault(prefs[Keys.THEME], GlassThemeConfig()),
            ambient = decodeOrDefault(prefs[Keys.AMBIENT], AmbientLightingConfig()),
            navBar = decodeOrDefault(prefs[Keys.NAV_BAR], NavBarConfig()),
            subtitleStyle = decodeOrDefault(prefs[Keys.SUBTITLE_STYLE], SubtitleStyleConfig()),
            playerPrefs = decodeOrDefault(prefs[Keys.PLAYER_PREFS], PlayerPreferences()),
            audioModePrefs = decodeOrDefault(prefs[Keys.AUDIO_MODE_PREFS], AudioModePreferences()),
            equalizer = decodeOrDefault(prefs[Keys.EQUALIZER], EqualizerConfig()),
            performance = decodeOrDefault(prefs[Keys.PERFORMANCE], PerformancePreferences()),
            appIcon = decodeEnumOrDefault(prefs[Keys.APP_ICON], AppIconVariant.ORIGINAL),
            libraryPrefs = decodeOrDefault(prefs[Keys.LIBRARY_PREFS], LibraryPreferences()),
            systemUiPrefs = decodeOrDefault(prefs[Keys.SYSTEM_UI], SystemUiPreferences()),
            actionBar = decodeOrDefault(prefs[Keys.ACTION_BAR], PlaybackActionBarConfig()),
            gestures = decodeOrDefault(prefs[Keys.GESTURES], GesturePreferencesConfig()),
            videoPlayerCustomization = decodeOrDefault(
                prefs[Keys.VIDEO_PLAYER_CUSTOM],
                VideoPlayerCustomizationConfig()
            ).normalized(),
            startupAnimation = decodeOrDefault(
                prefs[Keys.STARTUP_ANIM],
                StartupAnimationConfig()
            ),
            openSubtitlesApiKey = prefs[Keys.OPENSUBTITLES_KEY].orEmpty(),
            driveAccountEmail = prefs[Keys.DRIVE_EMAIL].orEmpty()
        )
    }

    val lastWatchedFlow: Flow<LastWatchedMediaSnapshot> = context.luminaDataStore.data.map { prefs ->
        decodeOrDefault(prefs[Keys.LAST_WATCHED], LastWatchedMediaSnapshot())
    }

    suspend fun getSnapshot(): LuminaSettingsSnapshot = settingsFlow.first()

    suspend fun updateTheme(config: GlassThemeConfig) {
        context.luminaDataStore.edit { it[Keys.THEME] = json.encodeToString(config) }
    }

    suspend fun resetTheme() {
        updateTheme(GlassThemeConfig.fromPreset(GlassThemePreset.DIABLO_CRIMSON))
    }

    suspend fun updateAmbient(config: AmbientLightingConfig) {
        context.luminaDataStore.edit { it[Keys.AMBIENT] = json.encodeToString(config) }
    }

    suspend fun updateNavBar(config: NavBarConfig) {
        context.luminaDataStore.edit { it[Keys.NAV_BAR] = json.encodeToString(config) }
    }

    suspend fun updateSubtitleStyle(config: SubtitleStyleConfig) {
        context.luminaDataStore.edit { it[Keys.SUBTITLE_STYLE] = json.encodeToString(config) }
    }

    suspend fun updatePlayerPrefs(config: PlayerPreferences) {
        context.luminaDataStore.edit { it[Keys.PLAYER_PREFS] = json.encodeToString(config) }
    }

    suspend fun updateAudioModePrefs(config: AudioModePreferences) {
        context.luminaDataStore.edit { it[Keys.AUDIO_MODE_PREFS] = json.encodeToString(config) }
    }

    suspend fun updateEqualizer(config: EqualizerConfig) {
        context.luminaDataStore.edit { it[Keys.EQUALIZER] = json.encodeToString(config) }
    }

    suspend fun updatePerformance(config: PerformancePreferences) {
        context.luminaDataStore.edit { it[Keys.PERFORMANCE] = json.encodeToString(config) }
    }

    suspend fun updateAppIcon(variant: AppIconVariant) {
        context.luminaDataStore.edit { it[Keys.APP_ICON] = variant.name }
    }

    suspend fun updateLibraryPrefs(config: LibraryPreferences) {
        context.luminaDataStore.edit { it[Keys.LIBRARY_PREFS] = json.encodeToString(config) }
    }

    suspend fun updateSystemUiPrefs(config: SystemUiPreferences) {
        context.luminaDataStore.edit { it[Keys.SYSTEM_UI] = json.encodeToString(config) }
    }

    suspend fun updateActionBar(config: PlaybackActionBarConfig) {
        context.luminaDataStore.edit { it[Keys.ACTION_BAR] = json.encodeToString(config) }
    }

    suspend fun updateGestures(config: GesturePreferencesConfig) {
        context.luminaDataStore.edit { it[Keys.GESTURES] = json.encodeToString(config) }
    }

    suspend fun updateVideoPlayerCustomization(config: VideoPlayerCustomizationConfig) {
        context.luminaDataStore.edit {
            it[Keys.VIDEO_PLAYER_CUSTOM] = json.encodeToString(config.normalized())
        }
    }

    suspend fun updateStartupAnimation(config: StartupAnimationConfig) {
        context.luminaDataStore.edit {
            it[Keys.STARTUP_ANIM] = json.encodeToString(config)
        }
    }

    suspend fun updateLastWatched(snapshot: LastWatchedMediaSnapshot) {
        context.luminaDataStore.edit { it[Keys.LAST_WATCHED] = json.encodeToString(snapshot) }
    }

    suspend fun updateOpenSubtitlesApiKey(apiKey: String) {
        context.luminaDataStore.edit { it[Keys.OPENSUBTITLES_KEY] = apiKey.trim() }
    }

    suspend fun updateDriveAccountEmail(email: String) {
        context.luminaDataStore.edit { it[Keys.DRIVE_EMAIL] = email.trim() }
    }

    suspend fun restoreAll(snapshot: LuminaSettingsSnapshot) {
        context.luminaDataStore.edit { prefs ->
            prefs[Keys.THEME] = json.encodeToString(snapshot.theme)
            prefs[Keys.AMBIENT] = json.encodeToString(snapshot.ambient)
            prefs[Keys.NAV_BAR] = json.encodeToString(snapshot.navBar)
            prefs[Keys.SUBTITLE_STYLE] = json.encodeToString(snapshot.subtitleStyle)
            prefs[Keys.PLAYER_PREFS] = json.encodeToString(snapshot.playerPrefs)
            prefs[Keys.AUDIO_MODE_PREFS] = json.encodeToString(snapshot.audioModePrefs)
            prefs[Keys.EQUALIZER] = json.encodeToString(snapshot.equalizer)
            prefs[Keys.PERFORMANCE] = json.encodeToString(snapshot.performance)
            prefs[Keys.APP_ICON] = snapshot.appIcon.name
            prefs[Keys.LIBRARY_PREFS] = json.encodeToString(snapshot.libraryPrefs)
            prefs[Keys.SYSTEM_UI] = json.encodeToString(snapshot.systemUiPrefs)
            prefs[Keys.ACTION_BAR] = json.encodeToString(snapshot.actionBar)
            prefs[Keys.GESTURES] = json.encodeToString(snapshot.gestures)
            prefs[Keys.VIDEO_PLAYER_CUSTOM] = json.encodeToString(snapshot.videoPlayerCustomization.normalized())
            prefs[Keys.STARTUP_ANIM] = json.encodeToString(snapshot.startupAnimation)
            if (snapshot.openSubtitlesApiKey.isNotBlank()) {
                prefs[Keys.OPENSUBTITLES_KEY] = snapshot.openSubtitlesApiKey
            }
            if (snapshot.driveAccountEmail.isNotBlank()) {
                prefs[Keys.DRIVE_EMAIL] = snapshot.driveAccountEmail
            }
        }
    }

    private inline fun <reified T> decodeOrDefault(raw: String?, default: T): T {
        if (raw.isNullOrBlank()) return default
        return runCatching { json.decodeFromString<T>(raw) }.getOrDefault(default)
    }

    private inline fun <reified E : Enum<E>> decodeEnumOrDefault(raw: String?, default: E): E {
        if (raw.isNullOrBlank()) return default
        return runCatching { enumValueOf<E>(raw) }.getOrDefault(default)
    }
}
