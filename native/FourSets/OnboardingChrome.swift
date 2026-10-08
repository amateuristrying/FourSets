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
    var page: Int
    var onContinue: () -> Void
    var onPrevious: (() -> Void)? = nil

    var body: some View {
        HStack {
            HStack(spacing: 10) {
                ForEach(0..<3) { index in
                    Circle().fill(index == page ? Brand.ink : Brand.inactive)
                }
            }
            .frame(width: 50, height: 10)
            .frame(minHeight: 44)
            .contentShape(Rectangle())
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Introduction progress")
            .accessibilityValue("Page \(page + 1) of 3")
            .accessibilityAdjustableAction { direction in
                if direction == .decrement { onPrevious?() }
                if direction == .increment { onContinue() }
            }

            Spacer()

            Button(action: onContinue) {
                Image(systemName: "arrow.right")
                    .font(.system(size: 25, weight: .regular))
                    .foregroundStyle(Brand.onInk)
                    .frame(width: 62, height: 62)
                    .background(Brand.ink, in: Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(BrandButtonStyle())
            .accessibilityLabel(page == 2 ? "Finish introduction" : "Continue onboarding")
            .accessibilityIdentifier("onboarding.next")
        }
    }
}
