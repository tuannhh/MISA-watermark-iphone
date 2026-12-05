import SwiftUI

/// Màu và chất liệu thương hiệu. Giao diện theo tinh thần Liquid Glass:
/// nền màu loang nhẹ, nội dung đặt trên thẻ kính mờ, nút chính dùng dải màu băng watermark MISA.
enum Brand {
    static let accent = Color(hex: 0x245FDF)
    static let green = Color(hex: 0x0B9F6E)
    static let teal = Color(hex: 0x1E7FD6)

    /// Dải màu của băng watermark MISA: xanh lá → xanh dương.
    static let gradient = LinearGradient(colors: [green, teal, accent], startPoint: .leading, endPoint: .trailing)
    static let diagonalGradient = LinearGradient(colors: [green, teal, accent], startPoint: .topLeading, endPoint: .bottomTrailing)

    /// Nền ô nhỏ nằm bên trong thẻ kính.
    static let tileFill = Color(light: .white.withAlphaComponent(0.62), dark: .white.withAlphaComponent(0.07))
    /// Viền mảnh của ô và ảnh.
    static let hairline = Color(light: UIColor(white: 0.55, alpha: 0.18), dark: .white.withAlphaComponent(0.14))
    /// Bóng đổ nhẹ, ánh xanh ở chế độ sáng.
    static let shadow = Color(light: UIColor(red: 0.11, green: 0.25, blue: 0.66, alpha: 0.10),
                              dark: UIColor(white: 0, alpha: 0.35))
}

extension Color {
    init(hex: UInt32, opacity: Double = 1) {
        self.init(.sRGB, red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255, opacity: opacity)
    }

    /// Màu đổi theo chế độ sáng/tối.
    init(light: UIColor, dark: UIColor) {
        self.init(uiColor: UIColor { $0.userInterfaceStyle == .dark ? dark : light })
    }
}

enum Layout {
    /// Bề ngang tối đa của nội dung màn chính trên màn hình lớn.
    static let readableWidth: CGFloat = 900
    /// Bề ngang tối đa của nút hành động chính trên màn hình lớn.
    static let actionWidth: CGFloat = 560
    /// Bo góc thẻ kính.
    static let cardRadius: CGFloat = 26
}

// MARK: - Nền

/// Nền màu loang nhẹ (xanh dương, xanh ngọc, tím nhạt) để lớp kính phía trên có cái để khúc xạ.
struct AmbientBackground: View {
    @Environment(\.colorScheme) private var scheme

    var body: some View {
        let dark = scheme == .dark
        GeometryReader { proxy in
            let size = proxy.size
            let base = max(size.width, size.height)
            ZStack {
                LinearGradient(colors: dark ? [Color(hex: 0x0B1222), Color(hex: 0x101A30)]
                                            : [Color(hex: 0xF7F9FF), Color(hex: 0xEDF2FD)],
                               startPoint: .top, endPoint: .bottom)
                blob(dark ? Color(hex: 0x2453D6, opacity: 0.45) : Color(hex: 0xC3D5FF),
                     diameter: base * 0.62, x: size.width * 0.05, y: size.height * 0.06)
                blob(dark ? Color(hex: 0x0B9F6E, opacity: 0.30) : Color(hex: 0xC9F1E2),
                     diameter: base * 0.55, x: size.width * 0.98, y: size.height * 0.30)
                blob(dark ? Color(hex: 0x6B4FD8, opacity: 0.30) : Color(hex: 0xE6DEFF),
                     diameter: base * 0.66, x: size.width * 0.20, y: size.height * 0.82)
                blob(dark ? Color(hex: 0x1E7FD6, opacity: 0.25) : Color(hex: 0xD6E9FF),
                     diameter: base * 0.45, x: size.width * 0.92, y: size.height * 0.95)
            }
            .frame(width: size.width, height: size.height)
        }
        .ignoresSafeArea()
        .allowsHitTesting(false)
        .accessibilityHidden(true)
    }

    private func blob(_ color: Color, diameter: CGFloat, x: CGFloat, y: CGFloat) -> some View {
        Circle()
            .fill(color)
            .frame(width: diameter, height: diameter)
            .blur(radius: diameter * 0.22)
            .position(x: x, y: y)
    }
}

// MARK: - Thẻ kính

private struct GlassCard: ViewModifier {
    var cornerRadius: CGFloat
    var padding: CGFloat

    func body(content: Content) -> some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        let padded = content
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
        if #available(iOS 26.0, *) {
            padded
                .glassEffect(.regular, in: shape)
                .shadow(color: Brand.shadow, radius: 20, y: 10)
        } else {
            padded
                .background(.ultraThinMaterial, in: shape)
                .overlay(shape.strokeBorder(GlassEdge.gradient, lineWidth: 1))
                .shadow(color: Brand.shadow, radius: 20, y: 10)
        }
    }
}

/// Viền sáng kiểu mặt kính: sáng ở góc trên trái, mờ dần về góc dưới phải.
enum GlassEdge {
    static let gradient = LinearGradient(colors: [.white.opacity(0.75), .white.opacity(0.12), .white.opacity(0.35)],
                                         startPoint: .topLeading, endPoint: .bottomTrailing)
}

/// Nền hàng trong Form/List: kính mờ để thấy nền màu phía sau.
struct GlassRowBackground: View {
    var body: some View {
        Rectangle().fill(.regularMaterial)
    }
}

// MARK: - Nút chính

