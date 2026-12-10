import SwiftUI

struct TimelineScreen: View {
    @ObservedObject var workouts: WorkoutStore
    @ObservedObject var personal: PersonalStore
    @ObservedObject var profiles: ProfileStore
    @State private var date = Date.now
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var showLog = false
    @State private var showPlanner = false
    @State private var entry: WorkoutEntry?
    @State private var meal: MealEntry?
    private var dayWorkouts: [WorkoutEntry] { workouts.today(at: date) }
    private var dayMeals: [MealEntry] { personal.meals.filter { Calendar.current.isDate($0.date, inSameDayAs: date) } }
    /// The current week, Monday to Sunday, so the split reads as a calendar.
    private var dates: [Date] {
        let calendar = Calendar.current
        let today = calendar.startOfDay(for: .now)
        let back = (calendar.component(.weekday, from: today) + 5) % 7
        let monday = calendar.date(byAdding: .day, value: -back, to: today)!
        return (0...6).map { calendar.date(byAdding: .day, value: $0, to: monday)! }
    }

    var body: some View {
        SectionPage {
            SectionHeading(section: .timeline, eyebrow: "One day at a time", message: "Small entries. A story of showing up.")
            HStack {
                DatePicker("Your day", selection: $date, displayedComponents: .date)
                    .labelsHidden().datePickerStyle(.compact)
                Spacer()
                Button { showLog = true } label: { Image(systemName: "plus").frame(width: 44, height: 44) }
                    .buttonStyle(.bordered).buttonBorderShape(.circle)
                    .accessibilityLabel("Log a workout today").accessibilityIdentifier("timeline.add")
            }.screenReveal(2)
            HStack(spacing: 3) {
                ForEach(dates, id: \.self) { day in
                    Button { date = day } label: {
                        VStack(spacing: 8) {
                            Text(day.formatted(.dateTime.weekday(.narrow))).font(.caption2)
                            Text(day.formatted(.dateTime.day())).font(.subheadline.weight(.semibold))
                            if profiles.profile.completed {
                                let split = profiles.profile.split(on: day)
                                Text(split.short).font(.system(size: 9, weight: split == .rest ? .regular : .semibold))
                                    .lineLimit(1).minimumScaleFactor(0.8)
                                    .foregroundStyle(split == .rest ? Brand.secondary : Brand.ink)
                            }
                            Circle().fill(workouts.today(at: day).isEmpty ? .clear : Brand.ink).frame(width: 4, height: 4)
                        }
                        .frame(maxWidth: .infinity).padding(.vertical, 13)
                        .background(Calendar.current.isDate(day, inSameDayAs: date) ? Brand.ink.opacity(0.13) : .clear, in: Capsule())
                    }.buttonStyle(.plain)
                        .accessibilityLabel(day.formatted(date: .complete, time: .omitted) + (profiles.profile.completed ? ", \(profiles.profile.split(on: day).summary)" : ""))
                        .accessibilityAddTraits(Calendar.current.isDate(day, inSameDayAs: date) ? .isSelected : [])
                }
            }.screenReveal(3)
            if profiles.profile.completed {
                let split = profiles.profile.split(on: date)
                VStack(alignment: .leading, spacing: 6) {
                    Text("PLANNED · \(date.formatted(.dateTime.weekday(.wide)).uppercased())")
                        .font(.system(.caption2, design: .monospaced)).tracking(2).foregroundStyle(Brand.secondary)
                    Text(split == .rest ? "Rest day" : "\(split.title) day").font(.title2.weight(.semibold))
                        .contentTransition(.opacity)
                    Text(split.muscles).font(.footnote).foregroundStyle(Brand.secondary)
                }
                .journalCard()
                .accessibilityElement(children: .combine)
                .accessibilityIdentifier("timeline.planned")
                .screenReveal(3)
            }
            HStack {
                MetricValue(value: "\(dayWorkouts.reduce(0) { $0 + $1.sets })", title: "sets logged")
                MetricValue(value: "\(dayMeals.count)", title: "meals saved")
            }.journalCard().screenReveal(3)
            HStack {
                SmallLabel(title: "Your journal")
                Spacer()
                Text(date.formatted(.dateTime.month(.abbreviated).day())).font(.caption).foregroundStyle(Brand.secondary)
            }.screenReveal(4)
            if dayWorkouts.isEmpty && dayMeals.isEmpty {
                JournalEmpty(symbol: "book.pages", title: "A fresh page.", detail: "Your workouts and meals will appear here. Use + to log a workout for today, or add a meal in Nutrition.").screenReveal(4)
            } else {
                ForEach(events) { event in
                    Button {
                        switch event { case .workout(let value): entry = value; case .meal(let value): meal = value }
                    } label: {
                        HStack(alignment: .top, spacing: 13) {
                            Image(systemName: event.symbol).font(.title3).frame(width: 28).padding(.top, 3)
                            VStack(alignment: .leading, spacing: 5) {
                                Text(event.title).font(.subheadline.weight(.semibold))
                                Text(event.detail).font(.caption).foregroundStyle(Brand.secondary)
                                Text(event.date.formatted(date: .omitted, time: .shortened)).font(.caption2.monospaced()).foregroundStyle(Brand.secondary)
                            }
                            Spacer(minLength: 0)
                            Image(systemName: "chevron.right").font(.caption2).padding(.top, 6)
                        }.journalCard()
                    }.buttonStyle(BrandButtonStyle()).screenReveal(4)
                }
            }
            HStack { SmallLabel(title: "Make time for you"); Spacer(); Button("Plan") { showPlanner = true }.font(.subheadline) }
                .screenReveal(5)
            if let next = personal.plans.first(where: { !$0.completed && $0.date >= .now }) {
                Button { showPlanner = true } label: {
                    VStack(alignment: .leading, spacing: 8) {
                        Label(next.title, systemImage: "calendar").font(.headline)
                        Text(next.date.formatted(date: .abbreviated, time: .shortened)).font(.subheadline).foregroundStyle(Brand.secondary)
                        Text(next.muscles.map(\.title).joined(separator: " · ")).font(.caption).foregroundStyle(Brand.secondary)
                    }.journalCard()
                }.buttonStyle(.plain).screenReveal(5)
            } else {
                Button { showPlanner = true } label: {
                    Label("Schedule your next workout", systemImage: "calendar.badge.plus").font(.subheadline).journalCard()
                }.buttonStyle(.plain).screenReveal(5)
            }
            StoreError(message: workouts.error ?? personal.error)
        }
        // Changing day re-flows the journal with fades rather than swapping it in place.
        .animation(reduceMotion ? nil : .smooth(duration: 0.35), value: date)
        .sheet(isPresented: $showLog) { WorkoutJournalSheet(store: workouts) }
        .sheet(isPresented: $showPlanner) { PlannerSheet(store: personal, workouts: workouts, profiles: profiles) }
        .sheet(item: $entry) { WorkoutDetailSheet(entry: $0, store: workouts) }
        .sheet(item: $meal) { MealEditor(store: personal, existing: $0) }
    }

