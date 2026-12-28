package vn.com.misa.watermark.core

import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Đọc/sửa các đoạn (segment) đầu file JPEG ở mức byte. Android không có API cho JFIF density và IPTC,
 * nên phần này tự xử lý. Mọi hàm đều chịu được file cụt hoặc hỏng: khi nghi ngờ thì trả về nguyên bản.
 */
object JpegSegments {
    private const val APP0 = 0xE0
    private const val APP1 = 0xE1
    private const val APP13 = 0xED
    private const val SOS = 0xDA
    private const val MAX_PAYLOAD = 65_533
    private val JFIF = "JFIF\u0000".toByteArray(Charsets.ISO_8859_1)
    private val PHOTOSHOP = "Photoshop 3.0\u0000".toByteArray(Charsets.ISO_8859_1)
    private val RESOURCE = "8BIM".toByteArray(Charsets.ISO_8859_1)
    private const val IPTC_RESOURCE_ID = 0x0404

    /** IPTC record 2: City, SubLocation, ProvinceState, CountryCode, CountryName. */
    private val LOCATION_DATASETS = setOf(90, 92, 95, 100, 101)

    /** `start` trỏ vào byte 0xFF, `payload` là phần sau 2 byte độ dài, `end` là hết đoạn. */
    private class Segment(val marker: Int, val start: Int, val payload: Int, val end: Int)

    private fun ByteArray.u8(i: Int) = this[i].toInt() and 0xFF
    private fun ByteArray.u16(i: Int) = (u8(i) shl 8) or u8(i + 1)
    private fun ByteArray.hasAt(i: Int, prefix: ByteArray) =
        i >= 0 && i + prefix.size <= size && prefix.indices.all { this[i + it] == prefix[it] }

    fun isJpeg(data: ByteArray) = data.size > 4 && data.u8(0) == 0xFF && data.u8(1) == 0xD8

    /** Phần đầu file (các đoạn trước dữ liệu ảnh nén), đủ cho [finish]. Không đọc cả file vào bộ nhớ. */
    private fun readHeader(input: InputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val data = DataInputStream(input)
        out.write(ByteArray(2).also(data::readFully))
        while (true) {
            val marker = data.readUnsignedShort()
            val isSegment = marker shr 8 == 0xFF && marker and 0xFF != SOS && marker and 0xFF != 0xFF
            // Trả lại 2 byte vừa đọc: chúng thuộc phần thân, sẽ được chép nguyên từ file.
            if (!isSegment) return out.toByteArray()
            val length = data.readUnsignedShort()
            if (length < 2) throw IOException("JPEG")
            out.write(marker shr 8); out.write(marker)
            out.write(length shr 8); out.write(length)
            out.write(ByteArray(length - 2).also(data::readFully))
        }
    }

    /** Như [finish] nhưng làm trên file, chép phần thân bằng luồng để không giữ nhiều bản sao của ảnh lớn. */
    fun finish(file: File, dpi: Int, iptc: ByteArray?) {
        val header = file.inputStream().buffered().use(::readHeader)
        val temp = File(file.path + ".tmp")
        try {
            temp.outputStream().use { out ->
                out.write(finish(header, dpi, iptc))
                file.inputStream().use { input ->
                    input.channel.position(header.size.toLong())
                    input.copyTo(out, 256 * 1024)
                }
            }
            if (!temp.renameTo(file)) throw IOException("rename")
        } finally {
            temp.delete()
        }
    }

    private fun headerSegments(data: ByteArray): List<Segment> {
        if (!isJpeg(data)) return emptyList()
        val result = mutableListOf<Segment>()
        var i = 2
        while (i + 4 <= data.size && data.u8(i) == 0xFF) {
            val marker = data.u8(i + 1)
            if (marker == 0xFF) { i++; continue }
            if (marker == SOS) break
            val end = i + 2 + data.u16(i + 2)
            if (end > data.size || end < i + 4) break
            result += Segment(marker, i, i + 4, end)
            i = end
        }
        return result
    }

