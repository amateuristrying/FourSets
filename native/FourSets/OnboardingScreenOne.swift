import SwiftUI

struct OnboardingScreenOne: View {
    @Binding var appearance: AppAppearance
    var isActive = true
    var onContinue: () -> Void
    var onSkip: () -> Void

    @Environment(\.dynamicTypeSize) private var dynamicTypeSize
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: 0) {
                header
                    .padding(.horizontal, 24)
                    .padding(.top, 4)
                    .padding(.bottom, 10)

                GeometryReader { content in
                    ScrollView(.vertical) {
                        VStack(alignment: .leading, spacing: 0) {
                            RunnerSceneView(isActive: isActive)
                                .frame(height: artworkHeight(available: content.size.height))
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
                            }
                            .padding(.horizontal, 24)
                            .padding(.bottom, 12)
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .frame(minHeight: content.size.height, alignment: .top)
                    }
                    .scrollIndicators(.hidden)
                }

                footer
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

    private var header: some View {
        HStack(spacing: 9) {
            FourSetsWordmark()
                .frame(width: 130, height: 25)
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

    private func headline(width: CGFloat) -> some View {
        let size: CGFloat = width < 360 ? 39 : 44
        return VStack(alignment: .leading, spacing: -4) {
            Text("Every")
            Text("body is a")
            Text("system")
            Text("in motion.").font(Brand.headline(size, italic: true))
        }
        .font(Brand.headline(size))
        .tracking(-1.7)
        .fixedSize(horizontal: false, vertical: true)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Every body is a system in motion.")
        .accessibilityAddTraits(.isHeader)
        .accessibilityIdentifier("onboarding.headline")
    }

    private var footer: some View {
        HStack {
            HStack(spacing: 10) {
                Circle().fill(Brand.ink)
                Circle().fill(Brand.inactive)
                Circle().fill(Brand.inactive)
            }
            .frame(width: 50, height: 10)
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Introduction, page 1 of 3")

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
            .accessibilityLabel("Continue onboarding")
            .accessibilityIdentifier("onboarding.next")
        }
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
