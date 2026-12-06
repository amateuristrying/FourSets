import SwiftUI
import PhotosUI

struct NutritionScreen: View {
    @ObservedObject var store: PersonalStore
    @State private var adding = false
    @State private var editing: MealEntry?
    @State private var date = Date.now
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    private var meals: [MealEntry] { store.meals.filter { Calendar.current.isDate($0.date, inSameDayAs: date) } }
    var body: some View {
        SectionPage {
            SectionHeading(section: .nutrition, eyebrow: "Fuel your day", message: "A little more awareness. One meal at a time.")
            DatePicker("Day", selection: $date, in: ...Date.now, displayedComponents: .date)
                .datePickerStyle(.compact).screenReveal(2)
            VStack(alignment: .leading, spacing: 18) {
                SmallLabel(title: "What you’ve logged")
                HStack(alignment: .firstTextBaseline, spacing: 6) {
                    Text(meals.reduce(0) { $0 + $1.calories }, format: .number.precision(.fractionLength(0)))
                        .font(.system(size: 52, weight: .semibold, design: .rounded)).monospacedDigit().contentTransition(.numericText())
                    Text("kcal").font(.subheadline).foregroundStyle(Brand.secondary)
                }
                HStack {
                    MetricValue(value: "\(meals.count)", title: "meals")
                    MetricValue(value: "\(Int(meals.compactMap(\.protein).reduce(0, +).rounded())) g", title: "protein recorded")
                }
                Text("Estimates from your entries, not a daily target. Unlogged food isn’t included.")
                    .font(.caption).foregroundStyle(Brand.secondary)
            }.journalCard().screenReveal(3)
            Button { adding = true } label: {
                HStack(spacing: 12) {
                    Image(systemName: "camera.on.rectangle").font(.title2)
                    VStack(alignment: .leading, spacing: 4) {
                        Text("What’s on your plate?").font(.headline)
                        Text("Add a photo or describe your meal").font(.caption)
                    }
                    Spacer(minLength: 0)
                    Image(systemName: "plus")
                }.padding(20).frame(maxWidth: .infinity, alignment: .leading)
                    .foregroundStyle(Brand.onInk).background(Brand.ink, in: RoundedRectangle(cornerRadius: 24))
            }.buttonStyle(BrandButtonStyle()).accessibilityIdentifier("nutrition.add").screenReveal(4)
            SmallLabel(title: "Your meals").screenReveal(5)
            if meals.isEmpty {
                JournalEmpty(symbol: "fork.knife", title: "Start with what you ate.", detail: "Add the dish, its portion and any extras. Review the estimate before it goes into your journal.").screenReveal(5)
            }
            ForEach(meals) { meal in
                Button { editing = meal } label: {
                    HStack(spacing: 14) {
                        if let photo = meal.photo, let image = UIImage(data: photo) {
                            Image(uiImage: image).resizable().scaledToFill().frame(width: 58, height: 64).clipped().clipShape(RoundedRectangle(cornerRadius: 12))
                        } else { Image(systemName: "fork.knife").font(.title2).frame(width: 42) }
                        VStack(alignment: .leading, spacing: 5) {
                            Text(meal.name).font(.headline)
                            Text("\(Int(meal.calories.rounded())) kcal · \(meal.servings.formatted()) serving(s)").font(.caption).foregroundStyle(Brand.secondary)
                            Text(meal.date.formatted(date: .omitted, time: .shortened)).font(.caption2).foregroundStyle(Brand.secondary)
                        }
                        Spacer(minLength: 0)
                    }.journalCard()
                }.buttonStyle(BrandButtonStyle()).screenReveal(5)
            }
            StoreError(message: store.error)
        }
        // Changing day re-flows the journal with fades rather than swapping it in place.
        .animation(reduceMotion ? nil : .smooth(duration: 0.35), value: date)
        .sheet(isPresented: $adding) { MealEditor(store: store, initialDate: date) }
        .sheet(item: $editing) { MealEditor(store: store, existing: $0) }
    }
}

struct MealEditor: View {
    @ObservedObject var store: PersonalStore
    let existing: MealEntry?
    @State private var name: String
    @State private var date: Date
    @State private var notes: String
    @State private var servings: Double
    @State private var calories: Double?
    @State private var protein: Double?
    @State private var photo: Data?
    @State private var portion = ""
    @State private var preparation = ""
    @State private var pickedPhoto: PhotosPickerItem?
    @State private var hints: [String] = []
    @State private var loadingPhoto = false
    @State private var estimating = false
    @State private var estimateTask: Task<Void, Never>?
    @State private var issue: String?
    @State private var assumptions: String?
    @State private var deleting = false
    @FocusState private var focused: Bool
    @Environment(\.dismiss) private var dismiss

    init(store: PersonalStore, existing: MealEntry? = nil, initialDate: Date = .now) {
        self.store = store; self.existing = existing
        _name = State(initialValue: existing?.name ?? "")
        _date = State(initialValue: existing?.date ?? initialDate)
        _notes = State(initialValue: existing?.notes ?? "")
        _servings = State(initialValue: existing?.servings ?? 1)
        _calories = State(initialValue: existing?.caloriesPerServing)
        _protein = State(initialValue: existing?.proteinPerServing)
        _photo = State(initialValue: existing?.photo)
        _portion = State(initialValue: existing?.portion ?? "")
        _preparation = State(initialValue: existing?.preparation ?? "")
        _assumptions = State(initialValue: existing?.estimateNote)
    }

