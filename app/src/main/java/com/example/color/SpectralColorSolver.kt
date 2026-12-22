package com.example.color

import androidx.compose.ui.graphics.Color
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

/**
 * Calibrated full-screen illumination sequence inspired by active screen-flash colorimeters.
 * Each phase bathes the object in front of the screen with a known spectral light so the
 * front camera can subtract ambient room cast and recover the object's true surface color.
 */
enum class LightFlashPhase(
    val label: String,
    val shortCode: String,
    val flashColor: Color,
    val isDarkOverlay: Boolean,
    val settleMs: Long,
    val requiredFrames: Int
) {
    AMBIENT(
        label = "Measuring room light",
        shortCode = "Ambient",
        flashColor = Color(0xFF000000),
        isDarkOverlay = false,
        settleMs = 260L,
        requiredFrames = 3
    ),
    WHITE(
        label = "Full-spectrum white flash",
        shortCode = "White",
        flashColor = Color(0xFFFFFFFF),
        isDarkOverlay = true,
        settleMs = 300L,
        requiredFrames = 4
    ),
    RED(
        label = "Red channel flash",
        shortCode = "Red",
        flashColor = Color(0xFFFF0000),
        isDarkOverlay = true,
        settleMs = 280L,
        requiredFrames = 3
    ),
    GREEN(
        label = "Green channel flash",
        shortCode = "Green",
        flashColor = Color(0xFF00FF00),
        isDarkOverlay = false,
        settleMs = 280L,
        requiredFrames = 3
    ),
    BLUE(
        label = "Blue channel flash",
        shortCode = "Blue",
        flashColor = Color(0xFF0000FF),
        isDarkOverlay = false,
        settleMs = 280L,
        requiredFrames = 3
    ),
    WARM(
        label = "Warm amber cross-check",
        shortCode = "Warm",
        flashColor = Color(0xFFFFDFB0),
        isDarkOverlay = true,
        settleMs = 260L,
        requiredFrames = 3
    ),
    COOL(
        label = "Cool daylight cross-check",
        shortCode = "Cool",
        flashColor = Color(0xFFD8F3FF),
        isDarkOverlay = true,
        settleMs = 260L,
        requiredFrames = 3
    )
}

data class RgbSample(
    val r: Float,
    val g: Float,
    val b: Float
)

data class SpectralScanResult(
    val reading: ColorReading,
    val lightLockPercent: Int
)

/**
 * Solves an object's true intrinsic color by combining ambient-subtracted RGB primary flashes
 * with neutral-compensated white, warm-amber, and cool-daylight screen flashes.
 */
object SpectralColorSolver {

    fun averageSamples(samples: List<RgbSample>): RgbSample? {
        if (samples.isEmpty()) return null
        var sr = 0f
        var sg = 0f
        var sb = 0f
        for (s in samples) {
            sr += s.r
            sg += s.g
            sb += s.b
        }
        val n = samples.size.toFloat()
        return RgbSample(sr / n, sg / n, sb / n)
    }

