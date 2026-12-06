import Foundation
import simd

/// Packed, validated geometry baked from the user-supplied GLB at build time.
/// The app does not parse glTF or load the 65 MB source during navigation.
struct BodyModel {
    let vertices: Data
    let indices: Data
    let vertexCount: Int
    let indexCount: Int
    let radius: Float

    static let shared: Result<BodyModel, Error> = Result {
        guard let url = Bundle.main.url(forResource: "home-body", withExtension: "bin") else {
            throw DecodeError.invalidData
        }
        return try BodyModel(data: Data(contentsOf: url))
    }

    enum DecodeError: Error { case invalidData }

    init(data: Data) throws {
        guard data.count >= 16, data.prefix(4) == Data("FSB3".utf8) else { throw DecodeError.invalidData }
        let header = data.withUnsafeBytes { raw in
            (Int(UInt32(littleEndian: raw.loadUnaligned(fromByteOffset: 4, as: UInt32.self))),
             Int(UInt32(littleEndian: raw.loadUnaligned(fromByteOffset: 8, as: UInt32.self))),
             Float(bitPattern: UInt32(littleEndian: raw.loadUnaligned(fromByteOffset: 12, as: UInt32.self))))
        }
        vertexCount = header.0
        indexCount = header.1
        radius = header.2
        guard vertexCount > 0, vertexCount <= 300_000, indexCount > 0,
              indexCount <= 1_500_000, indexCount % 3 == 0,
              radius.isFinite, radius > 0, radius < 1,
              data.count == 16 + vertexCount * 24 + indexCount * 4 else { throw DecodeError.invalidData }
        vertices = data.subdata(in: 16..<(16 + vertexCount * 24))
        indices = data.subdata(in: (16 + vertexCount * 24)..<data.count)
        let validVertices = vertices.withUnsafeBytes { raw in
            stride(from: 0, to: raw.count, by: 24).allSatisfy { offset in
                func number(_ index: Int) -> Float {
                    Float(bitPattern: UInt32(littleEndian: raw.loadUnaligned(fromByteOffset: offset + index * 4, as: UInt32.self)))
                }
                let p = SIMD3(number(0), number(1), number(2))
                let n = SIMD3(number(3), number(4), number(5))
                return (0..<3).allSatisfy { p[$0].isFinite && n[$0].isFinite }
                    && p.y >= -0.001 && p.y <= 1.001
                    && hypot(p.x, p.z) <= radius + 0.0001
                    && (0.98...1.02).contains(simd_length(n))
            }
        }
        let validIndices = indices.withUnsafeBytes { raw in
            stride(from: 0, to: raw.count, by: 4).allSatisfy {
                UInt32(littleEndian: raw.loadUnaligned(fromByteOffset: $0, as: UInt32.self)) < vertexCount
            }
        }
        guard validVertices, validIndices else { throw DecodeError.invalidData }
    }

    static func rotated(_ point: SIMD3<Float>, yaw: Float) -> SIMD3<Float> {
        let c = cos(yaw), s = sin(yaw)
        return SIMD3(c * point.x + s * point.z, point.y, -s * point.x + c * point.z)
    }
}

/// Surface definition derived once from the mesh (identical to Android's BodyShading).
/// For each vertex, how far its neighbours rise above (+, a groove between muscles) or
/// fall below (−, a ridge) its tangent plane, at a fine and a broad smoothing scale.
/// The shader darkens grooves and lifts ridges so the sculpt reads as defined anatomy.
enum BodyShading {
    static let shared: [SIMD2<Float>]? = (try? BodyModel.shared.get()).map(curvature(of:))

    static func curvature(of model: BodyModel) -> [SIMD2<Float>] {
        let count = model.vertexCount
        var position = [SIMD3<Float>](repeating: .zero, count: count)
        var normal = [SIMD3<Float>](repeating: .zero, count: count)
        model.vertices.withUnsafeBytes { raw in
            for i in 0..<count {
                let o = i * 24
                func f(_ k: Int) -> Float { raw.loadUnaligned(fromByteOffset: o + k * 4, as: Float.self) }
                position[i] = SIMD3(f(0), f(1), f(2))
                normal[i] = simd_normalize(SIMD3(f(3), f(4), f(5)))
            }
        }
        let triangles: [Int] = model.indices.withUnsafeBytes { raw in
            (0..<model.indexCount).map { Int(raw.loadUnaligned(fromByteOffset: $0 * 4, as: UInt32.self)) }
        }
        var sum = [Float](repeating: 0, count: count), weight = [Float](repeating: 0, count: count)
        triangles.withUnsafeBufferPointer { t in
            func edge(_ i: Int, _ j: Int) {
                let d = position[j] - position[i]
                let length = simd_length(d)
                guard length > 1e-9 else { return }
                sum[i] += simd_dot(d, normal[i]) / length
                weight[i] += 1
            }
            for k in stride(from: 0, to: t.count, by: 3) {
                let a = t[k], b = t[k + 1], c = t[k + 2]
                edge(a, b); edge(b, a); edge(b, c); edge(c, b); edge(c, a); edge(a, c)
            }
        }
        let raw = (0..<count).map { weight[$0] > 0 ? sum[$0] / weight[$0] : 0 }
        let fine = normalize(smooth(raw, triangles, passes: 1))
        let broad = normalize(smooth(raw, triangles, passes: 7))
        return (0..<count).map { SIMD2(fine[$0], broad[$0]) }
    }

    private static func smooth(_ values: [Float], _ triangles: [Int], passes: Int) -> [Float] {
        var current = values
        for _ in 0..<passes {
            var sum = current, weight = [Float](repeating: 1, count: current.count)
            triangles.withUnsafeBufferPointer { t in
                current.withUnsafeBufferPointer { v in
                    for k in stride(from: 0, to: t.count, by: 3) {
                        let a = t[k], b = t[k + 1], c = t[k + 2]
                        sum[a] += v[b] + v[c]; weight[a] += 2
                        sum[b] += v[a] + v[c]; weight[b] += 2
                        sum[c] += v[a] + v[b]; weight[c] += 2
                    }
                }
            }
            current = zip(sum, weight).map { $0 / $1 }
        }
        return current
    }

    /// Grooves and ridges are scaled separately (each side's 92nd-percentile magnitude → 1,
    /// clamped to ±1.5); the body is mostly convex, so a shared scale would hide the grooves.
    private static func normalize(_ values: [Float]) -> [Float] {
        func scale(_ side: [Float]) -> Float {
            guard !side.isEmpty else { return 1 }
            let sorted = side.sorted()
            return max(1e-6, sorted[min(sorted.count - 1, Int(Float(sorted.count) * 0.92))])
        }
        let positive = scale(values.filter { $0 > 0 })
        let negative = scale(values.filter { $0 < 0 }.map { -$0 })
        return values.map { min(1.5, max(-1.5, $0 >= 0 ? $0 / positive : $0 / negative)) }
    }
}
