package com.example.color

import androidx.compose.ui.graphics.Color
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class ColorReading(
    val red: Int,
    val green: Int,
    val blue: Int,
    val hexCode: String,
    val hue: Int,
    val saturation: Int,
    val lightness: Int,
    val colorName: String,
    val displayProfile: String
) {
    val composeColor: Color
        get() = Color(red / 255f, green / 255f, blue / 255f)

    val rgbFormatted: String
        get() = "$red, $green, $blue"

    val hslFormatted: String
        get() = "$hue°, $saturation%, $lightness%"

    val rgbCopyValue: String
        get() = "rgb($red, $green, $blue)"

    val hslCopyValue: String
        get() = "hsl($hue, $saturation%, $lightness%)"
}

private data class NamedColor(
    val name: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val l: Double,
    val a: Double,
    val bLab: Double
)

object ColorMath {

    fun toColorReading(r: Int, g: Int, b: Int, displayType: DisplayType): ColorReading {
        val rc = r.coerceIn(0, 255)
        val gc = g.coerceIn(0, 255)
        val bc = b.coerceIn(0, 255)
        val hex = String.format("#%02X%02X%02X", rc, gc, bc)
        val (h, s, l) = rgbToHsl(rc, gc, bc)
        val closestName = findClosestColorName(rc, gc, bc)
        return ColorReading(
            red = rc,
            green = gc,
            blue = bc,
            hexCode = hex,
            hue = h,
            saturation = s,
            lightness = l,
            colorName = closestName,
            displayProfile = displayType.summaryLabel
        )
    }

    fun rgbToHsl(r: Int, g: Int, b: Int): Triple<Int, Int, Int> {
        val rf = r / 255f
        val gf = g / 255f
        val bf = b / 255f
        val cMax = max(rf, max(gf, bf))
        val cMin = min(rf, min(gf, bf))
        val delta = cMax - cMin

        val h = when {
            delta == 0f -> 0f
            cMax == rf -> ((gf - bf) / delta) % 6f
            cMax == gf -> ((bf - rf) / delta) + 2f
            else -> ((rf - gf) / delta) + 4f
        } * 60f
        val hue = ((if (h < 0f) h + 360f else h)).roundToInt() % 360

        val l = (cMax + cMin) / 2f
        val s = if (delta == 0f) 0f else delta / (1f - abs(2f * l - 1f))
        return Triple(
            hue,
            (s * 100f).roundToInt().coerceIn(0, 100),
            (l * 100f).roundToInt().coerceIn(0, 100)
        )
    }

    fun isLightColor(r: Int, g: Int, b: Int): Boolean {
        val luma = 0.299 * r + 0.587 * g + 0.114 * b
        return luma > 160.0
    }

