import SwiftUI

struct LearnSheet: View {
    @ObservedObject var workouts: WorkoutStore
    @State private var query = ""
    @State private var selectedExercise: Exercise?
    @Environment(\.dismiss) private var dismiss
    private var exercises: [Exercise] {
        Exercise.catalog.filter { query.isEmpty || "\($0.name) \($0.equipment) \($0.muscles.map(\.title).joined(separator: " "))".localizedStandardContains(query) }
    }
    var body: some View {
        NavigationStack {
            List {
                if query.isEmpty {
                    Section("Get to know your journal") {
                        guide("Log what you did", symbol: "pencil.line", text: "Tap the muscle you trained on Home, choose an exercise, and enter sets and reps. Timed exercises use seconds instead. Weight is optional; leave it blank for unweighted movements.")
                        guide("Read your progress", symbol: "chart.bar", text: "Dashboard counts sets and training days from your saved entries. Recorded volume is sets × reps × kilograms for exercises with a weight. Compare the same exercise over time; different exercises aren’t interchangeable.")
                        guide("Understand the body map", symbol: "figure.stand", text: "The activity map shows sets logged against each selected muscle over the last 7 days. It doesn’t measure fatigue, recovery, muscle growth or readiness. A muscle with no recorded sets may still have worked during a compound exercise.")
                    }
                }
                Section("Exercise library · \(exercises.count)") {
                    ForEach(exercises) { exercise in
                        NavigationLink {
                            VStack(alignment: .leading, spacing: 24) {
                                Image(systemName: "dumbbell").font(.system(size: 44, weight: .light)).screenReveal()
                                Text(exercise.name).font(Brand.headline(30)).screenReveal(1)
                                LabeledContent("Equipment", value: exercise.equipment).screenReveal(2)
                                Text(exercise.muscles.map(\.title).joined(separator: " · ")).foregroundStyle(Brand.secondary).screenReveal(2)
                                Text(exercise.timed ? "Track sets and time held. Add weight only if you used it." : "Track your sets, reps and optional weight. Keep the same units when comparing entries.").screenReveal(3)
                                Button("Log this movement", systemImage: "plus") { selectedExercise = exercise }
                                    .buttonStyle(.borderedProminent).tint(Brand.ink).foregroundStyle(Brand.onInk).screenReveal(4)
                                Spacer()
                            }.padding(24).background(Brand.background).foregroundStyle(Brand.ink)
                                .navigationBarTitleDisplayMode(.inline)
                                .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
                        } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                Text(exercise.name)
                                Text(exercise.equipment).font(.caption).foregroundStyle(.secondary)
                            }
                        }
                    }
                    if exercises.isEmpty { ContentUnavailableView.search(text: query) }
                }
            }
            .searchable(text: $query, prompt: "Exercise, equipment or muscle")
            .navigationTitle("Learn").navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
            .sheet(item: $selectedExercise) { selected in
                ExercisePickerView(muscle: selected.muscles[0], store: workouts, initialExercise: selected, onClose: { selectedExercise = nil })
                    .padding(20).background(Brand.background).presentationDetents([.large])
            }
        }.tint(Brand.ink)
    }
    private func guide(_ title: String, symbol: String, text: String) -> some View {
        NavigationLink {
            ScrollView {
                VStack(alignment: .leading, spacing: 24) {
                    Image(systemName: symbol).font(.system(size: 42, weight: .light)).screenReveal()
                    Text(title).font(Brand.headline(32)).screenReveal(1)
                    Text(text).font(.body).lineSpacing(5).foregroundStyle(Brand.secondary).screenReveal(2)
                }.padding(26)
            }.background(Brand.background).foregroundStyle(Brand.ink).navigationBarTitleDisplayMode(.inline)
                .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
        } label: { Label(title, systemImage: symbol) }
    }
}
