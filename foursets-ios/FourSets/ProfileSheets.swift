import SwiftUI

/// Everything from setup, shown in the Account sheet.
struct ProfileSummaryView: View {
    let profile: Profile
    let order: Int
    let onEdit: () -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                SmallLabel(title: "Body")
                Spacer()
                Button("Edit", systemImage: "pencil", action: onEdit).font(.subheadline.weight(.medium))
                    .accessibilityIdentifier("profile.edit")
            }
            HStack {
                fact("Height", profile.heightCm.map { "\(Int($0.rounded())) cm" } ?? "—")
                fact("Weight", profile.weightKg.map { $0.rounded() == $0 ? "\(Int($0)) kg" : String(format: "%.1f kg", $0) } ?? "—")
                fact("BMI", profile.bmi.map { String(format: "%.1f", $0) } ?? "—")
            }
            if let bmi = profile.bmi {
                Text(BodyMetrics.category(bmi).rawValue).font(.caption).foregroundStyle(Brand.secondary)
            }
            fact("Diet", profile.diet?.title ?? "Not set")
        }
        .journalCard()
        .screenReveal(order)

        VStack(alignment: .leading, spacing: 10) {
            SmallLabel(title: "Muscle mass")
            Text("Each of your ratings counts one point lower, since most of us rate ourselves a little high. Focus first: \(profile.focus.map(\.title).joined(separator: ", ")).")
                .font(.caption).foregroundStyle(Brand.secondary).fixedSize(horizontal: false, vertical: true)
            ForEach(MuscleGroup.allCases) { group in
                let score = profile.score(group)
                HStack(spacing: 12) {
                    Text(group.title).font(.subheadline).frame(width: 88, alignment: .leading)
                    GeometryReader { proxy in
                        ZStack(alignment: .leading) {
                            Capsule().fill(Brand.inactive.opacity(0.5))
                            Capsule().fill(Brand.ink).frame(width: proxy.size.width * Double(score) / 10)
                        }
                    }
                    .frame(height: 6)
                    Text("\(score)").font(.subheadline.weight(.semibold)).monospacedDigit().frame(width: 22, alignment: .leading)
                }
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("\(group.title): rated \(profile.rating(group)), counted as \(score) out of 10")
            }
        }
        .journalCard()
        .screenReveal(order + 1)

        WeeklySplitCard(profile: profile, onEdit: onEdit).screenReveal(order + 2)
    }

    private func fact(_ title: String, _ value: String) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).font(.caption).foregroundStyle(Brand.secondary)
            Text(value).font(.body.weight(.semibold))
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct WeeklySplitCard: View {
    let profile: Profile
    let onEdit: () -> Void
    private let days = [(2, "MON", "Monday"), (3, "TUE", "Tuesday"), (4, "WED", "Wednesday"), (5, "THU", "Thursday"),
                        (6, "FRI", "Friday"), (7, "SAT", "Saturday"), (1, "SUN", "Sunday")]

    var body: some View {
        VStack(alignment: .leading, spacing: 0) {
            HStack {
                SmallLabel(title: "Weekly split")
                Spacer()
                Button("Edit", systemImage: "pencil", action: onEdit).font(.subheadline.weight(.medium))
                    .accessibilityIdentifier("split.edit")
            }
            .padding(.bottom, 6)
            ForEach(days, id: \.0) { weekday, short, full in
                let split = profile.split(weekday: weekday)
                HStack {
                    Text(short).font(.system(.caption2, design: .monospaced)).tracking(2)
                        .foregroundStyle(Brand.secondary).frame(width: 48, alignment: .leading)
                    Text(split.title).font(.subheadline.weight(split == .rest ? .regular : .semibold))
                        .foregroundStyle(split == .rest ? Brand.secondary : Brand.ink)
                        .frame(width: 96, alignment: .leading)
                    Text(split == .rest ? "" : split.muscles).font(.caption).foregroundStyle(Brand.secondary)
                    Spacer(minLength: 0)
                }
                .padding(.vertical, 7)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel("\(full): \(split.summary)")
            }
        }
        .journalCard()
    }
}

/// Edit the same fields as setup, saved together.
struct ProfileEditorSheet: View {
    @ObservedObject var profiles: ProfileStore
    @AppStorage("foursets.profile.preferredName") private var preferredName = ""
    @StateObject private var draft: SetupDraft
    @Environment(\.dismiss) private var dismiss

    init(profiles: ProfileStore) {
        self.profiles = profiles
        let name = UserDefaults.standard.string(forKey: "foursets.profile.preferredName") ?? ""
        _draft = StateObject(wrappedValue: SetupDraft(profile: profiles.profile, name: name))
    }

    var body: some View {
        NavigationStack {
            StepScroll {
                BodyFieldsSection(draft: draft, order: 0)
                DietPicker(diet: $draft.diet).stepItem(3)
                MuscleRatingsSection(ratings: $draft.ratings, order: 4)
                SmallLabel(title: "Weekly split").stepItem(8)
                WeekScheduleSection(schedule: $draft.schedule, order: 8)
                StoreError(message: profiles.error)
            }
            .background(Brand.background)
            .foregroundStyle(Brand.ink)
            .navigationTitle("Your profile")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        preferredName = draft.name.trimmingCharacters(in: .whitespaces)
                        if profiles.save(draft.profile(from: profiles.profile)) { dismiss() }
                    }
                    .disabled(!draft.bodyValid)
                }
            }
        }
        .tint(Brand.ink)
    }
}

/// Just the weekly split, from the planner.
struct SplitEditorSheet: View {
    @ObservedObject var profiles: ProfileStore
    @State private var schedule: [SplitDay]
    @Environment(\.dismiss) private var dismiss

    init(profiles: ProfileStore) {
        self.profiles = profiles
        _schedule = State(initialValue: profiles.profile.schedule)
    }

    var body: some View {
        NavigationStack {
            StepScroll {
                Text("Pick a split, then tap any day to change it.").foregroundStyle(Brand.secondary).stepItem(0)
                WeekScheduleSection(schedule: $schedule, order: 1)
                StoreError(message: profiles.error)
            }
            .background(Brand.background)
            .foregroundStyle(Brand.ink)
            .navigationTitle("Weekly split")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        var next = profiles.profile
                        next.schedule = schedule
                        if profiles.save(next) { dismiss() }
                    }
                }
            }
        }
        .tint(Brand.ink)
    }
}
