import SwiftUI

struct OnboardingScreenOne: View {
    @Binding var appearance: AppAppearance
    var isActive = true
    var onContinue: () -> Void
    var onSkip: () -> Void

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
                            RunnerSceneView(isActive: isActive)
                                .frame(height: artworkHeight(available: content.size.height))
                                .screenReveal(0, active: isActive)
                                .padding(.horizontal, 10)
                                .padding(.bottom, 20)
                                .accessibilityHidden(true)

                            VStack(alignment: .leading, spacing: 18) {
                                headline(width: geometry.size.width)
                                Text("FourSets reads movement the\nway an engineer reads a machine —\nas force, timing and repetition.\nNot as a photograph, not as a feeling.")
                                    .font(.custom("ArchivoRoman-Regular", size: 15, relativeTo: .body))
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

                OnboardingFooter(page: 0, isActive: isActive, onContinue: onContinue)
                    .padding(.horizontal, 24)
                    .padding(.top, 8)
                    .padding(.bottom, 8)
            }
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(Brand.background.ignoresSafeArea())
        .foregroundStyle(Brand.ink)
    }

    private func headline(width: CGFloat) -> some View {
        let size: CGFloat = width < 360 ? 39 : 44
        return VStack(alignment: .leading, spacing: -4) {
            Text("Every").screenReveal(1, active: isActive)
            Text("body is a").screenReveal(2, active: isActive)
            Text("system").screenReveal(3, active: isActive)
            Text("in motion.").font(Brand.headline(size, italic: true)).screenReveal(4, active: isActive)
        }
        .font(Brand.headline(size))
        .tracking(-1.7)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Every body is a system in motion.")
        .accessibilityAddTraits(.isHeader)
        .accessibilityIdentifier("onboarding.headline")
    }

    private func artworkHeight(available: CGFloat) -> CGFloat {
        if dynamicTypeSize.isAccessibilitySize { return 190 }
        // Leave room for the four-line headline and supporting copy. Small
        // devices scroll the content while Skip and Next remain in safe areas.
        return max(190, min(430, available - 295))
    }
}

#Preview("Dark · screen 1") {
    OnboardingScreenOne(appearance: .constant(.dark), onContinue: {}, onSkip: {})
        .preferredColorScheme(.dark)
}

#Preview("Light · screen 1") {
    OnboardingScreenOne(appearance: .constant(.light), onContinue: {}, onSkip: {})
        .preferredColorScheme(.light)
}

#Preview("Accessible type") {
    OnboardingScreenOne(appearance: .constant(.dark), onContinue: {}, onSkip: {})
        .preferredColorScheme(.dark)
        .environment(\.dynamicTypeSize, .accessibility3)
}
