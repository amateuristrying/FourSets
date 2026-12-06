import SwiftUI

/// Shared by the surface callout and the accessible muscle picker in the log.
struct ExercisePickerView: View {
    let muscle: MuscleRegion
    @ObservedObject var store: WorkoutStore
    var onClose: () -> Void
    @State private var query = ""
    @State private var exercise: Exercise?
    @State private var saved: WorkoutEntry?
    @FocusState private var searchFocused: Bool
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @AccessibilityFocusState private var headingFocused: Bool

    init(muscle: MuscleRegion, store: WorkoutStore, initialExercise: Exercise? = nil, onClose: @escaping () -> Void) {
        self.muscle = muscle; self.store = store; self.onClose = onClose
        _exercise = State(initialValue: initialExercise)
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack(alignment: .center) {
                if exercise != nil || saved != nil {
                    Button {
                        withAnimation(motion) { exercise = nil; saved = nil }
                    } label: {
                        Image(systemName: "arrow.left").frame(width: 36, height: 44)
                    }
                    .accessibilityLabel("Back to exercises")
                    .accessibilityIdentifier("exercise.back")
                }
                VStack(alignment: .leading, spacing: 3) {
                    Text(muscle.title)
                        .font(.title3.weight(.bold))
                        .accessibilityAddTraits(.isHeader)
                        .accessibilityFocused($headingFocused)
                        .accessibilityIdentifier("exercise.muscle")
                    Text(saved == nil ? "TODAY · \(exercise == nil ? "CHOOSE AN EXERCISE" : "LOG YOUR WORK")" : "TODAY · SAVED ON THIS DEVICE")
                        .font(.system(size: 8, weight: .medium, design: .monospaced))
                        .tracking(1)
                        .foregroundStyle(Brand.secondary)
                        .contentTransition(.opacity)
                }
                Spacer(minLength: 2)
                Button(action: onClose) {
                    Image(systemName: "xmark").font(.system(size: 15, weight: .medium))
                        .frame(width: 44, height: 44)
                        .background(Brand.surface, in: Circle())
                }
                .accessibilityLabel("Close exercises")
                .accessibilityIdentifier("exercise.close")
            }
            Rectangle().fill(Brand.ink.opacity(0.15)).frame(height: 0.5)
            // Browse → log → saved: each step dissolves and drifts in the direction of travel.
            Group {
                if let saved {
                    confirmation(saved)
                        .transition(Motion.fadeSlide(forward: true))
                } else if let exercise {
                    ExerciseLogEditor(exercise: exercise, muscle: muscle, store: store) { entry in
                        withAnimation(motion) { saved = entry }
                        headingFocused = true
                    }
                    .id(exercise.id)
                    .transition(Motion.fadeSlide(forward: true))
                } else {
                    browser
                        .transition(Motion.fadeSlide(forward: false))
                }
            }
            .frame(maxHeight: .infinity, alignment: .top)
        }
        .padding(20)
        .foregroundStyle(Brand.ink)
        .tint(Brand.ink)
        .buttonStyle(BrandButtonStyle())
        .onAppear { headingFocused = true }
        .sensoryFeedback(.success, trigger: saved?.id) { _, newValue in newValue != nil }
    }

    private var motion: Animation? { reduceMotion ? nil : .easeInOut(duration: 0.22) }

    private var browser: some View {
        VStack(spacing: 10) {
            HStack(spacing: 9) {
                Image(systemName: "magnifyingglass").foregroundStyle(Brand.secondary)
                TextField("Search exercises", text: $query)
                    .focused($searchFocused)
                    .font(.subheadline)
                    .autocorrectionDisabled()
                    .textInputAutocapitalization(.never)
                    .submitLabel(.search)
                    .accessibilityIdentifier("exercise.search")
                if !query.isEmpty {
                    Button { query = "" } label: {
                        Image(systemName: "xmark.circle.fill").frame(width: 30, height: 30)
                    }.accessibilityLabel("Clear search")
                }
            }
            .padding(.horizontal, 12).frame(minHeight: 46)
            .background(Brand.surface, in: RoundedRectangle(cornerRadius: 12))
            let matches = Exercise.search(query, muscle: muscle)
            ScrollView {
                LazyVStack(spacing: 0) {
                    if matches.isEmpty {
                        VStack(alignment: .leading, spacing: 8) {
                            Text("No matching exercises").font(.subheadline.weight(.semibold))
                            Text("Try another name or equipment, such as dumbbell or cable.")
                                .font(.footnote).foregroundStyle(Brand.secondary)
                            Button("Clear search") { query = "" }.padding(.top, 4)
                        }.frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, 18)
                    }
                    ForEach(Array(matches.enumerated()), id: \.element.id) { index, item in
                        Button {
                            searchFocused = false
                            withAnimation(motion) { exercise = item }
                        } label: {
                            HStack(spacing: 14) {
                                VStack(alignment: .leading, spacing: 5) {
                                    Text(item.name).font(.subheadline.weight(.medium))
                                        .multilineTextAlignment(.leading)
                                    Text(item.equipment).font(.caption).foregroundStyle(Brand.secondary)
                                }
                                Spacer(minLength: 4)
                                Image(systemName: "arrow.up.right").font(.system(size: 13))
                                    .frame(width: 30, height: 30)
                                    .overlay(Circle().strokeBorder(Brand.ink.opacity(0.2), lineWidth: 0.7))
                            }
                            .padding(.vertical, 12)
                            .contentShape(Rectangle())
                        }
                        .accessibilityIdentifier("exercise.\(item.id)")
                        .screenReveal(index)
                        Rectangle().fill(Brand.ink.opacity(0.10)).frame(height: 0.5)
                    }
                }
            }
            .scrollDismissesKeyboard(.interactively)
            .accessibilityIdentifier("exercise.list")
        }
    }

    private func confirmation(_ entry: WorkoutEntry) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Image(systemName: "checkmark").font(.system(size: 24, weight: .light))
                    .symbolEffect(.bounce, options: .nonRepeating, value: entry.id)
                    .frame(width: 48, height: 48)
                    .overlay(Circle().strokeBorder(Brand.ink.opacity(0.4), lineWidth: 0.8))
                    .screenReveal(0)
                Text("Movement logged.").font(.title2.weight(.bold))
                    .accessibilityIdentifier("exercise.saved")
                    .screenReveal(1)
                Text(entry.exerciseName).font(.subheadline.weight(.medium)).screenReveal(2)
                Text(entry.summary).font(.subheadline).foregroundStyle(Brand.secondary).screenReveal(2)
                Button("Add another exercise", systemImage: "plus") {
                    withAnimation(motion) { exercise = nil; saved = nil; query = "" }
                }.padding(.vertical, 8)
                Button("Undo this entry") {
                    if store.remove(entry) { withAnimation(motion) { saved = nil } }
                }
                .font(.footnote).foregroundStyle(Brand.secondary)
                .accessibilityIdentifier("exercise.undo")
                if let error = store.error { Text(error).font(.footnote).foregroundStyle(Brand.secondary) }
            }.frame(maxWidth: .infinity, alignment: .leading).padding(.vertical, 4)
        }
    }
}

