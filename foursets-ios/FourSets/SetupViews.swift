import SwiftUI

/// Everything typed during setup, held until the last step saves it in one go.
@MainActor
final class SetupDraft: ObservableObject {
    @Published var account: AccountInfo?
    @Published var email: String
    @Published var name: String
    /// Height and weight keep only digits and one decimal separator, at most five characters.
    @Published var height: String { didSet { let clean = Self.numeric(height); if clean != height { height = clean } } }
    @Published var weight: String { didSet { let clean = Self.numeric(weight); if clean != weight { weight = clean } } }
    @Published var diet: Diet?
    @Published var ratings: [MuscleGroup: Int]
    @Published var schedule: [SplitDay]

    init(profile: Profile, name: String) {
        account = profile.account
        email = profile.account?.method == AccountInfo.email ? profile.account?.email ?? "" : ""
        self.name = name
        height = profile.heightCm.map(Self.format) ?? ""
        weight = profile.weightKg.map(Self.format) ?? ""
        diet = profile.diet
        ratings = Dictionary(uniqueKeysWithValues: MuscleGroup.allCases.map { ($0, profile.rating($0)) })
        schedule = profile.schedule
    }

    var bmi: Double? { BodyMetrics.bmi(heightCm: BodyMetrics.parse(height), weightKg: BodyMetrics.parse(weight)) }
    var emailValid: Bool { email.trimmingCharacters(in: .whitespaces).range(of: #"^[^@\s]+@[^@\s]+\.[^@\s]{2,}$"#, options: .regularExpression) != nil }
    var bodyValid: Bool { !name.trimmingCharacters(in: .whitespaces).isEmpty && bmi != nil }

    func profile(from base: Profile) -> Profile {
        var next = base
        next.account = account
        next.heightCm = BodyMetrics.parse(height)
        next.weightKg = BodyMetrics.parse(weight)
        next.diet = diet
        next.ratings = Dictionary(uniqueKeysWithValues: ratings.map { ($0.key.rawValue, $0.value) })
        next.schedule = schedule
        next.completed = true
        return next
    }

    private static func numeric(_ text: String) -> String {
        String(text.filter { $0.isNumber || $0 == "." || $0 == "," }.prefix(5))
    }

    private static func format(_ value: Double) -> String {
        value.rounded() == value ? String(Int(value)) : String(format: "%.1f", value)
    }
}

// MARK: - Steps

struct AccountStepView: View {
    var onGoogle: (String) -> Void
    var onEmail: () -> Void
    @State private var notice = false

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            GearIllustrationView()
                .frame(maxWidth: .infinity, minHeight: 180, maxHeight: .infinity)
                .stepItem(0)
            Text("Train with\nintention.")
                .font(Brand.headline(44)).tracking(-1.2)
                .fixedSize(horizontal: false, vertical: true)
                .accessibilityAddTraits(.isHeader)
                .padding(.top, 26)
                .stepItem(1)
            Text("Create your account to keep your profile, your split and every set in one place.")
                .font(.custom("ArchivoRoman-Regular", size: 15, relativeTo: .body))
                .foregroundStyle(Brand.secondary)
                .fixedSize(horizontal: false, vertical: true)
                .padding(.top, 12)
                .stepItem(2)
            AuthButton(title: "Continue with Google", filled: false, icon: AnyView(GoogleMark().frame(width: 20, height: 20))) {
                withAnimation(.easeOut(duration: 0.25)) { notice = true }
            }
            .accessibilityIdentifier("signup.google")
            .padding(.top, 24)
            .stepItem(3)
            AuthButton(title: "Sign up with email", filled: true, icon: AnyView(Image(systemName: "envelope").font(.body.weight(.medium))), action: onEmail)
                .accessibilityIdentifier("signup.email")
                .padding(.top, 10)
                .stepItem(4)
            if notice {
                Text("Google sign-in isn’t connected on iPhone yet. Sign up with email for now.")
                    .font(.footnote).foregroundStyle(Brand.secondary)
                    .padding(.top, 10)
                    .transition(.opacity.combined(with: .move(edge: .top)))
            }
        }
        .padding(.horizontal, 24)
        .padding(.bottom, 12)
    }
}

