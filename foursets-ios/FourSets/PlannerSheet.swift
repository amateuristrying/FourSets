import SwiftUI

struct PlannerSheet: View {
    @ObservedObject var store: PersonalStore
    @ObservedObject var workouts: WorkoutStore
    @ObservedObject var profiles: ProfileStore
    @Environment(\.dismiss) private var dismiss
    @State private var editingSplit = false
    @State private var editing: PlannedWorkout?
    @State private var adding = false
    @State private var showLog = false
    @State private var deleting: PlannedWorkout?
    var body: some View {
        NavigationStack {
            List {
                Section {
                    Text("Give your next session a place in your day.")
                        .font(.title2.weight(.semibold)).listRowBackground(Color.clear).screenReveal()
                    Button("Schedule a workout", systemImage: "plus") { adding = true }
                        .accessibilityIdentifier("planner.add")
                }
                if profiles.profile.completed {
                    Section {
                        WeeklySplitCard(profile: profiles.profile) { editingSplit = true }
                            .listRowInsets(EdgeInsets()).listRowBackground(Color.clear)
                    }
                }
                if store.plans.isEmpty {
                    ContentUnavailableView("Room to move", systemImage: "calendar", description: Text("Pick a day, choose your muscles, and set an intention."))
                        .listRowBackground(Color.clear)
                }
                ForEach(Array(store.plans.enumerated()), id: \.element.id) { index, plan in
                    Section {
                        Button { editing = plan } label: {
                            VStack(alignment: .leading, spacing: 7) {
                                HStack {
                                    Text(plan.title).font(.headline)
                                    Spacer()
                                    if plan.completed { Image(systemName: "checkmark.circle.fill") }
                                }
                                Text(plan.date.formatted(date: .abbreviated, time: .shortened)).font(.subheadline)
                                Text(plan.muscles.map(\.title).joined(separator: " · ")).font(.caption).foregroundStyle(.secondary)
                                if !plan.notes.isEmpty { Text(plan.notes).font(.caption).foregroundStyle(.secondary) }
                                if !plan.completed && plan.date < .now { Text("Past planned time").font(.caption).foregroundStyle(.secondary) }
                            }.padding(.vertical, 6)
                        }.foregroundStyle(Brand.ink)
                        .screenReveal(1 + index)
                        if !plan.completed {
                            Button("Log completed exercises", systemImage: "dumbbell") { showLog = true }
                            Button("Mark session complete", systemImage: "checkmark") {
                                var next = plan; next.completed = true; store.save(next)
                            }
                        } else {
                            Button("Mark as planned", systemImage: "arrow.uturn.backward") {
                                var next = plan; next.completed = false; store.save(next)
                            }
                        }
                    }.swipeActions { Button("Delete", role: .destructive) { deleting = plan } }
                }
                Section { Text("Plans stay in FourSets. Completing a plan doesn’t add sets to your log. Reminders aren’t enabled yet.").font(.caption).foregroundStyle(.secondary) }
                StoreError(message: store.error)
            }
            .animation(.smooth(duration: 0.3), value: store.plans)
            .navigationTitle("Your plan").navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
            .sheet(isPresented: $adding) { PlanEditor(store: store) }
            .sheet(isPresented: $editingSplit) { SplitEditorSheet(profiles: profiles) }
            .sheet(item: $editing) { PlanEditor(store: store, existing: $0) }
            .sheet(isPresented: $showLog) { WorkoutJournalSheet(store: workouts) }
            .confirmationDialog("Delete this plan?", isPresented: Binding(get: { deleting != nil }, set: { if !$0 { deleting = nil } }), titleVisibility: .visible) {
                Button("Delete plan", role: .destructive) { if let deleting { store.removePlan(deleting.id) }; deleting = nil }
            }
        }.tint(Brand.ink)
    }
}

private struct PlanEditor: View {
    @ObservedObject var store: PersonalStore
    let existing: PlannedWorkout?
    @State private var title: String
    @State private var date: Date
    @State private var muscles: Set<MuscleRegion>
    @State private var notes: String
    @Environment(\.dismiss) private var dismiss
    init(store: PersonalStore, existing: PlannedWorkout? = nil) {
        self.store = store; self.existing = existing
        _title = State(initialValue: existing?.title ?? "")
        _date = State(initialValue: existing?.date ?? Date.now.addingTimeInterval(3600))
        _muscles = State(initialValue: Set(existing?.muscles ?? []))
        _notes = State(initialValue: existing?.notes ?? "")
    }
    var body: some View {
        NavigationStack {
            Form {
                Section("Session") {
                    TextField("e.g. Upper body", text: $title).accessibilityIdentifier("plan.name")
                    DatePicker("When", selection: $date)
                    TextField("Your intention or exercise list", text: $notes, axis: .vertical).lineLimit(3...6)
                }
                Section("Muscles") {
                    ForEach(MuscleRegion.allCases) { muscle in
                        Button {
                            if muscles.contains(muscle) { muscles.remove(muscle) } else { muscles.insert(muscle) }
                        } label: {
                            HStack { Text(muscle.title); Spacer(); Image(systemName: muscles.contains(muscle) ? "checkmark.circle.fill" : "circle") }
                        }.accessibilityAddTraits(muscles.contains(muscle) ? .isSelected : [])
                    }
                }
                StoreError(message: store.error)
            }
            .navigationTitle(existing == nil ? "New workout" : "Edit workout").navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        let plan = PlannedWorkout(id: existing?.id ?? UUID(), title: title.trimmingCharacters(in: .whitespacesAndNewlines), date: date,
                                                  muscles: MuscleRegion.allCases.filter { muscles.contains($0) }, notes: notes, completed: existing?.completed ?? false)
                        if store.save(plan) { dismiss() }
                    }.disabled(title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || muscles.isEmpty)
                        .accessibilityIdentifier("plan.save")
                }
            }
        }.tint(Brand.ink)
    }
}
