package com.example.color

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Calibrated full-screen illumination sequence for real photometric colorimetry.
 * Includes pre- and post-ambient baselines to cancel room-light drift during the scan.
 */
enum class LightFlashPhase(
    val label: String,
    val shortCode: String,
    val flashColor: Color,
    val isDarkOverlay: Boolean,
    val settleMs: Long,
    val requiredFrames: Int
) {
    AMBIENT_PRE(
        label = "Sampling room light",
        shortCode = "Ambient",
        flashColor = Color(0xFF000000),
        isDarkOverlay = false,
        settleMs = 260L,
        requiredFrames = 3
    ),
    WHITE(
        label = "White exposure lock",
        shortCode = "White",
        flashColor = Color(0xFFFFFFFF),
        isDarkOverlay = true,
        settleMs = 340L,
        requiredFrames = 4
    ),
    RED(
        label = "Red spectral channel",
        shortCode = "Red",
        flashColor = Color(0xFFFF0000),
        isDarkOverlay = true,
        settleMs = 260L,
        requiredFrames = 3
    ),
    GREEN(
        label = "Green spectral channel",
        shortCode = "Green",
        flashColor = Color(0xFF00FF00),
        isDarkOverlay = false,
        settleMs = 260L,
        requiredFrames = 3
    ),
    BLUE(
        label = "Blue spectral channel",
        shortCode = "Blue",
        flashColor = Color(0xFF0000FF),
        isDarkOverlay = false,
        settleMs = 260L,
        requiredFrames = 3
    ),
    WARM(
        label = "Warm SPD check (3200K)",
        shortCode = "Warm",
        flashColor = Color(0xFFFFDFB0),
        isDarkOverlay = true,
        settleMs = 240L,
        requiredFrames = 3
    ),
    COOL(
        label = "Cool SPD check (7500K)",
        shortCode = "Cool",
        flashColor = Color(0xFFD8F3FF),
        isDarkOverlay = true,
        settleMs = 240L,
        requiredFrames = 3
    ),
    AMBIENT_POST(
        label = "Drift compensation",
        shortCode = "Verify",
        flashColor = Color(0xFF000000),
        isDarkOverlay = false,
        settleMs = 220L,
        requiredFrames = 2
    )
}

data class RgbSample(
    val r: Float,
    val g: Float,
    val b: Float
)

data class LinearRgb(
    val r: Double,
    val g: Double,
    val b: Double
) {
    fun maxChannel(): Double = max(r, max(g, b))
    operator fun minus(other: LinearRgb): LinearRgb = LinearRgb(
        max(0.0, r - other.r),
        max(0.0, g - other.g),
        max(0.0, b - other.b)
    )
}

data class SpectralScanResult(
    val reading: ColorReading,
    val rawReading: ColorReading,
    val lightLockPercent: Int,
    val aeAwbLocked: Boolean,
    val driftCorrected: Boolean
)

/**
 * True linear-light photometric solver:
 * 1. Linearizes camera sRGB pixels (IEC 61966-2-1) BEFORE subtracting ambient light.
 * 2. Averages pre- and post-scan ambient dark frames to cancel room-light drift or motion.
 * 3. Measures true R, G, B linear bounce reflectance independently with panel primary gain correction.
 * 4. Cross-checks chromaticity using linearized Warm (3200K) and Cool (7500K) illuminant compensation.
 * 5. Converts solved linear reflectance back to sRGB and matches closest color via CIELAB distance.
 */
object SpectralColorSolver {

    /** Robust trimmed mean across collected frames to reject transient exposure spikes. */
    fun averageSamples(samples: List<RgbSample>): RgbSample? {
        if (samples.isEmpty()) return null
        if (samples.size <= 2) {
            return RgbSample(
                samples.map { it.r }.average().toFloat(),
                samples.map { it.g }.average().toFloat(),
                samples.map { it.b }.average().toFloat()
            )
        }
        val sortedR = samples.map { it.r }.sorted()
        val sortedG = samples.map { it.g }.sorted()
        val sortedB = samples.map { it.b }.sorted()
        val trim = (samples.size * 0.2f).roundToInt().coerceAtMost((samples.size - 1) / 2)
        val end = samples.size - trim
        return RgbSample(
            r = sortedR.subList(trim, end).average().toFloat(),
            g = sortedG.subList(trim, end).average().toFloat(),
            b = sortedB.subList(trim, end).average().toFloat()
        )
    }