    private var valid: Bool {
        !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty && calories != nil &&
        (0...10000).contains(calories ?? -1) && (protein.map { (0...1000).contains($0) } ?? true)
    }
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    if let photo, let image = UIImage(data: photo) {
                        Image(uiImage: image).resizable().scaledToFit().frame(maxHeight: 210)
                            .frame(maxWidth: .infinity).clipShape(RoundedRectangle(cornerRadius: 16))
                        Button("Remove photo", role: .destructive) { self.photo = nil; pickedPhoto = nil; hints = [] }
                    }
                    PhotosPicker(selection: $pickedPhoto, matching: .images, photoLibrary: .shared()) {
                        Label(photo == nil ? "Choose a food photo" : "Change photo", systemImage: "photo")
                    }.disabled(loadingPhoto || estimating).accessibilityIdentifier("meal.photo")
                    if loadingPhoto { ProgressView("Preparing photo…") }
                    if !hints.isEmpty { Text("Image hints: \(hints.joined(separator: ", ")). Confirm the dish below.").font(.caption).foregroundStyle(.secondary) }
                    TextField("What did you eat?", text: $name, axis: .vertical).lineLimit(2...4)
                        .focused($focused).accessibilityIdentifier("meal.name")
                    DatePicker("When", selection: $date, in: ...Date.now)
                } header: { Text("01 · Your meal") } footer: {
                    Text("Photos stay on your device. Image hints can be wrong; they don’t identify quantities or hidden ingredients.")
                }.disabled(estimating).screenReveal(1)
                Section("02 · A few details") {
                    TextField("One serving? e.g. 1 bowl, 250 g", text: $portion, axis: .vertical).focused($focused)
                    TextField("Preparation, sauces or oil?", text: $preparation, axis: .vertical).focused($focused)
                    Stepper("Servings eaten: \(servings.formatted())", value: $servings, in: 0.25...20, step: 0.25)
                    if FoodAssistance.available {
                        Button {
                            focused = false
                            estimating = true; issue = nil
                            estimateTask = Task {
                                defer { estimating = false }
                                do {
                                    let result = try await FoodAssistance.estimate(description: name, portion: portion, preparation: preparation)
                                    guard !Task.isCancelled else { return }
                                    calories = result.calories; protein = result.protein; assumptions = result.assumptions
                                } catch {
                                    guard !Task.isCancelled else { return }
                                    issue = "An estimate couldn’t be generated. You can retry or enter the values below."
                                }
                            }
                        } label: {
                            if estimating { ProgressView("Estimating on your device…") }
                            else { Label("Estimate with Apple Intelligence", systemImage: "sparkles") }
                        }.disabled(estimating || name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || portion.isEmpty)
                    } else {
                        Label("Apple Intelligence isn’t available here. Enter values from a label or your own estimate.", systemImage: "sparkles")
                            .font(.caption).foregroundStyle(.secondary)
                    }
                }.disabled(estimating).screenReveal(2)
                Section {
                    if let assumptions { Text(assumptions).font(.subheadline).foregroundStyle(.secondary) }
                    HStack { Text("Calories"); Spacer(); TextField("kcal / serving", value: $calories, format: .number).keyboardType(.decimalPad).multilineTextAlignment(.trailing).focused($focused).accessibilityIdentifier("meal.calories") }
                    HStack { Text("Protein"); Spacer(); TextField("g / serving (optional)", value: $protein, format: .number).keyboardType(.decimalPad).multilineTextAlignment(.trailing).focused($focused) }
                    LabeledContent("Total eaten", value: calories.map { "\(($0 * servings).formatted(.number.precision(.fractionLength(0)))) kcal" } ?? "—")
                    TextField("Notes", text: $notes, axis: .vertical).focused($focused)
                } header: { Text("03 · Review your estimate") } footer: {
                    Text("Values are per serving. AI estimates use your written description and can be inaccurate. Check portions or use the label before saving.")
                }.disabled(estimating).screenReveal(3)
                StoreError(message: issue ?? store.error)
                if existing != nil { Section { Button("Delete meal", role: .destructive) { deleting = true }.accessibilityIdentifier("meal.delete") } }
            }
            .scrollDismissesKeyboard(.interactively)
            .navigationTitle(existing == nil ? "Add a meal" : "Edit meal").navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { save() }.disabled(!valid || estimating || loadingPhoto).accessibilityIdentifier("meal.save")
                }
                ToolbarItemGroup(placement: .keyboard) { Spacer(); Button("Done") { focused = false } }
            }
            .confirmationDialog("Delete this meal?", isPresented: $deleting, titleVisibility: .visible) {
                Button("Delete meal", role: .destructive) { if let existing, store.removeMeal(existing.id) { dismiss() } }
                    .accessibilityIdentifier("meal.confirmDelete")
            }
            .task(id: pickedPhoto) {
                guard let pickedPhoto else { return }
                loadingPhoto = true; issue = nil
                defer { loadingPhoto = false }
                do {
                    guard let data = try await pickedPhoto.loadTransferable(type: Data.self) else { throw FoodAssistance.EstimateError.invalid }
                    let prepared = try await FoodAssistance.preparePhoto(data)
                    guard !Task.isCancelled else { return }
                    photo = prepared
                    let detected = await FoodAssistance.photoHints(prepared)
                    guard !Task.isCancelled else { return }
                    hints = detected
                } catch { if !Task.isCancelled { issue = "This photo couldn’t be loaded. Try another image or continue with text." } }
            }
            .onDisappear { estimateTask?.cancel() }
        }.tint(Brand.ink).interactiveDismissDisabled(estimating)
    }
    private func save() {
        guard let calories else { return }
        let meal = MealEntry(id: existing?.id ?? UUID(), date: date, name: name.trimmingCharacters(in: .whitespacesAndNewlines),
                             notes: notes, servings: servings, caloriesPerServing: calories, proteinPerServing: protein, photo: photo,
                             portion: portion, preparation: preparation, estimateNote: assumptions)
        if store.save(meal) { dismiss() }
    }
}