    fun rgbToLab(r: Int, g: Int, b: Int): Triple<Double, Double, Double> {
        fun linearize(c: Int): Double {
            val v = c / 255.0
            return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        val rl = linearize(r)
        val gl = linearize(g)
        val bl = linearize(b)

        // D65 reference white
        val x = (rl * 0.4124564 + gl * 0.3575761 + bl * 0.1804375) / 0.95047
        val y = (rl * 0.2126729 + gl * 0.7151522 + bl * 0.0721750) / 1.00000
        val z = (rl * 0.0193339 + gl * 0.1191920 + bl * 0.9503041) / 1.08883

        fun f(t: Double): Double {
            return if (t > 0.008856) t.pow(1.0 / 3.0) else (7.787 * t) + (16.0 / 116.0)
        }

        val fx = f(x)
        val fy = f(y)
        val fz = f(z)

        val l = (116.0 * fy) - 16.0
        val a = 500.0 * (fx - fy)
        val bLab = 200.0 * (fy - fz)
        return Triple(l, a, bLab)
    }

    fun findClosestColorName(r: Int, g: Int, b: Int): String {
        val (l, a, bLab) = rgbToLab(r, g, b)
        var best = namedPalette.first()
        var bestDist = Double.MAX_VALUE
        for (entry in namedPalette) {
            val dl = l - entry.l
            val da = a - entry.a
            val db = bLab - entry.bLab
            val dist = dl * dl + da * da + db * db
            if (dist < bestDist) {
                bestDist = dist
                best = entry
            }
        }
        return best.name
    }

    /**
     * Computes a glare- and shadow-resistant trimmed mean RGB from RGBA_8888 plane bytes
     * across a centered square grid, compensating for device rotation.
     */
    fun sampleCenterTrimmedMean(
        rgbaBytes: ByteArray,
        width: Int,
        height: Int,
        rowStride: Int,
        pixelStride: Int,
        sampleFraction: Float = 0.09f
    ): Triple<Int, Int, Int>? {
        if (width <= 0 || height <= 0 || rgbaBytes.isEmpty()) return null
        val minDim = min(width, height)
        val boxHalf = (minDim * sampleFraction * 0.5f).roundToInt().coerceIn(4, 28)
        val cx = width / 2
        val cy = height / 2
        val step = max(1, boxHalf / 6)

        val samples = ArrayList<Int>(256)
        var y = (cy - boxHalf).coerceAtLeast(0)
        val yEnd = (cy + boxHalf).coerceAtMost(height - 1)
        val xStart = (cx - boxHalf).coerceAtLeast(0)
        val xEnd = (cx + boxHalf).coerceAtMost(width - 1)

        while (y <= yEnd) {
            var x = xStart
            val rowOffset = y * rowStride
            while (x <= xEnd) {
                val idx = rowOffset + x * pixelStride
                if (idx + 2 < rgbaBytes.size) {
                    val r = rgbaBytes[idx].toInt() and 0xFF
                    val g = rgbaBytes[idx + 1].toInt() and 0xFF
                    val b = rgbaBytes[idx + 2].toInt() and 0xFF
                    samples.add((r shl 16) or (g shl 8) or b)
                }
                x += step
            }
            y += step
        }

        if (samples.isEmpty()) return null

        // Sort by perceived luminance so specular glares and deep shadows can be trimmed
        samples.sortBy { rgb ->
            val r = (rgb shr 16) and 0xFF
            val g = (rgb shr 8) and 0xFF
            val b = rgb and 0xFF
            0.299f * r + 0.587f * g + 0.114f * b
        }

        val trim = (samples.size * 0.15f).roundToInt()
        val from = trim.coerceAtMost(samples.size / 3)
        val to = (samples.size - trim).coerceAtLeast(from + 1)

        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        val count = to - from
        for (i in from until to) {
            val rgb = samples[i]
            sumR += (rgb shr 16) and 0xFF
            sumG += (rgb shr 8) and 0xFF
            sumB += rgb and 0xFF
        }

        return Triple(
            (sumR / count).toInt().coerceIn(0, 255),
            (sumG / count).toInt().coerceIn(0, 255),
            (sumB / count).toInt().coerceIn(0, 255)
        )
    }

    private fun entry(name: String, hex: Int): NamedColor {
        val r = (hex shr 16) and 0xFF
        val g = (hex shr 8) and 0xFF
        val b = hex and 0xFF
        val (l, a, bLab) = rgbToLab(r, g, b)
        return NamedColor(name, r, g, b, l, a, bLab)
    }

    // Curated perceptual palette spanning warm creams, oranges, terracottas, greens, blues, neutrals & skin tones
    private val namedPalette: List<NamedColor> by lazy {
        listOf(
            // Neutrals & Whites
            entry("Pure White", 0xFFFFFF),
            entry("Warm Cream", 0xFEF8F5),
            entry("Snow Drift", 0xF9F9F9),
            entry("Ivory Silk", 0xFFFFF0),
            entry("Alabaster", 0xF3EDEA),
            entry("Linen Mist", 0xEDE0D5),
            entry("Porcelain", 0xEAE6E1),
            entry("Oat Milk", 0xE7DDD0),
            entry("Silver Mist", 0xD4D4D4),
            entry("Warm Greige", 0xBFB3A9),
            entry("Stone Gray", 0xA8A29E),
            entry("Pewter", 0x8F8F8F),
            entry("Slate Gray", 0x708090),
            entry("Graphite", 0x525252),
            entry("Charcoal", 0x363432),
            entry("Espresso Ink", 0x1D1B1A),
            entry("Obsidian", 0x0F0E0C),
            entry("Jet Black", 0x000000),

            // Browns & Earth
            entry("Champagne", 0xF1E5D1),
            entry("Sandstone", 0xD8C3AD),
            entry("Biscuit", 0xD6B89A),
            entry("Warm Taupe", 0xB8A390),
            entry("Caramel", 0xC68B59),
            entry("Honey Oak", 0xB9804D),
            entry("Cinnamon", 0xA05B35),
            entry("Saddle Brown", 0x8B4513),
            entry("Raw Umber", 0x6E4C36),
            entry("Mocha", 0x5C4D3C),
            entry("Cocoa Bean", 0x443627),
            entry("Dark Roast", 0x33241A),
            entry("Chestnut", 0x7A3E2E),
            entry("Mahogany", 0x5A2720),
            entry("Walnut", 0x5C4033),

            // Oranges, Peaches & Apricots
            entry("Yummy Orange", 0xFF8C24),
            entry("Tangerine", 0xFF7F11),
            entry("Bright Orange", 0xFFA500),
            entry("Burnt Orange", 0xCC5500),
            entry("Pumpkin Spice", 0xD96B27),
            entry("Persimmon", 0xEC5800),
            entry("Marigold", 0xF59E0B),
            entry("Amber Glow", 0xFFBF00),
            entry("Sunset Coral", 0xFA795D),
            entry("Warm Apricot", 0xE6A57E),
            entry("Peach Cream", 0xF8C3A4),
            entry("Melon", 0xFDBCB4),
            entry("Cantaloupe", 0xFFA07A),
            entry("Terracotta", 0xC86B51),
            entry("Rust Clay", 0xB7472A),
            entry("Copper", 0xB87333),
            entry("Papaya", 0xFFEFD5),
            entry("Nectarine", 0xFF8552),

            // Reds & Roses
            entry("Crimson", 0xDC143C),
            entry("Cherry Red", 0xC81E2B),
            entry("Scarlet", 0xE03C31),
            entry("Ruby", 0x9B111E),
            entry("Brick Red", 0xA63A32),
            entry("Burgundy", 0x6D1A2B),
            entry("Wine", 0x58182C),
            entry("Tomato", 0xFF6347),
            entry("Vermilion", 0xE34234),
            entry("Coral Blush", 0xF08080),
            entry("Terracotta Rose", 0xC78283),
            entry("Dusty Rose", 0xC9979A),
            entry("Rose Quartz", 0xE8B4B8),
            entry("Petal Pink", 0xF7C6CF),
            entry("Blush Pink", 0xFDE2E4),
            entry("Salmon", 0xFA8072),
            entry("Raspberry", 0xB5265A),
            entry("Hibiscus", 0xE04E7B),
            entry("Fuchsia", 0xD946A8),
            entry("Bubblegum", 0xF78BB2),
            entry("Mauve", 0xB48A9E),

            // Yellows & Golds
            entry("Lemon Zest", 0xFFF44F),
            entry("Butter Yellow", 0xFCE883),
            entry("Vanilla Cream", 0xF3E5AB),
            entry("Sunflower", 0xFFDA03),
            entry("Honey Gold", 0xE5B22A),
            entry("Mustard", 0xD4A017),
            entry("Ochre", 0xCC9933),
            entry("Brass", 0xB59B42),
            entry("Canary", 0xFFEF00),
            entry("Saffron", 0xF4C430),
            entry("Turmeric", 0xE0A81E),

            // Greens & Sages
            entry("Mint Cream", 0xE6F4EA),
            entry("Pistachio", 0xB5CE9A),
            entry("Sage Mist", 0x8FA89B),
            entry("Eucalyptus", 0x7A9B8E),
            entry("Matcha", 0x9AB06A),
            entry("Olive Grove", 0x6B7A41),
            entry("Moss Green", 0x5B6E3A),
            entry("Avocado", 0x568203),
            entry("Lime Zest", 0x9DC124),
            entry("Leaf Green", 0x4C9A2A),
            entry("Grass Green", 0x3D8B37),
            entry("Emerald", 0x2E8B57),
            entry("Forest Green", 0x254E3A),
            entry("Pine", 0x1E4638),
            entry("Seafoam", 0x78C2AD),
            entry("Jade", 0x48A999),
            entry("Teal", 0x1B7F86),
            entry("Deep Teal", 0x115E66),

            // Blues & Cyans
            entry("Ice Blue", 0xE0F2FE),
            entry("Powder Blue", 0xB6D0E2),
            entry("Sky Blue", 0x7EC8E3),
            entry("Aqua", 0x38BDF8),
            entry("Cyan", 0x06B6D4),
            entry("Cerulean", 0x2A7FB8),
            entry("Dusty Slate", 0x7B92AA),
            entry("Steel Blue", 0x4F759B),
            entry("Cornflower", 0x6495ED),
            entry("Azure", 0x2563EB),
            entry("Cobalt", 0x1D4ED8),
            entry("Royal Blue", 0x2B48A8),
            entry("Denim", 0x3E5C76),
            entry("Sapphire", 0x1E3A8A),
            entry("Navy Ink", 0x1B263B),
            entry("Midnight Blue", 0x131B2E),
            entry("Slate Blue", 0x49505B),
            entry("Turquoise", 0x30B8B0),

            // Purples & Violets
            entry("Lavender Mist", 0xE6E0F8),
            entry("Lilac", 0xC8A2C8),
            entry("Wisteria", 0xB39DDB),
            entry("Soft Violet", 0x9B7EC8),
            entry("Periwinkle", 0x8C92AC),
            entry("Orchid", 0xB565A7),
            entry("Plum", 0x7B3F6B),
            entry("Amethyst", 0x7C3AED),
            entry("Grape", 0x5B2C6F),
            entry("Eggplant", 0x3D233D),
            entry("Indigo", 0x3730A3)
        )
    }

    /**
     * Squared Euclidean distance in sRGB used to throttle needless updates.
     */
    fun colorDelta(r1: Int, g1: Int, b1: Int, r2: Int, g2: Int, b2: Int): Float {
        val dr = (r1 - r2).toFloat()
        val dg = (g1 - g2).toFloat()
        val db = (b1 - b2).toFloat()
        return sqrt(dr * dr + dg * dg + db * db)
    }
}
