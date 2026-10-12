import SwiftUI

struct HomeBodyView: View {
    var isActive = true
    var onSelect: (MuscleSelection) -> Void = { _ in }
    var onChooseMuscle: (MuscleRegion) -> Void = { _ in }
    @State private var yaw: Double = 0
    @State private var dragStart: Double?
    @Environment(\.scenePhase) private var scenePhase
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    var body: some View {
        GeometryReader { geometry in
            BodyModelFrame(yaw: yaw, isActive: isActive && scenePhase == .active, onSelect: { selection in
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
    var onSelect: (MuscleSelection) -> Void = { _ in }
    var onReset: () -> Void = {}
    var animatableData: Double {
        get { yaw }
        set { yaw = newValue }
    }
    @Environment(\.colorScheme) private var colorScheme

    var body: some View {
        AnatomyMetalView(yaw: yaw, isActive: isActive,
                         dark: colorScheme == .dark, onSelect: onSelect, onReset: onReset)
            .accessibilityHidden(true)
    }
}
