import SwiftUI
import Charts

struct DashboardScreen: View {
    @ObservedObject var workouts: WorkoutStore
    @ObservedObject var health: HealthDataStore
    @State private var period = 7
    @State private var selectedDay: Date?
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    private var insights: TrainingInsights { TrainingInsights(entries: workouts.entries, days: period) }

    var body: some View {
        SectionPage {
            SectionHeading(section: .dashboard, eyebrow: "The bigger picture", message: "See the work. Understand your rhythm.")
            Picker("Time period", selection: $period) {
                Text("7 days").tag(7); Text("30 days").tag(30)
            }.pickerStyle(.segmented).screenReveal(2)
            VStack(alignment: .leading, spacing: 22) {
                HStack {
                    MetricValue(value: "\(insights.activeDays)", title: "training days")
                    MetricValue(value: "\(insights.totalSets)", title: "sets logged")
                }
                Chart(insights.days) { day in
                    BarMark(x: .value("Day", day.date, unit: .day), y: .value("Sets", day.sets))
                        .foregroundStyle(Brand.ink.gradient).cornerRadius(3)
                    if let selectedDay, Calendar.current.isDate(day.date, inSameDayAs: selectedDay) {
                        RuleMark(x: .value("Selected day", day.date, unit: .day))
                            .foregroundStyle(Brand.secondary.opacity(0.6)).lineStyle(StrokeStyle(lineWidth: 1, dash: [3]))
                    }
                }
                .chartXSelection(value: $selectedDay)
                .chartYScale(domain: 0...max(4, (insights.days.map(\.sets).max() ?? 0)))
                .chartXAxis { AxisMarks(values: .stride(by: .day, count: period == 7 ? 1 : 7)) { _ in AxisValueLabel(format: .dateTime.day()) } }
                .chartYAxis { AxisMarks(position: .leading) }
                .frame(height: 150)
                .accessibilityLabel("Sets by day")
                .accessibilityValue("\(insights.totalSets) sets across \(insights.activeDays) days")
                if let selectedDay, let day = insights.days.first(where: { Calendar.current.isDate($0.date, inSameDayAs: selectedDay) }) {
                    Text("\(day.date.formatted(.dateTime.month(.abbreviated).day())) · \(day.sets) sets")
                        .font(.caption.weight(.semibold)).accessibilityIdentifier("dashboard.selectedDay")
                }
                Text(insights.totalSets == 0 ? "Log your first workout on Home to start your chart." : "\(insights.volume.formatted(.number.precision(.fractionLength(0)))) kg of recorded volume · weight × reps × sets")
                    .font(.caption).foregroundStyle(Brand.secondary)
            }.journalCard().screenReveal(3)

            VStack(alignment: .leading, spacing: 16) {
                Label("From Apple Health", systemImage: "heart.text.clipboard").font(.headline)
                Text("Bring in readings your watch or health band shares with Apple Health.")
                    .font(.subheadline).foregroundStyle(Brand.secondary)
                Button {
                    Task { await health.connect() }
                } label: {
                    HStack { Text(health.requested ? "Manage connection" : "Connect Apple Health"); Spacer(); if health.loading { ProgressView() } else { Image(systemName: "arrow.up.right") } }
                }.buttonStyle(.bordered).disabled(health.loading).accessibilityIdentifier("health.connect")
                StoreError(message: health.message)
                healthRow("Steps", key: "steps", unit: "steps", symbol: "figure.walk")
                healthRow("Active energy", key: "energy", unit: "kcal", symbol: "flame")
                healthRow("Heart rate", key: "heart", unit: "BPM", symbol: "heart")
                healthRow("Blood oxygen", key: "oxygen", unit: "% SpO₂", symbol: "drop", multiplier: 100)
                healthRow("Sleep", key: "sleep", unit: "hr", symbol: "bed.double")
                Text("Missing readings mean there are no samples available to FourSets, or read access wasn’t shared. Change access in Health → your profile → Apps → FourSets.")
                    .font(.caption).foregroundStyle(Brand.secondary)
            }.journalCard().screenReveal(4)
            VStack(alignment: .leading, spacing: 16) {
                HStack { SmallLabel(title: "Muscle balance"); Spacer(); Text("SETS").font(.caption2.monospaced()).foregroundStyle(Brand.secondary) }
                ForEach(MuscleRegion.allCases) { muscle in
                    let sets = insights.sets(for: muscle)
                    HStack(spacing: 10) {
                        Text(muscle.title).font(.caption).frame(width: 76, alignment: .leading)
                        GeometryReader { geometry in
                            Capsule().fill(Brand.ink.opacity(0.08))
                            Capsule().fill(Brand.ink.opacity(sets == 0 ? 0 : 0.8))
                                .frame(width: geometry.size.width * CGFloat(sets) / CGFloat(max(1, MuscleRegion.allCases.map { insights.sets(for: $0) }.max() ?? 1)))
                        }.frame(height: 5).accessibilityHidden(true)
                        Text("\(sets)").font(.caption.monospacedDigit()).frame(width: 25, alignment: .trailing)
                    }.accessibilityElement(children: .combine)
                }
                Text("Sets are attributed to the muscle you selected when logging. This shows activity, not recovery.")
                    .font(.caption).foregroundStyle(Brand.secondary)
            }.journalCard().screenReveal(5)


        }
        .animation(reduceMotion ? nil : .smooth(duration: 0.35), value: period)
        .onChange(of: period) { _, _ in selectedDay = nil }
        .task { await health.refresh() }
        .refreshable { await health.refresh() }
        .onChange(of: scenePhase) { _, phase in if phase == .active { Task { await health.refresh() } } }
    }

    private func healthRow(_ title: String, key: String, unit: String, symbol: String, multiplier: Double = 1) -> some View {
        VStack(alignment: .leading, spacing: 6) {
            Divider().overlay(Brand.ink.opacity(0.1))
            HStack {
                Label(title, systemImage: symbol).font(.subheadline)
                Spacer()
                if let reading = health.readings[key] {
                    Text("\((reading.value * multiplier).formatted(.number.precision(.fractionLength(key == "sleep" ? 1 : 0)))) \(unit)")
                        .font(.subheadline.weight(.semibold)).monospacedDigit()
                } else { Text("—").foregroundStyle(Brand.secondary) }
            }
            if let reading = health.readings[key] {
                Text("\(reading.source) · \(reading.date.formatted(date: .abbreviated, time: .shortened))")
                    .font(.caption2).foregroundStyle(Brand.secondary)
            } else { Text(health.requested ? "No shared reading" : "Connect to see your readings").font(.caption2).foregroundStyle(Brand.secondary) }
        }.accessibilityElement(children: .combine)
    }
}
