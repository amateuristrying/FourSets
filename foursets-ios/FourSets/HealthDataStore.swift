import HealthKit
import Combine

struct HealthReading {
    let value: Double
    let date: Date
    let source: String
}

@MainActor
final class HealthDataStore: ObservableObject {
    @Published private(set) var readings: [String: HealthReading] = [:]
    @Published private(set) var loading = false
    @Published private(set) var message: String?
    @Published private(set) var requested = UserDefaults.standard.bool(forKey: "foursets.health.requested")
    private let store = HKHealthStore()
    var available: Bool { HKHealthStore.isHealthDataAvailable() }

    private let identifiers: [HKQuantityTypeIdentifier] = [.stepCount, .activeEnergyBurned, .heartRate, .oxygenSaturation]

    func connect() async {
        guard available else { message = "Apple Health is not available on this device."; return }
        guard !loading else { return }
        loading = true
        defer { loading = false }
        do {
            var types = Set<HKObjectType>(identifiers.compactMap(HKObjectType.quantityType(forIdentifier:)))
            if let sleep = HKObjectType.categoryType(forIdentifier: .sleepAnalysis) { types.insert(sleep) }
            try await store.requestAuthorization(toShare: [], read: types)
            // Request completion is NOT proof of read permission; HealthKit keeps
            // denied reads indistinguishable from absent samples.
            requested = true
            UserDefaults.standard.set(true, forKey: "foursets.health.requested")
            await loadReadings()
        } catch { message = "Apple Health could not be opened. You can try connecting again." }
    }

    func refresh() async {
        guard requested, available, !loading else { return }
        loading = true
        defer { loading = false }
        await loadReadings()
    }

    private func loadReadings() async {
        message = nil
        var next: [String: HealthReading] = [:]
        let now = Date.now
        let today = Calendar.current.startOfDay(for: now)
        do {
            next["steps"] = try await sum(.stepCount, unit: .count(), from: today, to: now)
            next["energy"] = try await sum(.activeEnergyBurned, unit: .kilocalorie(), from: today, to: now)
            next["heart"] = try await latest(.heartRate, unit: .count().unitDivided(by: .minute()), now: now)
            next["oxygen"] = try await latest(.oxygenSaturation, unit: .percent(), now: now)
            next["sleep"] = try await sleep(now: now)
        } catch { message = "Some readings could not be refreshed. Pull down to try again." }
        readings = next
    }

    private func sum(_ identifier: HKQuantityTypeIdentifier, unit: HKUnit, from start: Date, to end: Date) async throws -> HealthReading? {
        guard let type = HKQuantityType.quantityType(forIdentifier: identifier) else { return nil }
        return try await withCheckedThrowingContinuation { continuation in
            let predicate = HKQuery.predicateForSamples(withStart: start, end: end, options: .strictStartDate)
            let query = HKStatisticsQuery(quantityType: type, quantitySamplePredicate: predicate, options: .cumulativeSum) { _, result, error in
                if let error { continuation.resume(throwing: error); return }
                continuation.resume(returning: result?.sumQuantity().map {
                    HealthReading(value: $0.doubleValue(for: unit), date: end, source: "Apple Health · today")
                })
            }
            store.execute(query)
        }
    }

    private func latest(_ identifier: HKQuantityTypeIdentifier, unit: HKUnit, now: Date) async throws -> HealthReading? {
        guard let type = HKQuantityType.quantityType(forIdentifier: identifier) else { return nil }
        return try await withCheckedThrowingContinuation { continuation in
            let start = Calendar.current.date(byAdding: .day, value: -30, to: now)!
            let query = HKSampleQuery(sampleType: type, predicate: HKQuery.predicateForSamples(withStart: start, end: now), limit: 1,
                                      sortDescriptors: [NSSortDescriptor(key: HKSampleSortIdentifierEndDate, ascending: false)]) { _, results, error in
                if let error { continuation.resume(throwing: error); return }
                let sample = results?.first as? HKQuantitySample
                continuation.resume(returning: sample.map {
                    HealthReading(value: $0.quantity.doubleValue(for: unit), date: $0.endDate, source: $0.sourceRevision.source.name)
                })
            }
            store.execute(query)
        }
    }

    private func sleep(now: Date) async throws -> HealthReading? {
        guard let type = HKCategoryType.categoryType(forIdentifier: .sleepAnalysis) else { return nil }
        let start = now.addingTimeInterval(-24 * 3600)
        return try await withCheckedThrowingContinuation { continuation in
            let query = HKSampleQuery(sampleType: type, predicate: HKQuery.predicateForSamples(withStart: start, end: now),
                                      limit: HKObjectQueryNoLimit, sortDescriptors: nil) { _, results, error in
                if let error { continuation.resume(throwing: error); return }
                let asleep = (results as? [HKCategorySample] ?? []).filter {
                    [HKCategoryValueSleepAnalysis.asleepUnspecified.rawValue, HKCategoryValueSleepAnalysis.asleepCore.rawValue,
                     HKCategoryValueSleepAnalysis.asleepDeep.rawValue, HKCategoryValueSleepAnalysis.asleepREM.rawValue].contains($0.value)
                }
                let intervals = asleep.map { DateInterval(start: max(start, $0.startDate), end: min(now, $0.endDate)) }
                let duration = Self.mergedDuration(intervals)
                continuation.resume(returning: duration > 0 ? HealthReading(value: duration / 3600, date: now, source: "Apple Health · last 24 hours") : nil)
            }
            store.execute(query)
        }
    }

    /// Multiple devices/stages can overlap. Count each sleeping minute once.
    nonisolated static func mergedDuration(_ intervals: [DateInterval]) -> TimeInterval {
        let sorted = intervals.filter { $0.duration > 0 }.sorted { $0.start < $1.start }
        guard var current = sorted.first else { return 0 }
        var total: TimeInterval = 0
        for interval in sorted.dropFirst() {
            if interval.start <= current.end {
                current = DateInterval(start: current.start, end: max(current.end, interval.end))
            } else { total += current.duration; current = interval }
        }
        return total + current.duration
    }
}
