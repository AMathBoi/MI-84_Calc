package net.amathboi.mi84mod.client.calculator.ui

/** Preferred inventory side for the sidecar presentation. */
enum class CalculatorDock { AUTO, LEFT, RIGHT }

/** How [CalculatorDock.AUTO] picks a side. */
enum class CalculatorAutoRule(val id: String) {
    /** The side with more free space. */
    MORE_SPACE("space"),

    /** The 1.0 rule, kept for a calculator that was moved there without its side being saved. */
    VERSION_1_0("v1.0")
}

/** Screen corner the inventory badge belongs to. */
enum class CalculatorBadgeCorner(val id: String, val onLeft: Boolean, val atTop: Boolean) {
    BOTTOM_LEFT("bottom-left", onLeft = true, atTop = false),
    BOTTOM_RIGHT("bottom-right", onLeft = false, atTop = false),
    TOP_LEFT("top-left", onLeft = true, atTop = true),
    TOP_RIGHT("top-right", onLeft = false, atTop = true);

    companion object {
        val DEFAULT = BOTTOM_LEFT

        fun fromId(value: String?): CalculatorBadgeCorner =
            entries.firstOrNull { it.id.equals(value, ignoreCase = true) } ?: DEFAULT
    }
}

/** Preferred inventory opening presentation: sidecar when space fits, or always dedicated. */
enum class CalculatorPresentationPreference(val id: String) {
    SIDECAR("sidecar"),
    DEDICATED("dedicated");

    companion object {
        val DEFAULT = SIDECAR

        fun fromId(value: String?): CalculatorPresentationPreference =
            entries.firstOrNull { it.id.equals(value, ignoreCase = true) } ?: DEFAULT
    }
}

/** Optional key-press click feedback; silent by default. */
enum class CalculatorClickSound(val id: String) {
    OFF("off"),
    QUIET("quiet");

    companion object {
        val DEFAULT = OFF

        fun fromId(value: String?): CalculatorClickSound =
            entries.firstOrNull { it.id.equals(value, ignoreCase = true) } ?: DEFAULT
    }
}

/**
 * Saved presentation and UI preferences. Positions are fractions of the free travel range, so a
 * smaller temporary window clamps the effective placement without rewriting the preference.
 *
 * [pixelScale] is physical pixels per calculator texel; null follows the current GUI scale.
 * [sidecarDistance] is 0 against the inventory and 1 at the screen edge.
 */
data class CalculatorUiPreferences(
    val dock: CalculatorDock = CalculatorDock.AUTO,
    val pixelScale: Int? = null,
    val sidecarDistance: Double = 0.0,
    val sidecarVertical: Double = 0.5,
    val screenHorizontal: Double = 0.5,
    val screenVertical: Double = 0.5,
    val badgeVisible: Boolean = true,
    val toolbarCollapsed: Boolean = false,
    val colorway: CalculatorColorway = CalculatorColorway.DEFAULT,
    val typography: CalculatorTypography = CalculatorTypography.DEFAULT,
    val keyboardInputEnabled: Boolean = true,
    val preferredPresentation: CalculatorPresentationPreference = CalculatorPresentationPreference.DEFAULT,
    val hintsEnabled: Boolean = true,
    val clickSound: CalculatorClickSound = CalculatorClickSound.DEFAULT,
    val reduceMotion: Boolean = false,
    val helpDismissed: Boolean = false,
    val autoRule: CalculatorAutoRule = CalculatorAutoRule.MORE_SPACE,
    val badgeCorner: CalculatorBadgeCorner = CalculatorBadgeCorner.DEFAULT,
    /** Keep the calculator and badge clear of the controls other mods add around the inventory. */
    val avoidModControls: Boolean = true
) {
    /**
     * Reset layout restores placement and size (dock, pixelScale, offsets) while preserving
     * independent theme, presentation, badge, toolbar, other-mod, input, help, and accessibility choices.
     */
    fun resetLayout(): CalculatorUiPreferences =
        CalculatorUiPreferences(
            badgeVisible = badgeVisible,
            toolbarCollapsed = toolbarCollapsed,
            colorway = colorway,
            typography = typography,
            keyboardInputEnabled = keyboardInputEnabled,
            preferredPresentation = preferredPresentation,
            hintsEnabled = hintsEnabled,
            clickSound = clickSound,
            reduceMotion = reduceMotion,
            helpDismissed = helpDismissed,
            badgeCorner = badgeCorner,
            avoidModControls = avoidModControls
        )

    companion object {
        const val MIN_PIXEL_SCALE = 1
        const val MAX_PIXEL_SCALE = 8
    }
}

/** Result of reading a stored preference file. Unsupported versions must not be overwritten. */
data class DecodedUiPreferences(val preferences: CalculatorUiPreferences, val writable: Boolean)

/**
 * Small versioned `key=value` format. Unknown keys are ignored, malformed or out-of-range values
 * fall back to defaults per key, an unrecognized file loads defaults, and a newer version loads
 * defaults without permitting writes so that newer data is never destroyed. Later fields
 * (`colorway`, `keyboardInput`, `presentation`, `hints`, `clickSound`, `reduceMotion`,
 * `helpDismissed`, `typography`, `toolbarCollapsed`, `badgeCorner`, `autoRule`, `avoidModControls`) are additive v1 keys:
 * files without them load stable defaults and older readers ignore them.
 *
 * 1.0 saved the offsets of a moved AUTO sidecar but not its side. Such a file has no readable `autoRule`,
 * and is loaded with [CalculatorAutoRule.VERSION_1_0] so that the calculator stays where 1.0 showed it.
 */
