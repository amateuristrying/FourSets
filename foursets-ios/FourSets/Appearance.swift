import SwiftUI

enum AppAppearance: String, CaseIterable {
    case system, light, dark

    var colorScheme: ColorScheme? {
        switch self {
        case .system: nil
        case .light: .light
        case .dark: .dark
        }
    }

    static func opposite(of scheme: ColorScheme) -> AppAppearance {
        scheme == .dark ? .light : .dark
    }
}

enum Brand {
    static let background = Color("Background")
    static let ink = Color("BrandInk")
    static let secondary = Color("SecondaryInk")
    static let onInk = Color("OnBrandInk")
    static let inactive = Color("InactiveIndicator")
    static let surface = Color("Surface")

    static func headline(_ size: CGFloat, italic: Bool = false) -> Font {
        .custom(italic ? "ArchivoItalic-Black" : "ArchivoRoman-Black", size: size, relativeTo: .largeTitle)
            .weight(.black)
    }
}

struct AppearanceButton: View {
    @Binding var appearance: AppAppearance
    @Environment(\.colorScheme) private var colorScheme
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Button {
            withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.22)) {
                appearance = .opposite(of: colorScheme)
            }
        } label: {
            Image(systemName: colorScheme == .dark ? "sun.max" : "moon")
                .font(.system(size: 25, weight: .regular))
                .contentTransition(.symbolEffect(.replace))
                .frame(width: 44, height: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .foregroundStyle(Brand.ink)
        .accessibilityLabel(colorScheme == .dark ? "Switch to light mode" : "Switch to dark mode")
        .accessibilityHint("Changes the app appearance. Touch and hold to follow your device settings.")
        .accessibilityIdentifier("appearance.toggle")
        .contextMenu {
            Button("Use device appearance", systemImage: "iphone") { appearance = .system }
            Button("Light appearance", systemImage: "sun.max") { appearance = .light }
            Button("Dark appearance", systemImage: "moon") { appearance = .dark }
        }
    }
}

struct BrandButtonStyle: ButtonStyle {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .opacity(configuration.isPressed ? 0.78 : 1)
            .scaleEffect(configuration.isPressed && !reduceMotion ? 0.96 : 1)
            .animation(reduceMotion ? nil : .easeOut(duration: 0.13), value: configuration.isPressed)
    }
}
