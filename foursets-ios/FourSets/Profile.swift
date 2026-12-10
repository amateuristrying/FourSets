import Foundation
import Combine

enum Diet: String, Codable, CaseIterable, Identifiable {
    case vegetarian, nonVegetarian = "non-vegetarian"
    var id: String { rawValue }
    var title: String { self == .vegetarian ? "Vegetarian" : "Non-vegetarian" }
    var symbol: String { self == .vegetarian ? "leaf" : "fish" }
}

/// The eight groups people rate during setup, each mapped onto the sculpt's regions.
enum MuscleGroup: String, Codable, CaseIterable, Identifiable {
    case chest, abs, legs, back, shoulders, biceps, triceps, forearms
    var id: String { rawValue }
    var title: String { rawValue.capitalized }
    var regions: [MuscleRegion] {
        switch self {
        case .chest: [.chest]
        case .abs: [.abs]
        case .legs: [.quads, .glutes, .hams]
        case .back: [.back, .traps]
        case .shoulders: [.shoulders]
        case .biceps: [.biceps]
        case .triceps: [.triceps]
        case .forearms: [.forearms]
        }
    }
}

/// What a day of the week is for. Sunday is always a rest day. Same values as Android.
enum SplitDay: String, Codable, CaseIterable, Identifiable {
    case rest, push, pull, legs, upper, lower, fullBody = "full", chest, back, shoulders, arms, abs
    var id: String { rawValue }

    var title: String {
        switch self {
        case .rest: "Rest"
        case .push: "Push"
        case .pull: "Pull"
        case .legs: "Legs"
        case .upper: "Upper body"
        case .lower: "Lower body"
        case .fullBody: "Full body"
        case .chest: "Chest"
        case .back: "Back"
        case .shoulders: "Shoulders"
        case .arms: "Arms"
        case .abs: "Abs"
        }
    }

    var groups: [MuscleGroup] {
        switch self {
        case .rest: []
        case .push: [.chest, .shoulders, .triceps]
        case .pull: [.back, .biceps, .forearms]
        case .legs: [.legs]
        case .upper: [.chest, .back, .shoulders, .biceps, .triceps]
        case .lower: [.legs, .abs]
        case .fullBody: MuscleGroup.allCases
        case .chest: [.chest]
        case .back: [.back]
        case .shoulders: [.shoulders]
        case .arms: [.biceps, .triceps, .forearms]
        case .abs: [.abs]
        }
    }

    var muscles: String { groups.isEmpty ? "Recovery" : groups.map(\.title).joined(separator: " · ") }
    /// e.g. "Push · Chest · Shoulders · Triceps", "Chest" or "Rest day".
    var summary: String { self == .rest ? "Rest day" : muscles == title ? title : "\(title) · \(muscles)" }
    /// Fits under a date in the week strip.
    var short: String {
        switch self {
        case .upper: "Upper"
        case .lower: "Lower"
        case .fullBody: "Full"
        case .shoulders: "Delts"
        default: title
        }
    }
}

enum SplitPreset: CaseIterable, Identifiable {
    case pushPullLegs, broSplit, upperLower, fullBody
    var id: Self { self }
    var title: String {
        switch self {
        case .pushPullLegs: "Push · Pull · Legs"
        case .broSplit: "Bro split"
        case .upperLower: "Upper · Lower"
        case .fullBody: "Full body"
        }
    }
    var days: [SplitDay] {
        switch self {
        case .pushPullLegs: [.push, .pull, .legs, .push, .pull, .legs]
        case .broSplit: [.chest, .back, .shoulders, .legs, .arms, .abs]
        case .upperLower: [.upper, .lower, .rest, .upper, .lower, .rest]
        case .fullBody: [.fullBody, .rest, .fullBody, .rest, .fullBody, .rest]
        }
    }
    static func matching(_ days: [SplitDay]) -> SplitPreset? { allCases.first { $0.days == days } }
}

struct AccountInfo: Codable, Equatable {
    var method: String
    var email: String
    var methodTitle: String { method == Self.google ? "Google" : "Email" }
    static let google = "google"
    static let email = "email"
}

