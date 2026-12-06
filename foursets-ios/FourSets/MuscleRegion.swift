import Foundation
import CoreGraphics
import simd

enum MuscleRegion: String, CaseIterable, Identifiable, Codable {
    case chest, back, shoulders, traps, biceps, triceps, forearms, quads, glutes, hams, abs
    var id: String { rawValue }
    var title: String { self == .hams ? "Hamstrings" : rawValue.capitalized }

    /// Surface zones calibrated to this posed sculpt in its normalized model space.
    /// Classify the nearest visible mesh point, never a screen-space rectangle.
    /// The leg depth split follows the supplied asymmetric stance.
    static func at(_ p: SIMD3<Float>) -> Self? {
        let x = Swift.abs(p.x), y = p.y, z = p.z
        if y > 0.855 || y < 0.285 { return nil } // Head, neck, calves and feet.
        if y >= 0.735 && x > 0.112 { return .shoulders }
        if y >= 0.805 && x > 0.037 && x < 0.112 { return .traps }
        if y >= 0.765 && z < -0.025 && x < 0.083 { return .traps }
        if y > 0.805 { return nil }
        if x > 0.125 && y >= 0.635 && y < 0.735 {
            return z > -0.025 ? .biceps : .triceps
        }
        if x > 0.16 && y >= 0.545 && y < 0.635 { return .forearms }
        if x > 0.125 { return nil } // Hands and the gaps beside the torso.
        if y >= 0.545 {
            if z < -0.012 { return .back }
            if y >= 0.715 { return .chest }
            return x < 0.103 ? .abs : nil
        }
        if y >= 0.455 && z < -0.01 { return .glutes }
        if y >= 0.515 { return z > 0.025 && x < 0.085 ? .abs : nil }
        if x < 0.018 { return nil } // Do not label the central pelvis as a leg.
        let t = max(0, min(1, (y - 0.30) / 0.20))
        let centreZ: Float = p.x > 0 ? -0.078 + 0.077 * t : 0.007 + 0.013 * t
        return z >= centreZ ? .quads : .hams
    }
}

struct MuscleSelection: Equatable {
    let muscle: MuscleRegion
    let point: SIMD3<Float>
    let yaw: Float
}

/// Mirrors the Metal camera in points; ratios are independent of device scale.
enum BodyProjection {
    static func scale(size: CGSize, radius: Float) -> CGFloat {
        min(size.height * 0.90, size.width / CGFloat(radius * 2 + 0.04))
    }
    static func project(_ point: SIMD3<Float>, yaw: Float, size: CGSize, radius: Float) -> CGPoint {
        let p = BodyModel.rotated(point, yaw: yaw)
        let scale = scale(size: size, radius: radius)
        return CGPoint(x: size.width / 2 + CGFloat(p.x) * scale,
                       y: size.height * 0.96 - CGFloat(p.y) * scale)
    }
}
