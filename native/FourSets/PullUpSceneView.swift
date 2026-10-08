import SwiftUI

/// Native, articulated back-view athlete. Static body particles are cached;
/// only their transform and the four limb transforms change during a repetition.
struct PullUpSceneView: View {
    var isActive = true
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var clock = MotionClock()
    @State private var isVisible = false

    private var running: Bool { isActive && isVisible && !reduceMotion && scenePhase == .active }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30, paused: !running)) { timeline in
            PullUpFrame(time: reduceMotion ? 0 : clock.time(at: timeline.date))
        }
        .onAppear { isVisible = true; clock.setRunning(running, now: .now) }
        .onDisappear { isVisible = false; clock.setRunning(false, now: .now) }
        .onChange(of: running) { _, value in clock.setRunning(value, now: .now) }
        .accessibilityHidden(true)
    }
}

/// Kept separate so Xcode previews and render tests can inspect every pose.
struct PullUpFrame: View {
    let time: TimeInterval

    var body: some View {
        Canvas { context, size in
            let layout = PullUpSceneLayout(size: size)
            var ground = Path()
            ground.move(to: CGPoint(x: 0, y: layout.ground))
            ground.addLine(to: CGPoint(x: size.width, y: layout.ground))
            context.stroke(ground, with: .color(Brand.ink), lineWidth: 1.3)
            context.translateBy(x: layout.origin.x, y: layout.origin.y)
            context.scaleBy(x: layout.scale, y: layout.scale)
            drawAthlete(context: &context)
        }
        .accessibilityHidden(true)
    }

    private func drawAthlete(context: inout GraphicsContext) {
        let art = PullUpArtwork.shared
        let pose = PullUpPose(time: time)

        context.fill(art.dust, with: .color(Brand.ink.opacity(0.48)))
        context.stroke(art.bar, with: .color(Brand.ink), style: StrokeStyle(lineWidth: 2.2, lineCap: .round))

        drawLimb(context: context, from: pose.leftShoulder, to: pose.leftElbow, width: 28)
        drawLimb(context: context, from: pose.rightShoulder, to: pose.rightElbow, width: 28)
        drawLimb(context: context, from: pose.leftElbow, to: PullUpPose.leftHand, width: 20)
        drawLimb(context: context, from: pose.rightElbow, to: PullUpPose.rightHand, width: 20)

        var body = context
        body.translateBy(x: 0, y: pose.drop)
        for (index, path) in art.particles.enumerated() {
            body.fill(path, with: .color(Brand.ink.opacity(Double(index + 2) / 9)))
        }
        body.stroke(art.silhouette, with: .color(Brand.ink.opacity(0.95)),
                    style: StrokeStyle(lineWidth: 1.1, lineCap: .round, lineJoin: .round, dash: [0.5, 2.1]))
        body.stroke(art.anatomy, with: .color(Brand.ink.opacity(0.85)),
                    style: StrokeStyle(lineWidth: 0.85, lineCap: .round, dash: [0.4, 1.8]))
        body.stroke(art.hair, with: .color(Brand.ink),
                    style: StrokeStyle(lineWidth: 0.8, lineCap: .round, dash: [1.1, 1.5]))

        // Grips are drawn last and remain attached to the fixed bar at all times.
        for hand in [PullUpPose.leftHand, PullUpPose.rightHand] {
            let fist = Path(roundedRect: CGRect(x: hand.x - 10, y: hand.y - 9, width: 20, height: 25), cornerRadius: 7)
            context.fill(fist, with: .color(Brand.background))
            context.stroke(fist, with: .color(Brand.ink), style: StrokeStyle(lineWidth: 1.2, dash: [0.7, 1.5]))
            for finger in 0..<4 {
                let x = hand.x - 6 + CGFloat(finger) * 4
                var crease = Path()
                crease.move(to: CGPoint(x: x, y: hand.y - 6))
                crease.addQuadCurve(to: CGPoint(x: x, y: hand.y + 8), control: CGPoint(x: x + 3, y: hand.y))
                context.stroke(crease, with: .color(Brand.ink), style: StrokeStyle(lineWidth: 0.9, dash: [0.6, 1.4]))
            }
        }
    }

