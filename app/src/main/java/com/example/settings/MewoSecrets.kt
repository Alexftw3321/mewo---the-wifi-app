package com.example.settings

enum class MewoSecretId(
    val id: String,
    val title: String,
    val clue: String,
    val reward: String
) {
    CLASSIC_CAT(
        id = "classic_cat",
        title = "Classic Kitty",
        clue = "Tap the Version row 15 times in About",
        reward = "Reveals the original secret cat card"
    ),
    DEV_MODE(
        id = "dev_mode",
        title = "Developer Mode",
        clue = "Tap the Build row 7 times in About",
        reward = "Unlocks the hidden Dev Options tab"
    ),
    MYSTICAT_SHRINE(
        id = "mysticat_shrine",
        title = "Mysticat Tribute",
        clue = "Tap Special Thanks 7 times (or try a cat word)",
        reward = "Unlocks the glowing ASCII kitty shrine"
    ),
    NYAN_BOOST(
        id = "nyan_boost",
        title = "Nyan Overdrive",
        clue = "Tap the home status dial 10× fast or try a pop-tart cat code",
        reward = "Drops +77 bonus Mewos & starlight banner"
    ),
    RAINBOW_CHROMA(
        id = "rainbow_chroma",
        title = "Rainbow Chroma",
        clue = "Enter ↑ ↑ ↓ ↓ ← → ← → on a controller or D-pad",
        reward = "Unlocks live smoothly cycling Rainbow Mode"
    ),
    MATRIX_HACKER(
        id = "matrix_hacker",
        title = "Net Matrix",
        clue = "Look closely at the app identity in About, or try a green cyber passcode",
        reward = "Applies Emerald Cyber theme & terminal readout"
    ),
    GHOST_MINIMAL(
        id = "ghost_minimal",
        title = "Ghost Minimal",
        clue = "Inspect the system SDK line in About, or try a stealth passcode",
        reward = "Unlocks ultra-clean stealth home dial mode"
    )
}

object MewoSecretCodes {
    val KONAMI_SEQUENCE = listOf("UP", "UP", "DOWN", "DOWN", "LEFT", "RIGHT", "LEFT", "RIGHT")

    fun resolvePasscode(raw: String): MewoSecretId? {
        return when (raw.trim().uppercase()) {
            "MEOW", "MEWO", "MYSTICAT", "PURR" -> MewoSecretId.MYSTICAT_SHRINE
            "NYAN", "POPCAT" -> MewoSecretId.NYAN_BOOST
            "RAINBOW", "CHROMA", "PRISM" -> MewoSecretId.RAINBOW_CHROMA
            "MATRIX", "HACKER", "PING" -> MewoSecretId.MATRIX_HACKER
            "GHOST", "STEALTH", "MINIMAL" -> MewoSecretId.GHOST_MINIMAL
            "IDDQD", "DEV", "DEBUG" -> MewoSecretId.DEV_MODE
            "CAT", "KITTY" -> MewoSecretId.CLASSIC_CAT
            else -> null
        }
    }

    fun isDevUnlockEverythingCode(raw: String): Boolean {
        val normalized = raw.trim().lowercase()
        return normalized == "furry" || normalized == "furryy"
    }

    fun isSectorFurryUnlockCode(raw: String): Boolean {
        return raw.trim().equals("furryy", ignoreCase = true)
    }
}
