package com.eragear.mhome.data.buttons

/** One remapped physical remote key -> launchable package. */
data class ButtonMapping(
    val keyCode: Int,
    val label: String,
    val targetPackage: String,
)

/**
 * Pure rules for remote-button remapping. Never allows remapping core navigation/power/volume
 * keys so the user can never lock themselves out of the TV remote. Unit tested on the JVM.
 */
object ButtonRemapRules {
    /** Verified on Xiaomi MiTV-MZTU0 (dumpsys window policy): NetflixKeyReceiver. */
    const val KeyNetflix = 193 // KeyEvent.KEYCODE_BUTTON_6 (verified Xiaomi MiRC vr14)

    /** Verified on Xiaomi MiTV-MZTU0 (/vendor/etc/hot-key-info.ini): [Amazon]. */
    const val KeyPrimeVideo = 194 // KeyEvent.KEYCODE_BUTTON_7 (verified Xiaomi MiRC vr14)

    /** Known Xiaomi/Google TV preset slots shown in the setup panel before capturing. */
    val Presets: List<Pair<Int, String>> = listOf(
        KeyNetflix to "Nút Netflix (Xiaomi MiRC)",
        KeyPrimeVideo to "Nút Prime Video (Xiaomi MiRC)",
    )

    /**
     * Core keys that must never be hijacked: Home, Back, D-pad, OK/Enter, Power/Sleep/Wake,
     * Volume/Mute, Menu, Settings.
     */
    private val ProtectedKeyCodes = setOf(
        3,   // KEYCODE_HOME
        4,   // KEYCODE_BACK
        19,  // KEYCODE_DPAD_UP
        20,  // KEYCODE_DPAD_DOWN
        21,  // KEYCODE_DPAD_LEFT
        22,  // KEYCODE_DPAD_RIGHT
        23,  // KEYCODE_DPAD_CENTER
        24,  // KEYCODE_VOLUME_UP
        25,  // KEYCODE_VOLUME_DOWN
        26,  // KEYCODE_POWER
        66,  // KEYCODE_ENTER
        82,  // KEYCODE_MENU
        160, // KEYCODE_NUMPAD_ENTER
        164, // KEYCODE_VOLUME_MUTE
        176, // KEYCODE_SETTINGS
        223, // KEYCODE_SLEEP
        224, // KEYCODE_WAKEUP
    )

    fun isRemappable(keyCode: Int): Boolean = keyCode > 0 && keyCode !in ProtectedKeyCodes

    fun defaultLabel(keyCode: Int): String = when (keyCode) {
        KeyNetflix, 265 -> "Nút Netflix"
        KeyPrimeVideo, 249 -> "Nút Prime Video"
        247 -> "Nút YouTube"
        248 -> "Nút Google Play"
        in 188..203 -> "Nút điều khiển #${keyCode - 187}"
        else -> "Phím #$keyCode"
    }

    fun upsert(
        existing: List<ButtonMapping>,
        keyCode: Int,
        label: String,
        targetPackage: String,
    ): List<ButtonMapping> {
        if (!isRemappable(keyCode) || targetPackage.isBlank()) return existing
        val cleanLabel = label.trim().ifBlank { defaultLabel(keyCode) }
        val updated = ButtonMapping(keyCode, cleanLabel, targetPackage.trim())
        val others = existing.filterNot { it.keyCode == keyCode }
        return (others + updated).sortedBy { it.keyCode }
    }

    fun remove(existing: List<ButtonMapping>, keyCode: Int): List<ButtonMapping> =
        existing.filterNot { it.keyCode == keyCode }

    fun encode(mappings: List<ButtonMapping>): String =
        mappings.joinToString("\n") { m ->
            "${m.keyCode}\t${esc(m.label)}\t${esc(m.targetPackage)}"
        }

    fun decode(raw: String?): List<ButtonMapping> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .mapNotNull { line ->
                val parts = line.split('\t')
                if (parts.size < 3) return@mapNotNull null
                val code = parts[0].toIntOrNull() ?: return@mapNotNull null
                val pkg = unesc(parts[2]).trim()
                if (!isRemappable(code) || pkg.isBlank()) return@mapNotNull null
                val label = unesc(parts[1]).trim().ifBlank { defaultLabel(code) }
                ButtonMapping(code, label, pkg)
            }
            .distinctBy { it.keyCode }
            .sortedBy { it.keyCode }
            .toList()
    }

    private fun esc(s: String): String =
        s.replace("\\", "\\\\").replace("\t", " ").replace("\n", " ").replace("\r", "")

    private fun unesc(s: String): String = s.replace("\\\\", "\\")
}