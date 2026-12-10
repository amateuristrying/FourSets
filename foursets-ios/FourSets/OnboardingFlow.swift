import SwiftUI

/// Every screen before Home: two introduction pages, sign-up, then three setup steps.
enum OnboardingStage: Int, CaseIterable {
    case intro0, intro1, account, email, body, details, schedule

    var introPage: Int? { switch self { case .intro0: 0; case .intro1: 1; default: nil } }
    var setupIndex: Int? { switch self { case .body: 0; case .details: 1; case .schedule: 2; default: nil } }
    var isForm: Bool { rawValue >= Self.email.rawValue }
    static func intro(_ page: Int) -> Self { page <= 0 ? .intro0 : .intro1 }
}

/// One continuous flow, so every change between screens is the same component-by-component
/// dissolve (`stepItem`). Introduction pages change only when the finger lifts: while
/// dragging, only the page dots and the next button respond.
struct OnboardingFlowView: View {
    @Binding var appearance: AppAppearance
    @ObservedObject var profiles: ProfileStore
    @AppStorage("foursets.introduction.completed") private var introductionCompleted = false
    @AppStorage("foursets.profile.preferredName") private var preferredName = ""
    @StateObject private var draft: SetupDraft
    @State private var stage: OnboardingStage
    @State private var leaving = false
    @State private var viaEmail = false
    @State private var drag: CGFloat = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var startsAtIntro: Bool

    init(appearance: Binding<AppAppearance>, profiles: ProfileStore, startsAtIntro: Bool) {
        _appearance = appearance
        self.profiles = profiles
        _startsAtIntro = State(initialValue: startsAtIntro)
        _stage = State(initialValue: startsAtIntro ? .intro0 : .account)
        let name = UserDefaults.standard.string(forKey: "foursets.profile.preferredName") ?? ""
        _draft = StateObject(wrappedValue: SetupDraft(profile: profiles.profile, name: name))
    }