    private func drawLimb(context: GraphicsContext, from start: CGPoint, to end: CGPoint, width: CGFloat) {
        var limb = context
        limb.translateBy(x: start.x, y: start.y)
        limb.rotate(by: .radians(atan2(end.y - start.y, end.x - start.x)))
        limb.scaleBy(x: hypot(end.x - start.x, end.y - start.y) / 66, y: width / 28)
        let art = PullUpArtwork.shared
        for (index, path) in art.armParticles.enumerated() {
            limb.fill(path, with: .color(Brand.ink.opacity(Double(index + 2) / 9)))
        }
        limb.stroke(art.arm, with: .color(Brand.ink),
                    style: StrokeStyle(lineWidth: 1.1, lineCap: .round, dash: [0.5, 1.8]))
        limb.stroke(art.armDetail, with: .color(Brand.ink.opacity(0.85)),
                    style: StrokeStyle(lineWidth: 0.9, lineCap: .round, dash: [0.4, 1.6]))
    }
}

private struct PullUpArtwork {
    let silhouette: Path
    let anatomy: Path
    let hair: Path
    let bar: Path
    let dust: Path
    let arm: Path
    let armDetail: Path
    let particles: [Path]
    let armParticles: [Path]

    static let shared = PullUpArtwork()

    init() {
        var shape = Path()
        // Head, ears, neck and broad shoulders taper into the waist.
        shape.move(to: CGPoint(x: 163, y: 87))
        shape.addCurve(to: CGPoint(x: 153, y: 48), control1: CGPoint(x: 153, y: 78), control2: CGPoint(x: 150, y: 60))
        shape.addCurve(to: CGPoint(x: 207, y: 48), control1: CGPoint(x: 147, y: 15), control2: CGPoint(x: 213, y: 15))
        shape.addCurve(to: CGPoint(x: 197, y: 87), control1: CGPoint(x: 209, y: 67), control2: CGPoint(x: 207, y: 77))
        shape.addLine(to: CGPoint(x: 199, y: 99))
        shape.addCurve(to: CGPoint(x: 237, y: 134), control1: CGPoint(x: 224, y: 109), control2: CGPoint(x: 240, y: 114))
        shape.addCurve(to: CGPoint(x: 224, y: 157), control1: CGPoint(x: 240, y: 148), control2: CGPoint(x: 232, y: 155))
        shape.addCurve(to: CGPoint(x: 214, y: 218), control1: CGPoint(x: 223, y: 184), control2: CGPoint(x: 211, y: 197))
        shape.addCurve(to: CGPoint(x: 219, y: 270), control1: CGPoint(x: 215, y: 234), control2: CGPoint(x: 221, y: 252))
        shape.addCurve(to: CGPoint(x: 207, y: 302), control1: CGPoint(x: 220, y: 292), control2: CGPoint(x: 216, y: 301))
        // Right thigh and calf cross behind the other ankle.
        shape.addCurve(to: CGPoint(x: 206, y: 337), control1: CGPoint(x: 213, y: 315), control2: CGPoint(x: 213, y: 326))
        shape.addCurve(to: CGPoint(x: 181, y: 386), control1: CGPoint(x: 203, y: 355), control2: CGPoint(x: 187, y: 371))
        shape.addCurve(to: CGPoint(x: 182, y: 414), control1: CGPoint(x: 180, y: 397), control2: CGPoint(x: 187, y: 405))
        shape.addCurve(to: CGPoint(x: 164, y: 421), control1: CGPoint(x: 179, y: 428), control2: CGPoint(x: 165, y: 430))
        shape.addCurve(to: CGPoint(x: 162, y: 389), control1: CGPoint(x: 155, y: 414), control2: CGPoint(x: 158, y: 399))
        shape.addCurve(to: CGPoint(x: 184, y: 337), control1: CGPoint(x: 169, y: 366), control2: CGPoint(x: 186, y: 347))
        shape.addLine(to: CGPoint(x: 179, y: 295))
        shape.addLine(to: CGPoint(x: 173, y: 334))
        // Left calf and foot lie in front, with a relaxed plantar flexion.
        shape.addCurve(to: CGPoint(x: 195, y: 384), control1: CGPoint(x: 171, y: 354), control2: CGPoint(x: 189, y: 368))
        shape.addCurve(to: CGPoint(x: 204, y: 408), control1: CGPoint(x: 202, y: 389), control2: CGPoint(x: 210, y: 400))
        shape.addCurve(to: CGPoint(x: 187, y: 420), control1: CGPoint(x: 204, y: 421), control2: CGPoint(x: 191, y: 426))
        shape.addCurve(to: CGPoint(x: 178, y: 390), control1: CGPoint(x: 180, y: 411), control2: CGPoint(x: 180, y: 400))
        shape.addCurve(to: CGPoint(x: 149, y: 337), control1: CGPoint(x: 165, y: 371), control2: CGPoint(x: 147, y: 357))
        shape.addCurve(to: CGPoint(x: 151, y: 302), control1: CGPoint(x: 144, y: 325), control2: CGPoint(x: 146, y: 315))
        shape.addCurve(to: CGPoint(x: 141, y: 270), control1: CGPoint(x: 139, y: 301), control2: CGPoint(x: 139, y: 290))
        shape.addCurve(to: CGPoint(x: 146, y: 218), control1: CGPoint(x: 139, y: 251), control2: CGPoint(x: 145, y: 235))
        shape.addCurve(to: CGPoint(x: 136, y: 157), control1: CGPoint(x: 149, y: 197), control2: CGPoint(x: 137, y: 184))
        shape.addCurve(to: CGPoint(x: 123, y: 134), control1: CGPoint(x: 128, y: 155), control2: CGPoint(x: 120, y: 148))
        shape.addCurve(to: CGPoint(x: 161, y: 99), control1: CGPoint(x: 120, y: 114), control2: CGPoint(x: 136, y: 109))
        shape.closeSubpath()
        silhouette = shape
        particles = Self.stipple(shape, spacing: 2)

        var details = Path()
        func curve(_ start: CGPoint, _ c1: CGPoint, _ c2: CGPoint, _ end: CGPoint) {
            details.move(to: start)
            details.addCurve(to: end, control1: c1, control2: c2)
        }
        // Spine, trapezius, scapulae and latissimus contours, mirrored around the back.
        curve(.init(x: 180, y: 97), .init(x: 177, y: 140), .init(x: 182, y: 178), .init(x: 180, y: 218))
        for side in [CGFloat(-1), CGFloat(1)] {
            func p(_ x: CGFloat, _ y: CGFloat) -> CGPoint { .init(x: 180 + x * side, y: y) }
            curve(p(13, 100), p(22, 121), p(53, 110), p(60, 131))
            curve(p(5, 120), p(21, 129), p(27, 137), p(46, 126))
            curve(p(46, 130), p(35, 145), p(28, 160), p(9, 155))
            curve(p(49, 147), p(49, 179), p(23, 195), p(13, 218))
            curve(p(34, 172), p(22, 192), p(17, 204), p(7, 218))
            curve(p(31, 228), p(29, 248), p(32, 274), p(34, 291))
            curve(p(3, 259), p(18, 275), p(18, 288), p(30, 293))
            curve(p(29, 305), p(24, 317), p(31, 329), p(24, 337))
        }
        curve(.init(x: 145, y: 220), .init(x: 165, y: 227), .init(x: 197, y: 227), .init(x: 215, y: 220))
        curve(.init(x: 144, y: 226), .init(x: 168, y: 233), .init(x: 194, y: 233), .init(x: 216, y: 226))
        curve(.init(x: 145, y: 293), .init(x: 155, y: 302), .init(x: 168, y: 302), .init(x: 177, y: 290))
        curve(.init(x: 182, y: 290), .init(x: 194, y: 303), .init(x: 206, y: 301), .init(x: 216, y: 293))
        curve(.init(x: 151, y: 340), .init(x: 169, y: 341), .init(x: 163, y: 367), .init(x: 185, y: 386))
        curve(.init(x: 205, y: 340), .init(x: 190, y: 344), .init(x: 191, y: 363), .init(x: 171, y: 386))
        curve(.init(x: 188, y: 394), .init(x: 196, y: 394), .init(x: 202, y: 410), .init(x: 195, y: 416))
        curve(.init(x: 169, y: 395), .init(x: 161, y: 400), .init(x: 165, y: 415), .init(x: 171, y: 418))
        anatomy = details

        var hairLines = Path()
        for index in 0..<34 {
            let angle = Double(index) / 34 * 2 * .pi
            let x = 180 + cos(angle) * 23, y = 53 + sin(angle) * 27
            hairLines.move(to: CGPoint(x: x, y: y))
            hairLines.addQuadCurve(to: CGPoint(x: x + cos(angle) * 7, y: y + sin(angle) * 7),
                                   control: CGPoint(x: x + 7, y: y - 9))
            if index % 2 == 0 {
                let strandX = 164 + CGFloat(index % 9) * 4
                hairLines.move(to: CGPoint(x: strandX, y: 39))
                hairLines.addQuadCurve(to: CGPoint(x: strandX + sin(Double(index)) * 3, y: 78),
                                       control: CGPoint(x: strandX - 6, y: 57))
            }
        }
        hair = hairLines

        var rail = Path()
        rail.move(to: CGPoint(x: 24, y: 103))
        rail.addLine(to: CGPoint(x: 66, y: 92))
        rail.addLine(to: CGPoint(x: 294, y: 92))
        rail.addLine(to: CGPoint(x: 336, y: 103))
        bar = rail
        var flecks = Path()
        for index in 0..<180 {
            let x = CGFloat((index * 73 + 19) % 350) + 5
            let y = CGFloat((index * 137 + 37) % 480) + 40
            if abs(x - 180) > 34 && abs(x - 180) < 165 - y * 0.14 {
                flecks.addRect(CGRect(x: x, y: y, width: index % 7 == 0 ? 2 : 1, height: 1.3))
            }
        }
        for index in 0..<17 {
            flecks.addRect(CGRect(x: CGFloat(index * 21 + index * 7 % 9), y: CGFloat(536 + index * 7 % 11), width: 2.5, height: 1.4))
        }
        dust = flecks

        var limb = Path()
        limb.move(to: CGPoint(x: 0, y: -11))
        limb.addCurve(to: CGPoint(x: 66, y: -7), control1: CGPoint(x: 24, y: -18), control2: CGPoint(x: 40, y: -13))
        limb.addQuadCurve(to: CGPoint(x: 66, y: 7), control: CGPoint(x: 76, y: 0))
        limb.addCurve(to: CGPoint(x: 0, y: 11), control1: CGPoint(x: 40, y: 16), control2: CGPoint(x: 20, y: 15))
        limb.addQuadCurve(to: CGPoint(x: 0, y: -11), control: CGPoint(x: -10, y: 0))
        arm = limb
        armParticles = Self.stipple(limb, spacing: 1.8)
        var muscle = Path()
        muscle.move(to: CGPoint(x: 9, y: -6))
        muscle.addCurve(to: CGPoint(x: 56, y: 0), control1: CGPoint(x: 31, y: -9), control2: CGPoint(x: 39, y: 5))
        muscle.move(to: CGPoint(x: 14, y: 7))
        muscle.addQuadCurve(to: CGPoint(x: 53, y: 5), control: CGPoint(x: 29, y: 1))
        armDetail = muscle
    }

    private static func stipple(_ shape: Path, spacing: CGFloat) -> [Path] {
        var paths = Array(repeating: Path(), count: 8)
        let box = shape.boundingRect
        for row in 0...Int(ceil(box.height / spacing)) {
            for column in 0...Int(ceil(box.width / spacing)) {
                let seed = (column * 73 + row * 157 + column * row * 13) % 101
                let point = CGPoint(x: box.minX + CGFloat(column) * spacing,
                                    y: box.minY + CGFloat(row) * spacing)
                guard shape.contains(point) else { continue }
                let lattice = column % 4 == 0 || row % 4 == 0
                let radius: CGFloat = lattice ? 0.55 : 0.32 + CGFloat(seed % 17) / 70
                let bucket = lattice ? 6 : seed % 5
                paths[bucket].addEllipse(in: CGRect(x: point.x - radius, y: point.y - radius,
                                                   width: radius * 2, height: radius * 2))
            }
        }
        return paths
    }
}
