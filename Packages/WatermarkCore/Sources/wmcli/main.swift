// wmcli — chạy lõi WatermarkCore trên macOS để kiểm tra bằng ảnh thật, không cần iPhone.
// Ví dụ:
//   swift run wmcli -w watermark.png --width 2048 --dpi 300 -o out anh1.jpg anh2.heic
import Foundation
import WatermarkCore

func fail(_ message: String) -> Never {
    FileHandle.standardError.write(Data((message + "\n").utf8))
    exit(1)
}

let usage = """
dùng: wmcli -w <watermark.png> [-p <watermark-doc.png>] [--width N] [--upscale] [--dpi N]
            [--format jpeg|heic] [--quality 0.5-1] [--top] [--margin %] [--opacity 0.1-1]
            [--keep-gps] -o <thư mục ra> <ảnh>...
"""

var args = Array(CommandLine.arguments.dropFirst())
var watermarkPath: String?
var portraitPath: String?
var outDir: String?
var inputs: [String] = []
var options = ExportOptions.default
var layout = WatermarkLayout()

func next(_ flag: String) -> String {
    guard !args.isEmpty else { fail("thiếu giá trị cho \(flag)\n\(usage)") }
    return args.removeFirst()
}

func nextInt(_ flag: String) -> Int {
    guard let value = Int(next(flag)) else { fail("\(flag) phải là số nguyên") }
    return value
}

func nextDouble(_ flag: String) -> Double {
    guard let value = Double(next(flag)) else { fail("\(flag) phải là số") }
    return value
}

while !args.isEmpty {
    let arg = args.removeFirst()
    switch arg {
    case "-w": watermarkPath = next(arg)
    case "-p": portraitPath = next(arg)
    case "-o": outDir = next(arg)
    case "--width": options.targetWidth = nextInt(arg)
    case "--upscale": options.allowUpscale = true
    case "--dpi": options.dpi = nextInt(arg)
    case "--format": guard let format = OutputFormat(rawValue: next(arg)) else { fail("--format: jpeg hoặc heic") }
        options.format = format
    case "--quality": options.quality = nextDouble(arg)
    case "--top": layout.position = .top
    case "--margin": layout.marginPercent = nextDouble(arg)
    case "--opacity": layout.opacity = nextDouble(arg)
    case "--keep-gps": options.stripLocation = false
    case "-h", "--help": print(usage); exit(0)
    default: inputs.append(arg)
    }
}

guard let watermarkPath, let outDir, !inputs.isEmpty else { fail(usage) }

do {
    let landscape = try WatermarkImageLoader.load(data: Data(contentsOf: URL(fileURLWithPath: watermarkPath)))
    let portrait = try portraitPath.map { try WatermarkImageLoader.load(data: Data(contentsOf: URL(fileURLWithPath: $0))) }
    let spec = WatermarkSpec(landscape: landscape, portrait: portrait, layout: layout)
    let outURL = URL(fileURLWithPath: outDir, isDirectory: true)
    try FileManager.default.createDirectory(at: outURL, withIntermediateDirectories: true)

    for path in inputs {
        let started = Date()
        let input = URL(fileURLWithPath: path)
        do {
            let data = try WatermarkRenderer.export(sourceData: Data(contentsOf: input), watermark: spec, options: options)
            let output = outURL.appendingPathComponent(input.deletingPathExtension().lastPathComponent + "_wm." + options.format.fileExtension)
            try data.write(to: output, options: .atomic)
            let ms = Int(Date().timeIntervalSince(started) * 1000)
            print("OK  \(input.lastPathComponent) → \(output.lastPathComponent) (\(data.count / 1024) KB, \(ms) ms)")
        } catch {
            print("LỖI \(input.lastPathComponent): \(error.localizedDescription)")
        }
    }
} catch {
    fail("Không nạp được watermark: \(error.localizedDescription)")
}
