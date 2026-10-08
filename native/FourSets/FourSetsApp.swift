import SwiftUI

@main
struct FourSetsApp: App {
    var body: some Scene {
        WindowGroup { OnboardingRootView() }
    }
}

struct OnboardingRootView: View {
    @AppStorage("foursets.appearance") private var appearance = AppAppearance.system
    @State private var showingProfile = false
    @State private var page = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        NavigationStack {
            TabView(selection: $page) {
                OnboardingScreenOne(
                    appearance: $appearance,
                    isActive: page == 0 && !showingProfile,
                    onContinue: { selectPage(1) },
                    onSkip: { showingProfile = true }
                )
                .tag(0)
                OnboardingScreenTwo(
                    appearance: $appearance,
                    isActive: page == 1 && !showingProfile,
                    onContinue: { selectPage(2) },
                    onSkip: { showingProfile = true },
                    onPrevious: { selectPage(0) }
                )
                .tag(1)
                OnboardingScreenThree(
                    appearance: $appearance,
                    isActive: page == 2 && !showingProfile,
                    onContinue: { showingProfile = true },
                    onSkip: { showingProfile = true },
                    onPrevious: { selectPage(1) }
                )
                .tag(2)
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            .background(Brand.background.ignoresSafeArea())
            .navigationDestination(isPresented: $showingProfile) {
                ProfileEntryView(appearance: $appearance)
            }
            .toolbar(.hidden, for: .navigationBar)
        }
        .tint(Brand.ink)
        .preferredColorScheme(appearance.colorScheme)
    }

    private func selectPage(_ index: Int) {
        withAnimation(reduceMotion ? nil : .easeInOut(duration: 0.3)) { page = index }
    }
}

/// A small native handoff for Next and Skip. Later onboarding screens can take
/// over these callbacks without coupling their state to the animated intro.
private struct ProfileEntryView: View {
    @Binding var appearance: AppAppearance
    @AppStorage("foursets.profile.preferredName") private var name = ""
    @Environment(\.dismiss) private var dismiss
    @FocusState private var nameFocused: Bool

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 28) {
                HStack(spacing: 10) {
                    FourSetsWordmark().frame(width: 130, height: 24)
                    AppearanceButton(appearance: $appearance)
                    Spacer()
                }
                .padding(.top, 20)

                Text("Let’s start\nwith you.")
                    .font(Brand.headline(42))
                    .tracking(-1.6)
                    .padding(.top, 28)
                    .accessibilityAddTraits(.isHeader)

                Text("What would you like us to call you?")
                    .font(.body)
                    .foregroundStyle(Brand.secondary)

                VStack(alignment: .leading, spacing: 10) {
                    Text("Your name").font(.subheadline.weight(.semibold))
                    TextField("Preferred name", text: $name)
                        .textContentType(.givenName)
                        .textInputAutocapitalization(.words)
                        .autocorrectionDisabled()
                        .submitLabel(.done)
                        .focused($nameFocused)
                        .onSubmit { nameFocused = false }
                        .padding(18)
                        .background(Brand.surface, in: RoundedRectangle(cornerRadius: 14))
                        .accessibilityIdentifier("profile.name")
                }

                Text("Your name is saved on this device.")
                    .font(.footnote)
                    .foregroundStyle(Brand.secondary)

                Button("Back to introduction", systemImage: "arrow.left") { dismiss() }
                    .font(.body.weight(.semibold))
                    .padding(.vertical, 12)
            }
            .padding(.horizontal, 24)
            .frame(maxWidth: 560, alignment: .leading)
            .frame(maxWidth: .infinity)
        }
        .background(Brand.background.ignoresSafeArea())
        .foregroundStyle(Brand.ink)
        .navigationTitle("Your starting point")
        .navigationBarTitleDisplayMode(.inline)
        .toolbar(.visible, for: .navigationBar)
        .toolbarBackground(Brand.background, for: .navigationBar)
    }
}
