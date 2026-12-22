package com.example.color

import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Phone display panel options with calibration factors for true-to-life color rendering.
 */
enum class DisplayType(
    val displayName: String,
    val subtitle: String,
    val profileLabel: String,
    val rGain: Float,
    val gGain: Float,
    val bGain: Float,
    val saturationScale: Float,
    val gamma: Float
) {
    AMOLED(
        displayName = "AMOLED",
        subtitle = "Deep contrast",
        profileLabel = "sRGB Match",
        rGain = 1.00f,
        gGain = 0.99f,
        bGain = 0.98f,
        saturationScale = 0.94f,
        gamma = 1.00f
    ),
    SUPER_AMOLED(
        displayName = "Super AMOLED",
        subtitle = "Wide gamut",
        profileLabel = "DCI-P3",
        rGain = 0.99f,
        gGain = 0.99f,
        bGain = 0.97f,
        saturationScale = 0.91f,
        gamma = 1.02f
    ),
    LTPO(
        displayName = "LTPO",
        subtitle = "True-tone OLED",
        profileLabel = "True-tone",
        rGain = 1.01f,
        gGain = 1.00f,
        bGain = 0.99f,
        saturationScale = 0.97f,
        gamma = 0.99f
    ),
    LTPS(
        displayName = "LTPS",
        subtitle = "High-density",
        profileLabel = "Crisp sRGB",
        rGain = 1.00f,
        gGain = 1.00f,
        bGain = 0.99f,
        saturationScale = 1.00f,
        gamma = 0.98f
    ),
    LCD(
        displayName = "LCD",
        subtitle = "IPS / Backlit",
        profileLabel = "Natural IPS",
        rGain = 1.02f,
        gGain = 1.00f,
        bGain = 0.96f,
        saturationScale = 1.04f,
        gamma = 0.96f
    ),
    TFT(
        displayName = "TFT",
        subtitle = "Classic matrix",
        profileLabel = "Gamma+",
        rGain = 1.03f,
        gGain = 1.01f,
        bGain = 0.95f,
        saturationScale = 1.08f,
        gamma = 0.92f
    );

    val summaryLabel: String
        get() = "$displayName · $profileLabel"

    /**
     * Applies subtle display-panel calibration in linear light + saturation balance.
     */
    fun calibrateRgb(r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
        val rn = (r / 255f).coerceIn(0f, 1f).pow(gamma) * rGain
        val gn = (g / 255f).coerceIn(0f, 1f).pow(gamma) * gGain
        val bn = (b / 255f).coerceIn(0f, 1f).pow(gamma) * bGain

        val luma = 0.2126f * rn + 0.7152f * gn + 0.0722f * bn
        val cr = (luma + (rn - luma) * saturationScale).coerceIn(0f, 1f)
        val cg = (luma + (gn - luma) * saturationScale).coerceIn(0f, 1f)
        val cb = (luma + (bn - luma) * saturationScale).coerceIn(0f, 1f)

        return Triple(
            (cr * 255f).roundToInt().coerceIn(0, 255),
            (cg * 255f).roundToInt().coerceIn(0, 255),
            (cb * 255f).roundToInt().coerceIn(0, 255)
        )
    }

    companion object {
        fun fromStoredName(name: String?): DisplayType {
            return entries.firstOrNull { it.name == name } ?: AMOLED
        }
    }
}
