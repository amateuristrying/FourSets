import SwiftUI

/// Each newly mounted screen/card reveals once. Cancellation prevents delayed
/// work from a screen that was scrubbed past; Reduce Motion shows it immediately.
private struct ScreenReveal: ViewModifier {
    let order: Int
    let active: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = false
    func body(content: Content) -> some View {
        content
            .opacity(shown || reduceMotion ? 1 : 0)
            .offset(y: shown || reduceMotion ? 0 : 16)
            .task(id: active) {
                guard !shown, active else { return }
                guard !reduceMotion else { shown = true; return }
                do { try await Task.sleep(for: .milliseconds(min(order, 7) * 55 + 40)) } catch { return }
                withAnimation(Motion.reveal) { shown = true }
            }
    }
}

/// One motion language shared with Android: soft fades, short travel, no hard cuts.
enum Motion {
    static let reveal = Animation.spring(response: 0.52, dampingFraction: 0.88)
    /// Section and step changes: the old content dissolves quickly, the new one settles in.
    static let fadeThrough = AnyTransition.asymmetric(
        insertion: .opacity.combined(with: .scale(scale: 0.985)).animation(.easeOut(duration: 0.34).delay(0.07)),
        removal: .opacity.animation(.easeIn(duration: 0.16))
    )
    /// Step-by-step flows inside sheets drift slightly in the direction of travel.
    static func fadeSlide(forward: Bool) -> AnyTransition {
        .asymmetric(
            insertion: .opacity.combined(with: .offset(x: forward ? 28 : -28)).animation(.easeOut(duration: 0.34).delay(0.06)),
            removal: .opacity.combined(with: .offset(x: forward ? -14 : 14)).animation(.easeIn(duration: 0.16))
        )
    }
}

extension View {
    /// Fades and rises into place once, staggered by `order`. With `active: false`
    /// the reveal waits (used by introduction pages until they become current).
    func screenReveal(_ order: Int = 0, active: Bool = true) -> some View {
        modifier(ScreenReveal(order: order, active: active))
    }
    func journalCard() -> some View {
        padding(18).frame(maxWidth: .infinity, alignment: .leading)
            .background(Brand.surface, in: RoundedRectangle(cornerRadius: 24, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(Brand.ink.opacity(0.07), lineWidth: 0.7))
    }
}

struct SectionHeading: View {
    let section: HomeSection
    let eyebrow: String
    let message: String
    var body: some View {
        VStack(alignment: .leading, spacing: 9) {
            Text(eyebrow.uppercased()).font(.system(.caption2, design: .monospaced)).tracking(2)
                .foregroundStyle(Brand.secondary).screenReveal()
            Text(section.title).font(Brand.headline(36)).accessibilityAddTraits(.isHeader)
                .accessibilityIdentifier("section.title").screenReveal(1)
            Text(message).font(.subheadline).foregroundStyle(Brand.secondary).fixedSize(horizontal: false, vertical: true)
                .screenReveal(2)
        }.padding(.top, 24).padding(.bottom, 10)
    }
}

struct SectionPage<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        ScrollView {
            LazyVStack(alignment: .leading, spacing: 18) { content }
                .padding(.leading, 24).padding(.trailing, 52).padding(.bottom, 32)
        }
        .scrollIndicators(.hidden)
        .scrollDismissesKeyboard(.interactively)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

struct SmallLabel: View {
    let title: String
    var body: some View {
        Text(title.uppercased()).font(.system(.caption2, design: .monospaced)).tracking(1.6)
            .foregroundStyle(Brand.secondary).accessibilityAddTraits(.isHeader)
    }
}
struct MetricValue: View {
    let value: String
    let title: String
    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(value).font(.system(.title, design: .rounded, weight: .semibold)).monospacedDigit()
                .contentTransition(.numericText())
            Text(title).font(.caption).foregroundStyle(Brand.secondary)
        }.frame(maxWidth: .infinity, alignment: .leading)
    }
}
struct JournalEmpty: View {
    let symbol: String
    let title: String
    let detail: String
    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Image(systemName: symbol).font(.system(size: 27, weight: .light)).padding(.bottom, 4)
            Text(title).font(.headline)
            Text(detail).font(.subheadline).foregroundStyle(Brand.secondary)
        }.journalCard()
    }
}
struct StoreError: View {
    let message: String?
    var body: some View {
        if let message { Label(message, systemImage: "exclamationmark.circle").font(.footnote).foregroundStyle(.red) }
    }
}
