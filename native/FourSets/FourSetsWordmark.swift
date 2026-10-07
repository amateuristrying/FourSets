import SwiftUI

/// Native vector geometry ported from the website's src/lib/wordmark.ts.
/// The logo remains sharp at every scale and follows the active theme.
struct FourSetsWordmark: View {
    var body: some View {
        WordmarkShape()
            .fill(Brand.ink, style: FillStyle(eoFill: false))
            .aspectRatio(631.0 / 102, contentMode: .fit)
            .accessibilityLabel("FourSets")
            .accessibilityAddTraits(.isImage)
    }
}

private struct WordmarkShape: Shape {
    func path(in rect: CGRect) -> Path {
        var result = Path()
        let letters = Array("FourSets")
        let widths: [CGFloat] = [66, 80, 80, 62, 70, 80, 70, 62]
        let kerning: [CGFloat] = [0, -3, 0, -1, -2, 0, 0, -3]
        var x: CGFloat = 0
        for index in letters.indices {
            if index > 0 { x += 10 + kerning[index] }
            result.addPath(glyph(letters[index]), transform: .init(translationX: x, y: 2))
            x += widths[index]
        }
        return result.applying(.init(scaleX: rect.width / x, y: rect.height / 102))
            .applying(.init(translationX: rect.minX, y: rect.minY))
    }

    private func glyph(_ letter: Character) -> Path {
        var path = Path()
        func box(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat) {
            path.addRect(CGRect(x: x, y: y, width: w, height: h))
        }
        func shear(_ x: CGFloat, _ y: CGFloat, _ w: CGFloat, _ h: CGFloat, left: Bool = false) {
            path.move(to: CGPoint(x: x + (left ? h : 0), y: y))
            path.addLine(to: CGPoint(x: x + w, y: y))
            path.addLine(to: CGPoint(x: x + w - (left ? 0 : h), y: y + h))
            path.addLine(to: CGPoint(x: x, y: y + h))
            path.closeSubpath()
        }
        func ring(_ start: Double, _ end: Double, inner: CGFloat = 19) {
            let centre = CGPoint(x: 40, y: 60)
            let a = start * .pi / 180, b = end * .pi / 180
            path.move(to: CGPoint(x: 40 + 40 * cos(a), y: 60 + 40 * sin(a)))
            path.addArc(center: centre, radius: 40, startAngle: .degrees(start), endAngle: .degrees(end), clockwise: end < start)
            path.addLine(to: CGPoint(x: 40 + inner * cos(b), y: 60 + inner * sin(b)))
            path.addArc(center: centre, radius: inner, startAngle: .degrees(end), endAngle: .degrees(start), clockwise: end > start)
            path.closeSubpath()
        }
        switch letter {
        case "F":
            box(0, 0, 23, 100); shear(23, 0, 43, 20); shear(23, 40, 37, 20)
        case "o":
            ring(180, 270); ring(270, 360); ring(0, 90); ring(90, 180)
        case "u":
            box(0, 20, 23, 40); box(57, 20, 23, 40)
            ring(0, 90, inner: 17); ring(90, 180, inner: 17)
        case "r":
            box(0, 20, 23, 80); shear(23, 20, 39, 20)
        case "S":
            shear(0, 0, 70, 20); box(0, 0, 23, 48); box(0, 40, 70, 20)
            box(47, 52, 23, 48); shear(0, 80, 70, 20, left: true)
        case "e":
            ring(180, 270); ring(270, 360); ring(90, 180)
            box(10, 54, 67, 18); ring(90, 41)
        case "t":
            box(20, 2, 23, 98); box(0, 26, 63, 20)
            path.move(to: CGPoint(x: 43, y: 80))
            path.addLines([CGPoint(x: 60, y: 80), CGPoint(x: 70, y: 90), CGPoint(x: 70, y: 100), CGPoint(x: 43, y: 100)])
            path.closeSubpath()
        case "s":
            shear(0, 20, 62, 18); box(0, 20, 21, 38); box(0, 51, 62, 18)
            box(41, 62, 21, 38); shear(0, 82, 62, 18, left: true)
        default: break
        }
        return path
    }
}