struct EmailStepView: View {
    @ObservedObject var draft: SetupDraft
    var body: some View {
        StepScroll {
            StepTitle(title: "What’s your\nemail?", detail: "We’ll use it for your FourSets account.", order: 0)
            VStack(alignment: .leading, spacing: 8) {
                FieldLabel("Email")
                BrandField(placeholder: "you@example.com", text: $draft.email)
                    .keyboardType(.emailAddress)
                    .textContentType(.emailAddress)
                    .textInputAutocapitalization(.never)
                    .autocorrectionDisabled()
                    .accessibilityIdentifier("setup.email")
                if draft.email.count > 3 && !draft.emailValid {
                    Text("Check the address, it looks incomplete.").font(.footnote).foregroundStyle(Brand.secondary)
                        .transition(.opacity)
                }
            }
            .animation(.easeOut(duration: 0.2), value: draft.emailValid)
            .stepItem(2)
        }
    }
}

struct BodyStepView: View {
    @ObservedObject var draft: SetupDraft
    var body: some View {
        StepScroll {
            StepTitle(title: "About you.", detail: "Your name, height and weight shape your plan. They stay on this device.", order: 0)
            BodyFieldsSection(draft: draft, order: 2)
        }
    }
}

struct DetailsStepView: View {
    @ObservedObject var draft: SetupDraft
    var body: some View {
        StepScroll {
            StepTitle(title: "How you eat\nand train.", detail: "Two quick things, then your week.", order: 0)
            DietPicker(diet: $draft.diet).stepItem(2)
            MuscleRatingsSection(ratings: $draft.ratings, order: 3)
        }
    }
}

struct ScheduleStepView: View {
    @ObservedObject var draft: SetupDraft
    var body: some View {
        StepScroll {
            StepTitle(title: "Your week.", detail: "Pick a split, then tap any day to change it. Sunday is for rest.", order: 0)
            WeekScheduleSection(schedule: $draft.schedule, order: 2)
        }
    }
}

// MARK: - Reusable sections (setup and the Account sheet)

struct BodyFieldsSection: View {
    @ObservedObject var draft: SetupDraft
    let order: Int

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            FieldLabel("Name")
            BrandField(placeholder: "What should we call you?", text: $draft.name)
                .textContentType(.givenName)
                .textInputAutocapitalization(.words)
                .accessibilityIdentifier("setup.name")
        }
        .stepItem(order)
        HStack(spacing: 12) {
            VStack(alignment: .leading, spacing: 8) {
                FieldLabel("Height")
                BrandField(placeholder: "175", text: $draft.height, suffix: "cm")
                    .keyboardType(.decimalPad)
                    .accessibilityIdentifier("setup.height")
            }
            VStack(alignment: .leading, spacing: 8) {
                FieldLabel("Weight")
                BrandField(placeholder: "70", text: $draft.weight, suffix: "kg")
                    .keyboardType(.decimalPad)
                    .accessibilityIdentifier("setup.weight")
            }
        }
        .stepItem(order + 1)
        Group {
            if let bmi = draft.bmi {
                BMICard(bmi: bmi)
                    .transition(.opacity.combined(with: .offset(y: 12)))
            }
        }
        .animation(.timingCurve(0.2, 0, 0, 1, duration: 0.42), value: draft.bmi == nil)
        .stepItem(order + 2)
    }
}

struct BMICard: View {
    let bmi: Double

