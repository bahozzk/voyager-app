package com.bahoz.voyager.domain.models

enum class AppTheme {
    SYSTEM,
    LIGHT,
    DARK
}

enum class SurfaceMode(val displayName: String) {
    LIGHT("Light"),
    DARK_CHARCOAL("Charcoal Dark"),
    OLED_BLACK("OLED Black")
}

enum class VoyagerAccentTheme(
    val title: String,
    val description: String,
    val startHex: Long,
    val midHex: Long,
    val endHex: Long,
    val darkTextOnGradient: Boolean = false
) {
    AUTUMN_SUNSET(
        title = "Autumn Sunset",
        description = "Warm Ember Orange to Golden Amber",
        startHex = 0xFFFF4B1F,
        midHex = 0xFFFF7A29,
        endHex = 0xFFFFB347
    ),
    BERNINA_CRIMSON(
        title = "Bernina Crimson",
        description = "Swiss Alpine Ruby to Coral Red",
        startHex = 0xFFDC2626,
        midHex = 0xFFF43F5E,
        endHex = 0xFFFB7185
    ),
    NIGHTJET_VIOLET(
        title = "Nightjet Violet",
        description = "Electric Magenta to Luminous Violet-Indigo",
        startHex = 0xFFEC4899,
        midHex = 0xFFA855F7,
        endHex = 0xFF6366F1
    ),
    ALPINE_EMERALD(
        title = "Alpine Emerald",
        description = "Deep Forest Emerald to Glowing Mint",
        startHex = 0xFF059669,
        midHex = 0xFF10B981,
        endHex = 0xFF34D399
    ),
    EUROSTAR_COBALT(
        title = "Eurostar Cobalt",
        description = "Royal Cobalt to Electric Cyan",
        startHex = 0xFF2563EB,
        midHex = 0xFF0EA5E9,
        endHex = 0xFF22D3EE
    ),
    RIVIERA_ROSE(
        title = "Riviera Rose",
        description = "Mediterranean Coral to Flamingo Rose",
        startHex = 0xFFFF4E50,
        midHex = 0xFFFF758C,
        endHex = 0xFFFFB199
    ),
    NORDIC_AURORA(
        title = "Nordic Aurora",
        description = "Deep Twilight Indigo to Aurora Teal",
        startHex = 0xFF4338CA,
        midHex = 0xFF6366F1,
        endHex = 0xFF2DD4BF
    ),
    GOLDEN_EXPRESS(
        title = "Golden Express",
        description = "Amber Gold to Sunlit Honey",
        startHex = 0xFFEA580C,
        midHex = 0xFFF59E0B,
        endHex = 0xFFFDE047,
        darkTextOnGradient = true
    ),
    SYSTEM_DYNAMIC(
        title = "Material You",
        description = "Dynamic system tonal palette",
        startHex = 0xFF6750A4,
        midHex = 0xFF7D5260,
        endHex = 0xFF9A82DB
    );
}

data class UserSettings(
    val theme: AppTheme = AppTheme.DARK,
    val pureBlackOled: Boolean = false,
    val surfaceMode: SurfaceMode = if (pureBlackOled) SurfaceMode.OLED_BLACK else if (theme == AppTheme.LIGHT) SurfaceMode.LIGHT else SurfaceMode.DARK_CHARCOAL,
    val accentTheme: VoyagerAccentTheme = VoyagerAccentTheme.AUTUMN_SUNSET,
    val language: String = "system",
    val is24HourFormat: Boolean = true,
    val avoidSeatReservations: Boolean = false,
    val relaxedTransfers: Boolean = false,
    val pushNotifications: Boolean = true
)
