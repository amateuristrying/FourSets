import XCTest
import MetalKit
@testable import FourSets

final class MuscleInteractionTests: XCTestCase {
    func testVisibleSurfacePickingForEveryRequestedMuscle() throws {
        let renderer = try AnatomyRenderer(device: XCTUnwrap(MTLCreateSystemDefaultDevice()))
        let model = try BodyModel.shared.get()
        let samples: [(MuscleRegion, Float, Float, Float)] = [
            (.chest, -0.07, 0.755, 0), (.shoulders, -0.143, 0.785, 0),
            (.traps, -0.06, 0.823, 0), (.biceps, -0.16, 0.683, 0),
            (.forearms, -0.205, 0.583, 0), (.abs, 0, 0.625, 0),
            (.quads, -0.06, 0.38, 0), (.back, 0.06, 0.70, .pi),
            (.triceps, -0.17, 0.67, .pi), (.glutes, -0.065, 0.495, .pi),
            (.hams, -0.065, 0.37, .pi)
        ]
        for size in [CGSize(width: 328, height: 540), CGSize(width: 250, height: 320)] {
            for (muscle, x, y, yaw) in samples {
                renderer.yaw = yaw
                let screen = BodyProjection.project(SIMD3(x, y, 0), yaw: yaw, size: size, radius: model.radius)
                let hit = try XCTUnwrap(renderer.surfacePoint(at: screen, size: size), "No mesh hit for \(muscle)")
                XCTAssertEqual(MuscleRegion.at(hit), muscle, "\(muscle) resolved to \(hit)")
            }
        }
    }

    func testPickingRejectsBackgroundAndOccludesFrontMusclesFromBehind() throws {
        let renderer = try AnatomyRenderer(device: XCTUnwrap(MTLCreateSystemDefaultDevice()))
        let model = try BodyModel.shared.get()
        let size = CGSize(width: 328, height: 540)
        XCTAssertNil(try renderer.surfacePoint(at: CGPoint(x: 2, y: 2), size: size))
        XCTAssertNil(try renderer.surfacePoint(at: CGPoint(x: -2, y: 200), size: size))
        let head = BodyProjection.project(SIMD3(0, 0.94, 0), yaw: 0, size: size, radius: model.radius)
        XCTAssertNil(MuscleRegion.at(try XCTUnwrap(renderer.surfacePoint(at: head, size: size))))
        for angle: Float in [0, .pi / 6, -.pi / 6, .pi * 2] {
            renderer.yaw = angle
            let chest = BodyProjection.project(SIMD3(-0.065, 0.755, 0.075), yaw: angle, size: size, radius: model.radius)
            XCTAssertEqual(MuscleRegion.at(try XCTUnwrap(renderer.surfacePoint(at: chest, size: size))), .chest)
        }
        renderer.yaw = .pi
        let chestThroughBack = BodyProjection.project(SIMD3(-0.065, 0.73, 0.075), yaw: .pi, size: size, radius: model.radius)
        XCTAssertEqual(MuscleRegion.at(try XCTUnwrap(renderer.surfacePoint(at: chestThroughBack, size: size))), .back)
    }

    func testCalloutStaysInsidePhoneAndLeavesTapVisible() {
        for size in [CGSize(width: 320, height: 548), CGSize(width: 402, height: 778)] {
            for ratio in [0.25, 0.45, 0.65, 0.8] {
                let anchor = CGPoint(x: size.width * 0.45, y: size.height * ratio)
                let rect = MuscleCallout.panelFrame(size: size, anchor: anchor)
                XCTAssertTrue(CGRect(origin: .zero, size: size).contains(rect))
                XCTAssertFalse(rect.contains(anchor), "The callout should not cover the selected muscle")
            }
        }
    }

    func testCatalogCoversEveryMuscleAndFiltersNamesAndEquipment() {
        XCTAssertEqual(Set(Exercise.catalog.map(\.id)).count, Exercise.catalog.count)
        for muscle in MuscleRegion.allCases { XCTAssertGreaterThanOrEqual(Exercise.search("", muscle: muscle).count, 3) }
        XCTAssertEqual(Exercise.search("  BENCH barbell  ", muscle: .chest).map(\.id), ["bench-press"])
        XCTAssertTrue(Exercise.search("bench", muscle: .hams).isEmpty)
        XCTAssertTrue(Exercise.search("zzzz", muscle: .chest).isEmpty)
        XCTAssertEqual(Exercise.search("", muscle: .shoulders).first?.id, "overhead-press")
    }

    @MainActor
    func testLogPersistsAcrossLaunchAndUndoDoesNotRemoveOtherEntries() throws {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString + ".json")
        defer { try? FileManager.default.removeItem(at: url) }
        let store = WorkoutStore(url: url)
        let exercise = try XCTUnwrap(Exercise.catalog.first { $0.id == "bench-press" })
        let old = try XCTUnwrap(store.log(exercise, muscle: .chest, sets: 2, reps: 8, seconds: 30, kilograms: 50,
                                          date: Date.now.addingTimeInterval(-172800)))
        let entry = try XCTUnwrap(store.log(exercise, muscle: .chest, sets: 3, reps: 10, seconds: 30, kilograms: 52.5))
        let restored = WorkoutStore(url: url)
        XCTAssertEqual(restored.entries, [old, entry])
        XCTAssertEqual(restored.today(), [entry])
        XCTAssertTrue(restored.remove(entry))
        XCTAssertEqual(WorkoutStore(url: url).entries, [old])
        XCTAssertNil(store.log(exercise, muscle: .hams, sets: 3, reps: 10, seconds: 30, kilograms: nil))
        XCTAssertNil(store.log(exercise, muscle: .chest, sets: 0, reps: 10, seconds: 30, kilograms: nil))
        XCTAssertNil(store.log(exercise, muscle: .chest, sets: 3, reps: 10, seconds: 30, kilograms: .nan))
    }

    @MainActor
    func testUnreadableOrUnwritableLogDoesNotReportSuccessfulSave() throws {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        defer { try? FileManager.default.removeItem(at: folder) }
        let absent = WorkoutStore(url: folder.appendingPathComponent("missing/workouts.json"))
        let exercise = try XCTUnwrap(Exercise.catalog.first)
        XCTAssertNil(absent.log(exercise, muscle: .chest, sets: 3, reps: 10, seconds: 30, kilograms: nil))
        XCTAssertTrue(absent.entries.isEmpty)
        XCTAssertNotNil(absent.error)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        let url = folder.appendingPathComponent("workouts.json")
        let original = Data("unreadable log".utf8)
        try original.write(to: url)
        let damaged = WorkoutStore(url: url)
        XCTAssertNil(damaged.log(exercise, muscle: .chest, sets: 3, reps: 10, seconds: 30, kilograms: nil))
        XCTAssertEqual(try Data(contentsOf: url), original)
    }
}
