import SwiftUI

struct HomeBodyView: View {
    var isActive = true
    var activity: TrainingMap?
    var onSelect: (MuscleSelection) -> Void = { _ in }
    var onChooseMuscle: (MuscleRegion) -> Void = { _ in }
    @State private var yaw: Double = 0
    @State private var dragStart: Double?
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        GeometryReader { geometry in
            BodyModelFrame(yaw: yaw, isActive: isActive && scenePhase == .active, activity: activity, onSelect: { selection in
                // Stop any remaining inertia at the exact presentation angle picked.
                var transaction = Transaction(animation: nil)
                transaction.disablesAnimations = true
                withTransaction(transaction) { yaw = Double(selection.yaw) }
                onSelect(selection)
            }, onReset: reset)
            .contentShape(Rectangle())
            .gesture(DragGesture(minimumDistance: 3)
                .onChanged { value in
                    if dragStart == nil { dragStart = yaw }
                    yaw = (dragStart ?? yaw) + Double(value.translation.width / max(geometry.size.width, 1)) * .pi * 2
                }
                .onEnded { value in
                    let remaining = Double((value.predictedEndTranslation.width - value.translation.width) / max(geometry.size.width, 1))
                    dragStart = nil
                    guard !reduceMotion else { return }
                    withAnimation(.easeOut(duration: 0.65)) {
                        yaw += max(-1.4, min(1.4, remaining * .pi))
                    }
                })
        }
        .accessibilityElement(children: .ignore)
        .accessibilityLabel("Rotatable three-dimensional body")
        .accessibilityValue("\(Int((yaw * 180 / .pi).truncatingRemainder(dividingBy: 360))) degrees")
        .accessibilityHint("Drag left or right to turn. Tap a muscle to log an exercise, or use the muscle actions.")
        .accessibilityAdjustableAction { direction in
            withAnimation(reduceMotion ? nil : .easeOut(duration: 0.3)) {
                yaw += direction == .increment ? .pi / 6 : -.pi / 6
            }
        }
        .accessibilityAction(named: "Face forward", reset)
        .accessibilityActions {
            ForEach(MuscleRegion.allCases) { muscle in
                Button("Log \(muscle.title)") { onChooseMuscle(muscle) }
            }
        }
        .accessibilityIdentifier("home.body")
        // The studio behind the sculpt extends under the navigation rail. As a background
        // applied after the accessibility element, it changes neither layout nor the
        // body's accessible frame.
        .background {
            BodyStage(yaw: yaw, bodyStart: 4, bodyEnd: 70)
                .padding(.leading, -4).padding(.trailing, -70)
                .allowsHitTesting(false)
                .accessibilityHidden(true)
        }
    }

    private func reset() {
        withAnimation(reduceMotion ? nil : .easeOut(duration: 0.4)) {
            yaw -= yaw.truncatingRemainder(dividingBy: .pi * 2)
        }
    }
}

/// SwiftUI retains the gestures and animated yaw; Metal owns the surface rendering.
struct BodyModelFrame: View, Animatable {
    var yaw: Double
    var isActive = true
    var activity: TrainingMap?
    var onSelect: (MuscleSelection) -> Void = { _ in }
    var onReset: () -> Void = {}
    var animatableData: Double {
        get { yaw }
        set { yaw = newValue }
    }
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        AnatomyMetalView(yaw: yaw, isActive: isActive,
                         dark: colorScheme == .dark, activity: activity, onSelect: onSelect, onReset: onReset)
            .accessibilityHidden(true)
    }
}


/// Faint, widely spaced grid lines anchored to the floor that drift slightly as the body
/// turns and fade toward the edges, plus a soft contact shadow under the feet. Matches
/// Android's BodyStage. `bodyStart`/`bodyEnd` are the body view's side insets.
struct BodyStage: View, Animatable {
    var yaw: Double
    var bodyStart: CGFloat
    var bodyEnd: CGFloat
    var animatableData: Double {
        get { yaw }
        set { yaw = newValue }
    }
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        let dark = colorScheme == .dark
        ZStack {
            Canvas { context, size in
                let spacing: CGFloat = 58
                let floorY = size.height * 0.96
                let line = Brand.ink.opacity(dark ? 0.145 : 0.115)
                let drift = (CGFloat(yaw) * 34).truncatingRemainder(dividingBy: spacing)
                let centre = size.width / 2
                var path = Path()
                var x = centre + drift - floor((centre + drift) / spacing) * spacing
                while x <= size.width { path.move(to: CGPoint(x: x, y: 0)); path.addLine(to: CGPoint(x: x, y: size.height)); x += spacing }
                var y = floorY
                while y >= 0 { path.move(to: CGPoint(x: 0, y: y)); path.addLine(to: CGPoint(x: size.width, y: y)); y -= spacing }
                context.stroke(path, with: .color(line), lineWidth: 0.7)
                var floorLine = Path()
                floorLine.move(to: CGPoint(x: 0, y: floorY)); floorLine.addLine(to: CGPoint(x: size.width, y: floorY))
                context.stroke(floorLine, with: .color(Brand.ink.opacity(dark ? 0.29 : 0.23)), lineWidth: 0.7)
            }
            .mask {
                GeometryReader { proxy in
                    RadialGradient(stops: [.init(color: .black, location: 0), .init(color: .black, location: 0.45),
                                           .init(color: .clear, location: 1)],
                                   center: UnitPoint(x: 0.5, y: 0.55),
                                   startRadius: 0, endRadius: max(proxy.size.width, proxy.size.height) * 0.62)
                }
            }
            Canvas { context, size in
                guard let model = try? BodyModel.shared.get() else { return }
                let floorY = size.height * 0.96
                let width = size.width - bodyStart - bodyEnd
                let scale = min(size.height * 0.90, width / CGFloat(model.radius * 2 + 0.04))
                let shadow = scale * 0.46
                let cx = bodyStart + width / 2
                context.translateBy(x: cx, y: floorY)
                context.scaleBy(x: 1, y: 0.16)
                let rect = CGRect(x: -shadow / 2, y: -shadow / 2, width: shadow, height: shadow)
                context.fill(Path(ellipseIn: rect), with: .radialGradient(
                    Gradient(colors: [dark ? Brand.ink.opacity(0.16) : Color.black.opacity(0.20), .clear]),
                    center: .zero, startRadius: 0, endRadius: shadow / 2))
            }
        }
    }
}
