import XCTest
import SwiftUI
import MetalKit
@testable import FourSets

final class PersonalScreensTests: XCTestCase {
    private func url() -> URL { FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString + ".json") }

    @MainActor func testMealPlanPersistenceEditingDeletionAndValidation() throws {
        let file = url(); defer { try? FileManager.default.removeItem(at: file) }
        let store = PersonalStore(url: file)
        var meal = MealEntry(date: .now, name: "Lunch", notes: "Rice and lentils", servings: 1.5,
                             caloriesPerServing: 400, proteinPerServing: 18, photo: Data([1,2,3]))
        XCTAssertTrue(store.save(meal))
        XCTAssertEqual(store.meals[0].calories, 600)
        XCTAssertEqual(store.meals[0].protein, 27)
        meal.servings = 2
        XCTAssertTrue(store.save(meal))
        XCTAssertEqual(store.meals.count, 1)
        let plan = PlannedWorkout(title: "Upper body", date: .now, muscles: [.chest, .back], notes: "Easy session")
        XCTAssertTrue(store.save(plan))
        let restored = PersonalStore(url: file)
        XCTAssertEqual(restored.meals[0], meal)
        XCTAssertEqual(restored.plans[0], plan)
        meal.caloriesPerServing = .nan
        XCTAssertFalse(restored.save(meal))
        XCTAssertEqual(restored.meals[0].calories, 800)
        XCTAssertTrue(restored.removeMeal(meal.id))
        XCTAssertTrue(restored.removePlan(plan.id))
        XCTAssertTrue(PersonalStore(url: file).meals.isEmpty)
        XCTAssertTrue(PersonalStore(url: file).plans.isEmpty)
    }

    @MainActor func testPersonalStorePreservesUnreadableFilesAndReportsFailedWrites() throws {
        let file = url(); defer { try? FileManager.default.removeItem(at: file) }
        let original = Data("not json".utf8); try original.write(to: file)
        let store = PersonalStore(url: file)
        let meal = MealEntry(date: .now, name: "Meal", notes: "", servings: 1, caloriesPerServing: 20)
        XCTAssertFalse(store.save(meal))
        XCTAssertEqual(try Data(contentsOf: file), original)
        let impossible = PersonalStore(url: file.appendingPathComponent("missing.json"))
        XCTAssertFalse(impossible.save(meal))
        XCTAssertTrue(impossible.meals.isEmpty)
        XCTAssertNotNil(impossible.error)
    }

    func testInsightsUseCalendarDaysExcludeFutureAndDoNotDoubleCountCompoundMuscles() {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "America/New_York")!
        let now = calendar.date(from: DateComponents(year: 2026, month: 11, day: 4, hour: 12))!
        func entry(_ offset: Int, sets: Int, timed: Bool = false) -> WorkoutEntry {
            WorkoutEntry(id: UUID(), date: calendar.date(byAdding: .day, value: offset, to: now)!, exerciseID: "bench-press", exerciseName: "Bench", muscle: .chest, sets: sets, reps: 10, seconds: timed ? 30 : nil, kilograms: 20)
        }
        let insights = TrainingInsights(entries: [entry(0, sets: 3), entry(-6, sets: 4), entry(-7, sets: 10), entry(1, sets: 9), entry(-1, sets: 2, timed: true)], now: now, calendar: calendar)
        XCTAssertEqual(insights.totalSets, 9)
        XCTAssertEqual(insights.activeDays, 3)
        XCTAssertEqual(insights.days.count, 7)
        XCTAssertEqual(insights.sets(for: .triceps), 0)
        XCTAssertEqual(insights.volume, 1400)
        let map = TrainingMap(insights)
        XCTAssertEqual(map.first[0], 1)
        XCTAssertEqual(map.first[1], 0)
    }

    func testOverlappingSleepSourcesCountEachMinuteOnce() {
        let date = Date(timeIntervalSince1970: 0)
        let intervals = [DateInterval(start: date, duration: 120), DateInterval(start: date.addingTimeInterval(60), duration: 180),
                         DateInterval(start: date.addingTimeInterval(300), duration: 60)]
        XCTAssertEqual(HealthDataStore.mergedDuration(intervals), 300)
        XCTAssertEqual(HealthDataStore.mergedDuration([]), 0)
    }

    @MainActor func testActivityRenderingChangesColourWithoutChangingPicking() throws {
        let device = try XCTUnwrap(MTLCreateSystemDefaultDevice())
        let renderer = try AnatomyRenderer(device: device)
        let size = CGSize(width: 328, height: 510)
        let before = try renderer.snapshot(size: size).image.pngData()
        let hit = try renderer.surfacePoint(at: CGPoint(x: 131, y: 143), size: size)
        let entry = WorkoutEntry(id: UUID(), date: .now, exerciseID: "bench-press", exerciseName: "Bench", muscle: .chest, sets: 3, reps: 10, seconds: nil, kilograms: nil)
        renderer.activity = TrainingMap(TrainingInsights(entries: [entry]))
        let after = try renderer.snapshot(size: size).image
        XCTAssertNotEqual(before, after.pngData())
        XCTAssertEqual(hit, try renderer.surfacePoint(at: CGPoint(x: 131, y: 143), size: size))
        let attachment = XCTAttachment(image: after); attachment.name = "activity-front"; attachment.lifetime = .keepAlways; add(attachment)
        renderer.yaw = .pi
        let back = XCTAttachment(image: try renderer.snapshot(size: size).image)
        back.name = "activity-back"; back.lifetime = .keepAlways; add(back)
    }

    @MainActor func testPhotoIsDownsampledBeforeArchiving() async throws {
        let format = UIGraphicsImageRendererFormat(); format.scale = 1
        let original = UIGraphicsImageRenderer(size: CGSize(width: 2048, height: 1024), format: format).image { context in
            UIColor.systemGreen.setFill(); context.fill(CGRect(x: 0, y: 0, width: 2048, height: 1024))
        }
        let source = try XCTUnwrap(original.pngData())
        let prepared = try await FoodAssistance.preparePhoto(source)
        let image = try XCTUnwrap(UIImage(data: prepared)?.cgImage)
        XCTAssertEqual(image.width, 1024); XCTAssertEqual(image.height, 512)
    }

    @MainActor func testOnDeviceMealEstimateWhenAvailable() async throws {
        guard FoodAssistance.available else { throw XCTSkip("Apple Intelligence is unavailable in this runtime") }
        let estimate: FoodEstimate
        do {
            estimate = try await FoodAssistance.estimate(description: "One banana", portion: "120 grams edible banana", preparation: "Raw, peeled, no additions")
        } catch {
            #if targetEnvironment(simulator)
            // Simulators can report the system model as available without its model assets.
            throw XCTSkip("Apple Intelligence reports available, but this simulator has no on-device model assets: \(error)")
            #else
            throw error
            #endif
        }
        XCTAssertTrue((1...10000).contains(estimate.calories))
        XCTAssertTrue((0...1000).contains(estimate.protein))
        XCTAssertFalse(estimate.assumptions.isEmpty)
        let attachment = XCTAttachment(string: "Runtime sample, not a nutritional accuracy evaluation: \(estimate.calories) kcal, \(estimate.protein) g protein. \(estimate.assumptions)")
        attachment.name = "on-device-food-estimate"; attachment.lifetime = .keepAlways; add(attachment)
    }

    @MainActor func testRenderNewSectionsInBothThemesAndSmallAccessibleLayout() async throws {
        let workoutURL = url(), personalURL = url()
        defer { try? FileManager.default.removeItem(at: workoutURL); try? FileManager.default.removeItem(at: personalURL) }
        let workouts = WorkoutStore(url: workoutURL), personal = PersonalStore(url: personalURL)
        for (offset, muscle, exercise) in [(0, MuscleRegion.chest, "bench-press"), (-2, .back, "pull-up"), (-4, .quads, "back-squat")] {
            workouts.log(Exercise.catalog.first { $0.id == exercise }!, muscle: muscle, sets: 4, reps: 10, seconds: 30, kilograms: 25, date: Calendar.current.date(byAdding: .day, value: offset, to: .now)!)
        }
        personal.save(MealEntry(date: .now, name: "Rice, dal & vegetables", notes: "Homemade", servings: 1, caloriesPerServing: 520, proteinPerServing: 19))
        personal.save(PlannedWorkout(title: "Leg day", date: Date.now.addingTimeInterval(86400), muscles: [.quads, .hams], notes: "Squat and hinge"))
        for section in [HomeSection.timeline, .dashboard, .nutrition, .socials] {
            for scheme in [ColorScheme.dark, .light] {
                try await snapshot(HomeScreen(appearance: .constant(scheme == .dark ? .dark : .light), initialSection: section, workouts: workouts, personal: personal), name: "\(section.title.lowercased())-\(scheme == .dark ? "dark" : "light")", size: CGSize(width: 402, height: 778), scheme: scheme)
            }
        }
        try await snapshot(HomeScreen(appearance: .constant(.light), initialSection: .dashboard, workouts: workouts, personal: personal), name: "dashboard-small", size: CGSize(width: 320, height: 548), scheme: .light)
        try await snapshot(HomeScreen(appearance: .constant(.dark), initialSection: .nutrition, workouts: workouts, personal: personal).environment(\.dynamicTypeSize, .accessibility3), name: "nutrition-accessible", size: CGSize(width: 402, height: 778), scheme: .dark)
    }

    @MainActor private func snapshot<V: View>(_ view: V, name: String, size: CGSize, scheme: ColorScheme) async throws {
        let host = UIHostingController(rootView: view.environment(\.colorScheme, scheme))
        host.safeAreaRegions = []; host.overrideUserInterfaceStyle = scheme == .dark ? .dark : .light
        let window = UIWindow(frame: CGRect(origin: .zero, size: size))
        window.rootViewController = host; window.isHidden = false; host.view.frame = window.bounds; host.view.layoutIfNeeded()
        try await Task.sleep(for: .milliseconds(1100))
        let image = UIGraphicsImageRenderer(size: size).image { _ in host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true) }
        let attachment = XCTAttachment(image: image); attachment.name = name; attachment.lifetime = .keepAlways; add(attachment)
        window.isHidden = true
    }
}
