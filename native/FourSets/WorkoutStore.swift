import Foundation
import Combine

struct WorkoutEntry: Identifiable, Codable, Equatable {
    let id: UUID
    let date: Date
    let exerciseID: String
    let exerciseName: String
    let muscle: MuscleRegion
    let sets: Int
    let reps: Int
    let seconds: Int?
    let kilograms: Double?

    var summary: String {
        let work = seconds.map { "\(sets) × \($0) sec" } ?? "\(sets) × \(reps) reps"
        guard let kilograms else { return work }
        return work + " · \(kilograms.formatted(.number.precision(.fractionLength(0...2)))) kg"
    }
}

@MainActor
final class WorkoutStore: ObservableObject {
    @Published private(set) var entries: [WorkoutEntry] = []
    @Published private(set) var error: String?
    private let url: URL
    private var canWrite = true

    init(url: URL? = nil) {
        self.url = url ?? FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("foursets-workouts.json")
        do {
            if FileManager.default.fileExists(atPath: self.url.path) {
                entries = try JSONDecoder().decode([WorkoutEntry].self, from: Data(contentsOf: self.url))
            }
        } catch {
            // Never overwrite an unreadable log with an empty one.
            canWrite = false
            self.error = "Your saved log could not be opened. Close and reopen the app to try again."
        }
    }

    func today(at date: Date = .now, calendar: Calendar = .current) -> [WorkoutEntry] {
        entries.filter { calendar.isDate($0.date, inSameDayAs: date) }.sorted { $0.date > $1.date }
    }

    @discardableResult
    func log(_ exercise: Exercise, muscle: MuscleRegion, sets: Int, reps: Int,
             seconds: Int, kilograms: Double?, date: Date = .now) -> WorkoutEntry? {
        guard exercise.muscles.contains(muscle), (1...20).contains(sets),
              (1...100).contains(reps), (5...3600).contains(seconds),
              kilograms.map({ $0.isFinite && $0 >= 0 && $0 <= 1500 }) ?? true else {
            error = "Check your sets, reps and weight, then try again."
            return nil
        }
        let entry = WorkoutEntry(id: UUID(), date: date, exerciseID: exercise.id,
                                 exerciseName: exercise.name, muscle: muscle, sets: sets, reps: reps,
                                 seconds: exercise.timed ? seconds : nil, kilograms: kilograms)
        return persist(entries + [entry]) ? entry : nil
    }

    @discardableResult
    func remove(_ entry: WorkoutEntry) -> Bool { persist(entries.filter { $0.id != entry.id }) }

    private func persist(_ updated: [WorkoutEntry]) -> Bool {
        guard canWrite else { return false }
        do {
            let data = try JSONEncoder().encode(updated)
            try data.write(to: url, options: .atomic)
            entries = updated
            error = nil
            return true
        } catch {
            self.error = "Your workout could not be saved. Please try again."
            return false
        }
    }
}
