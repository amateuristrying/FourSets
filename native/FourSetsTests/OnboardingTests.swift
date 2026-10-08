import XCTest
import SwiftUI
import UIKit
@testable import FourSets

final class OnboardingTests: XCTestCase {
    func testPullUpKeepsGripsFixedAndArmLengthsConstantThroughTheWholeLoop() {
        func distance(_ a: CGPoint, _ b: CGPoint) -> CGFloat { hypot(a.x - b.x, a.y - b.y) }
        for index in 0...120 {
            let pose = PullUpPose(time: Double(index) / 120 * PullUpPose.duration)
            XCTAssertEqual(distance(pose.leftShoulder, pose.leftElbow), PullUpPose.upperArm, accuracy: 0.001)
            XCTAssertEqual(distance(pose.leftElbow, PullUpPose.leftHand), PullUpPose.forearm, accuracy: 0.001)
            XCTAssertEqual(distance(pose.rightShoulder, pose.rightElbow), PullUpPose.upperArm, accuracy: 0.001)
            XCTAssertEqual(distance(pose.rightElbow, PullUpPose.rightHand), PullUpPose.forearm, accuracy: 0.001)
            XCTAssertEqual(pose.leftElbow.x + pose.rightElbow.x, 360, accuracy: 0.001)
            XCTAssertGreaterThanOrEqual(pose.drop, 0)
            XCTAssertLessThanOrEqual(pose.drop, 80)
        }
        XCTAssertEqual(PullUpPose(time: 0).drop, 0, accuracy: 0.001)
        XCTAssertEqual(PullUpPose(time: 1.8).drop, 80, accuracy: 0.001)
        XCTAssertEqual(PullUpPose(time: 3.6).drop, 0, accuracy: 0.001)
        XCTAssertEqual(PullUpPose(time: 0.001).drop, PullUpPose(time: 3.599).drop, accuracy: 0.001)
    }

    func testPullUpWholeMotionFitsAboveGroundOnSmallAndLargePhones() {
        for size in [CGSize(width: 300, height: 230), CGSize(width: 382, height: 447), CGSize(width: 540, height: 540)] {
            let layout = PullUpSceneLayout(size: size)
            XCTAssertGreaterThanOrEqual(layout.origin.x, 0)
            XCTAssertGreaterThanOrEqual(layout.origin.y, 0)
            XCTAssertLessThanOrEqual(layout.origin.x + 360 * layout.scale, size.width + 0.001)
            XCTAssertLessThanOrEqual(layout.origin.y + 550 * layout.scale, size.height + 0.001)
            // Lowest toe is at stage y=430 plus the maximum 80-point descent.
            XCTAssertLessThan(layout.origin.y + 510 * layout.scale, layout.ground)
        }
    }

