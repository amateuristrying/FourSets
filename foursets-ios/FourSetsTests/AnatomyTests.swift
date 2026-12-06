import XCTest
import MetalKit
@testable import FourSets

final class AnatomyTests: XCTestCase {
    func testImportedSurfaceFitsItsRotationEnvelope() throws {
        let model = try BodyModel.shared.get()
        XCTAssertLessThan(model.radius, 0.30)
        model.vertices.withUnsafeBytes { raw in
            for offset in stride(from: 0, to: raw.count, by: 24) {
                let p = SIMD3(raw.loadUnaligned(fromByteOffset: offset, as: Float.self),
                              raw.loadUnaligned(fromByteOffset: offset + 4, as: Float.self),
                              raw.loadUnaligned(fromByteOffset: offset + 8, as: Float.self))
                XCTAssertGreaterThanOrEqual(p.y, -0.001)
                XCTAssertLessThanOrEqual(p.y, 1.001)
                XCTAssertLessThanOrEqual(hypot(p.x, p.z), model.radius + 0.0001)
            }
        }
    }

    func testImportedModelHasProvenanceAndFitsMobileAssetBudget() throws {
        let model = try BodyModel.shared.get()
        let url = try XCTUnwrap(Bundle.main.url(forResource: "home-body-source", withExtension: "json"))
        let source = try XCTUnwrap(JSONSerialization.jsonObject(with: Data(contentsOf: url)) as? [String: Any])
        XCTAssertEqual(source["sourceFile"] as? String, "muscular_male_posed.glb")
        XCTAssertEqual(source["sourceTriangleCount"] as? Int, 2_320_064)
        XCTAssertEqual(source["vertexCount"] as? Int, model.vertexCount)
        XCTAssertEqual(source["triangleCount"] as? Int, model.indexCount / 3)
        XCTAssertLessThan(model.vertices.count + model.indices.count, 5_000_000)
        XCTAssertGreaterThan(model.indexCount / 3, 100_000)
        let creditsURL = try XCTUnwrap(Bundle.main.url(forResource: "Home-Model-Credits", withExtension: "txt"))
        let credits = try String(contentsOf: creditsURL, encoding: .utf8)
        XCTAssertTrue(credits.contains("codenamexero"))
        XCTAssertTrue(credits.contains("CC-BY-4.0"))
    }

    @MainActor
    func testRenderProductionMetalPipelinesAtMultipleAngles() throws {
        let device = try XCTUnwrap(MTLCreateSystemDefaultDevice())
        let renderer = try AnatomyRenderer(device: device)
        let directory = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
            .appendingPathComponent("AnatomyPreviews", isDirectory: true)
        try FileManager.default.createDirectory(at: directory, withIntermediateDirectories: true)
        var gpuTimes: [Double] = []
        for (name, angle, dark) in [
            ("anatomy-front-dark", Float(0), true),
            ("anatomy-quarter-dark", .pi / 4, true),
            ("anatomy-side-dark", .pi / 2, true),
            ("anatomy-back-dark", .pi, true),
            ("anatomy-front-light", Float(0), false),
            ("anatomy-quarter-light", -.pi / 4, false)
        ] {
            renderer.yaw = angle
            renderer.dark = dark
            let result = try renderer.snapshot(size: CGSize(width: 984, height: 1680))
            let data = try XCTUnwrap(result.image.pngData())
            XCTAssertGreaterThan(data.count, 100_000, "The production Metal pipeline must draw the anatomy")
            try data.write(to: directory.appendingPathComponent(name + ".png"))
            let attachment = XCTAttachment(image: result.image)
            attachment.name = name
            attachment.lifetime = .keepAlways
            add(attachment)
            if result.gpuSeconds > 0 { gpuTimes.append(result.gpuSeconds) }
        }
        if !gpuTimes.isEmpty {
            print("Anatomy GPU render mean: \(gpuTimes.reduce(0, +) / Double(gpuTimes.count) * 1000) ms; simulator host GPU, excludes UI and readback")
        }
    }
}