    /** Các bản ghi IPTC của ảnh gốc, đã bỏ các trường địa danh. `null` nếu không có. */
    fun iptcWithoutLocation(data: ByteArray): ByteArray? {
        val raw = ByteArrayOutputStream()
        for (s in headerSegments(data)) {
            if (s.marker == APP13 && data.hasAt(s.payload, PHOTOSHOP)) {
                raw.write(data, s.payload + PHOTOSHOP.size, s.end - s.payload - PHOTOSHOP.size)
            }
        }
        val iptc = findIptc(raw.toByteArray()) ?: return null
        return stripLocation(iptc).takeIf { it.isNotEmpty() }
    }

    private fun findIptc(res: ByteArray): ByteArray? {
        var i = 0
        while (i + 12 <= res.size && res.hasAt(i, RESOURCE)) {
            val id = res.u16(i + 4)
            val nameLength = res.u8(i + 6) + 1
            val sizeAt = i + 6 + nameLength + (nameLength and 1)
            if (sizeAt + 4 > res.size) return null
            val size = (res.u16(sizeAt).toLong() shl 16) or res.u16(sizeAt + 2).toLong()
            val start = sizeAt + 4
            if (size > res.size - start) return null
            val end = start + size.toInt()
            if (id == IPTC_RESOURCE_ID) return res.copyOfRange(start, end)
            i = end + (size.toInt() and 1)
        }
        return null
    }

    private fun stripLocation(iptc: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()
        var i = 0
        while (i + 5 <= iptc.size && iptc.u8(i) == 0x1C) {
            val length = iptc.u16(i + 3)
            // Bit cao bật = độ dài mở rộng (>32 KB): hiếm, dừng tại đây cho an toàn.
            if (length and 0x8000 != 0) break
            val end = i + 5 + length
            if (end > iptc.size) break
            val isLocation = iptc.u8(i + 1) == 2 && iptc.u8(i + 2) in LOCATION_DATASETS
            if (!isLocation) out.write(iptc, i, end - i)
            i = end
        }
        return out.toByteArray()
    }

    /** Ghi DPI vào JFIF và chèn lại IPTC (nếu có). [jpeg] là file app vừa mã hoá. */
    fun finish(jpeg: ByteArray, dpi: Int, iptc: ByteArray?): ByteArray {
        val segments = headerSegments(jpeg)
        if (segments.isEmpty()) return jpeg
        val out = ByteArrayOutputStream(jpeg.size + 64 + (iptc?.size ?: 0))
        out.write(jpeg, 0, 2)
        // JFIF 1.01, đơn vị 1 = điểm trên inch. Phải đứng đầu tiên theo chuẩn JFIF.
        out.write(segmentBytes(APP0, JFIF + byteArrayOf(1, 1, 1, (dpi shr 8).toByte(), dpi.toByte(), (dpi shr 8).toByte(), dpi.toByte(), 0, 0)))
        var iptcPending = iptc?.let(::photoshopPayload)?.takeIf { it.size <= MAX_PAYLOAD }
        var tail = 2
        for (s in segments) {
            val isJfif = s.marker == APP0 && jpeg.hasAt(s.payload, JFIF)
            if (iptcPending != null && s.marker != APP0 && s.marker != APP1) {
                out.write(segmentBytes(APP13, iptcPending))
                iptcPending = null
            }
            if (!isJfif) out.write(jpeg, s.start, s.end - s.start)
            tail = s.end
        }
        out.write(jpeg, tail, jpeg.size - tail)
        return out.toByteArray()
    }

    private fun photoshopPayload(iptc: ByteArray): ByteArray {
        val size = iptc.size
        val header = byteArrayOf(
            (IPTC_RESOURCE_ID shr 8).toByte(), IPTC_RESOURCE_ID.toByte(), 0, 0,
            (size shr 24).toByte(), (size shr 16).toByte(), (size shr 8).toByte(), size.toByte(),
        )
        return PHOTOSHOP + RESOURCE + header + iptc + ByteArray(size and 1)
    }

    private fun segmentBytes(marker: Int, payload: ByteArray): ByteArray {
        val length = payload.size + 2
        return byteArrayOf(0xFF.toByte(), marker.toByte(), (length shr 8).toByte(), length.toByte()) + payload
    }
}