    var body: some View {
        GeometryReader { geometry in
            VStack(spacing: 0) {
                header
                    .padding(.horizontal, 24).padding(.top, 4).padding(.bottom, 10)
                ZStack(alignment: .top) {
                    content(stage).id(stage)
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .environment(\.stepLeaving, leaving)
                .contentShape(Rectangle())
                .simultaneousGesture(introDrag(width: geometry.size.width), including: stage.introPage == nil ? .subviews : .all)
                .allowsHitTesting(!leaving)
                footer(width: geometry.size.width)
            }
            .frame(maxWidth: 560)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .background(Brand.background.ignoresSafeArea())
        .foregroundStyle(Brand.ink)
        .animation(reduceMotion ? nil : .easeInOut(duration: 0.3), value: stage)
    }

    // MARK: Navigation

    private func go(_ next: OnboardingStage) {
        guard !leaving, next != stage else { return }
        UIApplication.shared.sendAction(#selector(UIResponder.resignFirstResponder), to: nil, from: nil, for: nil)
        guard !reduceMotion else { stage = next; return }
        leaving = true
        Task { @MainActor in
            try? await Task.sleep(for: StepMotion.handoff)
            stage = next
            leaving = false
        }
    }

    private func finishIntroduction() {
        introductionCompleted = true
        // People replaying the introduction already have a profile: the root returns them Home.
        if !profiles.profile.completed { go(.account) }
    }

    private func nextIntro() {
        guard let page = stage.introPage else { return }
        page == introPages.count - 1 ? finishIntroduction() : go(.intro(page + 1))
    }

    private var previous: OnboardingStage? {
        switch stage {
        case .intro0: nil
        case .intro1: .intro0
        case .account: startsAtIntro ? .intro1 : nil
        case .email: .account
        case .body: viaEmail ? .email : .account
        case .details: .body
        case .schedule: .details
        }
    }

    private func introDrag(width: CGFloat) -> some Gesture {
        DragGesture(minimumDistance: 14)
            .onChanged { value in
                guard stage.introPage != nil, abs(value.translation.width) > abs(value.translation.height) else { return }
                drag = value.translation.width
            }
            .onEnded { value in
                defer { withAnimation(.spring(response: 0.4, dampingFraction: 0.86)) { drag = 0 } }
                guard let page = stage.introPage else { return }
                // The screen changes only now, after the finger lifts.
                let threshold = width * 0.16
                let projected = value.predictedEndTranslation.width
                if drag < -threshold || projected < -width * 0.5 { nextIntro() }
                else if (drag > threshold || projected > width * 0.5), page > 0 { go(.intro(page - 1)) }
            }
    }

    /// How far the current drag leans toward the next (+) or previous (−) page.
    private func preview(width: CGFloat) -> CGFloat {
        guard let page = stage.introPage else { return 0 }
        return min(1, max(page == 0 ? 0 : -1, -drag / max(1, width * 0.5)))
    }

    // MARK: Content

    @ViewBuilder private func content(_ stage: OnboardingStage) -> some View {
        switch stage {
        case .intro0, .intro1: IntroPageView(index: stage.introPage ?? 0)
        case .account:
            AccountStepView(onGoogle: { email in
                draft.account = AccountInfo(method: AccountInfo.google, email: email); viaEmail = false; go(.body)
            }, onEmail: { go(.email) })
        case .email: EmailStepView(draft: draft)
        case .body: BodyStepView(draft: draft)
        case .details: DetailsStepView(draft: draft)
        case .schedule: ScheduleStepView(draft: draft)
        }
    }

    private var header: some View {
        HStack(spacing: 9) {
            if stage.isForm {
                Button { if let previous { go(previous) } } label: {
                    Image(systemName: "arrow.left").font(.system(size: 18, weight: .medium))
                        .frame(width: 44, height: 44).background(Brand.surface, in: Circle())
                }
                .buttonStyle(BrandButtonStyle())
                .accessibilityLabel("Back")
                .accessibilityIdentifier("setup.back")
                .transition(.opacity.combined(with: .scale(scale: 0.8)))
            } else {
                FourSetsWordmark().frame(width: 130, height: 25).transition(.opacity)
                AppearanceButton(appearance: $appearance).transition(.opacity)
            }
            Spacer(minLength: 12)
            if let index = stage.setupIndex {
                SetupProgress(step: index).frame(width: 120).transition(.opacity)
            }
            if stage.introPage != nil {
                Button("Skip", action: finishIntroduction)
                    .font(.custom("ArchivoRoman-Regular", size: 17, relativeTo: .body))
                    .foregroundStyle(Brand.secondary)
                    .frame(minWidth: 44, minHeight: 44)
                    .buttonStyle(BrandButtonStyle())
                    .accessibilityLabel("Skip introduction")
                    .accessibilityIdentifier("onboarding.skip")
                    .transition(.opacity)
            }
        }
        .frame(minHeight: 44)
    }

    @ViewBuilder private func footer(width: CGFloat) -> some View {
        if let page = stage.introPage {
            IntroFooter(page: page, preview: preview(width: width),
                        onContinue: nextIntro,
                        onPrevious: { if page > 0 { go(.intro(page - 1)) } })
                .padding(.horizontal, 24).padding(.vertical, 8)
                .transition(.opacity)
        } else if stage.isForm {
            VStack(spacing: 8) {
                StoreError(message: profiles.error)
                FlowPrimaryButton(title: stage == .schedule ? "Finish setup" : "Continue",
                                  symbol: stage == .schedule ? "checkmark" : "arrow.right",
                                  enabled: formValid, action: advanceForm)
                    .accessibilityIdentifier("setup.continue")
            }
            .padding(.horizontal, 24).padding(.vertical, 10)
            .transition(.opacity)
        }
    }

    private var formValid: Bool {
        switch stage {
        case .email: draft.emailValid
        case .body: draft.bodyValid
        case .details: draft.diet != nil
        default: true
        }
    }

    private func advanceForm() {
        switch stage {
        case .email:
            draft.account = AccountInfo(method: AccountInfo.email, email: draft.email.trimmingCharacters(in: .whitespaces))
            viaEmail = true
            go(.body)
        case .body: go(.details)
        case .details: go(.schedule)
        case .schedule:
            preferredName = draft.name.trimmingCharacters(in: .whitespaces)
            profiles.save(draft.profile(from: profiles.profile))
        default: break
        }
    }
}

// MARK: - Introduction pages

private struct IntroPage {
    let lines: [String]
    let copy: String
    let size: CGFloat
    let smallSize: CGFloat
    let tracking: CGFloat
    let label: String
}

private let introPages = [
    IntroPage(lines: ["Every", "body is a", "system", "in motion."],
              copy: "FourSets reads movement the\nway an engineer reads a machine —\nas force, timing and repetition.\nNot as a photograph, not as a feeling.",
              size: 44, smallSize: 39, tracking: -1.7, label: "Every body is a system in motion."),
    IntroPage(lines: ["Build a", "stronger you", "in motion."],
              copy: "FourSets turns your movement data\ninto insights — so you can run farther,\nget stronger, and stay consistent.\nNot as a number, but as progress.",
              size: 54, smallSize: 43, tracking: -1.2, label: "Build a stronger you in motion."),
]

struct IntroPageView: View {
    let index: Int
    @Environment(\.dynamicTypeSize) private var dynamicTypeSize

    var body: some View {
        let page = introPages[index]
        GeometryReader { content in
            ScrollView(.vertical) {
                VStack(alignment: .leading, spacing: 0) {
                    Group {
                        if index == 0 { RunnerSceneView(isActive: true) } else { CheetahSceneView(isActive: true) }
                    }
                    .frame(height: artworkHeight(available: content.size.height))
                    .padding(.horizontal, 10)
                    .padding(.bottom, index == 0 ? 20 : 28)
                    .accessibilityHidden(true)
                    .stepItem(0)

                    VStack(alignment: .leading, spacing: 18) {
                        let size = content.size.width < 360 ? page.smallSize : page.size
                        VStack(alignment: .leading, spacing: -4) {
                            ForEach(Array(page.lines.enumerated()), id: \.offset) { line, text in
                                Text(text)
                                    .font(Brand.headline(size, italic: line == page.lines.count - 1))
                                    .stepItem(1 + line)
                            }
                        }
                        .tracking(page.tracking)
                        .fixedSize(horizontal: false, vertical: true)
                        .accessibilityElement(children: .ignore)
                        .accessibilityLabel(page.label)
                        .accessibilityAddTraits(.isHeader)
                        .accessibilityIdentifier("onboarding.headline")

                        Text(page.copy)
                            .font(.custom("ArchivoRoman-Regular", size: index == 0 ? 15 : 17, relativeTo: .body))
                            .lineSpacing(3)
                            .foregroundStyle(Brand.secondary)
                            .fixedSize(horizontal: false, vertical: true)
                            .stepItem(page.lines.count + 1)
                    }
                    .padding(.horizontal, 24)
                    .padding(.bottom, 12)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(minHeight: content.size.height, alignment: .top)
            }
            .scrollIndicators(.hidden)
        }
    }

    private func artworkHeight(available: CGFloat) -> CGFloat {
        if dynamicTypeSize.isAccessibilitySize { return 190 }
        return index == 0 ? max(190, min(430, available - 295)) : max(190, min(460, available - 300))
    }
}

/// Page dots and the next button. `preview` is the live drag (−1…1): the active pill
/// stretches toward the page under the finger and the button leans that way, but the
/// page itself only changes on release.
struct IntroFooter: View {
    static let pageCount = 2
    var page: Int
    var preview: CGFloat
    var onContinue: () -> Void
    var onPrevious: () -> Void
    @State private var settled: CGFloat = 0
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        let position = min(CGFloat(Self.pageCount - 1), max(0, settled + preview))
        HStack {
            HStack(spacing: 8) {
                ForEach(0..<Self.pageCount, id: \.self) { index in
                    let weight = max(0, 1 - abs(CGFloat(index) - position))
                    Capsule()
                        .fill(weight > 0.5 ? Brand.ink : Brand.inactive)
                        .frame(width: 10 + 14 * weight, height: 10)
                }
            }
            .frame(minHeight: 44)
            .contentShape(Rectangle())
            .accessibilityElement(children: .ignore)
            .accessibilityLabel("Introduction progress")
            .accessibilityValue("Page \(page + 1) of \(Self.pageCount)")
            .accessibilityAdjustableAction { direction in
                if direction == .decrement { onPrevious() }
                if direction == .increment { onContinue() }
            }

            Spacer()

            let isLast = page == Self.pageCount - 1
            Button(action: onContinue) {
                Image(systemName: isLast ? "checkmark" : "arrow.right")
                    .font(.system(size: 25, weight: .regular))
                    .contentTransition(.symbolEffect(.replace))
                    .offset(x: preview * 7)
                    .foregroundStyle(Brand.onInk)
                    .frame(width: 62, height: 62)
                    .background(Brand.ink, in: Circle())
                    .contentShape(Circle())
            }
            .buttonStyle(BrandButtonStyle())
            .scaleEffect(1 + 0.07 * abs(preview))
            .accessibilityLabel(isLast ? "Finish introduction" : "Continue onboarding")
            .accessibilityIdentifier("onboarding.next")
        }
        .onAppear { settled = CGFloat(page) }
        .onChange(of: page) { _, value in
            withAnimation(reduceMotion ? nil : .timingCurve(0.2, 0, 0, 1, duration: 0.42)) { settled = CGFloat(value) }
        }
    }
}

struct FlowPrimaryButton: View {
    let title: String
    let symbol: String
    var enabled = true
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack {
                Text(title).font(.body.weight(.semibold))
                Spacer()
                Image(systemName: symbol).font(.body.weight(.semibold))
            }
            .foregroundStyle(Brand.onInk)
            .padding(.horizontal, 18)
            .frame(minHeight: 52)
            .background(Brand.ink.opacity(enabled ? 1 : 0.45), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
        }
        .buttonStyle(BrandButtonStyle())
        .disabled(!enabled)
        .animation(.easeOut(duration: 0.2), value: enabled)
    }
}

struct SetupProgress: View {
    let step: Int
    var body: some View {
        HStack(spacing: 5) {
            ForEach(0..<3, id: \.self) { index in
                Capsule().fill(Brand.inactive.opacity(0.6))
                    .overlay(alignment: .leading) {
                        GeometryReader { proxy in
                            Capsule().fill(Brand.ink).frame(width: index <= step ? proxy.size.width : 0)
                        }
                    }
                    .frame(height: 4)
            }
        }
        .animation(.timingCurve(0.2, 0, 0, 1, duration: 0.48), value: step)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Setup progress")
        .accessibilityValue("Step \(step + 1) of 3")
    }
}
