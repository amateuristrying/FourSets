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
    @State private var showingAccount = false
    @State private var action: HomeAction?
    @StateObject private var workouts = WorkoutStore()
    @State private var selectedMuscle: MuscleRegion?
    @State private var surfaceSelection: MuscleSelection?
    @State private var bodyFrame: CGRect = .zero
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: 0) {
                header.padding(.horizontal, 24).padding(.top, 4)
                    .accessibilityHidden(selectedMuscle != nil)
                ZStack(alignment: .trailing) {
                    if section == .home {
                        homeFigure
                            .transition(.opacity)
                    } else {
                        futureSection
                            .padding(.trailing, 104)
                            .transition(.opacity)
                    }
                    HomeLineSidebar(selection: $section)
                        .padding(.trailing, 10)
                        .offset(y: -16)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .clipped()
                .accessibilityHidden(selectedMuscle != nil)

                ZStack {
                    actions
                        .padding(.horizontal, geometry.size.width < 360 ? 16 : 24)
                        .padding(.top, 12)
                        .padding(.bottom, 10)
                        .opacity(section == .home ? 1 : 0)
                        .allowsHitTesting(section == .home)
                        .accessibilityHidden(section != .home)
                    if section != .home {
                        Button {
                            section = .home
                        } label: {
                            Label("Back to Home", systemImage: "arrow.left")
                                .font(.subheadline.weight(.medium))
                                .frame(minHeight: 54)
                                .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(BrandButtonStyle())
                        .padding(.bottom, 10)
                    }
                }
                .accessibilityHidden(selectedMuscle != nil)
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
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.18), value: section)
        .sheet(isPresented: $showingAccount) {
            GuestAccountSheet(appearance: $appearance, onReplay: onReplayIntroduction)
        }
        .sheet(item: $action) { selected in
            if selected == .register {
                WorkoutJournalSheet(store: workouts)
            } else {
                HomeActionSheet(action: selected)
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

            HomeBodyView(isActive: !showingAccount && action == nil,
                         onSelect: { select($0.muscle, hit: $0) }, onChooseMuscle: { select($0) })
                .onGeometryChange(for: CGRect.self) { proxy in
                    proxy.frame(in: .named("home"))
                } action: { frame in
                    if frame.width > 0 && frame.height > 0 { bodyFrame = frame }
                }
                .padding(.trailing, 70)
                .padding(.leading, 4)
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
                    .accessibilityLabel("Choose a muscle")
                    .accessibilityIdentifier("home.muscles")
                }
        }
    }

    private var actions: some View {
        let layout = dynamicTypeSize.isAccessibilitySize
            ? AnyLayout(VStackLayout(alignment: .leading, spacing: 12))
            : AnyLayout(HStackLayout(alignment: .top, spacing: 12))
        return layout {
            ForEach(HomeAction.allCases) { item in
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
                .accessibilityLabel(item.title)
                .accessibilityIdentifier("home.\(item.rawValue)")
            }
        }
    }

    private var futureSection: some View {
        VStack(alignment: .leading, spacing: 20) {
            Image(systemName: section.symbol)
                .font(.system(size: 36, weight: .ultraLight))
                .padding(.bottom, 12)
            Text(section.title)
                .font(Brand.headline(dynamicTypeSize.isAccessibilitySize ? 24 : 30))
                .minimumScaleFactor(0.7)
                .lineLimit(1)
                .accessibilityAddTraits(.isHeader)
                .accessibilityIdentifier("section.title")
            Text(section.subtitle)
                .font(.body)
                .foregroundStyle(Brand.secondary)
            Text("Coming to FourSets.")
                .font(.footnote)
                .foregroundStyle(Brand.secondary)
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
        .padding(.horizontal, 24)
    }
}

private struct GuestAccountSheet: View {
    @Binding var appearance: AppAppearance
    var onReplay: () -> Void
    @AppStorage("foursets.profile.preferredName") private var name = ""
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    Image(systemName: "person.crop.circle")
                        .font(.system(size: 60, weight: .ultraLight))
                    Text("Your space.").font(Brand.headline(34))
                    Text("You’re exploring as a guest. No sign-in needed yet.")
                        .foregroundStyle(Brand.secondary)
                    VStack(alignment: .leading, spacing: 8) {
                        Text("Your name").font(.subheadline.weight(.medium))
                        TextField("Preferred name", text: $name)
                            .textContentType(.givenName)
                            .textInputAutocapitalization(.words)
                            .submitLabel(.done)
                            .padding(16)
                            .background(Brand.surface, in: RoundedRectangle(cornerRadius: 14))
                            .accessibilityIdentifier("profile.name")
                        Text("Saved only on this device.")
                            .font(.footnote).foregroundStyle(Brand.secondary)
                    }
                    Picker("Appearance", selection: $appearance) {
                        Text("Device").tag(AppAppearance.system)
                        Text("Light").tag(AppAppearance.light)
                        Text("Dark").tag(AppAppearance.dark)
                    }.pickerStyle(.segmented)
                    Button("Replay introduction", systemImage: "arrow.counterclockwise") {
                        dismiss()
                        onReplay()
                    }
                    .padding(.vertical, 12)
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
        }
        .tint(Brand.ink)
        .preferredColorScheme(appearance.colorScheme)
        .presentationDragIndicator(.visible)
    }
}

private struct HomeActionSheet: View {
    let action: HomeAction
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 24) {
                Image(systemName: action.symbol).font(.system(size: 38, weight: .light))
                Text(action.title).font(Brand.headline(32))
                Text("This is your starting point. \(detail)")
                    .foregroundStyle(Brand.secondary)
                Spacer()
            }
            .padding(28)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Brand.background)
            .foregroundStyle(Brand.ink)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
        }
        .tint(Brand.ink)
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }

    private var detail: String {
        switch action {
        case .register: "Choose a muscle and log the work you completed."
        case .schedule: "Your workout planner is coming next."
        case .learn: "Movement guides are coming next."
        }
    }
}

#Preview("Home · dark") {
    HomeScreen(appearance: .constant(.dark)).preferredColorScheme(.dark)
}

#Preview("Home · light") {
    HomeScreen(appearance: .constant(.light)).preferredColorScheme(.light)
}