private struct ExerciseLogEditor: View {
    let exercise: Exercise
    let muscle: MuscleRegion
    @ObservedObject var store: WorkoutStore
    let onSave: (WorkoutEntry) -> Void
    @State private var sets = 3
    @State private var reps = 10
    @State private var seconds = 30
    @State private var weight = ""
    @FocusState private var editingWeight: Bool

    private var kilograms: Double? {
        guard !weight.trimmingCharacters(in: .whitespaces).isEmpty else { return nil }
        return Double(weight.trimmingCharacters(in: .whitespaces)
            .replacingOccurrences(of: Locale.current.decimalSeparator ?? ".", with: "."))
    }
    private var validWeight: Bool {
        weight.trimmingCharacters(in: .whitespaces).isEmpty || kilograms.map { $0.isFinite && (0...1500).contains($0) } == true
    }

    var body: some View {
        VStack(spacing: 12) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    Text(exercise.name).font(.headline).fixedSize(horizontal: false, vertical: true)
                    Text("Enter what you completed. Reps and weight apply to each set in this entry.")
                        .font(.caption).foregroundStyle(Brand.secondary)
                    Stepper("Sets   \(sets)", value: $sets, in: 1...20)
                        .accessibilityIdentifier("exercise.sets")
                    if exercise.timed {
                        Stepper("Seconds   \(seconds)", value: $seconds, in: 5...3600, step: 5)
                            .accessibilityIdentifier("exercise.seconds")
                    } else {
                        Stepper("Reps   \(reps)", value: $reps, in: 1...100)
                            .accessibilityIdentifier("exercise.reps")
                    }
                    HStack {
                        Text("Weight").font(.subheadline)
                        Spacer()
                        TextField("Optional", text: $weight)
                            .keyboardType(.decimalPad)
                            .multilineTextAlignment(.trailing)
                            .focused($editingWeight)
                            .frame(maxWidth: 110)
                            .accessibilityLabel("Weight in kilograms")
                            .accessibilityIdentifier("exercise.weight")
                        Text("kg").foregroundStyle(Brand.secondary)
                    }
                    .padding(12).background(Brand.surface, in: RoundedRectangle(cornerRadius: 12))
                    if editingWeight {
                        Button("Done entering weight") { editingWeight = false }.font(.footnote)
                    }
                    if !validWeight { Text("Enter a weight from 0 to 1,500 kg, or leave it blank.").font(.caption) }
                    if let error = store.error { Text(error).font(.caption).accessibilityIdentifier("exercise.error") }
                }.font(.subheadline).padding(.vertical, 2)
            }
            .scrollDismissesKeyboard(.interactively)
            Button {
                editingWeight = false
                if let entry = store.log(exercise, muscle: muscle, sets: sets, reps: reps, seconds: seconds, kilograms: kilograms) {
                    onSave(entry)
                }
            } label: {
                HStack {
                    Text("Log exercise").font(.subheadline.weight(.semibold))
                    Spacer()
                    Image(systemName: "arrow.up.right")
                }
                .padding(.horizontal, 18).frame(minHeight: 48)
                .foregroundStyle(Brand.onInk)
                .background(Brand.ink, in: RoundedRectangle(cornerRadius: 14))
            }
            .disabled(!validWeight)
            .opacity(validWeight ? 1 : 0.45)
            .accessibilityIdentifier("exercise.save")
        }
    }
}

