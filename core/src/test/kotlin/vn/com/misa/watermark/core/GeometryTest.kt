package vn.com.misa.watermark.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class GeometryTest {
    private val source = PixelSize(4000, 3000)

    @Test fun keepsOriginalSizeByDefault() = assertEquals(source, WatermarkGeometry.outputSize(source, ExportOptions()))

    @Test fun resizesByWidthKeepingRatio() =
        assertEquals(PixelSize(2048, 1536), WatermarkGeometry.outputSize(source, ExportOptions(targetWidth = 2048)))

    @Test fun upscalesOnlyWhenAllowed() {
        assertEquals(source, WatermarkGeometry.outputSize(source, ExportOptions(targetWidth = 6000)))
        assertEquals(PixelSize(6000, 4500), WatermarkGeometry.outputSize(source, ExportOptions(targetWidth = 6000, allowUpscale = true)))
    }

    @Test fun clampsOptions() {
        val low = ExportOptions(targetWidth = 1, dpi = 0, quality = 0.0).validated()
        assertEquals(listOf(200, 72, 0.5), listOf(low.targetWidth, low.dpi, low.quality))
        val high = ExportOptions(targetWidth = 99_999, dpi = 99_999, quality = 9.0).validated()
        assertEquals(listOf(12_000, 1_200, 1.0), listOf(high.targetWidth, high.dpi, high.quality))
        assertEquals(1.0, ExportOptions(quality = Double.NaN).validated().quality, 0.0)
        assertEquals(100, ExportOptions().qualityPercent)
    }

    private fun rect(w: Int, h: Int, wmW: Int, wmH: Int, layout: WatermarkLayout) =
        WatermarkGeometry.watermarkRect(PixelSize(w, h), PixelSize(wmW, wmH), layout).let { doubleArrayOf(it.left, it.top, it.width, it.height) }

    @Test fun watermarkCoversFullWidthAtBottom() =
        assertArrayEquals(doubleArrayOf(0.0, 1350.0 - 162, 1080.0, 162.0), rect(1080, 1350, 2000, 300, WatermarkLayout()), 0.01)

    @Test fun watermarkAtTop() =
        assertArrayEquals(doubleArrayOf(0.0, 0.0, 1080.0, 162.0), rect(1080, 1350, 2000, 300, WatermarkLayout(WatermarkPosition.TOP)), 0.01)

    @Test fun marginIsPercentOfWidth() =
        assertArrayEquals(doubleArrayOf(100.0, 1000.0 - 100 - 270, 1800.0, 270.0), rect(2000, 1000, 2000, 300, WatermarkLayout(marginPercent = 5.0)), 0.01)

    @Test fun panoramaShrinksByHeightAndCentres() =
        assertArrayEquals(doubleArrayOf((4000 - 666.67) / 2, 0.0, 666.67, 100.0), rect(4000, 100, 2000, 300, WatermarkLayout()), 0.01)

    @Test fun layoutClampsBadValues() {
        val bad = WatermarkLayout(opacity = Double.NaN, marginPercent = Double.POSITIVE_INFINITY)
        assertEquals(1.0, bad.clampedOpacity, 0.0)
        assertEquals(0.0, bad.clampedMarginPercent, 0.0)
        assertEquals(0.1, WatermarkLayout(opacity = 0.0).clampedOpacity, 0.0)
        assertEquals(10.0, WatermarkLayout(marginPercent = 99.0).clampedMarginPercent, 0.0)
    }

    @Test fun jpegHelpersSurviveGarbage() {
        val inputs = listOf(byteArrayOf(), "không phải ảnh".toByteArray(), byteArrayOf(-1, -40, -1, -19, 127, -1, 1), byteArrayOf(-1, -40, -1, -31, 0, 0, 0, 0))
        for (data in inputs) {
            assertNull(JpegSegments.iptcWithoutLocation(data))
            assertSame(data, JpegSegments.finish(data, 300, null))
        }
    }
}