enum BMICategory: String {
    case underweight = "Underweight", healthy = "Healthy range", overweight = "Overweight", obese = "Obese"
}

enum BodyMetrics {
    static let heightRange = 100.0...250.0
    static let weightRange = 25.0...350.0

    static func bmi(heightCm: Double?, weightKg: Double?) -> Double? {
        guard let heightCm, let weightKg, heightRange.contains(heightCm), weightRange.contains(weightKg) else { return nil }
        let metres = heightCm / 100
        return weightKg / (metres * metres)
    }

    static func category(_ bmi: Double) -> BMICategory {
        switch bmi {
        case ..<18.5: .underweight
        case ..<25: .healthy
        case ..<30: .overweight
        default: .obese
        }
    }

    /// Accepts a comma as the decimal separator.
    static func parse(_ text: String) -> Double? {
        Double(text.trimmingCharacters(in: .whitespaces).replacingOccurrences(of: ",", with: ".")).flatMap { $0.isFinite ? $0 : nil }
    }
}

struct Profile: Codable, Equatable {
    var account: AccountInfo?
    var heightCm: Double?
    var weightKg: Double?
    var diet: Diet?
    /// The user's own 1–10 rating of each group's muscle mass.
    var ratings: [String: Int] = [:]
    /// Monday to Saturday.
    var schedule: [SplitDay] = SplitPreset.pushPullLegs.days
    var completed = false

    static let defaultRating = 5

    var bmi: Double? { BodyMetrics.bmi(heightCm: heightCm, weightKg: weightKg) }
    func rating(_ group: MuscleGroup) -> Int { min(10, max(1, ratings[group.rawValue] ?? Self.defaultRating)) }
    /// People tend to rate themselves a little high, so one point comes off every rating.
    func score(_ group: MuscleGroup) -> Int { rating(group) - 1 }
    /// The three least developed groups, lowest score first; ties keep the catalogue order.
    var focus: [MuscleGroup] {
        let ordered = MuscleGroup.allCases.enumerated().sorted { a, b in
            let left = score(a.element), right = score(b.element)
            return left != right ? left < right : a.offset < b.offset
        }
        return ordered.prefix(3).map(\.element)
    }

    /// Split for a calendar weekday (1 = Sunday … 7 = Saturday).
    func split(weekday: Int) -> SplitDay {
        guard weekday != 1 else { return .rest }
        let index = weekday - 2
        return schedule.indices.contains(index) ? schedule[index] : .rest
    }

    func split(on date: Date, calendar: Calendar = .current) -> SplitDay {
        split(weekday: calendar.component(.weekday, from: date))
    }
}

/// The profile from setup, kept on the device beside the journal.
@MainActor
final class ProfileStore: ObservableObject {
    @Published private(set) var profile = Profile()
    @Published private(set) var error: String?
    private let url: URL
    private var writable = true

    init(url: URL? = nil) {
        self.url = url ?? JournalFiles.url("foursets-profile.json")
        do {
            if FileManager.default.fileExists(atPath: self.url.path) {
                profile = try JSONDecoder().decode(Profile.self, from: Data(contentsOf: self.url))
            }
        } catch {
            writable = false
            self.error = "Your profile could not be opened. Your saved file has been kept. Please reopen FourSets."
        }
        #if DEBUG
        // UI tests that start at Home skip setup with an in-memory profile.
        if url == nil, ProcessInfo.processInfo.arguments.contains("-skip-setup"), !profile.completed {
            profile = Profile(heightCm: 178, weightKg: 74, diet: .nonVegetarian, completed: true)
        }
        #endif
    }

    @discardableResult func save(_ next: Profile) -> Bool {
        guard writable else { return false }
        var clean = next
        clean.schedule = Array((next.schedule + Array(repeating: .rest, count: 6)).prefix(6))
        clean.ratings = next.ratings.mapValues { min(10, max(1, $0)) }
        do {
            try JSONEncoder().encode(clean).write(to: url, options: [.atomic, .completeFileProtectionUntilFirstUserAuthentication])
            profile = clean; error = nil; return true
        } catch {
            self.error = "Could not save your profile. Please try again."; return false
        }
    }
}