    @MainActor
    func testRenderPullUpMotionExtremes() throws {
        let directory = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("OnboardingPreviews", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        for (name, time) in [("pull-up-raised", 0.0), ("pull-up-midpoint", 0.9), ("pull-up-lowered", 1.8)] {
            let renderer = ImageRenderer(content: PullUpFrame(time: time)
                .frame(width: 382, height: 447)
                .background(Brand.background)
                .environment(\.colorScheme, .dark))
            renderer.scale = 2
            let data = try XCTUnwrap(renderer.uiImage?.pngData())
            XCTAssertGreaterThan(data.count, 10_000)
            try data.write(to: directory.appendingPathComponent(name + ".png"))
        }
    }

    func testWebsiteAssetDecodesEveryPoseAndKeepsSourceTiming() throws {
        let runner = try ParticleAnimation.load()
        XCTAssertEqual(runner.metadata.size, 144)
        XCTAssertEqual(runner.metadata.durations.count, 24)
        XCTAssertEqual(runner.loopMilliseconds, 720)
        XCTAssertEqual(runner.pixels.count, 144 * 144 * 24)
        let samples = 144 * 144
        for frame in 0..<24 {
            XCTAssertTrue(runner.pixels[(frame * samples)..<((frame + 1) * samples)].contains { $0 > 100 })
        }
        XCTAssertEqual(runner.frame(at: 0), 0)
        XCTAssertEqual(runner.frame(at: 0.03), 1)
        XCTAssertEqual(runner.frame(at: 0.719), 23)
        XCTAssertEqual(runner.frame(at: 0.72), 0)
        XCTAssertEqual(runner.frame(at: -0.001), 23)
    }

    func testMalformedAnimationFailsSafely() {
        let meta = ParticleMetadata(size: 2, durations: [30], posterFrame: 0)
        XCTAssertThrowsError(try ParticleAnimation(metadata: meta, packed: Data()))
        XCTAssertThrowsError(try ParticleAnimation(metadata: meta, packed: Data([131, 255])))
        XCTAssertThrowsError(try ParticleAnimation(metadata: meta, packed: Data([4])))
        XCTAssertThrowsError(try ParticleAnimation(metadata: .init(size: 0, durations: [], posterFrame: 0), packed: Data()))
        XCTAssertThrowsError(try ParticleAnimation(metadata: .init(size: 2, height: 0, durations: [30], posterFrame: 0), packed: Data()))
    }

    func testCheetahKeepsAllSourcePosesAndWrapsWithoutAnExtraHeldFrame() throws {
        let cheetah = try ParticleAnimation.load(resource: "cheetah")
        XCTAssertEqual(cheetah.metadata.size, 224)
        XCTAssertEqual(cheetah.metadata.pixelHeight, 134)
        XCTAssertEqual(cheetah.metadata.durations, [167, 166, 167, 167, 166, 167, 167, 166, 167])
        XCTAssertEqual(cheetah.loopMilliseconds, 1500)
        let samples = 224 * 134
        XCTAssertEqual(cheetah.pixels.count, samples * 9)
        var poses = Set<Data>()
        for frame in 0..<9 {
            let pose = Data(cheetah.pixels[(frame * samples)..<((frame + 1) * samples)])
            XCTAssertGreaterThan(pose.filter { $0 > 100 }.count, 1000)
            poses.insert(pose)
        }
        XCTAssertEqual(poses.count, 9)
        XCTAssertEqual(cheetah.frame(at: 0.166), 0)
        XCTAssertEqual(cheetah.frame(at: 0.167), 1)
        XCTAssertEqual(cheetah.frame(at: 1.499), 8)
        XCTAssertEqual(cheetah.frame(at: 1.5), 0)
        XCTAssertEqual(cheetah.frame(at: 15_000.167), 1)
        XCTAssertEqual(cheetah.frame(at: -0.001), 8)
    }

    func testCheetahFitsAboveGroundWithoutStretchingAtEveryPhoneSize() {
        for size in [CGSize(width: 300, height: 190), CGSize(width: 382, height: 372), CGSize(width: 540, height: 460)] {
            let layout = CheetahSceneLayout(width: size.width, height: size.height)
            XCTAssertEqual(layout.animal.midX, size.width / 2, accuracy: 0.001)
            XCTAssertEqual(layout.animal.maxY, layout.ground, accuracy: 0.001)
            XCTAssertEqual(layout.animal.width / layout.animal.height, 224.0 / 134, accuracy: 0.001)
            XCTAssertGreaterThanOrEqual(layout.animal.minY, 0)
            XCTAssertGreaterThanOrEqual(layout.animal.minX, 0)
            XCTAssertLessThanOrEqual(layout.animal.maxX, size.width)
        }
    }

    func testBackgroundTimeDoesNotAdvanceRunnerOrDoubleStartClock() {
        let start = Date(timeIntervalSinceReferenceDate: 100)
        var clock = MotionClock()
        clock.setRunning(true, now: start)
        clock.setRunning(true, now: start.addingTimeInterval(2))
        clock.setRunning(false, now: start.addingTimeInterval(3))
        XCTAssertEqual(clock.time(at: start.addingTimeInterval(20)), 3)
        clock.setRunning(true, now: start.addingTimeInterval(20))
        XCTAssertEqual(clock.time(at: start.addingTimeInterval(22)), 5)
    }

    func testRunnerStaysCentredOnGroundAcrossPhoneSizes() {
        for size in [CGSize(width: 300, height: 190), CGSize(width: 382, height: 330), CGSize(width: 540, height: 430)] {
            let layout = RunnerSceneLayout(width: size.width, height: size.height)
            XCTAssertEqual(layout.left + layout.size / 2, size.width / 2, accuracy: 0.001)
            XCTAssertEqual(layout.top + layout.size, layout.ground, accuracy: 0.001)
            XCTAssertGreaterThanOrEqual(layout.top, 0)
            XCTAssertLessThan(layout.ground, size.height)
        }
    }

    func testThemeToggleTargetsTheOppositeAppearanceAndKeepsSystemDefault() {
        XCTAssertNil(AppAppearance.system.colorScheme)
        XCTAssertEqual(AppAppearance.opposite(of: .dark), .light)
        XCTAssertEqual(AppAppearance.opposite(of: .light), .dark)
        XCTAssertEqual(AppAppearance(rawValue: AppAppearance.dark.rawValue), .dark)
    }

    @MainActor
    func testBrandedFontAndAdaptiveColoursAreBundled() {
        XCTAssertNotNil(UIFont(name: "ArchivoRoman-Black", size: 44))
        XCTAssertNotNil(UIFont(name: "ArchivoItalic-Black", size: 44))
        for name in ["Background", "BrandInk", "SecondaryInk", "OnBrandInk", "InactiveIndicator", "Surface"] {
            let colour = UIColor(named: name)
            XCTAssertNotNil(colour)
            XCTAssertNotEqual(colour?.resolvedColor(with: .init(userInterfaceStyle: .dark)),
                              colour?.resolvedColor(with: .init(userInterfaceStyle: .light)))
        }
    }

    @MainActor
    func testRenderLightDarkSmallAndAccessibleLayouts() async throws {
        let directory = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("OnboardingPreviews", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        let cases: [(String, CGFloat, CGFloat, ColorScheme, DynamicTypeSize)] = [
            ("screen-1-dark", 402, 778, .dark, .large),
            ("screen-1-light", 402, 778, .light, .large),
            ("screen-1-small", 320, 548, .light, .large),
            ("screen-1-accessible", 402, 778, .dark, .accessibility3),
            ("screen-2-dark", 402, 778, .dark, .large),
            ("screen-2-light", 402, 778, .light, .large),
            ("screen-2-small", 320, 548, .light, .large),
            ("screen-2-accessible", 402, 778, .dark, .accessibility3),
            ("screen-3-dark", 402, 778, .dark, .large),
            ("screen-3-light", 402, 778, .light, .large),
            ("screen-3-small", 320, 548, .light, .large),
            ("screen-3-accessible", 402, 778, .dark, .accessibility3)
        ]
        for (name, width, height, scheme, typeSize) in cases {
            let host = UIHostingController(rootView:
                Group {
                    if name.hasPrefix("screen-3") {
                        OnboardingScreenThree(appearance: .constant(scheme == .dark ? .dark : .light),
                                              isActive: false, onContinue: {}, onSkip: {})
                    } else if name.hasPrefix("screen-2") {
                        OnboardingScreenTwo(appearance: .constant(scheme == .dark ? .dark : .light),
                                            isActive: false, onContinue: {}, onSkip: {})
                    } else {
                        OnboardingScreenOne(appearance: .constant(scheme == .dark ? .dark : .light),
                                            isActive: false, onContinue: {}, onSkip: {})
                    }
                }
                    .frame(width: width, height: height)
                    .environment(\.colorScheme, scheme)
                    .environment(\.dynamicTypeSize, typeSize)
            )
            host.safeAreaRegions = []
            host.overrideUserInterfaceStyle = scheme == .dark ? .dark : .light
            let window = UIWindow(frame: CGRect(x: 0, y: 0, width: width, height: height))
            window.rootViewController = host
            window.isHidden = false
            host.view.frame = window.bounds
            host.view.setNeedsLayout()
            host.view.layoutIfNeeded()
            // UIKit-backed scrolling content needs a display pass; ImageRenderer
            // alone cannot capture it and would produce a misleading blank page.
            try await Task.sleep(for: .milliseconds(250))
            let format = UIGraphicsImageRendererFormat()
            format.scale = 2
            let image = UIGraphicsImageRenderer(size: CGSize(width: width, height: height), format: format).image { _ in
                host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true)
            }
            let data = try XCTUnwrap(image.pngData())
            XCTAssertGreaterThan(data.count, 10_000)
            try data.write(to: directory.appendingPathComponent(name + ".png"))
            let attachment = XCTAttachment(data: data, uniformTypeIdentifier: "public.png")
            attachment.name = name
            attachment.lifetime = XCTAttachment.Lifetime.keepAlways
            add(attachment)
            window.isHidden = true
        }
    }
}
