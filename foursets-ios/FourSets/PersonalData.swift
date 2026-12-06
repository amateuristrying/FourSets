import Foundation
import Combine

struct MealEntry: Identifiable, Codable, Equatable {
    var id = UUID()
    var date: Date
    var name: String
    var notes: String
    var servings: Double
    var caloriesPerServing: Double
    var proteinPerServing: Double?
    var photo: Data?
    var portion: String?
    var preparation: String?
    var estimateNote: String?
    var calories: Double { servings * caloriesPerServing }
    var protein: Double? { proteinPerServing.map { $0 * servings } }
    var isValid: Bool {
        !name.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty &&
        servings.isFinite && (0.25...20).contains(servings) &&
        caloriesPerServing.isFinite && (0...10000).contains(caloriesPerServing) &&
        (proteinPerServing.map { $0.isFinite && (0...1000).contains($0) } ?? true)
    }
}

struct PlannedWorkout: Identifiable, Codable, Equatable {
    var id = UUID()
    var title: String
    var date: Date
    var muscles: [MuscleRegion]
    var notes: String
    var completed = false
}

struct PersonalArchive: Codable, Equatable {
    var meals: [MealEntry] = []
    var plans: [PlannedWorkout] = []
}

/// A separate atomic archive keeps the established workout file compatible.
/// A failed read never turns into an overwrite of the original data.
@MainActor
final class PersonalStore: ObservableObject {
    @Published private(set) var archive = PersonalArchive()
    @Published private(set) var error: String?
    private let url: URL
    private var writable = true
    var meals: [MealEntry] { archive.meals.sorted { $0.date > $1.date } }
    var plans: [PlannedWorkout] { archive.plans.sorted { $0.date < $1.date } }

    init(url: URL? = nil) {
        self.url = url ?? JournalFiles.url("foursets-personal.json")
        do {
            if FileManager.default.fileExists(atPath: self.url.path) {
                archive = try JSONDecoder().decode(PersonalArchive.self, from: Data(contentsOf: self.url))
            }
        } catch {
            writable = false
            self.error = "Your journal could not be opened. Your saved file has been kept. Please reopen FourSets."
        }
    }

    @discardableResult func save(_ meal: MealEntry) -> Bool {
        guard meal.isValid else { error = "Check the meal name, servings and nutrition values."; return false }
        var next = archive
        next.meals.removeAll { $0.id == meal.id }
        next.meals.append(meal)
        return persist(next)
    }
    @discardableResult func save(_ plan: PlannedWorkout) -> Bool {
        guard !plan.title.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty,
              !plan.muscles.isEmpty else { error = "Add a name and at least one muscle."; return false }
        var next = archive
        next.plans.removeAll { $0.id == plan.id }
        next.plans.append(plan)
        return persist(next)
    }
    @discardableResult func removeMeal(_ id: UUID) -> Bool {
        var next = archive; next.meals.removeAll { $0.id == id }; return persist(next)
    }
    @discardableResult func removePlan(_ id: UUID) -> Bool {
        var next = archive; next.plans.removeAll { $0.id == id }; return persist(next)
    }
    private func persist(_ next: PersonalArchive) -> Bool {
        guard writable else { return false }
        do {
            try JSONEncoder().encode(next).write(to: url, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
            archive = next; error = nil; return true
        } catch { self.error = "Could not save your changes. Please try again."; return false }
    }
}

struct TrainingDay: Identifiable {
    var id: Date { date }
    let date: Date
    let sets: Int
}

struct TrainingInsights {
    let entries: [WorkoutEntry]
    let days: [TrainingDay]
    let calendar: Calendar

    init(entries: [WorkoutEntry], days count: Int = 7, now: Date = .now, calendar: Calendar = .current) {
        self.calendar = calendar
        let dates = (0..<max(1, count)).reversed().map {
            calendar.date(byAdding: .day, value: -$0, to: calendar.startOfDay(for: now))!
        }
        let filtered = entries.filter { $0.date >= dates[0] && $0.date <= now }
        self.entries = filtered
        days = dates.map { date in
            TrainingDay(date: date, sets: filtered.filter { calendar.isDate($0.date, inSameDayAs: date) }.reduce(0) { $0 + $1.sets })
        }
    }
    var totalSets: Int { entries.reduce(0) { $0 + $1.sets } }
    var activeDays: Int { days.filter { $0.sets > 0 }.count }
    var volume: Double { entries.filter { $0.seconds == nil }.reduce(0) { $0 + Double($1.sets * $1.reps) * ($1.kilograms ?? 0) } }
    func sets(for muscle: MuscleRegion) -> Int { entries.filter { $0.muscle == muscle }.reduce(0) { $0 + $1.sets } }
    var muscleCount: Int { Set(entries.map(\.muscle)).count }
    var recap: String {
        "My last 7 days on FourSets\n\(activeDays) training days · \(totalSets) sets logged · \(muscleCount) muscle groups\nEvery movement counts."
    }
}


enum JournalFiles {
    static func url(_ name: String) -> URL {
        var directory = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        #if DEBUG
        let args = ProcessInfo.processInfo.arguments
        if let index = args.firstIndex(of: "-isolated-journal"), args.indices.contains(index + 1),
           let id = UUID(uuidString: args[index + 1]) {
            directory = directory.appendingPathComponent("UITests", isDirectory: true).appendingPathComponent(id.uuidString, isDirectory: true)
            try? FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        }
        #endif
        return directory.appendingPathComponent(name)
    }
}
