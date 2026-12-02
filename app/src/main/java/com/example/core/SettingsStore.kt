package com.example.core

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mrSettingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "mr_settings")

enum class OrbPreset(
    val displayName: String,
    val colors: List<Color>,
    val glowHex: Color
) {
    AURORA("Aurora", listOf(Color(0xFF06B6D4), Color(0xFF0F62FE), Color(0xFF10B981)), Color(0xFF06B6D4)),
    OCEAN("Ocean", listOf(Color(0xFF0284C7), Color(0xFF2563EB), Color(0xFF38BDF8)), Color(0xFF38BDF8)),
    SUNRISE("Sunrise", listOf(Color(0xFFF97316), Color(0xFFEC4899), Color(0xFFF59E0B)), Color(0xFFF97316)),
    MINT("Mint", listOf(Color(0xFF10B981), Color(0xFF14B8A6), Color(0xFF34D399)), Color(0xFF10B981)),
    VIOLET("Violet", listOf(Color(0xFF7C3AED), Color(0xFF4F46E5), Color(0xFFA855F7)), Color(0xFF8B5CF6)),
    CRIMSON("Crimson", listOf(Color(0xFFEF4444), Color(0xFFF43F5E), Color(0xFFFB7185)), Color(0xFFEF4444)),
    CYAN("Cyan", listOf(Color(0xFF06B6D4), Color(0xFF0891B2), Color(0xFF22D3EE)), Color(0xFF06B6D4)),
    PINK("Pink", listOf(Color(0xFFEC4899), Color(0xFFD946EF), Color(0xFFF472B6)), Color(0xFFEC4899)),
    MONO("Mono", listOf(Color(0xFF0F172A), Color(0xFF334155), Color(0xFF64748B)), Color(0xFF475569)),
    MULTI_COLOR("Multi-Color", listOf(Color(0xFF06B6D4), Color(0xFF7C3AED), Color(0xFFEC4899), Color(0xFF10B981)), Color(0xFF0F62FE))
}

enum class OrbAnimationStyle(val displayName: String) {
    SMOOTH_PULSE("Smooth Pulse"),
    RIPPLE_RINGS("Ripple Rings"),
    FLUID_BLOB("Fluid Blob")
}

enum class BackgroundPreset(
    val displayName: String,
    val primaryColor: Color,
    val secondaryColor: Color? = null
) {
    PURE_WHITE("Pure White", Color(0xFFFFFFFF)),
    SOFT_WHITE("Soft White", Color(0xFFF8FAFC)),
    LIGHT_GREY("Light Grey", Color(0xFFF1F5F9)),
    VERY_LIGHT_BLUE("Very Light Blue", Color(0xFFF0F7FF)),
    VERY_LIGHT_GREEN("Very Light Green", Color(0xFFF0FDF6)),
    MIST_GRADIENT("Aurora Mist", Color(0xFFFFFFFF), Color(0xFFEFF6FF)),
    MINT_BREEZE("Mint Breeze", Color(0xFFFFFFFF), Color(0xFFECFDF5)),
    SUNRISE_GLOW("Warm Pearl", Color(0xFFFFFFFF), Color(0xFFFFF7ED))
}

data class MrSettingsState(
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val reduceMotion: Boolean = false,
    val orbPreset: OrbPreset = OrbPreset.AURORA,
    val orbStyle: OrbAnimationStyle = OrbAnimationStyle.SMOOTH_PULSE,
    val orbSizeDp: Float = 210f,
    val orbGlowIntensity: Float = 0.75f,
    val orbAnimationSpeed: Float = 1.0f,
    val visualizerSensitivity: Float = 1.15f,
    val backgroundPreset: BackgroundPreset = BackgroundPreset.PURE_WHITE,
    val backgroundImageUri: String = "",
    val speechRate: Float = 1.0f,
    val speechPitch: Float = 1.0f,
    val autoLanguageDetect: Boolean = true,
    val bargeInHeadsetOnly: Boolean = true,
    val silenceTimeoutMs: Int = 1200,
    val wakeWordArmed: Boolean = false,
    val directCallEnabled: Boolean = false,
    val incognitoSession: Boolean = false,
    val ocrOnlyScreenMode: Boolean = false,
    val onboardingCompleted: Boolean = false
)

/**
 * SettingsRegistry documents every persisted setting and its active runtime consumer.
 */
object SettingsRegistry {
    data class SettingSpec(val key: String, val owner: String, val consumer: String)

