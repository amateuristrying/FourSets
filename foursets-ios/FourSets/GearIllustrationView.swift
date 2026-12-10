import SwiftUI

/// A still life of training gear: two hexagonal dumbbells and a kettlebell, flat-shaded with
/// ink outlines and hard shadows. Built from simple 3D solids and projected once, so it stays
/// sharp at any size. Same construction as GearIllustration.kt on Android.
struct GearIllustrationView: View {
    @Environment(\.colorScheme) private var colorScheme
    private static let scene = GearScene.build()

    var body: some View {
        let dark = colorScheme == .dark
        Canvas { context, size in
            context.fill(Path(CGRect(origin: .zero, size: size)), with: .color(dark ? Color(hex: 0x26271F) : Color(hex: 0xE9E7E2)))
            GearScene.draw(Self.scene, in: &context, size: size, dark: dark)
        }
        .clipShape(RoundedRectangle(cornerRadius: 30, style: .continuous))
        .accessibilityElement()
        .accessibilityLabel("Illustration of two dumbbells and a kettlebell")
        .accessibilityAddTraits(.isImage)
    }
}

private extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

private struct V3 {
    var x, y, z: Double
    static func + (a: V3, b: V3) -> V3 { V3(x: a.x + b.x, y: a.y + b.y, z: a.z + b.z) }
    static func - (a: V3, b: V3) -> V3 { V3(x: a.x - b.x, y: a.y - b.y, z: a.z - b.z) }
    static func * (a: V3, s: Double) -> V3 { V3(x: a.x * s, y: a.y * s, z: a.z * s) }
    func dot(_ o: V3) -> Double { x * o.x + y * o.y + z * o.z }
    var normalized: V3 { let l = dot(self).squareRoot(); return V3(x: x / l, y: y / l, z: z / l) }
}

private enum Tone { case light, mid, dark }

private enum Op {
    case shadow([CGPoint])
    case shadowLine([CGPoint], width: Double)
    case face([CGPoint], Tone)
    case handle([CGPoint], width: Double)
    case bell(CGPoint, radius: Double)
    case sparkle(CGPoint, size: Double)
}

private struct GearScene {
    let ops: [Op]
    let minPoint: CGPoint
    let maxPoint: CGPoint

    // Camera looks down 36°, straight on. Shading light from the upper left.
    private static let pitch = 36.0 * .pi / 180
    private static let shade = V3(x: -0.55, y: 1, z: 0.55).normalized
    // Direction the shadow falls: to the right and slightly away from the viewer.
    private static let fall = V3(x: 0.9, y: -1.25, z: -0.55)

    private static func project(_ p: V3) -> CGPoint { CGPoint(x: p.x, y: -(p.y * cos(pitch) - p.z * sin(pitch))) }
    private static func depth(_ p: V3) -> Double { p.z * cos(pitch) + p.y * sin(pitch) }
    private static func ground(_ p: V3) -> V3 { p - fall * (p.y / fall.y) }

    private struct Solid { var faces: [([V3], V3)]; var centre: V3 }

    /// A hexagonal prism lying along `axis`, resting on a flat side.
    private static func prism(_ centre: V3, axis: V3, radius: Double, length: Double) -> Solid {
        let up = V3(x: 0, y: 1, z: 0)
        let side = V3(x: axis.y * up.z - axis.z * up.y, y: axis.z * up.x - axis.x * up.z, z: axis.x * up.y - axis.y * up.x).normalized
        func ring(_ c: V3) -> [V3] {
            (0..<6).map { k in let a = Double(k) * .pi / 3; return c + side * (cos(a) * radius) + up * (sin(a) * radius) }
        }
        let a = ring(centre - axis * (length / 2)), b = ring(centre + axis * (length / 2))
        var faces: [([V3], V3)] = (0..<6).map { k in
            let n = (k + 1) % 6, mid = (Double(k) + 0.5) * .pi / 3
            return ([a[k], a[n], b[n], b[k]], side * cos(mid) + up * sin(mid))
        }
        faces.append((a, axis * -1))
        faces.append((b, axis))
        return Solid(faces: faces, centre: centre)
    }

