import SwiftUI

struct OnboardingHeader: View {
    @Binding var appearance: AppAppearance
    var onSkip: () -> Void
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        HStack(spacing: 9) {
            FourSetsWordmark().frame(width: 130, height: 25)
            AppearanceButton(appearance: $appearance)
            Spacer(minLength: 12)
            Button("Skip", action: onSkip)
                .font(.custom("ArchivoRoman-Regular", size: 17, relativeTo: .body))
                .foregroundStyle(colorScheme == .dark ? Brand.ink : Brand.secondary)
                .frame(minWidth: 44, minHeight: 44)
                .buttonStyle(BrandButtonStyle())
                .accessibilityLabel("Skip introduction")
                .accessibilityIdentifier("onboarding.skip")
        }
        .frame(minHeight: 44)
    }
}

struct OnboardingFooter: View {
    static let pageCount = 2
    var page: Int
    var isActive = true
    var onContinue: () -> Void
    var onPrevious: (() -> Void)? = nil
    @State private var grown = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        HStack {
            HStack(spacing: 8) {
                ForEach(0..<Self.pageCount, id: \.self) { index in
                    Capsule().fill(index == page ? Brand.ink : Brand.inactive)
                        .frame(width: index == page && (grown || reduceMotion) ? 22 : 10, height: 10)
                }
            }
            .frame(height: 10)
            .onAppear { grow(isActive) }
            .onChange(of: isActive) { _, active in grow(active) }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Introduction progress")
            .accessibilityValue("Page \(page + 1) of \(Self.pageCount)")
            .accessibilityAdjustableAction { direction in
                if direction == .decrement { onPrevious?() }
                if direction == .increment { onContinue() }
            }

            Spacer()

            Button(action: onContinue) {
                Image(systemName: isLast ? "checkmark" : "arrow.right")
                    .font(.system(size: 25, weight: .regular))
                    .foregroundStyle(Brand.onInk)
                    .frame(width: 62, height: 62)
                    .background(Brand.ink, in: Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(BrandButtonStyle())
            .accessibilityLabel(isLast ? "Finish introduction" : "Continue onboarding")
            .accessibilityIdentifier("onboarding.next")
        }
    }

    private var isLast: Bool { page == Self.pageCount - 1 }

    private func grow(_ active: Bool) {
        withAnimation(reduceMotion ? nil : .spring(response: 0.45, dampingFraction: 0.82).delay(active ? 0.12 : 0)) { grown = active }
    }
}