    var body: some View {
        let category = BodyMetrics.category(bmi)
        let position = min(1, max(0, (bmi - 15) / 25))
        VStack(alignment: .leading, spacing: 0) {
            HStack(alignment: .lastTextBaseline) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("BMI").font(.system(.caption2, design: .monospaced)).tracking(2).foregroundStyle(Brand.secondary)
                    Text(String(format: "%.1f", bmi)).font(Brand.headline(40)).contentTransition(.numericText(value: bmi))
                }
                Spacer()
                Text(category.rawValue).font(.subheadline.weight(.semibold)).contentTransition(.opacity)
            }
            GeometryReader { proxy in
                ZStack(alignment: .leading) {
                    HStack(spacing: 2) {
                        ForEach(Array([(3.5, 0.16), (6.5, 0.85), (5.0, 0.38), (10.0, 0.22)].enumerated()), id: \.offset) { _, band in
                            Rectangle().fill(Brand.ink.opacity(band.1)).frame(width: max(0, (proxy.size.width - 6) * band.0 / 25))
                        }
                    }
                    .frame(height: 6).clipShape(Capsule())
                    Circle().fill(Brand.background).overlay(Circle().strokeBorder(Brand.ink, lineWidth: 3))
                        .frame(width: 18, height: 18)
                        .offset(x: proxy.size.width * position - 9)
                }
                .frame(maxHeight: .infinity)
            }
            .frame(height: 18)
            .padding(.top, 14)
            HStack(spacing: 0) {
                Text("15"); Spacer(); Text("18.5").frame(width: 30); Spacer(); Spacer(); Text("25"); Spacer(); Text("30"); Spacer(); Spacer(); Spacer(); Text("40")
            }
            .font(.system(size: 10)).foregroundStyle(Brand.secondary).padding(.top, 6)
            Text("BMI is a rough guide. It doesn’t tell muscle from fat.")
                .font(.caption).foregroundStyle(Brand.secondary).padding(.top, 6)
        }
        .journalCard()
        .animation(.timingCurve(0.2, 0, 0, 1, duration: 0.52), value: bmi)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("BMI \(String(format: "%.1f", bmi)), \(category.rawValue)")
        .accessibilityIdentifier("setup.bmi")
    }
}

struct DietPicker: View {
    @Binding var diet: Diet?

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            FieldLabel("Your diet")
            HStack(spacing: 10) {
                ForEach(Diet.allCases) { option in
                    let chosen = option == diet
                    Button { diet = option } label: {
                        VStack(alignment: .leading, spacing: 14) {
                            Image(systemName: option.symbol).font(.title3)
                            Text(option.title).font(.subheadline.weight(.semibold))
                        }
                        .foregroundStyle(chosen ? Brand.onInk : Brand.ink)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .padding(16)
                        .background(chosen ? Brand.ink : Brand.surface, in: RoundedRectangle(cornerRadius: 18, style: .continuous))
                    }
                    .buttonStyle(BrandButtonStyle())
                    .accessibilityAddTraits(chosen ? .isSelected : [])
                    .accessibilityIdentifier("setup.diet.\(option.rawValue)")
                    .sensoryFeedback(.selection, trigger: chosen)
                }
            }
            .animation(.easeOut(duration: 0.26), value: diet)
        }
    }
}

struct MuscleRatingsSection: View {
    @Binding var ratings: [MuscleGroup: Int]
    let order: Int

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            FieldLabel("Rate your muscle mass")
            Text("1 is barely there, 10 is fully built. Be honest, it decides what we focus on first.")
                .font(.footnote).foregroundStyle(Brand.secondary).fixedSize(horizontal: false, vertical: true)
        }
        .stepItem(order)
        ForEach(Array(MuscleGroup.allCases.enumerated()), id: \.element) { index, group in
            RatingRow(title: group.title, value: Binding(
                get: { ratings[group] ?? Profile.defaultRating },
                set: { ratings[group] = $0 }
            ))
            .stepItem(order + 1 + index / 2)
        }
    }
}

