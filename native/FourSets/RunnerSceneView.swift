import SwiftUI

private struct RunnerPaths {
    let animation: ParticleAnimation
    let frames: [[Path]]

    init(animation: ParticleAnimation) {
        self.animation = animation
        let size = animation.metadata.size
        var frames: [[Path]] = []
        for frame in animation.metadata.durations.indices {
            var paths = Array(repeating: Path(), count: 12)
            let offset = frame * size * size
            for y in 0..<size {
                for x in 0..<size {
                    let value = animation.pixels[offset + y * size + x]
                    guard value > 0 else { continue }
                    let energy = Double(value) / 255
                    let radius = 0.24 + 0.23 * sqrt(energy)
                    let bucket = min(11, Int(energy * 1.75 * 12))
                    paths[bucket].addEllipse(in: CGRect(
                        x: Double(x) + 0.5 - radius, y: Double(y) + 0.5 - radius,
                        width: radius * 2, height: radius * 2
                    ))
                }
            }
            frames.append(paths)
        }
        self.frames = frames
    }

    static let bundled: RunnerPaths? = {
        guard let animation = try? ParticleAnimation.load() else { return nil }
        return RunnerPaths(animation: animation)
    }()
}

struct RunnerSceneLayout {
    let ground: CGFloat
    let size: CGFloat
    let left: CGFloat
    let top: CGFloat

    init(width: CGFloat, height: CGFloat) {
        ground = max(1, height - 24)
        size = max(1, min(width * 0.98, ground - 35))
        left = (width - size) / 2
        top = ground - size
    }
}

struct RunnerSceneView: View {
    var isActive = true
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var clock = MotionClock(elapsed: 0.18)
    @State private var isVisible = false

    private var running: Bool { isActive && isVisible && !reduceMotion && scenePhase == .active }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30, paused: !running)) { timeline in
            Canvas(opaque: false, rendersAsynchronously: false) { context, size in
                let time = reduceMotion ? 0.18 : clock.time(at: timeline.date)
                drawFrame(context: &context, size: size, time: time)
            }
        }
        .onAppear { isVisible = true; clock.setRunning(running, now: .now) }
        .onDisappear { isVisible = false; clock.setRunning(false, now: .now) }
        .onChange(of: running) { _, value in clock.setRunning(value, now: .now) }
        .accessibilityHidden(true)
    }

    private func drawFrame(context: inout GraphicsContext, size: CGSize, time: TimeInterval) {
        let layout = RunnerSceneLayout(width: size.width, height: size.height)
        drawLandscape(context: &context, size: size, layout: layout, time: time)
        if let paths = RunnerPaths.bundled {
            let index = paths.animation.frame(at: time)
            var runner = context
            runner.translateBy(x: layout.left, y: layout.top)
            let scale = layout.size / CGFloat(paths.animation.metadata.size)
            runner.scaleBy(x: scale, y: scale)
            for (bucket, path) in paths.frames[index].enumerated() {
                runner.fill(path, with: .color(Brand.ink.opacity(Double(bucket + 1) / 12)))
            }
        } else {
            // A bundled asset failure must still leave a visible athlete.
            let symbol = context.resolve(Text(Image(systemName: "figure.run"))
                .font(.system(size: layout.size * 0.7)).foregroundColor(Brand.ink))
            context.draw(symbol, at: CGPoint(x: size.width / 2, y: layout.ground), anchor: .bottom)
        }
    }

    private func drawLandscape(context: inout GraphicsContext, size: CGSize, layout: RunnerSceneLayout, time: TimeInterval) {
        var ground = Path()
        ground.move(to: CGPoint(x: 0, y: layout.ground))
        ground.addLine(to: CGPoint(x: size.width, y: layout.ground))
        context.stroke(ground, with: .color(Brand.ink), lineWidth: 1.5)

        let tile: CGFloat = 224
        let shift = CGFloat((time * 110).truncatingRemainder(dividingBy: Double(tile)))
        var terrain = Path()
        for segment in -1...Int(ceil(size.width / tile)) {
            for index in 0..<8 {
                let x = CGFloat(segment) * tile + CGFloat(index * 28 + index * 17 % 13) - shift
                let y = layout.ground + CGFloat(8 + index * 7 % 12)
                terrain.addRect(CGRect(x: x, y: y, width: index % 3 == 0 ? 3 : 2, height: 1.4))
            }
        }
        context.fill(terrain, with: .color(Brand.ink.opacity(0.9)))

        let width: CGFloat = 62
        let span = size.width + width * 2
        let start = size.width * 0.54 + width
        let x = CGFloat((Double(start) - time * 5).truncatingRemainder(dividingBy: Double(span)) + Double(span))
            .truncatingRemainder(dividingBy: span) - width
        let y = max(4, layout.top - 24)
        let points: [CGPoint] = [
            .init(x: 0, y: 20), .init(x: 3, y: 20), .init(x: 3, y: 17), .init(x: 9, y: 17),
            .init(x: 9, y: 15), .init(x: 15, y: 15), .init(x: 15, y: 12), .init(x: 19, y: 12),
            .init(x: 19, y: 8), .init(x: 24, y: 8), .init(x: 24, y: 5), .init(x: 30, y: 5),
            .init(x: 30, y: 2), .init(x: 36, y: 2), .init(x: 36, y: 4), .init(x: 41, y: 4),
            .init(x: 41, y: 7), .init(x: 45, y: 7), .init(x: 45, y: 11), .init(x: 49, y: 11),
            .init(x: 49, y: 13), .init(x: 56, y: 13), .init(x: 56, y: 16), .init(x: 61, y: 16),
            .init(x: 61, y: 20), .init(x: 64, y: 20), .init(x: 64, y: 22), .init(x: 6, y: 22)
        ]
        var cloud = Path()
        for (index, point) in points.enumerated() {
            let position = CGPoint(x: x + point.x * width / 64, y: y + point.y * width / 64)
            if index == 0 { cloud.move(to: position) } else { cloud.addLine(to: position) }
        }
        cloud.move(to: CGPoint(x: x - 7, y: y + 21))
        cloud.addLine(to: CGPoint(x: x - 4, y: y + 21))
        context.stroke(cloud, with: .color(Brand.ink), style: StrokeStyle(lineWidth: 1.25, lineJoin: .miter))
    }
}