    fun solve(
        phaseSamples: Map<LightFlashPhase, RgbSample>,
        displayType: DisplayType,
        aeAwbLocked: Boolean
    ): SpectralScanResult {
        val ambPre = phaseSamples[LightFlashPhase.AMBIENT_PRE] ?: RgbSample(0f, 0f, 0f)
        val ambPost = phaseSamples[LightFlashPhase.AMBIENT_POST] ?: ambPre
        val white = phaseSamples[LightFlashPhase.WHITE] ?: ambPre
        val red = phaseSamples[LightFlashPhase.RED] ?: white
        val green = phaseSamples[LightFlashPhase.GREEN] ?: white
        val blue = phaseSamples[LightFlashPhase.BLUE] ?: white
        val warm = phaseSamples[LightFlashPhase.WARM] ?: white
        val cool = phaseSamples[LightFlashPhase.COOL] ?: white

        // Raw ambient-uncorrected reading for visual side-by-side comparison
        val rawReading = ColorMath.toColorReading(
            white.r.roundToInt().coerceIn(0, 255),
            white.g.roundToInt().coerceIn(0, 255),
            white.b.roundToInt().coerceIn(0, 255),
            displayType
        )

        // 1. Linearize EVERY sample before arithmetic (ambient subtraction in gamma space skews hue!)
        val linAmbPre = ambPre.toLinear()
        val linAmbPost = ambPost.toLinear()
        val linAmb = LinearRgb(
            r = (linAmbPre.r + linAmbPost.r) * 0.5,
            g = (linAmbPre.g + linAmbPost.g) * 0.5,
            b = (linAmbPre.b + linAmbPost.b) * 0.5
        )
        val ambientDrift = max(
            abs(linAmbPre.r - linAmbPost.r),
            max(abs(linAmbPre.g - linAmbPost.g), abs(linAmbPre.b - linAmbPost.b))
        )
        val driftCorrected = ambientDrift > 0.008

        val linWhite = white.toLinear()
        val linRed = red.toLinear()
        val linGreen = green.toLinear()
        val linBlue = blue.toLinear()
        val linWarm = warm.toLinear()
        val linCool = cool.toLinear()

        // 2. Subtract averaged linear ambient frame from every flash measurement
        val dWhite = linWhite - linAmb
        val dRed = linRed - linAmb
        val dGreen = linGreen - linAmb
        val dBlue = linBlue - linAmb
        val dWarm = linWarm - linAmb
        val dCool = linCool - linAmb

        // 3. Linear SPD compensation for the display's own panel primary emission bias
        val pR = displayType.rGain.toDouble().pow(2.2).coerceAtLeast(0.6)
        val pG = displayType.gGain.toDouble().pow(2.2).coerceAtLeast(0.6)
        val pB = displayType.bGain.toDouble().pow(2.2).coerceAtLeast(0.6)

        // Primary channel reflectance extracted strictly from its matching active flash + crosstalk dampening
        val reflR = max(0.0, dRed.r - 0.08 * (dGreen.r + dBlue.r)) / pR
        val reflG = max(0.0, dGreen.g - 0.08 * (dRed.g + dBlue.g)) / pG
        val reflB = max(0.0, dBlue.b - 0.08 * (dRed.b + dGreen.b)) / pB

        // 4. Neutralize warm (#FFDFB0) and cool (#D8F3FF) flashes in LINEAR light
        val warmSpd = RgbSample(255f, 223f, 176f).toLinear()
        val coolSpd = RgbSample(216f, 243f, 255f).toLinear()

        val wDiffNorm = LinearRgb(
            r = dWhite.r / pR,
            g = dWhite.g / pG,
            b = dWhite.b / pB
        )
        val warmDiffNorm = LinearRgb(
            r = dWarm.r / (warmSpd.r.coerceAtLeast(0.15) * pR),
            g = dWarm.g / (warmSpd.g.coerceAtLeast(0.15) * pG),
            b = dWarm.b / (warmSpd.b.coerceAtLeast(0.15) * pB)
        )
        val coolDiffNorm = LinearRgb(
            r = dCool.r / (coolSpd.r.coerceAtLeast(0.15) * pR),
            g = dCool.g / (coolSpd.g.coerceAtLeast(0.15) * pG),
            b = dCool.b / (coolSpd.b.coerceAtLeast(0.15) * pB)
        )

        val multiDiffWhite = LinearRgb(
            r = wDiffNorm.r * 0.50 + warmDiffNorm.r * 0.25 + coolDiffNorm.r * 0.25,
            g = wDiffNorm.g * 0.50 + warmDiffNorm.g * 0.25 + coolDiffNorm.g * 0.25,
            b = wDiffNorm.b * 0.50 + warmDiffNorm.b * 0.25 + coolDiffNorm.b * 0.25
        )

        // Fallback unsubtracted white-balanced SPD average (used smoothly only when screen bounce is very weak)
        val fallbackWhite = LinearRgb(
            r = (linWhite.r * 0.50 + (linWarm.r / warmSpd.r.coerceAtLeast(0.15)) * 0.25 + (linCool.r / coolSpd.r.coerceAtLeast(0.15)) * 0.25),
            g = (linWhite.g * 0.50 + (linWarm.g / warmSpd.g.coerceAtLeast(0.15)) * 0.25 + (linCool.g / coolSpd.g.coerceAtLeast(0.15)) * 0.25),
            b = (linWhite.b * 0.50 + (linWarm.b / warmSpd.b.coerceAtLeast(0.15)) * 0.25 + (linCool.b / coolSpd.b.coerceAtLeast(0.15)) * 0.25)
        )

        // 5. Measure true active bounce SNR in linear light (strong bounce = object close to screen)
        val spectralPeak = max(reflR, max(reflG, reflB))
        val whiteDiffPeak = multiDiffWhite.maxChannel()
        val signalLinear = max(spectralPeak, whiteDiffPeak)

        // Boost confidence when AE/AWB hardware lock succeeded
        val lockBoost = if (aeAwbLocked) 0.14 else 0.0
        val confidence = (((signalLinear - 0.015) / 0.18).coerceIn(0.0, 1.0) + lockBoost * 0.5)
            .coerceIn(0.0, 1.0)

        // White-reference exposure scaling: keeps dark surfaces dark (espresso/navy) and white surfaces bright
        val targetLinPeak = if (linWhite.maxChannel() > 0.02) {
            (linWhite.maxChannel() * 0.92 + whiteDiffPeak * 1.15).coerceIn(0.06, 0.98)
        } else {
            0.75
        }
        val spectralScale = if (spectralPeak > 0.004) {
            (targetLinPeak / spectralPeak).coerceIn(0.65, 9.0)
        } else {
            1.0
        }
        val whiteDiffScale = if (whiteDiffPeak > 0.004) {
            (targetLinPeak / whiteDiffPeak).coerceIn(0.65, 9.0)
        } else {
            1.0
        }

        // True intrinsic linear reflectance combining isolated R/G/B primaries + neutralized multi-white diff
        val solvedActive = LinearRgb(
            r = (reflR * spectralScale) * 0.62 + (multiDiffWhite.r * whiteDiffScale) * 0.38,
            g = (reflG * spectralScale) * 0.62 + (multiDiffWhite.g * whiteDiffScale) * 0.38,
            b = (reflB * spectralScale) * 0.62 + (multiDiffWhite.b * whiteDiffScale) * 0.38
        )

        // Blend gracefully with full-spectrum fallback only if item was held too far for strong bounce
        val finalLin = LinearRgb(
            r = (solvedActive.r * confidence + fallbackWhite.r * (1.0 - confidence)).coerceIn(0.0, 1.0),
            g = (solvedActive.g * confidence + fallbackWhite.g * (1.0 - confidence)).coerceIn(0.0, 1.0),
            b = (solvedActive.b * confidence + fallbackWhite.b * (1.0 - confidence)).coerceIn(0.0, 1.0)
        )

        // Apply gentle panel-matched saturation compensation in linear light
        val luma = 0.2126 * finalLin.r + 0.7152 * finalLin.g + 0.0722 * finalLin.b
        val satBoost = (1.0 + (1.0 - displayType.saturationScale) * 0.45).coerceIn(0.92, 1.16)
        val calLin = LinearRgb(
            r = (luma + (finalLin.r - luma) * satBoost).coerceIn(0.0, 1.0),
            g = (luma + (finalLin.g - luma) * satBoost).coerceIn(0.0, 1.0),
            b = (luma + (finalLin.b - luma) * satBoost).coerceIn(0.0, 1.0)
        )

        val outR = linearToSrgb(calLin.r)
        val outG = linearToSrgb(calLin.g)
        val outB = linearToSrgb(calLin.b)

        val lockPercent = (confidence * 100.0).roundToInt().coerceIn(15, 99)
        val statusTag = if (aeAwbLocked) "AE/AWB Locked · $lockPercent%" else "Calibrated · $lockPercent%"
        val calibratedReading = ColorMath.toColorReading(outR, outG, outB, displayType).copy(
            displayProfile = "${displayType.profileLabel} · $statusTag"
        )

        return SpectralScanResult(
            reading = calibratedReading,
            rawReading = rawReading,
            lightLockPercent = lockPercent,
            aeAwbLocked = aeAwbLocked,
            driftCorrected = driftCorrected
        )
    }

    private fun RgbSample.toLinear(): LinearRgb = LinearRgb(
        r = srgbToLinear(r / 255.0),
        g = srgbToLinear(g / 255.0),
        b = srgbToLinear(b / 255.0)
    )

    private fun srgbToLinear(c: Double): Double {
        val v = c.coerceIn(0.0, 1.0)
        return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
    }

    private fun linearToSrgb(c: Double): Int {
        val v = c.coerceIn(0.0, 1.0)
        val srgb = if (v <= 0.0031308) v * 12.92 else 1.055 * v.pow(1.0 / 2.4) - 0.055
        return (srgb * 255.0).roundToInt().coerceIn(0, 255)
    }
}