private struct RatingRow: View {
    let title: String
    @Binding var value: Int

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            HStack(spacing: 0) {
                Text(title).font(.subheadline)
                Spacer()
                Text("\(value)").font(.subheadline.weight(.semibold)).monospacedDigit().contentTransition(.numericText(value: Double(value)))
                Text(" / 10").font(.footnote).foregroundStyle(Brand.secondary)
            }
            GeometryReader { proxy in
                HStack(spacing: 4) {
                    ForEach(1...10, id: \.self) { index in
                        RoundedRectangle(cornerRadius: 5).fill(index <= value ? Brand.ink : Brand.inactive.opacity(0.55))
                    }
                }
                .frame(height: 10)
                .frame(maxHeight: .infinity)
                .contentShape(Rectangle())
                .gesture(DragGesture(minimumDistance: 0).onChanged { drag in
                    let next = min(10, max(1, Int(drag.location.x / max(1, proxy.size.width) * 10) + 1))
                    if next != value { value = next }
                })
            }
            .frame(height: 30)
        }
        .animation(.easeOut(duration: 0.18), value: value)
        .sensoryFeedback(.selection, trigger: value)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("\(title) muscle mass")
        .accessibilityValue("\(value) out of 10")
        .accessibilityAdjustableAction { direction in
            if direction == .increment { value = min(10, value + 1) }
            if direction == .decrement { value = max(1, value - 1) }
        }
    }
}

struct WeekScheduleSection: View {
    @Binding var schedule: [SplitDay]
    let order: Int
    private let weekdays = ["MON", "TUE", "WED", "THU", "FRI", "SAT"]
    private let fullNames = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"]

    var body: some View {
        let active = SplitPreset.matching(schedule)
        ScrollView(.horizontal) {
            HStack(spacing: 8) {
                ForEach(SplitPreset.allCases) { preset in
                    Chip(title: preset.title, selected: preset == active) { schedule = preset.days }
                }
                Chip(title: "Custom", selected: active == nil) {}
            }
        }
        .scrollIndicators(.hidden)
        .stepItem(order)
        VStack(spacing: 0) {
            ForEach(0..<6, id: \.self) { index in
                let split = schedule.indices.contains(index) ? schedule[index] : .rest
                Menu {
                    ForEach(SplitDay.allCases) { option in
                        Button { schedule[index] = option } label: {
                            Text(option.title)
                            Text(option.muscles)
                            if option == split { Image(systemName: "checkmark") }
                        }
                    }
                } label: {
                    HStack {
                        Text(weekdays[index]).font(.system(.caption2, design: .monospaced)).tracking(2)
                            .foregroundStyle(Brand.secondary).frame(width: 52, alignment: .leading)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(split.title).font(.body.weight(.semibold))
                            Text(split.muscles).font(.caption).foregroundStyle(Brand.secondary)
                        }
                        Spacer()
                        Image(systemName: "chevron.up.chevron.down").font(.caption).foregroundStyle(Brand.secondary)
                    }
                    .foregroundStyle(Brand.ink)
                    .frame(minHeight: 60)
                    .contentShape(Rectangle())
                }
                .accessibilityLabel("\(fullNames[index]): \(split.summary)")
                .accessibilityHint("Changes what this day is for")
                .accessibilityIdentifier("setup.day.\(index)")
                Divider().overlay(Brand.ink.opacity(0.1))
            }
            HStack {
                Text("SUN").font(.system(.caption2, design: .monospaced)).tracking(2)
                    .foregroundStyle(Brand.secondary).frame(width: 52, alignment: .leading)
                Text("Rest").foregroundStyle(Brand.secondary)
                Spacer()
            }
            .frame(minHeight: 52)
        }
        .animation(.easeInOut(duration: 0.25), value: schedule)
        .sensoryFeedback(.selection, trigger: schedule)
        .stepItem(order + 1)
    }
}

// MARK: - Small pieces

