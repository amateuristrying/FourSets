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
