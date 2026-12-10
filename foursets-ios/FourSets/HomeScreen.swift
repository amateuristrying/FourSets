import SwiftUI

enum HomeAction: String, Identifiable, CaseIterable {
    case register, schedule, learn
    var id: String { rawValue }
    var title: String {
        switch self {
        case .register: "Register a workout"
        case .schedule: "Schedule a workout"
        case .learn: "Learn"
        }
    }
    var caption: String {
        switch self {
        case .register: "Register\na workout"
        case .schedule: "Schedule\na workout"
        case .learn: "Learn"
        }
    }
    var symbol: String {
        switch self {
        case .register: "plus"
        case .schedule: "calendar.badge.plus"
        case .learn: "book.closed"
        }
    }
}

struct HomeScreen: View {
    @Binding var appearance: AppAppearance
    var onReplayIntroduction: () -> Void = {}
    @State private var section: HomeSection = .home
    @AppStorage("foursets.body.activity") private var showsActivity = false
    @State private var showingAccount = false
    @State private var action: HomeAction?
    @StateObject private var workouts = WorkoutStore()
    @StateObject private var personal = PersonalStore()
    @StateObject private var health = HealthDataStore()
    @StateObject private var profiles: ProfileStore
    @State private var selectedMuscle: MuscleRegion?
    @State private var surfaceSelection: MuscleSelection?
    @State private var bodyFrame: CGRect = .zero
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    init(appearance: Binding<AppAppearance>, initialSection: HomeSection = .home,
         workouts: WorkoutStore? = nil, personal: PersonalStore? = nil, profiles: ProfileStore? = nil,
         onReplayIntroduction: @escaping () -> Void = {}) {
        _appearance = appearance
        _section = State(initialValue: initialSection)
        _workouts = StateObject(wrappedValue: workouts ?? WorkoutStore())
        _personal = StateObject(wrappedValue: personal ?? PersonalStore())
        _profiles = StateObject(wrappedValue: profiles ?? ProfileStore())
        self.onReplayIntroduction = onReplayIntroduction
    }

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: 0) {
                header.padding(.horizontal, 24).padding(.top, 4)
                    .accessibilityHidden(selectedMuscle != nil)
                ZStack(alignment: .topTrailing) {
                    Group {
                        switch section {
                        case .home: homeFigure
                        case .timeline: TimelineScreen(workouts: workouts, personal: personal, profiles: profiles)
                        case .dashboard: DashboardScreen(workouts: workouts, health: health)
                        case .nutrition: NutritionScreen(store: personal)
                        case .socials: SocialsScreen(workouts: workouts)
                        }
                    }
                    .id(section)
                    .transition(Motion.fadeThrough)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                    HomeLineSidebar(selection: $section, compact: section != .home)
                        .padding(.trailing, section == .home ? 10 : 0)
                        .padding(.top, max(90, geometry.size.height * 0.43 - 120))
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .clipped()
                .accessibilityHidden(selectedMuscle != nil)

                if section == .home {
                    actions
                        .padding(.horizontal, geometry.size.width < 360 ? 16 : 24)
                        .padding(.top, 12).padding(.bottom, 10)
                        .accessibilityHidden(selectedMuscle != nil)
                        .transition(.opacity.combined(with: .move(edge: .bottom)))
                }
            }
            .frame(maxWidth: 600)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .allowsHitTesting(selectedMuscle == nil)
            .accessibilityHidden(selectedMuscle != nil)
            .overlay {
                if let selectedMuscle {
                    MuscleCallout(muscle: selectedMuscle, anchor: selectionAnchor, store: workouts) {
                        withAnimation(reduceMotion ? nil : .easeOut(duration: 0.2)) {
                            self.selectedMuscle = nil
                            surfaceSelection = nil
                        }
                    }
                    .id(selectedMuscle)
                    .transition(.opacity)
                }
            }
        }
        .coordinateSpace(name: "home")
        .background(Brand.background.ignoresSafeArea())
        .foregroundStyle(Brand.ink)
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.32), value: section)
        .sheet(isPresented: $showingAccount) {
            GuestAccountSheet(appearance: $appearance, profiles: profiles, onReplay: onReplayIntroduction)
        }
        .sheet(item: $action) { selected in
            if selected == .register {
                WorkoutJournalSheet(store: workouts)
            } else if selected == .schedule {
                PlannerSheet(store: personal, workouts: workouts, profiles: profiles)
            } else {
                LearnSheet(workouts: workouts)
            }
        }
    }

    private var selectionAnchor: CGPoint? {
        guard let hit = surfaceSelection, let model = try? BodyModel.shared.get() else { return nil }
        let local = BodyProjection.project(hit.point, yaw: hit.yaw, size: bodyFrame.size, radius: model.radius)
        return CGPoint(x: bodyFrame.minX + local.x, y: bodyFrame.minY + local.y)
    }

    private func select(_ muscle: MuscleRegion, hit: MuscleSelection? = nil) {
        surfaceSelection = hit
        withAnimation(reduceMotion ? nil : .easeOut(duration: 0.22)) { selectedMuscle = muscle }
    }

    private var header: some View {
        HStack(spacing: 7) {
            FourSetsWordmark().frame(width: 130, height: 25)
            AppearanceButton(appearance: $appearance)
            Spacer(minLength: 8)
            Button { showingAccount = true } label: {
                Image(systemName: "person.crop.circle")
                    .font(.system(size: 29, weight: .ultraLight))
                    .frame(width: 44, height: 44)
                    .background(Brand.surface, in: Circle())
                    .overlay(Circle().strokeBorder(Brand.ink.opacity(0.18), lineWidth: 0.7))
            }
            .buttonStyle(BrandButtonStyle())
            .accessibilityLabel("Account")
            .accessibilityIdentifier("home.account")
        }
        .frame(height: 48)
    }

    private var homeFigure: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack(spacing: 8) {
                Circle().fill(Brand.ink).frame(width: 4, height: 4)
                Text("YOUR BODY, IN MOTION")
                    .font(.system(size: 9, weight: .medium, design: .monospaced))
                    .tracking(2)
            }
            .foregroundStyle(Brand.secondary)
            .padding(.leading, 26)
            .padding(.top, 26)
            .screenReveal(0)
            HStack(spacing: 10) {
                Button { showsActivity.toggle() } label: {
                    Label(showsActivity ? "7-day activity" : "Show activity", systemImage: "circle.lefthalf.filled")
                        .font(.caption2).frame(minHeight: 34)
                }.buttonStyle(.plain).accessibilityIdentifier("home.activity")
                if showsActivity {
                    if recentInsights.totalSets == 0 {
                        Text("Log sets to colour your map").font(.system(size: 9)).foregroundStyle(Brand.secondary)
                    } else {
                        HStack(spacing: 4) {
                            Circle().fill(.red).frame(width: 5, height: 5)
                            Text("No sets")
                            Circle().fill(.green).frame(width: 5, height: 5)
                            Text("Most sets")
                        }.font(.system(size: 9)).foregroundStyle(Brand.secondary)
                    }
                }
            }.padding(.leading, 26).screenReveal(1)
            .animation(reduceMotion ? nil : .easeInOut(duration: 0.25), value: showsActivity)

            HomeBodyView(isActive: !showingAccount && action == nil,
                         activity: showsActivity && recentInsights.totalSets > 0 ? TrainingMap(recentInsights) : nil,
                         onSelect: { select($0.muscle, hit: $0) }, onChooseMuscle: { select($0) })
                .onGeometryChange(for: CGRect.self) { proxy in
                    proxy.frame(in: .named("home"))
                } action: { frame in
                    if frame.width > 0 && frame.height > 0 { bodyFrame = frame }
                }
                .padding(.trailing, 70)
                .padding(.leading, 4)
                .modifier(BodyEntrance())
                .overlay(alignment: .bottomLeading) {
                    Menu {
                        ForEach(MuscleRegion.allCases) { muscle in
                            Button(muscle.title) { select(muscle) }
                        }
                    } label: {
                        HStack(spacing: 5) {
                            Image(systemName: "hand.tap")
                            Text("TAP A MUSCLE · DRAG TO ROTATE")
                        }
                        .font(.system(size: 8, weight: .medium, design: .monospaced))
                        .tracking(0.7)
                        .frame(minHeight: 32)
                        .foregroundStyle(Brand.secondary)
                    }
                    .padding(.leading, 26)
                    .offset(y: 8)
                    .screenReveal(3)
                    .accessibilityLabel("Choose a muscle")
                    .accessibilityIdentifier("home.muscles")
                }
        }
    }

    private var recentInsights: TrainingInsights { TrainingInsights(entries: workouts.entries) }

    private var actions: some View {
        let layout = dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 12))
            : AnyLayout(HStackLayout(alignment: .top, spacing: 12))
        return layout {
            ForEach(Array(HomeAction.allCases.enumerated()), id: \.element) { index, item in
                Button { action = item } label: {
                    let buttonLayout = dynamicTypeSize.isAccessibilitySize
                        ? AnyLayout(HStackLayout(spacing: 18))
                        : AnyLayout(VStackLayout(spacing: 11))
                    buttonLayout {
                        Image(systemName: item.symbol)
                            .font(.system(size: item == .register ? 27 : 22, weight: .light))
                            .frame(width: dynamicTypeSize.isAccessibilitySize ? 50 : 62,
                                   height: dynamicTypeSize.isAccessibilitySize ? 50 : 62)
                            .foregroundStyle(item == .register ? Brand.onInk : Brand.ink)
                            .background(item == .register ? Brand.ink : Brand.surface, in: Circle())
                            .overlay(Circle().strokeBorder(Brand.ink.opacity(item == .register ? 0 : 0.25), lineWidth: 0.8))
                        Text(dynamicTypeSize.isAccessibilitySize ? item.title : item.caption)
                            .font(.system(dynamicTypeSize.isAccessibilitySize ? .subheadline : .caption,
                                          design: .default, weight: .medium))
                            .multilineTextAlignment(dynamicTypeSize.isAccessibilitySize ? .leading : .center)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .frame(maxWidth: .infinity, alignment: dynamicTypeSize.isAccessibilitySize ? .leading : .center)
                    .contentShape(Rectangle())
                }
                .buttonStyle(BrandButtonStyle())
                .screenReveal(2 + index)
                .accessibilityLabel(item.title)
                .accessibilityIdentifier("home.\(item.rawValue)")
            }
        }
    }

}