struct StepScroll<Content: View>: View {
    @ViewBuilder var content: Content
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) { content }
                .padding(.horizontal, 24).padding(.top, 8).padding(.bottom, 24)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollIndicators(.hidden)
        .scrollDismissesKeyboard(.interactively)
    }
}

struct StepTitle: View {
    let title: String
    let detail: String
    let order: Int
    var body: some View {
        Text(title).font(Brand.headline(42)).tracking(-1.2)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
            .stepItem(order)
        Text(detail).font(.custom("ArchivoRoman-Regular", size: 15, relativeTo: .body))
            .foregroundStyle(Brand.secondary)
            .fixedSize(horizontal: false, vertical: true)
            .stepItem(order + 1)
    }
}

struct FieldLabel: View {
    let text: String
    init(_ text: String) { self.text = text }
    var body: some View { Text(text).font(.subheadline.weight(.medium)) }
}

struct BrandField: View {
    let placeholder: String
    @Binding var text: String
    var suffix: String?
    var body: some View {
        HStack {
            TextField(placeholder, text: $text)
            if let suffix { Text(suffix).foregroundStyle(Brand.secondary) }
        }
        .padding(16)
        .background(Brand.surface, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
    }
}

private struct Chip: View {
    let title: String
    let selected: Bool
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            Text(title).font(.subheadline.weight(.medium))
                .foregroundStyle(selected ? Brand.onInk : Brand.ink)
                .padding(.horizontal, 16).frame(minHeight: 40)
                .background(selected ? Brand.ink : Brand.surface, in: Capsule())
        }
        .buttonStyle(BrandButtonStyle())
        .accessibilityAddTraits(selected ? .isSelected : [])
        .animation(.easeOut(duration: 0.26), value: selected)
    }
}

private struct AuthButton: View {
    let title: String
    let filled: Bool
    let icon: AnyView
    let action: () -> Void
    var body: some View {
        Button(action: action) {
            HStack(spacing: 12) {
                icon
                Text(title).font(.body.weight(.semibold))
            }
            .foregroundStyle(filled ? Brand.onInk : Brand.ink)
            .frame(maxWidth: .infinity, minHeight: 54)
            .background(filled ? Brand.ink : Brand.background, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
            .overlay(RoundedRectangle(cornerRadius: 16, style: .continuous).strokeBorder(Brand.ink.opacity(filled ? 0 : 0.22), lineWidth: 1))
        }
        .buttonStyle(BrandButtonStyle())
    }
}

/// The four-colour G drawn natively for the Google button.
private struct GoogleMark: View {
    var body: some View {
        Canvas { context, size in
            let stroke = min(size.width, size.height) * 0.2
            let rect = CGRect(origin: .zero, size: size).insetBy(dx: stroke / 2, dy: stroke / 2)
            func arc(_ start: Double, _ sweep: Double, _ color: Color) {
                var path = Path()
                path.addArc(center: CGPoint(x: rect.midX, y: rect.midY), radius: rect.width / 2,
                            startAngle: .degrees(start), endAngle: .degrees(start + sweep), clockwise: false)
                context.stroke(path, with: .color(color), lineWidth: stroke)
            }
            arc(200, 115, Color(red: 0.92, green: 0.26, blue: 0.21))
            arc(140, 62, Color(red: 0.98, green: 0.74, blue: 0.02))
            arc(40, 102, Color(red: 0.20, green: 0.66, blue: 0.33))
            arc(-10, 52, Color(red: 0.26, green: 0.52, blue: 0.96))
            var bar = Path()
            bar.move(to: CGPoint(x: size.width / 2, y: size.height / 2))
            bar.addLine(to: CGPoint(x: size.width - stroke * 0.2, y: size.height / 2))
            context.stroke(bar, with: .color(Color(red: 0.26, green: 0.52, blue: 0.96)), lineWidth: stroke)
        }
        .accessibilityHidden(true)
    }
}
