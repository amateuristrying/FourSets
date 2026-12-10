import SwiftUI

/// Step-by-step flows (introduction and setup) never cut or slide whole screens. The
/// outgoing screen's components fade, lift and soften one after another; then the
/// incoming components rise into place in reading order. Same timings as Android.
enum StepMotion {
    static let exit = 0.21
    static let exitStagger = 0.026
    static let enter = 0.56
    static let enterDelay = 0.05
    static let enterStagger = 0.062
    /// How long a flow waits for the outgoing components before swapping the screen.
    static let handoff: Duration = .milliseconds(380)
}

private struct StepLeavingKey: EnvironmentKey { static let defaultValue = false }

extension EnvironmentValues {
    /// True while the current step's components are animating away.
    var stepLeaving: Bool {
        get { self[StepLeavingKey.self] }
        set { self[StepLeavingKey.self] = newValue }
    }
}

private struct StepItem: ViewModifier {
    let order: Int
    @Environment(\.stepLeaving) private var leaving
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var shown = false

    func body(content: Content) -> some View {
        let visible = reduceMotion || (shown && !leaving)
        let step = Double(min(max(order, 0), 10))
        content
            .opacity(visible ? 1 : 0)
            .offset(y: visible ? 0 : (leaving ? -12 : 22))
            .scaleEffect(visible ? 1 : 0.985)
            .blur(radius: visible ? 0 : 9)
            .animation(
                reduceMotion ? nil : leaving
                    ? .timingCurve(0.4, 0, 1, 1, duration: StepMotion.exit).delay(step * StepMotion.exitStagger)
                    : .timingCurve(0.2, 0, 0, 1, duration: StepMotion.enter).delay(StepMotion.enterDelay + step * StepMotion.enterStagger),
                value: visible
            )
            .onAppear { shown = true }
    }
}

extension View {
    /// One component of a step, entering and leaving in `order`.
    func stepItem(_ order: Int) -> some View { modifier(StepItem(order: order)) }
}
