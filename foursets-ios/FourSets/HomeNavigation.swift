import SwiftUI

enum HomeSection: Int, CaseIterable, Identifiable {
    case home, timeline, dashboard, nutrition, socials
    var id: Int { rawValue }
    var title: String { ["Home", "Timeline", "Dashboard", "Nutrition", "Socials"][rawValue] }
    var symbol: String { ["house", "clock", "chart.xyaxis.line", "leaf", "person.2"][rawValue] }
    var subtitle: String {
        ["Your body. Your potential.", "Your movement, over time.", "A clearer view of your progress.",
         "Fuel for every movement.", "Stronger, together."][rawValue]
    }
}

/// A touch-first interpretation of the supplied line-sidebar interaction.
/// One continuous drag selects rows; buttons and VoiceOver work without dragging.
struct HomeLineSidebar: View {
    @Binding var selection: HomeSection
    var compact = false
    @State private var fingerY: CGFloat?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    static let rowHeight: CGFloat = 48

    static func section(at y: CGFloat) -> HomeSection {
        let index = max(0, min(HomeSection.allCases.count - 1, Int(floor(y / rowHeight))))
        return HomeSection(rawValue: index) ?? .home
    }

    private func influence(_ section: HomeSection) -> Double {
        if selection == section { return 1 }
        guard let fingerY else { return 0 }
        let distance = abs(fingerY - (CGFloat(section.rawValue) + 0.5) * Self.rowHeight)
        let p = Double(max(0, 1 - distance / 90))
        return p * p * (3 - 2 * p)
    }

    var body: some View {
        VStack(spacing: 0) {
            ForEach(HomeSection.allCases) { section in
                let effect = influence(section)
                Button { selection = section } label: {
                    HStack(spacing: 6) {
                        Text(compact && fingerY == nil ? String(format: "%02d", section.rawValue + 1) : section.title)
                            .font(.system(size: 11, weight: selection == section ? .semibold : .regular))
                            .fixedSize(horizontal: true, vertical: false)
                            .foregroundStyle(selection == section ? Brand.ink : Brand.secondary)
                            .offset(x: -effect * 4)
                        Rectangle()
                            .fill(Brand.ink.opacity(0.25 + effect * 0.75))
                            .frame(width: compact ? 6 + effect * 7 : 12 + effect * 16, height: selection == section ? 2 : 1)
                    }
                    .frame(maxWidth: .infinity, minHeight: Self.rowHeight, alignment: .trailing)
                    .contentShape(Rectangle())
                    .overlay(alignment: .bottomTrailing) {
                        if section != .socials {
                            Rectangle().fill(Brand.ink.opacity(0.18))
                                .frame(width: 7 + effect * 4, height: 1)
                        }
                    }
                }
                .buttonStyle(.plain)
                .accessibilityLabel(section.title)
                .accessibilityIdentifier("nav.\(section.title.lowercased())")
                .accessibilityAddTraits(selection == section ? [.isSelected] : [])
                .accessibilityHint("Switches to \(section.title). You can also slide along the right edge.")
            }
        }
        .frame(width: compact ? 44 : 104)
        .contentShape(Rectangle())
        .simultaneousGesture(DragGesture(minimumDistance: 4)
            .onChanged { value in
                fingerY = value.location.y
                selection = Self.section(at: value.location.y)
            }
            .onEnded { _ in fingerY = nil })
        .onContinuousHover { phase in
            switch phase {
            case .active(let location): fingerY = location.y
            case .ended: fingerY = nil
            }
        }
        .animation(reduceMotion ? nil : .easeOut(duration: 0.12), value: selection)
        .animation(reduceMotion ? nil : .easeOut(duration: 0.1), value: fingerY)
        .sensoryFeedback(.selection, trigger: selection)
        .accessibilityElement(children: .contain)
        .accessibilityLabel("Main navigation")
        .accessibilityIdentifier("home.navigation")
    }
}