struct MuscleCallout: View {
    let muscle: MuscleRegion
    let anchor: CGPoint?
    @ObservedObject var store: WorkoutStore
    let onClose: () -> Void
    @State private var appeared = false
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        GeometryReader { geometry in
            let frame = Self.panelFrame(size: geometry.size, anchor: anchor)
            ZStack(alignment: .topLeading) {
                Brand.background.opacity(0.40).ignoresSafeArea()
                    .contentShape(Rectangle())
                    .onTapGesture(perform: onClose)
                    .accessibilityHidden(true)
                if let anchor {
                    let below = frame.minY > anchor.y
                    let end = CGPoint(x: min(max(anchor.x + 32, frame.minX + 28), frame.maxX - 28),
                                      y: below ? frame.minY : frame.maxY)
                    Path { path in
                        path.move(to: anchor)
                        path.addLine(to: CGPoint(x: end.x, y: anchor.y + (below ? 18 : -18)))
                        path.addLine(to: end)
                    }
                    .trim(from: 0, to: appeared ? 1 : 0)
                    .stroke(Brand.ink.opacity(0.8), style: StrokeStyle(lineWidth: 0.8, lineCap: .round, lineJoin: .round))
                    Circle().fill(Brand.ink).frame(width: 5, height: 5).position(anchor)
                    Circle().strokeBorder(Brand.ink.opacity(0.5), lineWidth: 0.7)
                        .frame(width: 17, height: 17).position(anchor)
                }
                ExercisePickerView(muscle: muscle, store: store, onClose: onClose)
                    .frame(width: frame.width, height: frame.height)
                    .background(Brand.background, in: RoundedRectangle(cornerRadius: 24))
                    .overlay(RoundedRectangle(cornerRadius: 24).strokeBorder(Brand.ink.opacity(0.25), lineWidth: 0.7))
                    .compositingGroup()
                    .shadow(color: .black.opacity(0.18), radius: 24, y: 12)
                    .opacity(appeared ? 1 : 0)
                    .offset(y: appeared || reduceMotion ? 0 : 12)
                    .position(x: frame.midX, y: frame.midY)
            }
        }
        .accessibilityElement(children: .contain)
        .accessibilityAddTraits(.isModal)
        .onAppear { withAnimation(reduceMotion ? nil : .easeOut(duration: 0.28)) { appeared = true } }
        .sensoryFeedback(.selection, trigger: appeared)
    }

    static func panelFrame(size: CGSize, anchor: CGPoint?) -> CGRect {
        let top: CGFloat = min(64, size.height * 0.12)
        let bottom: CGFloat = 12
        let desired = min(440, size.height * 0.59)
        let point = anchor ?? CGPoint(x: size.width / 2, y: top)
        let above = max(0, point.y - top - 32)
        let below = max(0, size.height - bottom - point.y - 32)
        let useBelow = below >= above
        let available = useBelow ? below : above
        let height = min(size.height - top - bottom, max(min(260, desired), min(desired, available)))
        let y = useBelow ? size.height - bottom - height : top
        return CGRect(x: 16, y: y, width: max(0, size.width - 32), height: max(0, height))
    }
}

