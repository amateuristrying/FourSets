import SwiftUI

@main
struct FourSetsApp: App {
    init() {
        // Decode the sculpt and derive its surface definition in the background, so Home
        // never waits on it. Static lets are initialised once and thread-safely.
        Task.detached(priority: .userInitiated) { _ = BodyShading.shared }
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
    @AppStorage("foursets.appearance") private var appearance = AppAppearance.light
    @AppStorage("foursets.introduction.completed") private var introductionCompleted = false
    @StateObject private var profiles = ProfileStore()
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    /// Home opens once the introduction has been seen and setup is complete.
    private var ready: Bool { introductionCompleted && profiles.profile.completed }

    var body: some View {
        Group {
            if ready {
                HomeScreen(appearance: $appearance, profiles: profiles) {
                    introductionCompleted = false
                }
                .transition(.asymmetric(
                    insertion: .opacity.combined(with: .scale(scale: 0.96)).animation(.easeOut(duration: 0.6).delay(0.12)),
                    removal: .opacity.combined(with: .scale(scale: 1.03)).animation(.easeIn(duration: 0.26))
                ))
            } else {
                OnboardingFlowView(appearance: $appearance, profiles: profiles, startsAtIntro: !introductionCompleted)
                    .transition(.asymmetric(
                        insertion: .opacity.combined(with: .scale(scale: 0.96)).animation(.easeOut(duration: 0.6).delay(0.12)),
                        removal: .opacity.combined(with: .scale(scale: 1.03)).animation(.easeIn(duration: 0.26))
                    ))
            }
        }
        // Onboarding ↔ Home is a slow dissolve with a slight zoom, never a cut.
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.5), value: ready)
        .tint(Brand.ink)
        .preferredColorScheme(appearance.colorScheme)
    }
}
