import Foundation
import ImageIO

/// Dựng siêu dữ liệu cho ảnh xuất từ siêu dữ liệu ảnh gốc.
/// Giữ thông tin chụp (EXIF/TIFF/IPTC), đặt lại hướng = 1 (pixel đã xoay đúng),
/// ghi DPI theo thiết lập, xoá GPS + địa danh nếu bật `stripLocation`.
enum ImageMetadata {
    /// Dấu app ghi vào ảnh xuất, để nhận ra ảnh đã gắn watermark khi người dùng chọn nhầm lại.
    static let marker = "MISA Watermark"

    static let iptcLocationKeys: [CFString] = [
        kCGImagePropertyIPTCCity,
        kCGImagePropertyIPTCSubLocation,
        kCGImagePropertyIPTCProvinceState,
        kCGImagePropertyIPTCCountryPrimaryLocationName,
        kCGImagePropertyIPTCCountryPrimaryLocationCode,
    ]

    static func outputProperties(from source: [CFString: Any], size: PixelSize, options: ExportOptions) -> [CFString: Any] {
        var output: [CFString: Any] = [:]
        let dpi = options.dpi

        if var exif = source[kCGImagePropertyExifDictionary] as? [CFString: Any] {
            exif[kCGImagePropertyExifPixelXDimension] = size.width
            exif[kCGImagePropertyExifPixelYDimension] = size.height
            output[kCGImagePropertyExifDictionary] = exif
        }

        var tiff = (source[kCGImagePropertyTIFFDictionary] as? [CFString: Any]) ?? [:]
        tiff[kCGImagePropertyTIFFOrientation] = 1
        tiff[kCGImagePropertyTIFFSoftware] = marker
        tiff[kCGImagePropertyTIFFXResolution] = dpi
        tiff[kCGImagePropertyTIFFYResolution] = dpi
        tiff[kCGImagePropertyTIFFResolutionUnit] = 2 // inch
        output[kCGImagePropertyTIFFDictionary] = tiff

        if var iptc = source[kCGImagePropertyIPTCDictionary] as? [CFString: Any] {
            if options.stripLocation {
                for key in iptcLocationKeys { iptc.removeValue(forKey: key) }
            }
            if !iptc.isEmpty { output[kCGImagePropertyIPTCDictionary] = iptc }
        }

        if !options.stripLocation, let gps = source[kCGImagePropertyGPSDictionary] {
            output[kCGImagePropertyGPSDictionary] = gps
        }

        output[kCGImagePropertyOrientation] = 1
        output[kCGImagePropertyDPIWidth] = dpi
        output[kCGImagePropertyDPIHeight] = dpi
        if options.format == .jpeg {
            output[kCGImagePropertyJFIFDictionary] = [
                kCGImagePropertyJFIFXDensity: dpi,
                kCGImagePropertyJFIFYDensity: dpi,
                kCGImagePropertyJFIFDensityUnit: 1, // dots per inch
            ] as [CFString: Any]
        }
        output[kCGImageDestinationLossyCompressionQuality] = options.quality
        return output
    }
}
