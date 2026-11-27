package com.example.model

enum class AtmospherePreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val skyZenith: FloatArray,
    val skyHorizon: FloatArray,
    val sunColor: FloatArray,
    val sunDir: FloatArray,
    val ambientColor: FloatArray,
    val oceanDeep: FloatArray,
    val oceanShallow: FloatArray,
    val fogColor: FloatArray,
) {
    STARLIT_SEAS(
        id = "starlit_seas",
        title = "Starlit Seas",
        subtitle = "Moonlit Belegaer & Silver Mist",
        skyZenith = floatArrayOf(0.018f, 0.032f, 0.085f),
        skyHorizon = floatArrayOf(0.075f, 0.135f, 0.275f),
        sunColor = floatArrayOf(0.82f, 0.90f, 1.05f),
        sunDir = floatArrayOf(0.55f, 0.48f, 0.68f),
        ambientColor = floatArrayOf(0.14f, 0.19f, 0.30f),
        oceanDeep = floatArrayOf(0.012f, 0.032f, 0.082f),
        oceanShallow = floatArrayOf(0.055f, 0.140f, 0.245f),
        fogColor = floatArrayOf(0.055f, 0.100f, 0.210f),
    ),
    VALINOR_DAWN(
        id = "valinor_dawn",
        title = "Valinor Dawn",
        subtitle = "Golden Sun-Gilt Waves of Aman",
        skyZenith = floatArrayOf(0.065f, 0.110f, 0.240f),
        skyHorizon = floatArrayOf(0.840f, 0.520f, 0.310f),
        sunColor = floatArrayOf(1.18f, 0.90f, 0.62f),
        sunDir = floatArrayOf(0.68f, 0.28f, -0.68f),
        ambientColor = floatArrayOf(0.24f, 0.20f, 0.24f),
        oceanDeep = floatArrayOf(0.035f, 0.075f, 0.140f),
        oceanShallow = floatArrayOf(0.160f, 0.220f, 0.260f),
        fogColor = floatArrayOf(0.450f, 0.330f, 0.290f),
    ),
    SKY_VOYAGE(
        id = "sky_voyage",
        title = "Voyage in Ilmen",
        subtitle = "Astral Aurora & Star-Firmament",
        skyZenith = floatArrayOf(0.012f, 0.016f, 0.055f),
        skyHorizon = floatArrayOf(0.110f, 0.250f, 0.340f),
        sunColor = floatArrayOf(0.75f, 0.96f, 1.10f),
        sunDir = floatArrayOf(-0.45f, 0.62f, 0.64f),
        ambientColor = floatArrayOf(0.16f, 0.22f, 0.32f),
        oceanDeep = floatArrayOf(0.015f, 0.045f, 0.105f),
        oceanShallow = floatArrayOf(0.085f, 0.225f, 0.310f),
        fogColor = floatArrayOf(0.080f, 0.175f, 0.255f),
    );

    companion object {
        fun fromId(id: String?): AtmospherePreset =
            entries.firstOrNull { it.id == id } ?: STARLIT_SEAS
    }
}

enum class CameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
) {
    FULL_SHIP("Full Ship", 38f, 13f, 8.2f, 0f, 1.50f, 0.1f),
    AT_HELM("У штурвала", 44f, 12f, 1.85f, 0f, 1.24f, -1.82f),
    SWAN_PROW("Swan Prow", 24f, 8f, 3.3f, 0f, 1.48f, 2.55f),
    SAIL_CREST("Sail Crest", 16f, 6f, 4.3f, 0f, 2.85f, 0.15f),
    DECK_TIMBER("Deck & Wood", 54f, 24f, 3.8f, 0f, 0.85f, -0.2f),
    HERO_LOW("Heroic Low", 48f, -3f, 6.8f, 0f, 1.80f, 0.35f),
}

enum class ViewerSubject {
    SHIP_VINGILOT,
    SHIP_MINI_VINGILOT,
    HERO_EARENDIL,
}

enum class MiniVingilotCameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
) {
    FULL_BOAT("Вся лодка", 38f, 14f, 6.2f, 0f, 1.28f, 0.05f),
    STEERING_OAR("У руля", 58f, 15f, 1.75f, 0.10f, 0.90f, -1.16f),
    SWAN_PROW("Нос-лебедь", 24f, 10f, 2.7f, 0f, 1.22f, 1.85f),
    SAIL_CREST("Парус", 16f, 8f, 3.3f, 0f, 1.92f, 0.15f),
    HERO_LOW("Снизу вверх", 46f, -3f, 5.4f, 0f, 1.38f, 0.20f),
}

enum class EarendilCameraPreset(
    val label: String,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distance: Float,
    val targetX: Float,
    val targetY: Float,
    val targetZ: Float,
) {
    FULL_HERO("В полный рост", 18f, 10f, 3.6f, 0f, 1.05f, 0f),
    FACE_SILMARIL("Лицо и Сильмарилл", 10f, 8f, 1.45f, 0f, 1.82f, 0.06f),
    SHIELD_SWORD("Щит и меч", -36f, 12f, 2.35f, 0.12f, 0.85f, 0f),
    CLOAK_BOW("Плащ и лук", 152f, 12f, 2.95f, 0f, 1.15f, -0.08f),
    HERO_LOW("Снизу вверх", 24f, -4f, 3.1f, 0f, 1.12f, 0.05f),
}

enum class RenderMode {
    REALISTIC_PBR,
    WIREFRAME,
}

data class VingilotSettings(
    val atmosphere: AtmospherePreset = AtmospherePreset.STARLIT_SEAS,
    val windStrength: Float = 0.72f,
    val waveIntensity: Float = 0.65f,
    val silmarilGlow: Float = 0.90f,
    val starDensity: Float = 0.85f,
    val autoOrbit: Boolean = true,
    val showOcean: Boolean = true,
    val homeParallax: Boolean = true,
    val wallpaperDistance: Float = 8.4f,
)

data class MeshStats(
    val vertexCount: Int = 0,
    val triangleCount: Int = 0,
    val subMeshCount: Int = 0,
    val materialCount: Int = 9,
    val maxTextureResolution: Int = 1024,
)
