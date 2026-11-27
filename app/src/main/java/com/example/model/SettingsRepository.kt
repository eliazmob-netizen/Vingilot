package com.example.model

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(readSettings())
    val settings: StateFlow<VingilotSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = readSettings()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun readSettings(): VingilotSettings = VingilotSettings(
        atmosphere = AtmospherePreset.fromId(prefs.getString(KEY_ATMOSPHERE, null)),
        windStrength = prefs.getFloat(KEY_WIND_STRENGTH, 0.72f).coerceIn(0f, 1.5f),
        waveIntensity = prefs.getFloat(KEY_WAVE_INTENSITY, 0.65f).coerceIn(0f, 1.5f),
        silmarilGlow = prefs.getFloat(KEY_SILMARIL_GLOW, 0.90f).coerceIn(0.1f, 1.5f),
        starDensity = prefs.getFloat(KEY_STAR_DENSITY, 0.85f).coerceIn(0.1f, 1.5f),
        autoOrbit = prefs.getBoolean(KEY_AUTO_ORBIT, true),
        showOcean = prefs.getBoolean(KEY_SHOW_OCEAN, true),
        homeParallax = prefs.getBoolean(KEY_HOME_PARALLAX, true),
        wallpaperDistance = prefs.getFloat(KEY_WALLPAPER_DISTANCE, 8.4f).coerceIn(5.5f, 12f),
    )

    fun update(transform: (VingilotSettings) -> VingilotSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString(KEY_ATMOSPHERE, next.atmosphere.id)
            .putFloat(KEY_WIND_STRENGTH, next.windStrength)
            .putFloat(KEY_WAVE_INTENSITY, next.waveIntensity)
            .putFloat(KEY_SILMARIL_GLOW, next.silmarilGlow)
            .putFloat(KEY_STAR_DENSITY, next.starDensity)
            .putBoolean(KEY_AUTO_ORBIT, next.autoOrbit)
            .putBoolean(KEY_SHOW_OCEAN, next.showOcean)
            .putBoolean(KEY_HOME_PARALLAX, next.homeParallax)
            .putFloat(KEY_WALLPAPER_DISTANCE, next.wallpaperDistance)
            .apply()
    }

    fun release() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
    }

    companion object {
        private const val PREFS_NAME = "vingilot_wallpaper_prefs"
        private const val KEY_ATMOSPHERE = "atmosphere"
        private const val KEY_WIND_STRENGTH = "wind_strength"
        private const val KEY_WAVE_INTENSITY = "wave_intensity"
        private const val KEY_SILMARIL_GLOW = "silmaril_glow"
        private const val KEY_STAR_DENSITY = "star_density"
        private const val KEY_AUTO_ORBIT = "auto_orbit"
        private const val KEY_SHOW_OCEAN = "show_ocean"
        private const val KEY_HOME_PARALLAX = "home_parallax"
        private const val KEY_WALLPAPER_DISTANCE = "wallpaper_distance"
    }
}
