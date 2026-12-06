import XCTest
import SwiftUI
import simd
import MetalKit
@testable import FourSets

final class HomeTests: XCTestCase {
    func testBundledModelHasRealDepthAndRotatesAboutItsVerticalCentre() throws {
        let model = try BodyModel.shared.get()
        let positions = model.vertices.withUnsafeBytes { raw in
            stride(from: 0, to: raw.count, by: 24).map { offset in
                SIMD3(raw.loadUnaligned(fromByteOffset: offset, as: Float.self),
                      raw.loadUnaligned(fromByteOffset: offset + 4, as: Float.self),
                      raw.loadUnaligned(fromByteOffset: offset + 8, as: Float.self))
            }
        }
        XCTAssertGreaterThan(try XCTUnwrap(positions.map(\.z).max()) - XCTUnwrap(positions.map(\.z).min()), 0.15)
        for i in stride(from: 0, to: positions.count, by: 127) {
            let p = positions[i]
            let side = BodyModel.rotated(p, yaw: .pi / 2)
            XCTAssertEqual(side.y, p.y, accuracy: 0.00001)
            XCTAssertEqual(side.x, p.z, accuracy: 0.00001)
            XCTAssertEqual(side.z, -p.x, accuracy: 0.00001)
            XCTAssertLessThan(simd_distance(p, BodyModel.rotated(p, yaw: .pi * 2)), 0.00001)
        }
    }

    func testModelDecoderRejectsTruncatedAndNonFiniteData() throws {
        XCTAssertThrowsError(try BodyModel(data: Data()))
        let url = try XCTUnwrap(Bundle.main.url(forResource: "home-body", withExtension: "bin"))
        let data = try Data(contentsOf: url)
        XCTAssertThrowsError(try BodyModel(data: data.dropLast()))
        var invalid = data
        invalid.replaceSubrange(16..<20, with: [255,255,255,255])
        XCTAssertThrowsError(try BodyModel(data: invalid))
        invalid = data
        invalid.replaceSubrange((invalid.count-4)..<invalid.count, with: [255,255,255,255])
        XCTAssertThrowsError(try BodyModel(data: invalid))
    }

    func testSidebarDragBoundariesClampToFiveDestinations() {
        XCTAssertEqual(HomeLineSidebar.section(at: -80), .home)
        XCTAssertEqual(HomeLineSidebar.section(at: 47.9), .home)
        XCTAssertEqual(HomeLineSidebar.section(at: 48), .timeline)
        XCTAssertEqual(HomeLineSidebar.section(at: 120), .dashboard)
        XCTAssertEqual(HomeLineSidebar.section(at: 168), .nutrition)
        XCTAssertEqual(HomeLineSidebar.section(at: 500), .socials)
    }

    @MainActor
    func testRenderHomeThemesSmallScreenAndAccessibleText() async throws {
        let directory = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("HomePreviews", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        for (name, width, height, scheme, typeSize) in [
            ("home-dark", 402.0, 778.0, ColorScheme.dark, DynamicTypeSize.large),
            ("home-light", 402.0, 778.0, .light, .large),
            ("home-small", 320.0, 548.0, .light, .large),
            ("home-accessible", 402.0, 778.0, .dark, .accessibility3)
        ] {
            let host = UIHostingController(rootView: HomeScreen(appearance: .constant(scheme == .dark ? .dark : .light))
                .environment(\.colorScheme, scheme)
                .environment(\.dynamicTypeSize, typeSize))
            host.safeAreaRegions = []
            host.overrideUserInterfaceStyle = scheme == .dark ? .dark : .light
            let window = UIWindow(frame: CGRect(x: 0, y: 0, width: width, height: height))
            window.rootViewController = host
            window.isHidden = false
            host.view.frame = window.bounds
            host.view.layoutIfNeeded()
            try await Task.sleep(for: .milliseconds(350))
            // UIKit's hierarchy snapshot omits CAMetalLayer pixels. Read back
            // the real GPU pipelines into temporary child views so the test
            // captures the Metal content at its actual layout and z-order.
            let readbacks = try metalReadbacks(in: host.view, scale: window.screen.scale)
            defer { readbacks.forEach { $0.removeFromSuperview() } }
            let image = UIGraphicsImageRenderer(size: window.bounds.size).image { _ in
                host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true)
            }
            let data = try XCTUnwrap(image.pngData())
            try data.write(to: directory.appendingPathComponent(name + ".png"))
            let attachment = XCTAttachment(image: image)
            attachment.name = name
            attachment.lifetime = .keepAlways
            add(attachment)
            window.isHidden = true
        }
    }

    @MainActor
    func testRenderMuscleCalloutsOnSmallScreensAndWithLargeText() async throws {
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString + ".json")
        let store = WorkoutStore(url: url)
        for (name, size, scheme, type) in [
            ("muscle-small", CGSize(width: 320, height: 548), ColorScheme.light, DynamicTypeSize.large),
            ("muscle-accessible", CGSize(width: 402, height: 778), .dark, .accessibility3)
        ] {
            let host = UIHostingController(rootView: MuscleCallout(muscle: .shoulders,
                anchor: CGPoint(x: size.width * 0.35, y: size.height * 0.28), store: store, onClose: {})
                .background(Brand.background)
                .environment(\.colorScheme, scheme).environment(\.dynamicTypeSize, type))
            host.safeAreaRegions = []
            host.overrideUserInterfaceStyle = scheme == .dark ? .dark : .light
            let window = UIWindow(frame: CGRect(origin: .zero, size: size))
            window.rootViewController = host
            window.isHidden = false
            host.view.frame = window.bounds
            host.view.layoutIfNeeded()
            try await Task.sleep(for: .milliseconds(400))
            let image = UIGraphicsImageRenderer(size: size).image { _ in
                host.view.drawHierarchy(in: host.view.bounds, afterScreenUpdates: true)
            }
            let attachment = XCTAttachment(image: image)
            attachment.name = name
            attachment.lifetime = .keepAlways
            add(attachment)
            window.isHidden = true
        }
    }

    @MainActor
    private func metalReadbacks(in view: UIView, scale: CGFloat) throws -> [UIImageView] {
        if let metal = view as? MTKView, let renderer = metal.delegate as? AnatomyRenderer,
           metal.bounds.width > 0, metal.bounds.height > 0 {
            let image = try renderer.snapshot(size: CGSize(width: metal.bounds.width * scale,
                                                           height: metal.bounds.height * scale)).image
            let readback = UIImageView(image: image)
            readback.frame = metal.bounds
            metal.addSubview(readback)
            return [readback]
        }
        return try view.subviews.flatMap { try metalReadbacks(in: $0, scale: scale) }
    }
}
