package vn.com.misa.watermark.core

import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.io.InputStream

/**
 * Siêu dữ liệu ảnh xuất: giữ thông tin chụp (EXIF), đặt hướng = 1 (pixel đã xoay đúng), ghi DPI.
 * Chỉ chép các trường trong [KEPT_TAGS]. GPS, MakerNote, ảnh thu nhỏ nhúng và XMP không được chép,
 * vì có thể chứa vị trí chụp hoặc hình cũ chưa có watermark.
 */
internal object ImageMetadata {
    /** Dấu app ghi vào ảnh xuất, để nhận ra ảnh đã gắn watermark khi người dùng chọn nhầm lại. */
    private const val MARKER = "MISA Watermark"

    fun isOwnOutput(stream: InputStream): Boolean = ExifInterface(stream).getAttribute(ExifInterface.TAG_SOFTWARE) == MARKER

    private val KEPT_TAGS = arrayOf(
        ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL,
        ExifInterface.TAG_ARTIST, ExifInterface.TAG_COPYRIGHT, ExifInterface.TAG_IMAGE_DESCRIPTION,
        ExifInterface.TAG_DATETIME, ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME, ExifInterface.TAG_OFFSET_TIME_ORIGINAL, ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME, ExifInterface.TAG_SUBSEC_TIME_ORIGINAL, ExifInterface.TAG_SUBSEC_TIME_DIGITIZED,
        ExifInterface.TAG_EXPOSURE_TIME, ExifInterface.TAG_F_NUMBER, ExifInterface.TAG_EXPOSURE_PROGRAM,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, ExifInterface.TAG_SENSITIVITY_TYPE,
        ExifInterface.TAG_SHUTTER_SPEED_VALUE, ExifInterface.TAG_APERTURE_VALUE, ExifInterface.TAG_BRIGHTNESS_VALUE,
        ExifInterface.TAG_EXPOSURE_BIAS_VALUE, ExifInterface.TAG_MAX_APERTURE_VALUE, ExifInterface.TAG_METERING_MODE,
        ExifInterface.TAG_LIGHT_SOURCE, ExifInterface.TAG_FLASH, ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, ExifInterface.TAG_SENSING_METHOD,
        ExifInterface.TAG_EXPOSURE_MODE, ExifInterface.TAG_WHITE_BALANCE, ExifInterface.TAG_DIGITAL_ZOOM_RATIO,
        ExifInterface.TAG_SCENE_CAPTURE_TYPE, ExifInterface.TAG_CONTRAST, ExifInterface.TAG_SATURATION,
        ExifInterface.TAG_SHARPNESS, ExifInterface.TAG_LENS_MAKE, ExifInterface.TAG_LENS_MODEL,
        ExifInterface.TAG_LENS_SPECIFICATION,
    )

    fun readSource(data: ByteArray): Map<String, String> = try {
        val exif = ExifInterface(data.inputStream())
        KEPT_TAGS.mapNotNull { tag -> exif.getAttribute(tag)?.let { tag to it } }.toMap()
    } catch (_: Exception) {
        emptyMap() // Ảnh không có hoặc hỏng EXIF vẫn xuất được bình thường.
    }

    fun write(file: File, tags: Map<String, String>, size: PixelSize, dpi: Int) {
        val exif = ExifInterface(file)
        for ((tag, value) in tags) exif.setAttribute(tag, value)
        exif.setAttribute(ExifInterface.TAG_SOFTWARE, MARKER)
        exif.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString())
        exif.setAttribute(ExifInterface.TAG_X_RESOLUTION, "$dpi/1")
        exif.setAttribute(ExifInterface.TAG_Y_RESOLUTION, "$dpi/1")
        exif.setAttribute(ExifInterface.TAG_RESOLUTION_UNIT, "2") // inch
        exif.setAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION, size.width.toString())
        exif.setAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION, size.height.toString())
        exif.saveAttributes()
    }
}