    private static func dumbbell(_ centre: V3, axis: V3) -> [Solid] {
        let head = 1.0, headLength = 0.78, bar = 2.1
        let c = centre + V3(x: 0, y: head * 0.866, z: 0)
        return [
            prism(c - axis * (bar / 2 + headLength / 2), axis: axis, radius: head, length: headLength),
            prism(c, axis: axis, radius: 0.34, length: bar),
            prism(c + axis * (bar / 2 + headLength / 2), axis: axis, radius: head, length: headLength),
        ]
    }

    static func build() -> GearScene {
        var ops: [Op] = []
        let angle = 34.0 * .pi / 180
        let axis = V3(x: cos(angle), y: 0, z: -sin(angle))
        let across = V3(x: sin(angle), y: 0, z: cos(angle))
        let back = dumbbell(V3(x: 0.85, y: 0, z: 0) - across * 2.75, axis: axis)
        let front = dumbbell(V3(x: 0, y: 0, z: 0), axis: axis)

        let bellBase = V3(x: 2.75, y: 0, z: 1.05)
        let bellRadius = 1.42
        let bellCentre = bellBase + V3(x: 0, y: bellRadius * 0.92, z: 0)
        let handleAcross = V3(x: 1, y: 0, z: 0.38).normalized
        let handle = handlePath().map { bellCentre + handleAcross * ($0.0 * bellRadius) + V3(x: 0, y: $0.1 * bellRadius, z: 0) }

        for solid in back + front { for (points, _) in solid.faces { ops.append(.shadow(points.map { project(ground($0)) })) } }
        ops.append(.shadow((0..<40).map { i in
            let a = Double(i) / 40 * 2 * .pi
            return project(ground(bellCentre + V3(x: cos(a) * bellRadius, y: 0, z: sin(a) * bellRadius)))
        }))
        ops.append(.shadow((0..<24).map { i in
            let a = Double(i) / 24 * 2 * .pi
            return project(bellBase + V3(x: cos(a) * bellRadius * 0.62, y: 0, z: sin(a) * bellRadius * 0.62))
        }))
        ops.append(.shadowLine(handle.map { project(ground($0)) }, width: 0.46))

        let toCamera = V3(x: 0, y: sin(pitch), z: cos(pitch))
        for dumbbell in [back, front] {
            for solid in dumbbell.sorted(by: { depth($0.centre) < depth($1.centre) }) {
                for (points, normal) in solid.faces where normal.dot(toCamera) > 0.02 {
                    let light = normal.normalized.dot(shade)
                    ops.append(.face(points.map(project), light > 0.55 ? .light : light > -0.05 ? .mid : .dark))
                }
            }
        }
        ops.append(.handle(handle.map(project), width: 0.46))
        ops.append(.bell(project(bellCentre), radius: bellRadius))
        ops.append(.sparkle(project(V3(x: -2.3, y: 3.6, z: -1.2)), size: 0.26))
        ops.append(.sparkle(project(V3(x: 4.2, y: 2.9, z: -0.4)), size: 0.2))
        ops.append(.sparkle(project(V3(x: 0.4, y: 0, z: 3.6)), size: 0.2))

        var all: [CGPoint] = []
        for op in ops {
            switch op {
            case .shadow(let p), .shadowLine(let p, _), .face(let p, _), .handle(let p, _): all += p
            case .bell(let c, let r): all += [CGPoint(x: c.x - r, y: c.y - r), CGPoint(x: c.x + r, y: c.y + r)]
            case .sparkle: break // Sparkles float around the gear; they don't move its centre.
            }
        }
        return GearScene(ops: ops,
                         minPoint: CGPoint(x: all.map(\.x).min()!, y: all.map(\.y).min()!),
                         maxPoint: CGPoint(x: all.map(\.x).max()!, y: all.map(\.y).max()!))
    }

    /// The handle's centre line: an arch with rounded shoulders, in bell radii.
    private static func handlePath() -> [(Double, Double)] {
        var points: [(Double, Double)] = []
        func cubic(_ p0: (Double, Double), _ p1: (Double, Double), _ p2: (Double, Double), _ p3: (Double, Double), _ steps: Int) {
            for i in 0...steps {
                let t = Double(i) / Double(steps), m = 1 - t
                points.append((m * m * m * p0.0 + 3 * m * m * t * p1.0 + 3 * m * t * t * p2.0 + t * t * t * p3.0,
                               m * m * m * p0.1 + 3 * m * m * t * p1.1 + 3 * m * t * t * p2.1 + t * t * t * p3.1))
            }
        }
        cubic((-0.70, 0.30), (-0.95, 1.10), (-0.98, 1.86), (-0.38, 1.90), 16)
        cubic((-0.38, 1.90), (-0.12, 1.92), (0.12, 1.92), (0.38, 1.90), 6)
        cubic((0.38, 1.90), (0.98, 1.86), (0.95, 1.10), (0.70, 0.30), 16)
        return points
    }

