import XCTest

final class OnboardingFlowTests: XCTestCase {
    @MainActor
    func testIntroductionSignUpSetupAndHandoffToHome() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        let journal = UUID().uuidString
        app.launchArguments = ["-reset-introduction", "-isolated-journal", journal]
        app.launch()
        let next = app.buttons["onboarding.next"].firstMatch
        let theme = app.buttons["appearance.toggle"].firstMatch
        XCTAssertTrue(next.waitForExistence(timeout: 10))
        if theme.label == "Switch to light mode" { theme.tap() }
        next.tap()
        let headline = app.descendants(matching: .any).matching(identifier: "onboarding.headline").firstMatch
        let secondPage = NSPredicate(format: "label == %@", "Build a stronger you in motion.")
        expectation(for: secondPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        XCTAssertEqual(next.label, "Finish introduction")
        let progress = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Introduction progress")).firstMatch
        XCTAssertEqual(progress.value as? String, "Page 2 of 2")

        // Pages change on release: swiping right returns to page one.
        app.swipeRight(velocity: .slow)
        let firstPage = NSPredicate(format: "label == %@", "Every body is a system in motion.")
        expectation(for: firstPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        app.swipeLeft(velocity: .slow)
        expectation(for: secondPage, evaluatedWith: headline)
        waitForExpectations(timeout: 5)
        next.tap()

        // Sign-up.
        let email = app.buttons["signup.email"]
        XCTAssertTrue(email.waitForExistence(timeout: 5))
        saveScreenshot(app, named: "signup-light")
        email.tap()
        let field = app.textFields["setup.email"]
        XCTAssertTrue(field.waitForExistence(timeout: 5))
        let proceed = app.buttons["setup.continue"]
        XCTAssertFalse(proceed.isEnabled)
        field.tap(); field.typeText("alex@example.com")
        XCTAssertTrue(proceed.isEnabled)
        proceed.tap()

        // About you: BMI appears once height and weight are in.
        let name = app.textFields["setup.name"]
        XCTAssertTrue(name.waitForExistence(timeout: 5))
        name.tap(); name.typeText("Alex")
        app.textFields["setup.height"].tap(); app.textFields["setup.height"].typeText("178")
        app.textFields["setup.weight"].tap(); app.textFields["setup.weight"].typeText("74")
        let bmi = app.descendants(matching: .any).matching(identifier: "setup.bmi").firstMatch
        XCTAssertTrue(bmi.waitForExistence(timeout: 5))
        XCTAssertEqual(bmi.label, "BMI 23.4, Healthy range")
        saveScreenshot(app, named: "setup-body-light")
        proceed.tap()

        // Diet and muscle ratings.
        let vegetarian = app.buttons["setup.diet.vegetarian"]
        XCTAssertTrue(vegetarian.waitForExistence(timeout: 5))
        XCTAssertFalse(proceed.isEnabled)
        vegetarian.tap()
        let chest = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Chest muscle mass")).firstMatch
        XCTAssertEqual(chest.value as? String, "5 out of 10")
        chest.swipeUp()
        saveScreenshot(app, named: "setup-details-light")
        proceed.tap()

        // Weekly split.
        let monday = app.buttons["setup.day.0"]
        XCTAssertTrue(monday.waitForExistence(timeout: 5))
        XCTAssertEqual(monday.label, "Monday: Push · Chest · Shoulders · Triceps")
        app.buttons["Bro split"].tap()
        XCTAssertEqual(monday.label, "Monday: Chest")
        saveScreenshot(app, named: "setup-schedule-light")
        proceed.tap()

        // Home, with the profile in Account.
        let account = app.buttons["home.account"]
        XCTAssertTrue(account.waitForExistence(timeout: 8))
        account.tap()
        XCTAssertTrue(app.buttons["profile.edit"].waitForExistence(timeout: 5))
        XCTAssertTrue(app.staticTexts["Signed up with Email · alex@example.com"].exists)
        saveScreenshot(app, named: "account-profile-light")
        app.buttons["account.replay"].tap()
        XCTAssertTrue(next.waitForExistence(timeout: 5))
        app.buttons["onboarding.skip"].firstMatch.tap()
        XCTAssertTrue(account.waitForExistence(timeout: 8), "Replaying the introduction returns to Home, not setup")

        app.terminate()
        app.launchArguments = ["-isolated-journal", journal]
        app.launch()
        XCTAssertTrue(account.waitForExistence(timeout: 10), "Setup is remembered after relaunch")
    }

    @MainActor
    func testHomeRotationNavigationScrubbingActionsAndAccount() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-skip-setup"]
        app.launch()
        if app.buttons["onboarding.skip"].firstMatch.waitForExistence(timeout: 2) {
            app.buttons["onboarding.skip"].firstMatch.tap()
        }
        let account = app.buttons["home.account"]
        XCTAssertTrue(account.waitForExistence(timeout: 10))
        let theme = app.buttons["appearance.toggle"].firstMatch
        if theme.label == "Switch to dark mode" { theme.tap() }
        saveScreenshot(app, named: "home-device-dark")

        let body = app.descendants(matching: .any).matching(identifier: "home.body").firstMatch
        let before = body.value as? String
        let beforeRender = body.screenshot().pngRepresentation
        let start = body.coordinate(withNormalizedOffset: CGVector(dx: 0.35, dy: 0.45))
        start.press(forDuration: 0.05, thenDragTo: body.coordinate(withNormalizedOffset: CGVector(dx: 0.60, dy: 0.45)))
        XCTAssertNotEqual(body.value as? String, before)
        XCTAssertNotEqual(body.screenshot().pngRepresentation, beforeRender, "Dragging must redraw the GPU model, not only update its accessibility angle")
        saveScreenshot(app, named: "home-body-rotated")
        body.doubleTap()

        let top = app.buttons["nav.home"].coordinate(withNormalizedOffset: CGVector(dx: 0.92, dy: 0.5))
        let bottom = app.buttons["nav.socials"].coordinate(withNormalizedOffset: CGVector(dx: 0.92, dy: 0.8))
        top.press(forDuration: 0.1, thenDragTo: bottom)
        XCTAssertTrue(app.staticTexts["section.title"].waitForExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts["section.title"].label, "Socials")
        for title in ["Timeline", "Dashboard", "Nutrition"] {
            app.buttons["nav.\(title.lowercased())"].tap()
            XCTAssertEqual(app.staticTexts["section.title"].label, title)
        }
        app.buttons["nav.home"].tap()
        for name in ["register", "schedule", "learn"] {
            app.buttons["home.\(name)"].tap()
            XCTAssertTrue(app.buttons["Done"].waitForExistence(timeout: 5))
            app.buttons["Done"].tap()
        }
        account.tap()
        XCTAssertTrue(app.textFields["profile.name"].waitForExistence(timeout: 5))
        app.buttons["Done"].tap()
        theme.tap()
        XCTAssertEqual(theme.label, "Switch to dark mode")
        saveScreenshot(app, named: "home-device-light")
    }

