package vn.com.misa.watermark.core

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import androidx.exifinterface.media.ExifInterface
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Chạy trên máy ảo/máy thật vì cần bộ giải mã và Canvas của Android. */
@RunWith(AndroidJUnit4::class)
class RendererTest {
    private val folder = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
    private val output = File(folder, "out.jpg")

    private fun solid(width: Int, height: Int, color: Int, space: ColorSpace.Named = ColorSpace.Named.SRGB): Bitmap =
        Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888, true, ColorSpace.get(space)).apply { eraseColor(color) }

    private fun Bitmap.bytes(format: Bitmap.CompressFormat = Bitmap.CompressFormat.PNG) =
        ByteArrayOutputStream().also { compress(format, 100, it) }.toByteArray()

    private fun jpeg(bitmap: Bitmap, edit: ExifInterface.() -> Unit): ByteArray {
        val file = File(folder, "in.jpg").apply { writeBytes(bitmap.bytes(Bitmap.CompressFormat.JPEG)) }
        ExifInterface(file).apply { edit(); saveAttributes() }
        return file.readBytes()
    }

    private fun export(data: ByteArray, spec: WatermarkSpec?, options: ExportOptions = ExportOptions()): Bitmap {
        WatermarkRenderer.export(data, spec, options, output)
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(output)) { d, _, _ -> d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
    }

    private fun assertColor(expected: Int, bitmap: Bitmap, x: Int, y: Int, tolerance: Int = 6) {
        val c = bitmap.getPixel(x, y)
        val ok = abs(Color.red(c) - Color.red(expected)) <= tolerance && abs(Color.green(c) - Color.green(expected)) <= tolerance &&
            abs(Color.blue(c) - Color.blue(expected)) <= tolerance
        assertTrue("($x,$y) = ${Integer.toHexString(c)}, cần ${Integer.toHexString(expected)}", ok)
    }

    private val redBand = WatermarkSpec(solid(2000, 300, Color.RED))

    @Test fun drawsWatermarkAtBottomFullWidth() {
        val out = export(solid(1000, 800, Color.BLUE).bytes(), redBand)
        assertEquals(PixelSize(1000, 800), PixelSize(out.width, out.height))
        assertColor(Color.BLUE, out, 500, 640)
        assertColor(Color.RED, out, 3, 660)
        assertColor(Color.RED, out, 996, 796)
    }

    @Test fun drawsWatermarkAtTop() {
        val out = export(solid(1000, 800, Color.BLUE).bytes(), WatermarkSpec(redBand.landscape, layout = WatermarkLayout(WatermarkPosition.TOP)))
        assertColor(Color.RED, out, 500, 5)
        assertColor(Color.BLUE, out, 500, 790)
    }

    @Test fun choosesPortraitVariantOnlyForPortraitPhotos() {
        val spec = WatermarkSpec(redBand.landscape, solid(1000, 300, Color.GREEN))
        assertColor(Color.GREEN, export(solid(600, 900, Color.BLUE).bytes(), spec), 300, 890)
        assertColor(Color.RED, export(solid(900, 600, Color.BLUE).bytes(), spec), 300, 590)
        assertColor(Color.RED, export(solid(600, 600, Color.BLUE).bytes(), spec), 300, 590)
    }

    @Test fun rotatesByExifAndResetsOrientation() {
        val data = jpeg(solid(2000, 1500, Color.BLUE)) { setAttribute(ExifInterface.TAG_ORIENTATION, "6") }
        val out = export(data, redBand)
        assertEquals(PixelSize(1500, 2000), PixelSize(out.width, out.height))
        assertColor(Color.RED, out, 750, 1990)
        assertEquals(1, ExifInterface(output).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0))
    }

    @Test fun resizesAndUpscales() {
        val data = solid(1000, 800, Color.BLUE).bytes()
        assertEquals(500, export(data, redBand, ExportOptions(targetWidth = 500)).width)
        assertEquals(1000, export(data, redBand, ExportOptions(targetWidth = 1500)).width)
        val up = export(data, redBand, ExportOptions(targetWidth = 1500, allowUpscale = true))
        assertEquals(PixelSize(1500, 1200), PixelSize(up.width, up.height))
        assertColor(Color.RED, up, 750, 1190)
    }

    @Test fun keepsCaptureInfoWritesDpiAndDropsGps() {
        val data = jpeg(solid(800, 600, Color.BLUE)) {
            setAttribute(ExifInterface.TAG_MAKE, "MISA Cam")
            setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, "2026:12:28 09:30:00")
            setAttribute(ExifInterface.TAG_EXPOSURE_TIME, "0.004")
            setLatLong(21.03, 105.79)
        }
        assertNotNull(ExifInterface(data.inputStream()).latLong)
        export(data, redBand, ExportOptions(dpi = 300))
        val exif = ExifInterface(output)
        assertEquals("MISA Cam", exif.getAttribute(ExifInterface.TAG_MAKE))
        assertEquals("2026:12:28 09:30:00", exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL))
        assertEquals(0.004, exif.getAttributeDouble(ExifInterface.TAG_EXPOSURE_TIME, 0.0), 0.0005)
        assertEquals(300.0, exif.getAttributeDouble(ExifInterface.TAG_X_RESOLUTION, 0.0), 0.0)
        assertNull(exif.latLong)
        assertNull(exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE))
        // JFIF: đơn vị inch, 300×300
        val head = output.readBytes()
        assertEquals("JFIF", String(head, 6, 4))
        assertEquals(listOf(1, 1, 44, 1, 44), (13..17).map { head[it].toInt() })
    }

    @Test fun keepsIptcHeadlineButDropsCity() {
        fun record(dataset: Int, text: String) = byteArrayOf(0x1C, 2, dataset.toByte(), 0, text.length.toByte()) + text.toByteArray()
        val plain = solid(400, 300, Color.BLUE).bytes(Bitmap.CompressFormat.JPEG)
        val data = JpegSegments.finish(plain, 72, record(105, "Hoi nghi MISA") + record(90, "Ha Noi") + record(101, "Vietnam"))
        export(data, redBand)
        val kept = JpegSegments.iptcWithoutLocation(output.readBytes())
        assertEquals(record(105, "Hoi nghi MISA").toList(), kept?.toList())
        assertFalse(String(output.readBytes(), Charsets.ISO_8859_1).contains("Ha Noi"))
    }

    @Test fun appliesOpacityAndTransparency() {
        val half = export(solid(800, 600, Color.BLACK).bytes(), WatermarkSpec(solid(2000, 300, Color.WHITE), layout = WatermarkLayout(opacity = 0.5)))
        assertColor(Color.rgb(128, 128, 128), half, 400, 590)
        val clear = export(solid(800, 600, Color.BLUE).bytes(), WatermarkSpec(solid(2000, 300, Color.TRANSPARENT)))
        assertColor(Color.BLUE, clear, 400, 590)
    }

    @Test fun transparentPhotoGetsWhiteBackground() = assertColor(Color.WHITE, export(solid(400, 300, Color.TRANSPARENT).bytes(), null), 200, 150)

    @Test fun keepsDisplayP3() {
        val p3 = solid(400, 300, Color.BLUE, ColorSpace.Named.DISPLAY_P3)
        assertEquals(ColorSpace.get(ColorSpace.Named.DISPLAY_P3), export(p3.bytes(Bitmap.CompressFormat.JPEG), redBand).colorSpace)
    }

    @Test fun rejectsGarbageAndLeavesNoFile() {
        for (data in listOf(byteArrayOf(), "không phải ảnh".toByteArray(), solid(500, 500, Color.BLUE).bytes().copyOf(60))) {
            output.delete()
            assertThrows(RenderException.UnreadableImage::class.java) { WatermarkRenderer.export(data, redBand, ExportOptions(), output) }
            assertFalse(output.exists())
        }
    }

    @Test fun rejectsOversizedWatermark() {
        assertThrows(RenderException.WatermarkTooLarge::class.java) { WatermarkRenderer.loadWatermark(solid(10_001, 10, Color.RED).bytes()) }
    }

    @Test fun previewMatchesExport() {
        val data = solid(3000, 2000, Color.BLUE).bytes()
        val options = ExportOptions(targetWidth = 2048)
        val preview = WatermarkRenderer.renderPreview(data, redBand, options, 1000)
        val out = export(data, redBand, options)
        assertEquals(preview.exportSize, PixelSize(out.width, out.height))
        assertEquals(1000, preview.image.width)
        assertEquals(1.024, preview.watermarkScale, 0.001)
        // Mép trên của băng nằm cùng tỉ lệ ở cả hai bản.
        val edge = 1 - 0.15 * 1.5
        for (b in listOf(preview.image, out)) {
            assertColor(Color.BLUE, b, b.width / 2, (b.height * (edge - 0.01)).toInt())
            assertColor(Color.RED, b, b.width / 2, (b.height * (edge + 0.01)).toInt())
        }
    }

    @Test fun composeDoesNotTouchSharedBase() {
        val base = solid(300, 200, Color.BLUE)
        WatermarkRenderer.compose(base, PixelSize(300, 200), redBand)
        assertColor(Color.BLUE, base, 150, 198)
    }

    @Test fun thinWatermarkLinesSurviveBigReduction() {
        // Sọc 1px đen/trắng, thu nhỏ 10 lần phải ra xám đều, không răng cưa thành mảng đen hoặc trắng.
        val stripes = solid(2000, 300, Color.WHITE)
        for (x in 0 until 2000 step 2) for (y in 0 until 300) stripes.setPixel(x, y, Color.BLACK)
        val out = export(solid(200, 200, Color.BLUE).bytes(), WatermarkSpec(stripes))
        for (x in 20..180 step 20) assertColor(Color.rgb(128, 128, 128), out, x, 190, tolerance = 25)
    }

    @Test fun marksOwnOutput() {
        val original = solid(400, 300, Color.BLUE).bytes(Bitmap.CompressFormat.JPEG)
        assertFalse(WatermarkRenderer.isOwnOutput(original.inputStream()))
        export(original, redBand)
        assertTrue(output.inputStream().use(WatermarkRenderer::isOwnOutput))
    }

    @Test fun refusesPhotoLargerThanFreeMemory() {
        val data = solid(2000, 1500, Color.BLUE).bytes(Bitmap.CompressFormat.JPEG)
        assertThrows(RenderException.NotEnoughMemory::class.java) { WatermarkRenderer.export(data, redBand, ExportOptions(), output, 10_000_000) }
        WatermarkRenderer.export(data, redBand, ExportOptions(targetWidth = 800), output, 10_000_000)
        assertTrue(output.exists())
    }

    @Test fun handles48MegapixelPhoto() {
        val data = solid(8000, 6000, Color.BLUE).also { assertNotNull(it) }.let { b -> b.bytes(Bitmap.CompressFormat.JPEG).also { b.recycle() } }
        WatermarkRenderer.export(data, redBand, ExportOptions(), output)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(output.path, bounds)
        assertEquals(PixelSize(8000, 6000), PixelSize(bounds.outWidth, bounds.outHeight))
    }
}
