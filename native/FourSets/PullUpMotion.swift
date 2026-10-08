import CoreGraphics
import Foundation

/// A controlled repetition with a stationary grip and constant limb lengths.
struct PullUpPose {
    static let duration: TimeInterval = 3.6
    static let upperArm: CGFloat = 70
    static let forearm: CGFloat = 67
    static let leftHand = CGPoint(x: 75, y: 92)
    static let rightHand = CGPoint(x: 285, y: 92)

    let drop: CGFloat
    let leftShoulder: CGPoint
    let rightShoulder: CGPoint
    let leftElbow: CGPoint
    let rightElbow: CGPoint

    init(time: TimeInterval) {
        let phase = time.truncatingRemainder(dividingBy: Self.duration) / Self.duration
        drop = 80 * (1 - cos(phase * 2 * .pi)) / 2
        leftShoulder = CGPoint(x: 125, y: 136 + drop)
        rightShoulder = CGPoint(x: 235, y: 136 + drop)
        leftElbow = Self.elbow(shoulder: leftShoulder, hand: Self.leftHand, side: -1)
        rightElbow = Self.elbow(shoulder: rightShoulder, hand: Self.rightHand, side: 1)
    }

    private static func elbow(shoulder: CGPoint, hand: CGPoint, side: CGFloat) -> CGPoint {
        let dx = hand.x - shoulder.x, dy = hand.y - shoulder.y
        let distance = hypot(dx, dy)
        let along = (upperArm * upperArm - forearm * forearm + distance * distance) / (2 * distance)
        let height = sqrt(max(0, upperArm * upperArm - along * along))
        return CGPoint(x: shoulder.x + along * dx / distance - side * dy / distance * height,
                       y: shoulder.y + along * dy / distance + side * dx / distance * height)
    }
}

struct PullUpSceneLayout {
    static let stage = CGSize(width: 360, height: 550)
    let scale: CGFloat
    let origin: CGPoint
    let ground: CGFloat

    init(size: CGSize) {
        scale = max(0.01, min(size.width / Self.stage.width, size.height / Self.stage.height))
        origin = CGPoint(x: (size.width - Self.stage.width * scale) / 2,
                         y: (size.height - Self.stage.height * scale) / 2)
        ground = origin.y + 526 * scale
    }
}