    @MainActor
    func testMuscleTapSearchLogPersistenceAndAccessiblePicker() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-skip-setup"]
        app.launch()
        if app.buttons["onboarding.skip"].firstMatch.waitForExistence(timeout: 2) {
            app.buttons["onboarding.skip"].firstMatch.tap()
        }
        let theme = app.buttons["appearance.toggle"].firstMatch
        if theme.label == "Switch to dark mode" { theme.tap() }
        let body = app.descendants(matching: .any).matching(identifier: "home.body").firstMatch
        XCTAssertTrue(body.waitForExistence(timeout: 5))
        body.doubleTap()
        body.coordinate(withNormalizedOffset: CGVector(dx: 0.40, dy: 0.28)).tap()
        let title = app.staticTexts["exercise.muscle"]
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        XCTAssertEqual(title.label, "Chest")
        saveScreenshot(app, named: "muscle-chest-dark")
        let search = app.textFields["exercise.search"]
        search.tap()
        search.typeText("bench")
        if app.buttons["Continue"].exists && app.staticTexts["Type English and Hindi"].exists {
            app.buttons["Continue"].tap()
        }
        XCTAssertTrue(app.buttons["exercise.bench-press"].waitForExistence(timeout: 3))
        app.buttons["exercise.bench-press"].tap()
        expectation(for: NSPredicate(format: "exists == false"), evaluatedWith: search)
        waitForExpectations(timeout: 5)
        expectation(for: NSPredicate(format: "exists == false"), evaluatedWith: app.keyboards.firstMatch)
        waitForExpectations(timeout: 5)
        saveScreenshot(app, named: "muscle-log-editor")
        app.buttons["exercise.save"].tap()
        XCTAssertTrue(app.staticTexts["exercise.saved"].waitForExistence(timeout: 5))
        saveScreenshot(app, named: "muscle-workout-saved")
        app.buttons["exercise.close"].tap()
        app.terminate()
        app.launch()
        app.buttons["home.register"].tap()
        XCTAssertTrue(app.staticTexts["Barbell bench press"].firstMatch.waitForExistence(timeout: 5))
        // Remove this test entry from the guest's local log after checking persistence.
        app.buttons["Remove Barbell bench press"].firstMatch.tap()
        app.buttons["Done"].tap()
        theme.tap()
        body.coordinate(withNormalizedOffset: CGVector(dx: 0.50, dy: 0.40)).tap()
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        XCTAssertEqual(title.label, "Abs")
        saveScreenshot(app, named: "muscle-abs-light")
        app.buttons["exercise.close"].tap()
        app.buttons["home.muscles"].tap()
        app.buttons["Hamstrings"].tap()
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        XCTAssertEqual(title.label, "Hamstrings")
        app.buttons["exercise.close"].tap()
        // Rotation still works after selecting, logging and dismissing a muscle.
        let before = body.value as? String
        body.coordinate(withNormalizedOffset: CGVector(dx: 0.3, dy: 0.45))
            .press(forDuration: 0.05, thenDragTo: body.coordinate(withNormalizedOffset: CGVector(dx: 0.55, dy: 0.45)))
        XCTAssertNotEqual(before, body.value as? String)
    }

    @MainActor
    func testRearMusclesAfterRotationAndLowerBodyCallout() throws {
        continueAfterFailure = false
        let app = XCUIApplication()
        app.launchArguments = ["-skip-setup"]
        app.launch()
        if app.buttons["onboarding.skip"].firstMatch.waitForExistence(timeout: 2) {
            app.buttons["onboarding.skip"].firstMatch.tap()
        }
        let theme = app.buttons["appearance.toggle"].firstMatch
        if theme.label == "Switch to dark mode" { theme.tap() }
        let body = app.descendants(matching: .any).matching(identifier: "home.body").firstMatch
        body.doubleTap()
        body.coordinate(withNormalizedOffset: CGVector(dx: 0.22, dy: 0.42))
            .press(forDuration: 0.1, thenDragTo: body.coordinate(withNormalizedOffset: CGVector(dx: 0.72, dy: 0.42)),
                   withVelocity: .slow, thenHoldForDuration: 0.5)
        let angle = Int((body.value as? String ?? "").components(separatedBy: " ").first ?? "") ?? 0
        XCTAssertLessThan(abs(abs(angle) - 180), 15)
        let title = app.staticTexts["exercise.muscle"]
        for (name, y) in [("Back", 0.31), ("Glutes", 0.51), ("Hamstrings", 0.63)] {
            body.coordinate(withNormalizedOffset: CGVector(dx: 0.60, dy: y)).tap()
            XCTAssertTrue(title.waitForExistence(timeout: 5))
            XCTAssertEqual(title.label, name)
            saveScreenshot(app, named: "muscle-\(name.lowercased())-dark")
            app.buttons["exercise.close"].tap()
        }
        body.doubleTap()
        body.coordinate(withNormalizedOffset: CGVector(dx: 0.40, dy: 0.62)).tap()
        XCTAssertTrue(title.waitForExistence(timeout: 5))
        XCTAssertEqual(title.label, "Quads")
        saveScreenshot(app, named: "muscle-quads-dark")
        app.buttons["exercise.close"].tap()
    }

    @MainActor
    private func saveScreenshot(_ app: XCUIApplication, named name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
