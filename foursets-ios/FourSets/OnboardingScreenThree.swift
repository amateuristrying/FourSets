import SwiftUI

struct OnboardingScreenThree: View {
    @Binding var appearance: AppAppearance
    var isActive = true
    var onContinue: () -> Void
    var onSkip: () -> Void
    var onPrevious: () -> Void = {}
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: 0) {
                OnboardingHeader(appearance: $appearance, onSkip: onSkip)
                    .padding(.horizontal, 24)
                    .padding(.top, 4)
                    .padding(.bottom, 10)

                GeometryReader { content in
                    ScrollView(.vertical) {
                        VStack(alignment: .leading, spacing: 0) {
                            PullUpSceneView(isActive: isActive)
                                .frame(height: artworkHeight(available: content.size.height))
                                .screenReveal(0, active: isActive)
                                .padding(.horizontal, 10)
                                .padding(.bottom, 24)
                            headline(width: geometry.size.width)
                                .padding(.horizontal, 24)
                                .padding(.bottom, 12)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(minHeight: content.size.height, alignment: .top)
                    }
                    .scrollIndicators(.hidden)
                }

                OnboardingFooter(page: 2, isActive: isActive, onContinue: onContinue, onPrevious: onPrevious)
                    .padding(.horizontal, 24)
                    .padding(.top, 8)
                    .padding(.bottom, 8)
            }
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(Brand.background.ignoresSafeArea())
        .foregroundStyle(Brand.ink)
        .accessibilityAction(named: "Previous introduction page", onPrevious)
    }

    private func headline(width: CGFloat) -> some View {
        // Keep the single word “movement” intact at accessibility sizes while
        // still using the user's enlarged type and the scrollable content area.
        let size: CGFloat = dynamicTypeSize.isAccessibilitySize
            ? (width < 360 ? 28 : 36)
            : (width < 360 ? 43 : 54)
        return VStack(alignment: .leading, spacing: -4) {
            Text("Every").screenReveal(1, active: isActive)
            Text("movement").screenReveal(2, active: isActive)
            Text("counts.").font(Brand.headline(size, italic: true)).screenReveal(3, active: isActive)
        }
        .font(Brand.headline(size))
        .tracking(-1.2)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Every movement counts.")
        .accessibilityAddTraits(.isHeader)
        .accessibilityIdentifier("onboarding.headline")
    }

    private func artworkHeight(available: CGFloat) -> CGFloat {
        if dynamicTypeSize.isAccessibilitySize { return 260 }
        return max(230, min(540, available - 195))
    }
}

#Preview("Dark · final introduction") {
    OnboardingScreenThree(appearance: .constant(.dark), onContinue: {}, onSkip: {})
        .preferredColorScheme(.dark)
}

#Preview("Light · final introduction") {
    OnboardingScreenThree(appearance: .constant(.light), onContinue: {}, onSkip: {})
        .preferredColorScheme(.light)
}