/// The sculpt fades up and settles from a slight zoom when Home appears.
private struct BodyEntrance: ViewModifier {
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = false
    func body(content: Content) -> some View {
        content
            .opacity(shown || reduceMotion ? 1 : 0)
            .scaleEffect(shown || reduceMotion ? 1 : 0.94, anchor: .bottom)
            .offset(y: shown || reduceMotion ? 0 : 24)
            .onAppear {
                guard !shown, !reduceMotion else { return }
                withAnimation(.timingCurve(0.2, 0, 0, 1, duration: 0.7).delay(0.12)) { shown = true }
            }
    }
}

private struct GuestAccountSheet: View {
    @Binding var appearance: AppAppearance
    @ObservedObject var profiles: ProfileStore
    var onReplay: () -> Void
    @AppStorage("foursets.profile.preferredName") private var name = ""
    @Environment(\.dismiss) private var dismiss
    @State private var editing = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    Image(systemName: "person.crop.circle")
                        .font(.system(size: 60, weight: .ultraLight))
                        .screenReveal(0)
                    Text("Your space.").font(Brand.headline(34))
                        .screenReveal(1)
                    Text(profiles.profile.account.map { "Signed up with \($0.methodTitle) · \($0.email)" } ?? "You’re exploring as a guest.")
                        .foregroundStyle(Brand.secondary)
                        .screenReveal(2)
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Your name").font(.subheadline.weight(.medium))
                        TextField("Preferred name", text: $name)
                            .textContentType(.givenName)
                            .textInputAutocapitalization(.words)
                            .submitLabel(.done)
                            .padding(16)
                            .background(Brand.surface, in: RoundedRectangle(cornerRadius: 14))
                            .accessibilityIdentifier("profile.name")
                        Text("Your profile is saved on this device.")
                            .font(.footnote).foregroundStyle(Brand.secondary)
                    }
                    if profiles.profile.completed {
                        ProfileSummaryView(profile: profiles.profile, order: 4) { editing = true }
                    }
                    Picker("Appearance", selection: $appearance) {
                        Text("Device").tag(AppAppearance.system)
                        Text("Light").tag(AppAppearance.light)
                        Text("Dark").tag(AppAppearance.dark)
                    }.pickerStyle(.segmented).screenReveal(4)
                    Button("Replay introduction", systemImage: "arrow.counterclockwise") {
                        dismiss()
                        onReplay()
                    }
                    .padding(.vertical, 12)
                    .screenReveal(5)
                    .accessibilityIdentifier("account.replay")
                    DisclosureGroup("Model credits") {
                        VStack(alignment: .leading, spacing: 10) {
                            Text("“Muscular male posed” by codenamexero.")
                            Text("Adapted for FourSets: optimized geometry, framing and materials.")
                                .foregroundStyle(Brand.secondary)
                            Link("Original model", destination: URL(string: "https://sketchfab.com/3d-models/muscular-male-posed-130857abee1447b8b5f4ecb417fbf23f")!)
                            Link("Creative Commons Attribution 4.0", destination: URL(string: "https://creativecommons.org/licenses/by/4.0/")!)
                        }
                        .font(.footnote)
                        .padding(.top, 12)
                    }
                }.padding(24)
            }
            .background(Brand.background)
            .foregroundStyle(Brand.ink)
            .navigationTitle("Account")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
            .sheet(isPresented: $editing) { ProfileEditorSheet(profiles: profiles) }
        }
        .tint(Brand.ink)
        .preferredColorScheme(appearance.colorScheme)
        .presentationDragIndicator(.visible)
    }
}

#Preview("Home · dark") {
    HomeScreen(appearance: .constant(.dark)).preferredColorScheme(.dark)
}

#Preview("Home · light") {
    HomeScreen(appearance: .constant(.light)).preferredColorScheme(.light)
}