    // ---------- Drawing ----------

    private static let ink = Color(hex: 0x16130F)
    private static func coral(_ tone: Tone) -> Color {
        switch tone { case .light: Color(hex: 0xFF8B7A); case .mid: Color(hex: 0xF0685A); case .dark: Color(hex: 0xCB4A40) }
    }

    static func draw(_ scene: GearScene, in context: inout GraphicsContext, size: CGSize, dark: Bool) {
        let width = scene.maxPoint.x - scene.minPoint.x, height = scene.maxPoint.y - scene.minPoint.y
        let scale = min(size.width * 0.90 / width, size.height * 0.82 / height)
        let origin = CGPoint(x: (size.width - width * scale) / 2 - scene.minPoint.x * scale,
                             y: (size.height - height * scale) / 2 - scene.minPoint.y * scale)
        func map(_ p: CGPoint) -> CGPoint { CGPoint(x: origin.x + p.x * scale, y: origin.y + p.y * scale) }
        func path(_ points: [CGPoint], close: Bool = true) -> Path {
            var path = Path()
            path.addLines(points.map(map))
            if close { path.closeSubpath() }
            return path
        }
        let outline = max(1.2, scale * 0.045)
        let shadow = dark ? Color(hex: 0x050505) : ink
        let round = { (w: Double) in StrokeStyle(lineWidth: w, lineCap: .round, lineJoin: .round) }

        for op in scene.ops {
            switch op {
            case .shadow(let points):
                context.fill(path(points), with: .color(shadow))
            case .shadowLine(let points, let w):
                context.stroke(path(points, close: false), with: .color(shadow), style: round(w * scale))
            case .face(let points, let tone):
                let p = path(points)
                context.fill(p, with: .color(coral(tone)))
                context.stroke(p, with: .color(ink), style: StrokeStyle(lineWidth: outline, lineJoin: .round))
            case .handle(let points, let w):
                let p = path(points, close: false)
                context.stroke(p, with: .color(ink), style: round(w * scale + outline * 2))
                context.stroke(p, with: .color(Color(hex: 0xA9A396)), style: round(w * scale))
                context.stroke(path(points.map { CGPoint(x: $0.x - 0.03, y: $0.y - 0.07) }, close: false),
                               with: .color(Color(hex: 0xD3CEC3)), style: round(w * scale * 0.55))
            case .bell(let centre, let radius):
                let c = map(centre), r = radius * scale
                func circle(_ o: CGPoint, _ rr: Double) -> Path { Path(ellipseIn: CGRect(x: o.x - rr, y: o.y - rr, width: rr * 2, height: rr * 2)) }
                let body = circle(c, r)
                context.fill(body, with: .color(Color(hex: 0x52AE45)))
                var inner = context
                inner.clip(to: body)
                // Lit side toward the upper left, a soft bounce disc low on the left.
                inner.fill(circle(CGPoint(x: c.x - r * 0.14, y: c.y - r * 0.12), r * 0.97), with: .color(Color(hex: 0x7FD45A)))
                inner.fill(circle(CGPoint(x: c.x - r * 0.30, y: c.y + r * 0.34), r * 0.42), with: .color(Color(hex: 0x9EE275)))
                context.stroke(body, with: .color(ink), lineWidth: outline)
            case .sparkle(let centre, let s):
                let c = map(centre), half = s * scale
                var mark = Path()
                mark.move(to: CGPoint(x: c.x - half, y: c.y)); mark.addLine(to: CGPoint(x: c.x + half, y: c.y))
                mark.move(to: CGPoint(x: c.x, y: c.y - half)); mark.addLine(to: CGPoint(x: c.x, y: c.y + half))
                context.stroke(mark, with: .color((dark ? Color.white : ink).opacity(0.32)), style: round(outline))
            }
        }
    }
}

#Preview("Gear · light") { GearIllustrationView().frame(height: 380).padding().preferredColorScheme(.light) }
#Preview("Gear · dark") { GearIllustrationView().frame(height: 380).padding().preferredColorScheme(.dark) }