    fun solve(
        phaseSamples: Map<LightFlashPhase, RgbSample>,
        displayType: DisplayType
    ): SpectralScanResult {
        val ambient = phaseSamples[LightFlashPhase.AMBIENT] ?: RgbSample(0f, 0f, 0f)
        val white = phaseSamples[LightFlashPhase.WHITE] ?: ambient
        val red = phaseSamples[LightFlashPhase.RED] ?: white
        val green = phaseSamples[LightFlashPhase.GREEN] ?: white
        val blue = phaseSamples[LightFlashPhase.BLUE] ?: white
        val warm = phaseSamples[LightFlashPhase.WARM] ?: white
        val cool = phaseSamples[LightFlashPhase.COOL] ?: white

        // 1. Subtract ambient baseline from each primary channel flash to isolate pure bounce light.
        val diffR = max(0f, red.r - ambient.r)
        val diffG = max(0f, green.g - ambient.g)
        val diffB = max(0f, blue.b - ambient.b)

        // Compensate subtle emission imbalance of the phone's panel type so the flash tint doesn't skew results.
        val compR = (diffR / displayType.rGain.coerceAtLeast(0.8f)).coerceAtLeast(0f)
        val compG = (diffG / displayType.gGain.coerceAtLeast(0.8f)).coerceAtLeast(0f)
        val compB = (diffB / displayType.bGain.coerceAtLeast(0.8f)).coerceAtLeast(0f)

        // 2. White-balance neutral cross-check combining pure white, warm amber, and cool daylight flashes.
        // Warm #FFDFB0 = (1.0, 0.875, 0.690), Cool #D8F3FF = (0.847, 0.953, 1.0)
        val warmNeutral = RgbSample(
            r = (warm.r / 1.000f).coerceIn(0f, 255f),
            g = (warm.g / 0.875f).coerceIn(0f, 255f),
            b = (warm.b / 0.690f).coerceIn(0f, 255f)
        )
        val coolNeutral = RgbSample(
            r = (cool.r / 0.847f).coerceIn(0f, 255f),
            g = (cool.g / 0.953f).coerceIn(0f, 255f),
            b = (cool.b / 1.000f).coerceIn(0f, 255f)
        )
        val multiWhite = RgbSample(
            r = (white.r * 0.50f + warmNeutral.r * 0.25f + coolNeutral.r * 0.25f).coerceIn(0f, 255f),
            g = (white.g * 0.50f + warmNeutral.g * 0.25f + coolNeutral.g * 0.25f).coerceIn(0f, 255f),
            b = (white.b * 0.50f + warmNeutral.b * 0.25f + coolNeutral.b * 0.25f).coerceIn(0f, 255f)
        )

        // Ambient-subtracted white difference
        val whiteDiffR = max(0f, multiWhite.r - ambient.r)
        val whiteDiffG = max(0f, multiWhite.g - ambient.g)
        val whiteDiffB = max(0f, multiWhite.b - ambient.b)

        // 3. Measure how strongly the screen light bounced back off the item.
        val peakPrimaryDiff = max(compR, max(compG, compB))
        val peakWhiteDiff = max(whiteDiffR, max(whiteDiffG, whiteDiffB))
        val signalStrength = max(peakPrimaryDiff, peakWhiteDiff)
        val confidence = ((signalStrength - 5f) / 38f).coerceIn(0f, 1f)

        // Scale primary reflectance proportionally to brightness against white illumination so dark colors stay dark
        // and creams/whites stay bright without overexposing.
        val spectralGain = if (peakPrimaryDiff > 1f) {
            val targetPeak = (multiWhite.maxChannel() * 0.85f + peakWhiteDiff * 1.45f)
                .coerceIn(28f, 250f)
            val normScale = targetPeak / peakPrimaryDiff
            normScale.coerceIn(1.0f, 6.5f)
        } else {
            1f
        }

        val spectralR = (compR * spectralGain).coerceIn(0f, 255f)
        val spectralG = (compG * spectralGain).coerceIn(0f, 255f)
        val spectralB = (compB * spectralGain).coerceIn(0f, 255f)

        // Combine ambient-subtracted RGB primary flashes with neutral-compensated full-spectrum white flash.
        val activeR = spectralR * 0.65f + multiWhite.r * 0.35f
        val activeG = spectralG * 0.65f + multiWhite.g * 0.35f
        val activeB = spectralB * 0.65f + multiWhite.b * 0.35f

        // Smooth adaptive blend: close-up strong bounce favors spectral isolation; distant uses white cross-check.
        val blendedR = activeR * confidence + multiWhite.r * (1f - confidence)
        val blendedG = activeG * confidence + multiWhite.g * (1f - confidence)
        val blendedB = activeB * confidence + multiWhite.b * (1f - confidence)

        // Final gentle gamma lift / saturation calibration tuned to the user's display type.
        val (calR, calG, calB) = displayType.calibrateRgb(
            blendedR.roundToInt().coerceIn(0, 255),
            blendedG.roundToInt().coerceIn(0, 255),
            blendedB.roundToInt().coerceIn(0, 255)
        )

        // Slight perceptual contrast cleanup so whites/creams and rich oranges look crisp on-screen.
        val cleanR = clampTone(calR)
        val cleanG = clampTone(calG)
        val cleanB = clampTone(calB)

        val lockPercent = (confidence * 100f).roundToInt().coerceIn(12, 99)
        val baseReading = ColorMath.toColorReading(cleanR, cleanG, cleanB, displayType)

        return SpectralScanResult(
            reading = baseReading.copy(
                displayProfile = "${displayType.profileLabel} · Light $lockPercent%"
            ),
            lightLockPercent = lockPercent
        )
    }

    private fun clampTone(channel: Int): Int {
        val norm = (channel / 255f).coerceIn(0f, 1f)
        // Very subtle toe curve to avoid lifted gray blacks from camera sensor noise
        return (norm.pow(1.04f) * 255f).roundToInt().coerceIn(0, 255)
    }

    private fun RgbSample.maxChannel(): Float = max(r, max(g, b))
}
