import XCTest

final class PersonalFlowTests: XCTestCase {
    @MainActor private func launch() -> XCUIApplication {
        let app = XCUIApplication()
        app.launchArguments = ["-isolated-journal", UUID().uuidString, "-skip-setup"]
        app.launch()
        if app.buttons["onboarding.skip"].firstMatch.waitForExistence(timeout: 2) { app.buttons["onboarding.skip"].firstMatch.tap() }
        XCTAssertTrue(app.buttons["home.account"].waitForExistence(timeout: 10))
        app.buttons["nav.home"].tap()
        return app
    }

    @MainActor func testMealReviewPersistenceAndTimeline() throws {
        continueAfterFailure = false
        let app = launch()
        app.buttons["nav.nutrition"].tap()
        XCTAssertTrue(app.staticTexts["section.title"].waitForExistence(timeout: 5))
        XCTAssertEqual(app.staticTexts["section.title"].label, "Nutrition")
        app.buttons["nutrition.add"].tap()
        let name = app.descendants(matching: .any).matching(identifier: "meal.name").firstMatch
        XCTAssertTrue(name.waitForExistence(timeout: 5)); name.tap(); name.typeText("Test lunch")
        if app.buttons["Continue"].exists && app.staticTexts["Type English and Hindi"].exists { app.buttons["Continue"].tap() }
        app.buttons.matching(identifier: "Done").allElementsBoundByIndex.last!.tap()
        app.swipeUp()
        let calories = app.textFields["meal.calories"]
        XCTAssertTrue(calories.waitForExistence(timeout: 5)); calories.tap(); calories.typeText("450")
        app.buttons.matching(identifier: "Done").allElementsBoundByIndex.last!.tap()
        capture(app, "meal-review")
        XCTAssertTrue(app.buttons["meal.save"].isEnabled)
        app.buttons["meal.save"].tap()
        XCTAssertTrue(app.staticTexts["Test lunch"].waitForExistence(timeout: 5))
        capture(app, "nutrition-device")
        app.terminate(); app.launch()
        app.buttons["nav.timeline"].tap()
        XCTAssertTrue(app.staticTexts["Test lunch"].waitForExistence(timeout: 5))
        app.staticTexts["Test lunch"].tap()
        XCTAssertTrue(app.buttons["meal.save"].waitForExistence(timeout: 5))
        app.swipeUp()
        app.buttons["meal.delete"].tap()
        XCTAssertTrue(app.buttons["meal.confirmDelete"].waitForExistence(timeout: 5))
        app.buttons["meal.confirmDelete"].firstMatch.tap()
        XCTAssertTrue(app.staticTexts["A fresh page."].waitForExistence(timeout: 5))
    }

    @MainActor func testPlannerLearnAndCompactNavigation() throws {
        continueAfterFailure = false
        let app = launch()
        app.buttons["home.schedule"].tap()
        app.buttons["planner.add"].tap()
        let field = app.textFields["plan.name"]
        XCTAssertTrue(field.waitForExistence(timeout: 5)); field.tap(); field.typeText("Test upper body")
        app.buttons["Chest"].firstMatch.tap()
        app.buttons["plan.save"].tap()
        XCTAssertTrue(app.staticTexts["Test upper body"].waitForExistence(timeout: 5))
        capture(app, "planner-device")
        app.buttons["Done"].tap()
        app.buttons["home.learn"].tap()
        app.searchFields.firstMatch.tap(); app.searchFields.firstMatch.typeText("bench")
        app.staticTexts["Barbell bench press"].firstMatch.tap()
        app.buttons["Log this movement"].tap()
        XCTAssertTrue(app.buttons["exercise.save"].waitForExistence(timeout: 5))
        app.buttons["exercise.save"].tap()
        XCTAssertTrue(app.staticTexts["exercise.saved"].waitForExistence(timeout: 5))
        app.buttons["exercise.close"].tap()
        app.buttons["Done"].tap()
        app.buttons["nav.dashboard"].tap()
        XCTAssertEqual(app.staticTexts["section.title"].label, "Dashboard")
        capture(app, "dashboard-device")
        let theme = app.buttons["appearance.toggle"].firstMatch
        theme.tap()
        capture(app, "dashboard-device-alternate")
        app.buttons["nav.socials"].tap()
        XCTAssertTrue(app.buttons["social.share"].waitForExistence(timeout: 5))
        capture(app, "socials-device")
        app.buttons["social.share"].tap()
        // The share sheet's structure changes between iOS releases ("Copy" is a button on
        // older versions and a cell on newer ones), so match the sheet or Copy by label.
        let shareSheet = app.otherElements["ActivityListView"]
        let copy = app.descendants(matching: .any).matching(NSPredicate(format: "label == %@", "Copy")).firstMatch
        XCTAssertTrue(shareSheet.waitForExistence(timeout: 5) || copy.waitForExistence(timeout: 2),
                      "Native share sheet is presented; nothing is sent automatically")
    }
    @MainActor func testHealthConnectionAndEmptyReadings() throws {
        continueAfterFailure = false
        let app = launch()
        app.buttons["nav.dashboard"].tap()
        let connect = app.buttons["health.connect"]
        for _ in 0..<4 where !connect.isHittable { app.swipeUp() }
        XCTAssertTrue(connect.isHittable)
        connect.tap()
        // "Turn On All" is a button on older iOS and a cell on newer releases; Allow stays
        // disabled until categories are on.
        let turnOnAll = app.buttons["Turn On All"].exists ? app.buttons["Turn On All"]
            : app.descendants(matching: .any)["UIA.Health.AuthSheet.AllCategoryButton"]
        if turnOnAll.waitForExistence(timeout: 6) { turnOnAll.tap() }
        let allow = app.buttons["Allow"]
        if allow.waitForExistence(timeout: 3) {
            if allow.isEnabled { allow.tap() } else if app.buttons["Don’t Allow"].exists { app.buttons["Don’t Allow"].tap() }
        }
        if app.buttons["Done"].exists { app.buttons["Done"].firstMatch.tap() }
        capture(app, "health-connection-device")
        XCTAssertTrue(connect.waitForExistence(timeout: 8))
        XCTAssertTrue(app.staticTexts["No shared reading"].firstMatch.waitForExistence(timeout: 8))
    }

    @MainActor private func capture(_ app: XCUIApplication, _ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot()); attachment.name = name; attachment.lifetime = .keepAlways; add(attachment)
    }
}