/// Nút hình viên thuốc, nền dải màu thương hiệu, có viền sáng như mặt kính.
struct BrandButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.headline)
            .foregroundStyle(isEnabled ? AnyShapeStyle(.white) : AnyShapeStyle(.secondary))
            .frame(maxWidth: .infinity)
            .padding(.vertical, 16)
            .padding(.horizontal, 20)
            .background {
                ZStack {
                    if isEnabled {
                        Capsule().fill(Brand.gradient)
                    } else {
                        // Chưa bấm được: kính mờ đặc, không để chữ phía sau lộ qua.
                        Capsule().fill(.thickMaterial)
                        Capsule().fill(Color.gray.opacity(0.12))
                    }
                    // Vệt sáng nửa trên cho cảm giác bóng kính.
                    Capsule()
                        .fill(LinearGradient(colors: [.white.opacity(0.30), .white.opacity(0)],
                                             startPoint: .top, endPoint: .center))
                        .padding(1.5)
                }
            }
            .overlay(Capsule().strokeBorder(GlassEdge.gradient, lineWidth: 1))
            .shadow(color: isEnabled ? Brand.accent.opacity(0.35) : .clear, radius: 16, y: 8)
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .opacity(configuration.isPressed ? 0.9 : 1)
            .animation(.spring(response: 0.3, dampingFraction: 0.7), value: configuration.isPressed)
    }
}

// MARK: - Tiêu đề bước

/// Tiêu đề một bước trên màn chính: số thứ tự trong vòng tròn màu thương hiệu + tên bước.
struct StepHeader<Trailing: View>: View {
    let number: Int
    let title: String
    var subtitle: String?
    @ViewBuilder var trailing: () -> Trailing
    /// Vòng số to theo cỡ chữ của máy.
    @ScaledMetric(relativeTo: .headline) private var badgeSize: CGFloat = 30

    var body: some View {
        HStack(spacing: 12) {
            Text(verbatim: "\(number)")
                .font(.subheadline.weight(.bold))
                .foregroundStyle(.white)
                .frame(width: badgeSize, height: badgeSize)
                .background(Brand.diagonalGradient, in: Circle())
                .overlay(Circle().strokeBorder(.white.opacity(0.5), lineWidth: 1))
                .shadow(color: Brand.accent.opacity(0.3), radius: 6, y: 3)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 1) {
                Text(title).font(.headline)
                if let subtitle {
                    Text(subtitle).font(.caption).foregroundStyle(.secondary)
                }
            }
            Spacer(minLength: 8)
            trailing()
        }
        .accessibilityElement(children: .contain)
    }
}

extension StepHeader where Trailing == EmptyView {
    init(number: Int, title: String, subtitle: String? = nil) {
        self.init(number: number, title: title, subtitle: subtitle) { EmptyView() }
    }
}

/// Logo MISA ở giữa thanh điều hướng.
struct BrandLogoToolbar: ToolbarContent {
    var body: some ToolbarContent {
        if #available(iOS 26.0, *) {
            ToolbarItem(placement: .principal) { logo }
                .sharedBackgroundVisibility(.hidden)
        } else {
            ToolbarItem(placement: .principal) { logo }
        }
    }

    private var logo: some View {
        Image("MISALogo")
            .resizable()
            .scaledToFit()
            .frame(height: 20)
            .accessibilityLabel("MISA")
    }
}

// MARK: - Tiện ích

extension View {
    /// Tiêu đề nhỏ trên thanh điều hướng.
    func inlineNavigationTitle() -> some View {
        navigationBarTitleDisplayMode(.inline)
    }

    func numberKeyboard() -> some View {
        keyboardType(.numberPad)
    }

    /// Giới hạn bề ngang nội dung và căn giữa, để trên iPad hoặc khi xoay ngang
    /// nội dung không bị kéo giãn hết màn hình. Trên iPhone không có tác dụng.
    func readableWidth(_ maxWidth: CGFloat = Layout.readableWidth) -> some View {
        self
            .frame(maxWidth: maxWidth)
            .frame(maxWidth: .infinity)
    }

    /// Thẻ kính bo góc chứa một khối nội dung.
    func glassCard(cornerRadius: CGFloat = Layout.cardRadius, padding: CGFloat = 16) -> some View {
        modifier(GlassCard(cornerRadius: cornerRadius, padding: padding))
    }

    /// Ô nhỏ bên trong thẻ kính.
    func tile(cornerRadius: CGFloat = 16) -> some View {
        let shape = RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
        return self
            .background(Brand.tileFill, in: shape)
            .overlay(shape.strokeBorder(Brand.hairline, lineWidth: 1))
    }

    /// Form/List trong suốt đặt trên nền màu loang.
    func ambientFormBackground() -> some View {
        self
            .scrollContentBackground(.hidden)
            .background(AmbientBackground())
    }

    /// Thanh nổi ở mép dưới. iOS 26 trở lên: nội dung cuộn phía sau mờ dần dưới thanh.
    @ViewBuilder
    func bottomBar<Bar: View>(@ViewBuilder _ bar: () -> Bar) -> some View {
        if #available(iOS 26.0, *) {
            safeAreaBar(edge: .bottom, spacing: 0, content: bar)
        } else {
            safeAreaInset(edge: .bottom, spacing: 0, content: bar)
        }
    }

    /// Hàng trong Form/List dùng nền kính mờ. Gắn vào Section.
    func glassRows() -> some View {
        listRowBackground(GlassRowBackground())
    }
}
