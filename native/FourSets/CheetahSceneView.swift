import SwiftUI

private struct CheetahPaths {
    let animation: ParticleAnimation
    let frames: [[Path]]

    init(animation: ParticleAnimation) {
        self.animation = animation
        let width = animation.metadata.size
        let height = animation.metadata.pixelHeight
        frames = animation.metadata.durations.indices.map { frame in
            var paths = Array(repeating: Path(), count: 8)
            let offset = frame * width * height
            for y in 0..<height {
                for x in 0..<width {
                    let coverage = Double(animation.pixels[offset + y * width + x]) / 255
                    guard coverage > 0 else { continue }
                    // Stable, fine-grained stippling: only the video mask moves.
                    // No random noise is generated during playback or a theme change.
                    let grain = Double((x * 73 + y * 157 + x * y * 13) % 101) / 100
                    let lattice = x % 4 == 0 || y % 4 == 0
                    let intensity = coverage * (lattice ? 1 : 0.42 + grain * 0.5)
                    let radius = (0.23 + grain * 0.19) * sqrt(coverage)
                    let bucket = min(7, Int(intensity * 8))
                    paths[bucket].addEllipse(in: CGRect(
                        x: Double(x) + 0.5 - radius, y: Double(y) + 0.5 - radius,
                        width: radius * 2, height: radius * 2
                    ))
                }
            }
            return paths
        }
    }

    static let bundled: CheetahPaths? = {
        guard let animation = try? ParticleAnimation.load(resource: "cheetah") else { return nil }
        return CheetahPaths(animation: animation)
    }()
}

struct CheetahSceneLayout {
    let ground: CGFloat
    let animal: CGRect

    init(width: CGFloat, height: CGFloat) {
        ground = max(1, height - 24)
        let aspect: CGFloat = 224.0 / 134.0
        let animalWidth = max(1, min(width * 0.98, max(1, ground - 8) * aspect))
        let animalHeight = animalWidth / aspect
        animal = CGRect(x: (width - animalWidth) / 2, y: ground - animalHeight,
                        width: animalWidth, height: animalHeight)
    }
}

/// A native particle silhouette sampled solely from cheetah-running.mp4.
/// The stationary framing, looping terrain and trailing streaks imply travel.
struct CheetahSceneView: View {
    var isActive = true
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @Environment(\.scenePhase) private var scenePhase
    @State private var clock = MotionClock()
    @State private var isVisible = false

    private var running: Bool { isActive && isVisible && !reduceMotion && scenePhase == .active }

    var body: some View {
        TimelineView(.animation(minimumInterval: 1.0 / 30, paused: !running)) { timeline in
            Canvas(opaque: false, rendersAsynchronously: false) { context, size in
                let time = reduceMotion ? 0 : clock.time(at: timeline.date)
                let layout = CheetahSceneLayout(width: size.width, height: size.height)
                drawScenery(context: &context, size: size, layout: layout, time: time)
                if let paths = CheetahPaths.bundled {
                    let frame = paths.animation.frame(at: time)
                    var animal = context
                    animal.translateBy(x: layout.animal.minX, y: layout.animal.minY)
                    let scale = layout.animal.width / CGFloat(paths.animation.metadata.size)
                    animal.scaleBy(x: scale, y: scale)
                    for (bucket, path) in paths.frames[frame].enumerated() {
                        animal.fill(path, with: .color(Brand.ink.opacity(Double(bucket + 1) / 8)))
                    }
                }
            }
        }
        .clipped()
        .onAppear { isVisible = true; clock.setRunning(running, now: .now) }
        .onDisappear { isVisible = false; clock.setRunning(false, now: .now) }
        .onChange(of: running) { _, value in clock.setRunning(value, now: .now) }
        .accessibilityHidden(true)
    }

    private func drawScenery(context: inout GraphicsContext, size: CGSize,
                             layout: CheetahSceneLayout, time: TimeInterval) {
        var ground = Path()
        ground.move(to: CGPoint(x: 0, y: layout.ground))
        ground.addLine(to: CGPoint(x: size.width, y: layout.ground))
        context.stroke(ground, with: .color(Brand.ink), lineWidth: 1.5)

        // Repeating tiles wrap outside the visible canvas, never jumping at its edges.
        let tile: CGFloat = 224
        let shift = CGFloat((time * 145).truncatingRemainder(dividingBy: Double(tile)))
        var terrain = Path()
        for segment in -1...Int(ceil(size.width / tile)) {
            for index in 0..<8 {
                let x = CGFloat(segment) * tile + CGFloat(index * 28 + index * 17 % 13) - shift
                terrain.addRect(CGRect(x: x, y: layout.ground + CGFloat(9 + index * 7 % 12),
                                       width: index % 3 == 0 ? 3 : 2, height: 1.4))
            }
        }
        context.fill(terrain, with: .color(Brand.ink))

        var streaks = Path()
        let span = max(1, size.width * 0.55)
        for index in 0..<25 {
            let length: CGFloat = index % 7 == 0 ? 25 : (index % 4 == 0 ? 10 : 2)
            let period = span + length
            let travel = CGFloat(time * Double(50 + index % 4 * 16))
            let offset = CGFloat(index * 37).truncatingRemainder(dividingBy: period)
            let x = (period + offset - travel.truncatingRemainder(dividingBy: period))
                .truncatingRemainder(dividingBy: period) - length
            // Keep the head/front legs clear; a sparse wake sits behind the body.
            let y = layout.animal.minY + CGFloat((index * 19) % 103) / 134 * layout.animal.height
            streaks.addRect(CGRect(x: x, y: y, width: length, height: 1))
        }
        context.fill(streaks, with: .color(Brand.ink.opacity(0.7)))
    }
}
