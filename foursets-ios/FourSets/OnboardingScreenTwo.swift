import SwiftUI

struct OnboardingScreenTwo: View {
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
                            CheetahSceneView(isActive: isActive)
                                .frame(height: artworkHeight(available: content.size.height))
                                .screenReveal(0, active: isActive)
                                .padding(.horizontal, 10)
                                .padding(.bottom, 28)

                            VStack(alignment: .leading, spacing: 18) {
                                headline(width: geometry.size.width)
                                Text("FourSets turns your movement data\ninto insights — so you can run farther,\nget stronger, and stay consistent.\nNot as a number, but as progress.")
                                    .font(.custom("ArchivoRoman-Regular", size: 17, relativeTo: .body))
                                    .lineSpacing(3)
                                    .foregroundStyle(Brand.secondary)
                                    .fixedSize(horizontal: false, vertical: true)
                                    .screenReveal(5, active: isActive)
                            }
                            .padding(.horizontal, 24)
                            .padding(.bottom, 12)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(minHeight: content.size.height, alignment: .top)
                    }
                    .scrollIndicators(.hidden)
                }

                OnboardingFooter(page: 1, isActive: isActive, onContinue: onContinue, onPrevious: onPrevious)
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
        let size: CGFloat = width < 360 ? 43 : 54
        return VStack(alignment: .leading, spacing: -4) {
            Text("Build a").screenReveal(1, active: isActive)
            Text("stronger you").screenReveal(2, active: isActive)
            Text("in motion.").font(Brand.headline(size, italic: true)).screenReveal(3, active: isActive)
        }
        .font(Brand.headline(size))
        .tracking(-1.2)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Build a stronger you in motion.")
        .accessibilityAddTraits(.isHeader)
        .accessibilityIdentifier("onboarding.headline")
    }

    private func artworkHeight(available: CGFloat) -> CGFloat {
        if dynamicTypeSize.isAccessibilitySize { return 190 }
        return max(190, min(460, available - 300))
    }
}

#Preview("Dark · screen 2") {
    OnboardingScreenTwo(appearance: .constant(.dark), onContinue: {}, onSkip: {})
        .preferredColorScheme(.dark)
}

#Preview("Light · screen 2") {
    OnboardingScreenTwo(appearance: .constant(.light), onContinue: {}, onSkip: {})
        .preferredColorScheme(.light)
}
