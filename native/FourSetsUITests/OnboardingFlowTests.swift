import XCTest

final class OnboardingFlowTests: XCTestCase {
    @MainActor
    func testAllThreePagesThemePersistenceSwipeBackAndFinalHandoff() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launch()
        let next = app.buttons["onboarding.next"].firstMatch
        let theme = app.buttons["appearance.toggle"].firstMatch
        XCTAssertTrue(next.waitForExistence(timeout: 10))
        if theme.label == "Switch to dark mode" { theme.tap() }
        next.tap()
        let headline = app.descendants(matching: .any).matching(identifier: "onboarding.headline").firstMatch
        let secondPage = NSPredicate(format: "label == %@", "Build a stronger you in motion.")
        expectation(for: secondPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        XCTAssertEqual(theme.label, "Switch to light mode")
        next.tap()
        let thirdPage = NSPredicate(format: "label == %@", "Every movement counts.")
        expectation(for: thirdPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        XCTAssertEqual(next.label, "Finish introduction")
        let progress = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Introduction progress")).firstMatch
        XCTAssertEqual(progress.value as? String, "Page 3 of 3")
        saveScreenshot(app, named: "screen-3-device-dark")

        theme.tap()
        XCTAssertEqual(theme.label, "Switch to dark mode")
        XCTAssertEqual(headline.label, "Every movement counts.")

        app.swipeRight()
        expectation(for: secondPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        app.swipeRight()
        let firstPage = NSPredicate(format: "label == %@", "Every body is a system in motion.")
        expectation(for: firstPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        next.tap()
        expectation(for: secondPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        next.tap()
        expectation(for: thirdPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        next.tap()
        XCTAssertTrue(app.textFields["profile.name"].waitForExistence(timeout: 5))
        app.buttons["Back to introduction"].tap()
        XCTAssertTrue(next.waitForExistence(timeout: 5))
        XCTAssertEqual(headline.label, "Every movement counts.")
        app.buttons["onboarding.skip"].firstMatch.tap()
        XCTAssertTrue(app.textFields["profile.name"].waitForExistence(timeout: 5))

        app.terminate()
        app.launch()
        XCTAssertTrue(next.waitForExistence(timeout: 10))
        XCTAssertEqual(theme.label, "Switch to dark mode", "Light appearance persists after relaunch")
        next.tap()
        expectation(for: secondPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        next.tap()
        expectation(for: thirdPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        // Capture the settled moon symbol, not a frame inside its replacement transition.
        saveScreenshot(app, named: "screen-3-device-light")
    }

    @MainActor
    private func saveScreenshot(_ app: XCUIApplication, named name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