    val specs: List<SettingSpec> = listOf(
        SettingSpec("theme_mode", "Appearance", "MrTheme"),
        SettingSpec("reduce_motion", "Appearance", "MrOrb"),
        SettingSpec("orb_preset", "CircleAppearance", "MrOrb"),
        SettingSpec("orb_style", "CircleAppearance", "MrOrb"),
        SettingSpec("orb_size_dp", "CircleAppearance", "MrOrb"),
        SettingSpec("orb_glow_intensity", "CircleAppearance", "MrOrb"),
        SettingSpec("orb_animation_speed", "CircleAppearance", "MrOrb"),
        SettingSpec("visualizer_sensitivity", "CircleAppearance", "AudioEnvelopeProcessor"),
        SettingSpec("background_preset", "Background", "HomeScreen"),
        SettingSpec("background_image_uri", "Background", "HomeScreen"),
        SettingSpec("speech_rate", "Voice", "MrVoiceController"),
        SettingSpec("speech_pitch", "Voice", "MrVoiceController"),
        SettingSpec("auto_language_detect", "Language", "MrVoiceController"),
        SettingSpec("barge_in_headset_only", "Voice", "MrVoiceController"),
        SettingSpec("silence_timeout_ms", "Voice", "MrVoiceController"),
        SettingSpec("wake_word_armed", "WakeWord", "HomeScreen"),
        SettingSpec("direct_call_enabled", "PhoneControl", "PhoneControlEngine"),
        SettingSpec("incognito_session", "Privacy", "MrAssistantViewModel"),
        SettingSpec("ocr_only_screen_mode", "Screen", "MrAssistantViewModel"),
        SettingSpec("onboarding_completed", "Onboarding", "MrAppRoot")
    )
}

class MrSettingsStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ORB_PRESET = stringPreferencesKey("orb_preset")
        val ORB_STYLE = stringPreferencesKey("orb_style")
        val ORB_SIZE_DP = floatPreferencesKey("orb_size_dp")
        val ORB_GLOW = floatPreferencesKey("orb_glow_intensity")
        val ORB_SPEED = floatPreferencesKey("orb_animation_speed")
        val VIS_SENSITIVITY = floatPreferencesKey("visualizer_sensitivity")
        val BG_PRESET = stringPreferencesKey("background_preset")
        val BG_IMAGE_URI = stringPreferencesKey("background_image_uri")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val SPEECH_PITCH = floatPreferencesKey("speech_pitch")
        val AUTO_LANG = booleanPreferencesKey("auto_language_detect")
        val BARGE_IN_HEADSET = booleanPreferencesKey("barge_in_headset_only")
        val SILENCE_MS = intPreferencesKey("silence_timeout_ms")
        val WAKE_ARMED = booleanPreferencesKey("wake_word_armed")
        val DIRECT_CALL = booleanPreferencesKey("direct_call_enabled")
        val INCOGNITO = booleanPreferencesKey("incognito_session")
        val OCR_ONLY = booleanPreferencesKey("ocr_only_screen_mode")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_completed")
    }

    val settingsFlow: Flow<MrSettingsState> = context.mrSettingsDataStore.data.map { prefs ->
        MrSettingsState(
            themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.LIGHT,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            orbPreset = OrbPreset.entries.firstOrNull { it.name == prefs[Keys.ORB_PRESET] } ?: OrbPreset.AURORA,
            orbStyle = OrbAnimationStyle.entries.firstOrNull { it.name == prefs[Keys.ORB_STYLE] } ?: OrbAnimationStyle.SMOOTH_PULSE,
            orbSizeDp = prefs[Keys.ORB_SIZE_DP] ?: 210f,
            orbGlowIntensity = prefs[Keys.ORB_GLOW] ?: 0.75f,
            orbAnimationSpeed = prefs[Keys.ORB_SPEED] ?: 1.0f,
            visualizerSensitivity = prefs[Keys.VIS_SENSITIVITY] ?: 1.15f,
            backgroundPreset = BackgroundPreset.entries.firstOrNull { it.name == prefs[Keys.BG_PRESET] } ?: BackgroundPreset.PURE_WHITE,
            backgroundImageUri = prefs[Keys.BG_IMAGE_URI] ?: "",
            speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
            speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
            autoLanguageDetect = prefs[Keys.AUTO_LANG] ?: true,
            bargeInHeadsetOnly = prefs[Keys.BARGE_IN_HEADSET] ?: true,
            silenceTimeoutMs = prefs[Keys.SILENCE_MS] ?: 1200,
            wakeWordArmed = prefs[Keys.WAKE_ARMED] ?: false,
            directCallEnabled = prefs[Keys.DIRECT_CALL] ?: false,
            incognitoSession = prefs[Keys.INCOGNITO] ?: false,
            ocrOnlyScreenMode = prefs[Keys.OCR_ONLY] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false
        )
    }

    suspend fun update(transform: (MrSettingsState) -> MrSettingsState) {
        context.mrSettingsDataStore.edit { prefs ->
            val current = MrSettingsState(
                themeMode = AppThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: AppThemeMode.LIGHT,
                reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
                orbPreset = OrbPreset.entries.firstOrNull { it.name == prefs[Keys.ORB_PRESET] } ?: OrbPreset.AURORA,
                orbStyle = OrbAnimationStyle.entries.firstOrNull { it.name == prefs[Keys.ORB_STYLE] } ?: OrbAnimationStyle.SMOOTH_PULSE,
                orbSizeDp = prefs[Keys.ORB_SIZE_DP] ?: 210f,
                orbGlowIntensity = prefs[Keys.ORB_GLOW] ?: 0.75f,
                orbAnimationSpeed = prefs[Keys.ORB_SPEED] ?: 1.0f,
                visualizerSensitivity = prefs[Keys.VIS_SENSITIVITY] ?: 1.15f,
                backgroundPreset = BackgroundPreset.entries.firstOrNull { it.name == prefs[Keys.BG_PRESET] } ?: BackgroundPreset.PURE_WHITE,
                backgroundImageUri = prefs[Keys.BG_IMAGE_URI] ?: "",
                speechRate = prefs[Keys.SPEECH_RATE] ?: 1.0f,
                speechPitch = prefs[Keys.SPEECH_PITCH] ?: 1.0f,
                autoLanguageDetect = prefs[Keys.AUTO_LANG] ?: true,
                bargeInHeadsetOnly = prefs[Keys.BARGE_IN_HEADSET] ?: true,
                silenceTimeoutMs = prefs[Keys.SILENCE_MS] ?: 1200,
                wakeWordArmed = prefs[Keys.WAKE_ARMED] ?: false,
                directCallEnabled = prefs[Keys.DIRECT_CALL] ?: false,
                incognitoSession = prefs[Keys.INCOGNITO] ?: false,
                ocrOnlyScreenMode = prefs[Keys.OCR_ONLY] ?: false,
                onboardingCompleted = prefs[Keys.ONBOARDING_DONE] ?: false
            )
            val next = transform(current)
            prefs[Keys.THEME_MODE] = next.themeMode.name
            prefs[Keys.REDUCE_MOTION] = next.reduceMotion
            prefs[Keys.ORB_PRESET] = next.orbPreset.name
            prefs[Keys.ORB_STYLE] = next.orbStyle.name
            prefs[Keys.ORB_SIZE_DP] = next.orbSizeDp
            prefs[Keys.ORB_GLOW] = next.orbGlowIntensity
            prefs[Keys.ORB_SPEED] = next.orbAnimationSpeed
            prefs[Keys.VIS_SENSITIVITY] = next.visualizerSensitivity
            prefs[Keys.BG_PRESET] = next.backgroundPreset.name
            prefs[Keys.BG_IMAGE_URI] = next.backgroundImageUri
            prefs[Keys.SPEECH_RATE] = next.speechRate
            prefs[Keys.SPEECH_PITCH] = next.speechPitch
            prefs[Keys.AUTO_LANG] = next.autoLanguageDetect
            prefs[Keys.BARGE_IN_HEADSET] = next.bargeInHeadsetOnly
            prefs[Keys.SILENCE_MS] = next.silenceTimeoutMs
            prefs[Keys.WAKE_ARMED] = next.wakeWordArmed
            prefs[Keys.DIRECT_CALL] = next.directCallEnabled
            prefs[Keys.INCOGNITO] = next.incognitoSession
            prefs[Keys.OCR_ONLY] = next.ocrOnlyScreenMode
            prefs[Keys.ONBOARDING_DONE] = next.onboardingCompleted
        }
    }

    suspend fun resetOrbToDefault() {
        update {
            it.copy(
                orbPreset = OrbPreset.AURORA,
                orbStyle = OrbAnimationStyle.SMOOTH_PULSE,
                orbSizeDp = 210f,
                orbGlowIntensity = 0.75f,
                orbAnimationSpeed = 1.0f,
                visualizerSensitivity = 1.15f
            )
        }
    }
}
