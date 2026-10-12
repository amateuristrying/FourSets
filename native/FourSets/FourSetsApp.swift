import SwiftUI

@main
struct FourSetsApp: App {
    init() {
        #if DEBUG
        if ProcessInfo.processInfo.arguments.contains("-reset-introduction") {
            UserDefaults.standard.removeObject(forKey: "foursets.introduction.completed")
        }
        #endif
    }

    var body: some Scene {
        WindowGroup { OnboardingRootView() }
    }
}

struct OnboardingRootView: View {
    @AppStorage("foursets.appearance") private var appearance = AppAppearance.system
    @AppStorage("foursets.introduction.completed") private var introductionCompleted = false
    @State private var page = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        Group {
            if introductionCompleted {
                HomeScreen(appearance: $appearance) {
                    page = 0
                    introductionCompleted = false
                }
            } else {
                TabView(selection: $page) {
                    OnboardingScreenOne(
                        appearance: $appearance,
                        isActive: page == 0 && !introductionCompleted,
                        onContinue: { selectPage(1) },
                        onSkip: { introductionCompleted = true }
                    )
                    .tag(0)
                    OnboardingScreenTwo(
                        appearance: $appearance,
                        isActive: page == 1 && !introductionCompleted,
                        onContinue: { selectPage(2) },
                        onSkip: { introductionCompleted = true },
                        onPrevious: { selectPage(0) }
                    )
                    .tag(1)
                    OnboardingScreenThree(
                        appearance: $appearance,
                        isActive: page == 2 && !introductionCompleted,
                        onContinue: { introductionCompleted = true },
                        onSkip: { introductionCompleted = true },
                        onPrevious: { selectPage(1) }
                    )
                    .tag(2)
                }
                .tabViewStyle(.page(indexDisplayMode: .never))
                .background(Brand.background.ignoresSafeArea())
            }
        }
        .tint(Brand.ink)
        .preferredColorScheme(appearance.colorScheme)
    }

    private func selectPage(_ index: Int) {
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) { page = index }
    }
}
