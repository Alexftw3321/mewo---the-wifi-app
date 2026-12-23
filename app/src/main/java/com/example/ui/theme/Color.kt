package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val PureBlack = Color(0xFF000000)
val SoftBlack = Color(0xFF0E0E0E)
val PureWhite = Color(0xFFFFFFFF)
val DarkCharcoal = Color(0xFF1A1A1A)
val TrackGray = Color(0xFF292929)
val BorderGray = Color(0xFF383838)
val MutedGray = Color(0xFF7E7E7E)

val SlateMidnightBg = Color(0xFF090D14)
val SlateMidnightSurface = Color(0xFF121824)
val SlateMidnightTrack = Color(0xFF1E2738)
val SlateMidnightOutline = Color(0xFF2C3950)
val SlateMidnightMuted = Color(0xFF8A99B3)

enum class BackgroundStyle(
    val displayName: String,
    val description: String
) {
    TINTED_DARK("Dark Mode", "Deep dark tone matched to your selected accent color"),
    AMOLED_BLACK("AMOLED Black", "Pure #000000 black background for OLED screens"),
    SLATE_MIDNIGHT("Midnight Slate", "Cool deep charcoal-blue backdrop with crisp contrast")
}

enum class CardShapeStyle(
    val displayName: String,
    val smallDp: Int,
    val mediumDp: Int,
    val largeDp: Int
) {
    ROUNDED("Rounded", 12, 16, 24),
    PILL("Soft Pill", 18, 24, 30),
    SHARP("Cyber Sharp", 4, 6, 10)
}

enum class DialScalePreset(
    val displayName: String,
    val factor: Float
) {
    COMPACT("Compact", 0.86f),
    STANDARD("Standard", 1.0f),
    LARGE("Large", 1.12f)
}

enum class AnimationSpeedMode(
    val displayName: String,
    val durationMultiplier: Float
) {
    SNAPPY("Snappy", 0.45f),
    NORMAL("Normal", 1.0f),
    RELAXED("Relaxed", 1.8f)
}

enum class StatusLabelMode(
    val displayName: String
) {
    CLASSIC("Classic"),
    COMPACT("Minimal"),
    CAT("Mewo Mode")
}

enum class AccentColorCategory(val displayName: String) {
    ALL("All"),
    WARM("Warm"),
    COOL("Cool"),
    PASTEL("Pastel"),
    MONO("Mono")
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
    HEARTBEAT_RING("Pulse Wave", "Rhythmic radar waveform ticks around the dial"),
    CAT_PAW_TICKS("Paw Ticks", "Crisp precision ticks accented with soft paw dots"),
    AURORA_DOUBLE("Aurora Prism", "Luminous prism ring with a delicate inner trace"),
    NEKO_CONSTELLATION("Neko Stars", "Connected starlight nodes with glowing constellation arcs"),
    HEX_GRID("Hex Matrix", "Crisp futuristic segmented blocks with cyber pacing"),
    SONAR_RIPPLE("Sonar Ripple", "Concentric radar depth waves radiating outward"),
    SOLAR_FLARE("Solar Rays", "Radial sunburst ticks around the outer halo")
}

