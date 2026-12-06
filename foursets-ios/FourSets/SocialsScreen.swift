import SwiftUI

struct SocialsScreen: View {
    @ObservedObject var workouts: WorkoutStore
    @AppStorage("foursets.weeklyGoal") private var weeklyGoal = 3
    private var insights: TrainingInsights { TrainingInsights(entries: workouts.entries) }
    var body: some View {
        SectionPage {
            SectionHeading(section: .socials, eyebrow: "Progress worth sharing", message: "Your own pace. A little encouragement.")
            VStack(alignment: .leading, spacing: 20) {
                HStack { SmallLabel(title: "Your weekly recap"); Spacer(); Image(systemName: "arrow.up.right") }
                Text(insights.activeDays == 0 ? "Your next chapter\nstarts with a set." : "You showed up\n\(insights.activeDays) \(insights.activeDays == 1 ? "day" : "days").")
                    .font(Brand.headline(30)).fixedSize(horizontal: false, vertical: true)
                HStack {
                    MetricValue(value: "\(insights.totalSets)", title: "sets logged")
                    MetricValue(value: "\(insights.muscleCount)", title: "muscle groups")
                }
                Text("LAST 7 DAYS").font(.caption2.monospaced()).tracking(2).foregroundStyle(Brand.secondary)
                ShareLink(item: insights.recap) {
                    Label("Share my recap", systemImage: "square.and.arrow.up").frame(maxWidth: .infinity).padding(.vertical, 8)
                }.buttonStyle(.borderedProminent).tint(Brand.ink).foregroundStyle(Brand.onInk)
                    .accessibilityIdentifier("social.share")
                Text("Only this workout summary is shared. Health readings, meal photos and notes stay private.").font(.caption).foregroundStyle(Brand.secondary)
            }.journalCard().screenReveal(3)
            VStack(alignment: .leading, spacing: 18) {
                SmallLabel(title: "A promise to yourself")
                HStack(alignment: .firstTextBaseline) {
                    Text("\(insights.activeDays)").font(.system(size: 46, weight: .semibold, design: .rounded))
                    Text("/ \(weeklyGoal) days").font(.title3).foregroundStyle(Brand.secondary)
                }
                ProgressView(value: min(Double(insights.activeDays), Double(weeklyGoal)), total: Double(weeklyGoal)).tint(Brand.ink)
                Stepper("Weekly intention", value: $weeklyGoal, in: 1...7).font(.subheadline)
                    .accessibilityValue("\(weeklyGoal) training days").accessibilityIdentifier("social.goal")
                Text("A personal target for the last 7 days. Adjust it to the time you want to make for training.").font(.caption).foregroundStyle(Brand.secondary)
            }.journalCard().screenReveal(4)
            VStack(alignment: .leading, spacing: 18) {
                SmallLabel(title: "Small milestones")
                milestone("First entry", detail: "One movement, recorded.", earned: !workouts.entries.isEmpty, symbol: "spark")
                milestone("Three training days", detail: "Three days with logged sets in the last week.", earned: insights.activeDays >= 3, symbol: "calendar.badge.checkmark")
                milestone("A hundred sets", detail: "100 sets across your saved journal.", earned: workouts.entries.reduce(0) { $0 + $1.sets } >= 100, symbol: "flag.checkered")
            }.journalCard().screenReveal(5)
            Text("For now, your circle starts with the people you share with. FourSets has no public profile or social feed.")
                .font(.caption).foregroundStyle(Brand.secondary).screenReveal(6)
        }
    }
    private func milestone(_ title: String, detail: String, earned: Bool, symbol: String) -> some View {
        HStack(spacing: 14) {
            Image(systemName: earned ? symbol : "circle.dashed").font(.title2).frame(width: 38)
            VStack(alignment: .leading, spacing: 4) {
                Text(title).font(.subheadline.weight(.semibold))
                Text(detail).font(.caption).foregroundStyle(Brand.secondary)
            }
            Spacer(minLength: 0)
            if earned { Image(systemName: "checkmark").font(.caption) }
        }.opacity(earned ? 1 : 0.65).accessibilityElement(children: .combine)
            .accessibilityValue(earned ? "Earned" : "Not yet earned")
    }
}
