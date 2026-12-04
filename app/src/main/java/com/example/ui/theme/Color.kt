package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val PureBlack = Color(0xFF000000)
val SoftBlack = Color(0xFF0E0E0E)
val PureWhite = Color(0xFFFFFFFF)
val DarkCharcoal = Color(0xFF1A1A1A)
val TrackGray = Color(0xFF292929)
val BorderGray = Color(0xFF383838)
val MutedGray = Color(0xFF7E7E7E)

enum class BackgroundStyle(
    val displayName: String,
    val description: String
) {
    TINTED_DARK("Dark Mode", "Deep dark tone matched to your selected accent color"),
    AMOLED_BLACK("AMOLED Black", "Pure #000000 black background for OLED screens")
}

enum class DialRingStyle(
    val displayName: String,
    val description: String
) {
    CLASSIC("Classic Ring", "Bold circular dial with crisp signal arcs"),
    SLIM("Minimal Slim", "Sleek thin ring for an ultra-clean look"),
    SOFT_HALO("Soft Halo", "Luminous soft glow around active rings"),
    RADAR_SEGMENTS("Radar Segments", "Precision segmented ticks with crisp radar arcs"),
    ORBIT_DOTS("Starlight Orbit", "Revolving dotted constellation ring around the dial"),
    DOUBLE_PULSE("Twin Harmonic", "Concentric dual-ring radar pulse for high-speed links"),
    PAW_CROWN("Royal Crown", "Crown jewel nodes framing your connection dial"),
    COSMIC_NEBULA("Cosmic Nebula", "Segmented starlight arc with glowing nebula nodes"),
    HEARTBEAT_RING("Pulse Wave", "Rhythmic radar waveform ticks around the dial")
}

enum class AccentColorPreset(
    val displayName: String,
    val hexLabel: String,
    val color: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkTrack: Color,
    val darkOutline: Color,
    val darkMutedText: Color
) {
    SOFT_ROSE(
        displayName = "Soft Rose",
        hexLabel = "#FECDD3",
        color = Color(0xFFFECDD3),
        darkBackground = Color(0xFF18080D),
        darkSurface = Color(0xFF261017),
        darkTrack = Color(0xFF3B1A25),
        darkOutline = Color(0xFF542736),
        darkMutedText = Color(0xFFB98E9B)
    ),
    APRICOT_MIST(
        displayName = "Apricot Mist",
        hexLabel = "#FED7AA",
        color = Color(0xFFFED7AA),
        darkBackground = Color(0xFF180E06),
        darkSurface = Color(0xFF26170B),
        darkTrack = Color(0xFF3C2512),
        darkOutline = Color(0xFF55361B),
        darkMutedText = Color(0xFFBFA084)
    ),
    WARM_CREAM(
        displayName = "Warm Cream",
        hexLabel = "#FEF08A",
        color = Color(0xFFFEF08A),
        darkBackground = Color(0xFF171306),
        darkSurface = Color(0xFF241E0B),
        darkTrack = Color(0xFF383014),
        darkOutline = Color(0xFF4F441E),
        darkMutedText = Color(0xFFB5AA82)
    ),
    SOFT_MINT(
        displayName = "Soft Mint",
        hexLabel = "#BBF7D0",
        color = Color(0xFFBBF7D0),
        darkBackground = Color(0xFF06150D),
        darkSurface = Color(0xFF0D2418),
        darkTrack = Color(0xFF173A28),
        darkOutline = Color(0xFF25523B),
        darkMutedText = Color(0xFF83B198)
    ),
    ICE_BLUE(
        displayName = "Ice Blue",
        hexLabel = "#BAE6FD",
        color = Color(0xFFBAE6FD),
        darkBackground = Color(0xFF07131D),
        darkSurface = Color(0xFF0E2030),
        darkTrack = Color(0xFF1A344B),
        darkOutline = Color(0xFF284A68),
        darkMutedText = Color(0xFF8AA8C0)
    ),
    LAVENDER(
        displayName = "Lavender",
        hexLabel = "#E9D5FF",
        color = Color(0xFFE9D5FF),
        darkBackground = Color(0xFF11091C),
        darkSurface = Color(0xFF1C112E),
        darkTrack = Color(0xFF2E1D49),
        darkOutline = Color(0xFF432C66),
        darkMutedText = Color(0xFFA794C2)
    ),
    PURE_WHITE(
        displayName = "Pure White",
        hexLabel = "#FFFFFF",
        color = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF121212),
        darkSurface = Color(0xFF1E1E1E),
        darkTrack = Color(0xFF2E2E2E),
        darkOutline = Color(0xFF3E3E3E),
        darkMutedText = Color(0xFF949494)
    )
}
