import simd

/// Relative logged activity, not a recovery or readiness score. The denominator
/// is the largest selected-muscle set count in the same seven-day period.
struct TrainingMap {
    var first = SIMD4<Float>(repeating: 0)
    var second = SIMD4<Float>(repeating: 0)
    var third = SIMD4<Float>(repeating: 0)
    static let empty = TrainingMap()
    private init() {}
    init(_ insights: TrainingInsights) {
        let maximum = max(1, MuscleRegion.allCases.map { insights.sets(for: $0) }.max() ?? 1)
        for (index, muscle) in MuscleRegion.allCases.enumerated() {
            let value = Float(insights.sets(for: muscle)) / Float(maximum)
            if index < 4 { first[index] = value }
            else if index < 8 { second[index - 4] = value }
            else { third[index - 8] = value }
        }
    }
}