    private var events: [JournalEvent] {
        (dayWorkouts.map(JournalEvent.workout) + dayMeals.map(JournalEvent.meal)).sorted { $0.date > $1.date }
    }
}

private enum JournalEvent: Identifiable {
    case workout(WorkoutEntry), meal(MealEntry)
    var id: UUID { switch self { case .workout(let value): value.id; case .meal(let value): value.id } }
    var date: Date { switch self { case .workout(let value): value.date; case .meal(let value): value.date } }
    var title: String { switch self { case .workout(let value): value.exerciseName; case .meal(let value): value.name } }
    var detail: String { switch self { case .workout(let value): value.summary; case .meal(let value): "\(Int(value.calories.rounded())) kcal · estimate" } }
    var symbol: String { switch self { case .workout: "dumbbell"; case .meal: "fork.knife" } }
}

private struct WorkoutDetailSheet: View {
    let entry: WorkoutEntry
    @ObservedObject var store: WorkoutStore
    @Environment(\.dismiss) private var dismiss
    @State private var deleting = false
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    Text(entry.exerciseName).font(.title2.bold())
                    LabeledContent("Logged", value: entry.date.formatted(date: .abbreviated, time: .shortened))
                    LabeledContent("Muscle", value: entry.muscle.title)
                    LabeledContent("Work", value: entry.summary)
                }
                Section { Button("Delete entry", role: .destructive) { deleting = true }; StoreError(message: store.error) }
            }
            .navigationTitle("Workout detail").navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
            .confirmationDialog("Delete this workout entry?", isPresented: $deleting, titleVisibility: .visible) {
                Button("Delete entry", role: .destructive) { if store.remove(entry) { dismiss() } }
            }
        }.tint(Brand.ink)
    }
}
