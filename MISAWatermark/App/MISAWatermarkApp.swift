import SwiftUI

@main
struct MISAWatermarkApp: App {
    @State private var library = WatermarkLibrary()
    @State private var settings = ExportSettingsStore()

    init() {
        // File tạm còn sót của lần mở app trước.
        ExportFolder.remove()
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environment(library)
                .environment(settings)
                .tint(Brand.accent)
        }
    }
}

struct RootView: View {
    var body: some View {
        TabView {
            ComposeView()
                .tabItem { Label("Chèn watermark", systemImage: "photo.stack") }
            WatermarkLibraryView()
                .tabItem { Label("Mẫu watermark", systemImage: "text.below.photo") }
        }
    }
}
