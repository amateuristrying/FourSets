import XCTest
import SwiftUI
import UIKit
@testable import FourSets

final class OnboardingTests: XCTestCase {
    func testWebsiteAssetDecodesEveryPoseAndKeepsSourceTiming() throws {
        let runner = try RunnerAnimation.load()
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
        let meta = RunnerMetadata(size: 2, durations: [30], posterFrame: 0)
        XCTAssertThrowsError(try RunnerAnimation(metadata: meta, packed: Data()))
        XCTAssertThrowsError(try RunnerAnimation(metadata: meta, packed: Data([131, 255])))
        XCTAssertThrowsError(try RunnerAnimation(metadata: meta, packed: Data([4])))
        XCTAssertThrowsError(try RunnerAnimation(metadata: .init(size: 0, durations: [], posterFrame: 0), packed: Data()))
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
            ("screen-1-accessible", 402, 778, .dark, .accessibility3)
        ]
        for (name, width, height, scheme, typeSize) in cases {
            let host = UIHostingController(rootView:
                OnboardingScreenOne(appearance: .constant(scheme == .dark ? .dark : .light),
                                    isActive: false, onContinue: {}, onSkip: {})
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