object CalculatorUiPreferencesCodec {
    const val FORMAT = "mi84_calc_ui_preferences"
    const val VERSION = 1

    fun encode(preferences: CalculatorUiPreferences): List<String> = listOf(
        "format=$FORMAT",
        "version=$VERSION",
        "dock=${preferences.dock.name}",
        "pixelScale=${preferences.pixelScale ?: "auto"}",
        "sidecarDistance=${preferences.sidecarDistance}",
        "sidecarVertical=${preferences.sidecarVertical}",
        "screenHorizontal=${preferences.screenHorizontal}",
        "screenVertical=${preferences.screenVertical}",
        "badgeVisible=${preferences.badgeVisible}",
        "toolbarCollapsed=${preferences.toolbarCollapsed}",
        "colorway=${preferences.colorway.id}",
        "typography=${preferences.typography.id}",
        "keyboardInput=${preferences.keyboardInputEnabled}",
        "presentation=${preferences.preferredPresentation.id}",
        "hints=${preferences.hintsEnabled}",
        "clickSound=${preferences.clickSound.id}",
        "reduceMotion=${preferences.reduceMotion}",
        "helpDismissed=${preferences.helpDismissed}",
        "autoRule=${preferences.autoRule.id}",
        "badgeCorner=${preferences.badgeCorner.id}",
        "avoidModControls=${preferences.avoidModControls}"
    )

    fun decode(lines: List<String>): DecodedUiPreferences {
        val values = lines.mapNotNull { line ->
            val separator = line.indexOf('=')
            if (separator <= 0) null else line.substring(0, separator).trim() to line.substring(separator + 1).trim()
        }.toMap()
        val defaults = CalculatorUiPreferences()
        val version = values["version"]?.toIntOrNull()
        if (values["format"] == FORMAT && version != null && version > VERSION) {
            // Written by a newer MI-84: keep it intact for that version.
            return DecodedUiPreferences(defaults, writable = false)
        }
        if (values["format"] != FORMAT || version != VERSION) {
            return DecodedUiPreferences(defaults, writable = true)
        }
        val dock = CalculatorDock.entries.firstOrNull { it.name == values["dock"] } ?: defaults.dock
        val sidecarDistance = fraction(values["sidecarDistance"], defaults.sidecarDistance)
        val sidecarVertical = fraction(values["sidecarVertical"], defaults.sidecarVertical)
        val moved = sidecarDistance != defaults.sidecarDistance || sidecarVertical != defaults.sidecarVertical
        return DecodedUiPreferences(
            CalculatorUiPreferences(
                dock = dock,
                pixelScale = values["pixelScale"]?.toIntOrNull()?.takeIf {
                    it in CalculatorUiPreferences.MIN_PIXEL_SCALE..CalculatorUiPreferences.MAX_PIXEL_SCALE
                },
                sidecarDistance = sidecarDistance,
                sidecarVertical = sidecarVertical,
                screenHorizontal = fraction(values["screenHorizontal"], defaults.screenHorizontal),
                screenVertical = fraction(values["screenVertical"], defaults.screenVertical),
                badgeVisible = values["badgeVisible"]?.toBooleanStrictOrNull() ?: defaults.badgeVisible,
                toolbarCollapsed = values["toolbarCollapsed"]?.toBooleanStrictOrNull() ?: defaults.toolbarCollapsed,
                colorway = CalculatorColorway.fromId(values["colorway"]),
                typography = CalculatorTypography.fromId(values["typography"]),
                keyboardInputEnabled = values["keyboardInput"]?.toBooleanStrictOrNull() ?: defaults.keyboardInputEnabled,
                preferredPresentation = CalculatorPresentationPreference.fromId(values["presentation"]),
                hintsEnabled = values["hints"]?.toBooleanStrictOrNull() ?: defaults.hintsEnabled,
                clickSound = CalculatorClickSound.fromId(values["clickSound"]),
                reduceMotion = values["reduceMotion"]?.toBooleanStrictOrNull() ?: defaults.reduceMotion,
                helpDismissed = values["helpDismissed"]?.toBooleanStrictOrNull() ?: defaults.helpDismissed,
                autoRule = if (dock == CalculatorDock.AUTO && moved) {
                    CalculatorAutoRule.entries.firstOrNull { it.id == values["autoRule"] } ?: CalculatorAutoRule.VERSION_1_0
                } else {
                    defaults.autoRule
                },
                badgeCorner = CalculatorBadgeCorner.fromId(values["badgeCorner"]),
                avoidModControls = values["avoidModControls"]?.toBooleanStrictOrNull() ?: defaults.avoidModControls
            ),
            writable = true
        )
    }

    private fun fraction(value: String?, default: Double): Double =
        value?.toDoubleOrNull()?.takeIf { it.isFinite() }?.coerceIn(0.0, 1.0) ?: default
}