enum class AccentColorPreset(
    val displayName: String,
    val hexLabel: String,
    val color: Color,
    val darkBackground: Color,
    val darkSurface: Color,
    val darkTrack: Color,
    val darkOutline: Color,
    val darkMutedText: Color,
    val category: AccentColorCategory = AccentColorCategory.PASTEL
) {
    SOFT_ROSE(
        displayName = "Soft Rose",
        hexLabel = "#FECDD3",
        color = Color(0xFFFECDD3),
        darkBackground = Color(0xFF18080D),
        darkSurface = Color(0xFF261017),
        darkTrack = Color(0xFF3B1A25),
        darkOutline = Color(0xFF542736),
        darkMutedText = Color(0xFFB98E9B),
        category = AccentColorCategory.PASTEL
    ),
    SAKURA_CORAL(
        displayName = "Sakura Coral",
        hexLabel = "#FFA8B8",
        color = Color(0xFFFFA8B8),
        darkBackground = Color(0xFF1A070D),
        darkSurface = Color(0xFF2A0E17),
        darkTrack = Color(0xFF421825),
        darkOutline = Color(0xFF5D2537),
        darkMutedText = Color(0xFFC28A97),
        category = AccentColorCategory.WARM
    ),
    BERRY_BLUSH(
        displayName = "Berry Blush",
        hexLabel = "#F472B6",
        color = Color(0xFFF472B6),
        darkBackground = Color(0xFF1B0713),
        darkSurface = Color(0xFF2B0E1F),
        darkTrack = Color(0xFF441832),
        darkOutline = Color(0xFF602448),
        darkMutedText = Color(0xFFC48AA9),
        category = AccentColorCategory.WARM
    ),
    PEACH_SORBET(
        displayName = "Peach Sorbet",
        hexLabel = "#FFBE98",
        color = Color(0xFFFFBE98),
        darkBackground = Color(0xFF1A0C06),
        darkSurface = Color(0xFF2A150B),
        darkTrack = Color(0xFF422214),
        darkOutline = Color(0xFF5D321E),
        darkMutedText = Color(0xFFC49882),
        category = AccentColorCategory.WARM
    ),
    APRICOT_MIST(
        displayName = "Apricot Mist",
        hexLabel = "#FED7AA",
        color = Color(0xFFFED7AA),
        darkBackground = Color(0xFF180E06),
        darkSurface = Color(0xFF26170B),
        darkTrack = Color(0xFF3C2512),
        darkOutline = Color(0xFF55361B),
        darkMutedText = Color(0xFFBFA084),
        category = AccentColorCategory.PASTEL
    ),
    HONEY_BUTTER(
        displayName = "Honey Butter",
        hexLabel = "#FCD38D",
        color = Color(0xFFFCD38D),
        darkBackground = Color(0xFF191105),
        darkSurface = Color(0xFF271B0A),
        darkTrack = Color(0xFF3E2C12),
        darkOutline = Color(0xFF58401C),
        darkMutedText = Color(0xFFC4A77B),
        category = AccentColorCategory.WARM
    ),
    SUNSET_GOLD(
        displayName = "Sunset Gold",
        hexLabel = "#FBBF24",
        color = Color(0xFFFBBF24),
        darkBackground = Color(0xFF171004),
        darkSurface = Color(0xFF251A08),
        darkTrack = Color(0xFF3B2B0E),
        darkOutline = Color(0xFF543E16),
        darkMutedText = Color(0xFFBF9E64),
        category = AccentColorCategory.WARM
    ),
    WARM_CREAM(
        displayName = "Warm Cream",
        hexLabel = "#FEF08A",
        color = Color(0xFFFEF08A),
        darkBackground = Color(0xFF171306),
        darkSurface = Color(0xFF241E0B),
        darkTrack = Color(0xFF383014),
        darkOutline = Color(0xFF4F441E),
        darkMutedText = Color(0xFFB5AA82),
        category = AccentColorCategory.PASTEL
    ),
    CITRUS_LIME(
        displayName = "Citrus Lime",
        hexLabel = "#BEF264",
        color = Color(0xFFBEF264),
        darkBackground = Color(0xFF0E1505),
        darkSurface = Color(0xFF18240A),
        darkTrack = Color(0xFF273912),
        darkOutline = Color(0xFF3A521D),
        darkMutedText = Color(0xFF96B56A),
        category = AccentColorCategory.COOL
    ),
    SOFT_MINT(
        displayName = "Soft Mint",
        hexLabel = "#BBF7D0",
        color = Color(0xFFBBF7D0),
        darkBackground = Color(0xFF06150D),
        darkSurface = Color(0xFF0D2418),
        darkTrack = Color(0xFF173A28),
        darkOutline = Color(0xFF25523B),
        darkMutedText = Color(0xFF83B198),
        category = AccentColorCategory.PASTEL
    ),
    EMERALD_GLOW(
        displayName = "Emerald Glow",
        hexLabel = "#6EE7B7",
        color = Color(0xFF6EE7B7),
        darkBackground = Color(0xFF04140E),
        darkSurface = Color(0xFF092319),
        darkTrack = Color(0xFF113829),
        darkOutline = Color(0xFF1B523D),
        darkMutedText = Color(0xFF6DB399),
        category = AccentColorCategory.COOL
    ),
    MATCHA_SAGE(
        displayName = "Matcha Sage",
        hexLabel = "#A3E4B5",
        color = Color(0xFFA3E4B5),
        darkBackground = Color(0xFF07160B),
        darkSurface = Color(0xFF0E2515),
        darkTrack = Color(0xFF193C23),
        darkOutline = Color(0xFF275534),
        darkMutedText = Color(0xFF83B390),
        category = AccentColorCategory.PASTEL
    ),
    SEAFOAM_MIST(
        displayName = "Seafoam Mist",
        hexLabel = "#8CE6DF",
        color = Color(0xFF8CE6DF),
        darkBackground = Color(0xFF051515),
        darkSurface = Color(0xFF0B2524),
        darkTrack = Color(0xFF143C3A),
        darkOutline = Color(0xFF215553),
        darkMutedText = Color(0xFF7CB2AE),
        category = AccentColorCategory.COOL
    ),
    ELECTRIC_CYAN(
        displayName = "Electric Cyan",
        hexLabel = "#67E8F9",
        color = Color(0xFF67E8F9),
        darkBackground = Color(0xFF041317),
        darkSurface = Color(0xFF082026),
        darkTrack = Color(0xFF10343D),
        darkOutline = Color(0xFF1B4D59),
        darkMutedText = Color(0xFF6DA8B5),
        category = AccentColorCategory.COOL
    ),
    OCEAN_SKY(
        displayName = "Ocean Sky",
        hexLabel = "#7DD3FC",
        color = Color(0xFF7DD3FC),
        darkBackground = Color(0xFF05111A),
        darkSurface = Color(0xFF0B1E2D),
        darkTrack = Color(0xFF143248),
        darkOutline = Color(0xFF214A68),
        darkMutedText = Color(0xFF78A3C2),
        category = AccentColorCategory.COOL
    ),
    ICE_BLUE(
        displayName = "Ice Blue",
        hexLabel = "#BAE6FD",
        color = Color(0xFFBAE6FD),
        darkBackground = Color(0xFF07131D),
        darkSurface = Color(0xFF0E2030),
        darkTrack = Color(0xFF1A344B),
        darkOutline = Color(0xFF284A68),
        darkMutedText = Color(0xFF8AA8C0),
        category = AccentColorCategory.PASTEL
    ),
    PASTEL_BLUE(
        displayName = "Bluebell",
        hexLabel = "#92B4FF",
        color = Color(0xFF92B4FF),
        darkBackground = Color(0xFF070E1F),
        darkSurface = Color(0xFF0E1A36),
        darkTrack = Color(0xFF1A2D57),
        darkOutline = Color(0xFF28437A),
        darkMutedText = Color(0xFF8C9EC9),
        category = AccentColorCategory.COOL
    ),
    PERIWINKLE(
        displayName = "Periwinkle",
        hexLabel = "#B2B8FF",
        color = Color(0xFFB2B8FF),
        darkBackground = Color(0xFF0A0B1F),
        darkSurface = Color(0xFF141636),
        darkTrack = Color(0xFF222657),
        darkOutline = Color(0xFF33397A),
        darkMutedText = Color(0xFF9397C9),
        category = AccentColorCategory.PASTEL
    ),
    NEBULA_VIOLET(
        displayName = "Nebula Violet",
        hexLabel = "#C4B5FD",
        color = Color(0xFFC4B5FD),
        darkBackground = Color(0xFF0E091E),
        darkSurface = Color(0xFF191233),
        darkTrack = Color(0xFF2A1E52),
        darkOutline = Color(0xFF3E2D75),
        darkMutedText = Color(0xFF9A8EC9),
        category = AccentColorCategory.COOL
    ),
    LAVENDER(
        displayName = "Lavender",
        hexLabel = "#E9D5FF",
        color = Color(0xFFE9D5FF),
        darkBackground = Color(0xFF11091C),
        darkSurface = Color(0xFF1C112E),
        darkTrack = Color(0xFF2E1D49),
        darkOutline = Color(0xFF432C66),
        darkMutedText = Color(0xFFA794C2),
        category = AccentColorCategory.PASTEL
    ),
    LILAC_MAUVE(
        displayName = "Lilac Mauve",
        hexLabel = "#E4B4FF",
        color = Color(0xFFE4B4FF),
        darkBackground = Color(0xFF15081D),
        darkSurface = Color(0xFF230F30),
        darkTrack = Color(0xFF38194C),
        darkOutline = Color(0xFF50266B),
        darkMutedText = Color(0xFFB48EC9),
        category = AccentColorCategory.PASTEL
    ),
    PURE_WHITE(
        displayName = "Pure White",
        hexLabel = "#FFFFFF",
        color = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF121212),
        darkSurface = Color(0xFF1E1E1E),
        darkTrack = Color(0xFF2E2E2E),
        darkOutline = Color(0xFF3E3E3E),
        darkMutedText = Color(0xFF949494),
        category = AccentColorCategory.MONO
    )
}
