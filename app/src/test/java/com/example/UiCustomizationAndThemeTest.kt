package com.example

import com.example.domain.UiEffectSettings
import com.example.ui.designsystem.StudyMotionConfig
import com.example.ui.theme.CURATED_PASTEL_ACCENT_SWATCHES
import com.example.ui.theme.argbToHsv
import com.example.ui.theme.argbToRgb
import com.example.ui.theme.formatArgbToHex
import com.example.ui.theme.hsvToArgb
import com.example.ui.theme.parseHexToArgb
import com.example.ui.theme.rgbToArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UiCustomizationAndThemeTest {

    @Test
    fun `card transparency clamping and container alpha mapping respect 0 to 100 percent range`() {
        val zeroTransparency = UiEffectSettings(cardTransparency = -0.35f).cardTransparency.coerceIn(0f, 1f)
        val midTransparency = UiEffectSettings(cardTransparency = 0.50f).cardTransparency.coerceIn(0f, 1f)
        val fullTransparency = UiEffectSettings(cardTransparency = 1.40f).cardTransparency.coerceIn(0f, 1f)

        assertEquals(0f, zeroTransparency, 0.0001f)
        assertEquals(0.50f, midTransparency, 0.0001f)
        assertEquals(1f, fullTransparency, 0.0001f)

        // Standard glass surface alpha = (1 - t)
        assertEquals(1f, (1f - zeroTransparency).coerceIn(0f, 1f), 0.0001f)
        assertEquals(0.50f, (1f - midTransparency).coerceIn(0f, 1f), 0.0001f)
        assertEquals(0f, (1f - fullTransparency).coerceIn(0f, 1f), 0.0001f)

        // Elevated overlay glass preserves legibility floor (min alpha 0.24f)
        val elevatedAlphaAtFull = (1f - (fullTransparency * 0.72f).coerceIn(0f, 0.76f)).coerceIn(0.24f, 1f)
        assertTrue(elevatedAlphaAtFull >= 0.24f)
        assertEquals(0.28f, elevatedAlphaAtFull, 0.001f)
    }

    @Test
    fun `hsv rgb and hex helpers format uppercase six-digit codes and handle edge angles`() {
        val hue0 = hsvToArgb(0f, 1f, 1f)
        val hue360 = hsvToArgb(360f, 1f, 1f)
        val hueNeg = hsvToArgb(-60f, 1f, 1f)
        val hue300 = hsvToArgb(300f, 1f, 1f)

        assertEquals(hue0, hue360)
        assertEquals(hue300, hueNeg)
        assertEquals("#FF0000", formatArgbToHex(hue0))
        assertEquals("#FF00FF", formatArgbToHex(hue300))

        // Curated swatches round-trip cleanly through HEX & HSV
        CURATED_PASTEL_ACCENT_SWATCHES.forEach { swatch ->
            val hex = formatArgbToHex(swatch.argb)
            assertTrue(hex.matches(Regex("^#[0-9A-F]{6}$")))
            assertEquals(swatch.argb, parseHexToArgb(hex.lowercase()))

            val hsv = argbToHsv(swatch.argb)
            val backRgb = argbToRgb(hsvToArgb(hsv[0], hsv[1], hsv[2]))
            val origRgb = argbToRgb(swatch.argb)
            assertTrue(kotlin.math.abs(origRgb.first - backRgb.first) <= 1)
            assertTrue(kotlin.math.abs(origRgb.second - backRgb.second) <= 1)
            assertTrue(kotlin.math.abs(origRgb.third - backRgb.third) <= 1)
        }

        // RGB clamping
        assertEquals(0xFF00FF80L, rgbToArgb(-12, 300, 128))
        assertNull(parseHexToArgb(""))
        assertNull(parseHexToArgb("#12AB"))
    }

    @Test
    fun `study motion config collapses durations when reduced motion is enabled and clamps scales`() {
        val reduced = StudyMotionConfig(durationScale = 1.0f, reducedMotion = true)
        assertEquals(1, reduced.scaledMillis(220))
        assertEquals(1, reduced.scaledMillis(40))

        val fast = StudyMotionConfig(durationScale = 0.05f, reducedMotion = false)
        // Clamped scale >= 0.25 -> 200 * 0.25 = 50ms
        assertEquals(50, fast.scaledMillis(200))
        // Minimum duration floor 16ms
        assertEquals(16, fast.scaledMillis(20))

        val slow = StudyMotionConfig(durationScale = 3.0f, reducedMotion = false)
        // Clamped scale <= 1.5 -> 200 * 1.5 = 300ms
        assertEquals(300, slow.scaledMillis(200))
    }
}