struct WorkoutJournalSheet: View {
    @ObservedObject var store: WorkoutStore
    @State private var muscle: MuscleRegion?
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        NavigationStack {
            Group {
                if let muscle {
                    ExercisePickerView(muscle: muscle, store: store) { self.muscle = nil }
                        .transition(Motion.fadeSlide(forward: true))
                } else {
                    ScrollView {
                        VStack(alignment: .leading, spacing: 22) {
                            Text("Every set counts.").font(Brand.headline(30)).screenReveal(0)
                            Text("Your workout log is saved on this device.")
                                .font(.subheadline).foregroundStyle(Brand.secondary).screenReveal(1)
                            Menu {
                                ForEach(MuscleRegion.allCases) { item in
                                    Button(item.title) { muscle = item }
                                }
                            } label: {
                                Label("Add an exercise", systemImage: "plus")
                                    .frame(maxWidth: .infinity, minHeight: 50)
                                    .foregroundStyle(Brand.onInk)
                                    .background(Brand.ink, in: RoundedRectangle(cornerRadius: 14))
                            }
                            .accessibilityIdentifier("workout.add")
                            Text("TODAY").font(.system(.caption, design: .monospaced)).tracking(2)
                            if store.today().isEmpty {
                                Text("Start with a muscle on your body, or add an exercise here.")
                                    .font(.subheadline).foregroundStyle(Brand.secondary)
                            }
                            ForEach(store.today()) { entry in entryRow(entry).screenReveal(3) }
                            let older = store.entries.filter { !Calendar.current.isDateInToday($0.date) }.sorted { $0.date > $1.date }
                            if !older.isEmpty {
                                Text("EARLIER").font(.system(.caption, design: .monospaced)).tracking(2)
                                ForEach(older) { entry in entryRow(entry).screenReveal(4) }
                            }
                            if let error = store.error { Text(error).font(.footnote) }
                        }.padding(24)
                    }
                    .transition(Motion.fadeSlide(forward: false))
                }
            }
            .animation(.easeInOut(duration: 0.3), value: muscle)
            .background(Brand.background)
            .foregroundStyle(Brand.ink)
            .navigationTitle("Workout log")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar { ToolbarItem(placement: .confirmationAction) { Button("Done") { dismiss() } } }
        }
        .tint(Brand.ink)
    }

    private func entryRow(_ entry: WorkoutEntry) -> some View {
        HStack(alignment: .top, spacing: 14) {
            VStack(alignment: .leading, spacing: 6) {
                Text(entry.exerciseName).font(.subheadline.weight(.semibold))
                Text(entry.summary).font(.caption).foregroundStyle(Brand.secondary)
                Text("\(entry.muscle.title) · \(entry.date.formatted(date: .abbreviated, time: .shortened))")
                    .font(.caption2).foregroundStyle(Brand.secondary)
            }
            Spacer(minLength: 0)
            Button { store.remove(entry) } label: {
                Image(systemName: "minus.circle").frame(width: 44, height: 44)
            }.accessibilityLabel("Remove \(entry.exerciseName)")
        }
        .padding(.vertical, 10)
    }
}
