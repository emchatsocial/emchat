import XCTest

/// Uses the app like a member would, on a simulated iPhone and against the test server, and keeps a picture of every screen.
final class Tour: XCTestCase {
    private var app: XCUIApplication!

    override func setUp() { continueAfterFailure = false }

    /// "installed NO" makes the app start as if it had just been installed.
    private func start(_ language: String = "en", keep: Bool = false) {
        app = XCUIApplication()
        app.launchArguments = ["-AppleLanguages", "(\(language))"] + (keep ? [] : ["-installed", "NO"])
        app.launch()
    }

    private func find(_ text: String) -> XCUIElement {
        let all = app.descendants(matching: .any)
        let exact = all.matching(NSPredicate(format: "label == %@ OR placeholderValue == %@", text, text)).firstMatch
        return exact.exists ? exact : all.matching(NSPredicate(format: "label BEGINSWITH %@", text)).firstMatch
    }

    @discardableResult
    private func see(_ text: String, _ wait: TimeInterval = 30) -> XCUIElement {
        let end = Date(timeIntervalSinceNow: wait)
        while true {
            let found = find(text)
            if found.exists { return found }
            if Date() > end {
                shot("failed")
                XCTFail("“\(text)” didn't appear. On screen: \(app.debugDescription)")
                return found
            }
            Thread.sleep(forTimeInterval: 0.3)
        }
    }

    private func tap(_ text: String) {
        see(text)
        Thread.sleep(forTimeInterval: 0.6) // screens slide in
        find(text).coordinate(withNormalizedOffset: CGVector(dx: 0.5, dy: 0.5)).tap()
        Thread.sleep(forTimeInterval: 0.6)
    }

    private func shot(_ name: String) {
        let picture = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        picture.name = name
        picture.lifetime = .keepAlways
        add(picture)
    }

    private func type(_ text: String) {
        let keyboard = app.keyboards.firstMatch
        XCTAssertTrue(keyboard.waitForExistence(timeout: 10), "no keyboard")
        Thread.sleep(forTimeInterval: 0.5)
        XCTAssertLessThan(keyboard.frame.minY, app.frame.maxY - 100, "the keyboard is off the screen")
        closeKeyboardTip()
        app.typeText(text)
        Thread.sleep(forTimeInterval: 0.4)
        closeKeyboardTip()
    }

    /// The first keyboard on a new iPhone shows a tip, and its button is called "Continue" like ours.
    private func closeKeyboardTip() {
        let tip = app.staticTexts.matching(NSPredicate(format: "label BEGINSWITH %@", "Speed up your typing")).firstMatch
        guard tip.exists else { return }
        let top = tip.frame.minY
        let buttons = app.buttons.matching(NSPredicate(format: "label == %@", "Continue")).allElementsBoundByIndex
        buttons.first { $0.frame.minY > top }?.tap()
        Thread.sleep(forTimeInterval: 1)
    }

    /// The test server hands out the last code it "sent".
    private func code() throws -> String {
        try String(contentsOf: URL(string: "http://127.0.0.1:8131/_code")!, encoding: .utf8)
    }

    private func signIn(_ email: String, new: Bool = false) throws {
        tap(new ? "Create account" : "Sign in")
        see("Email address")
        type(email)
        shot(new ? "new-2-email" : "2-email")
        tap("Continue")
        see("Check your email")
        type(try code())
    }

    private func allowNews() {
        let allow = XCUIApplication(bundleIdentifier: "com.apple.springboard").buttons["Allow"]
        if allow.waitForExistence(timeout: 6) { allow.tap() }
    }

    /// The iPhone's own gesture for going back
    private func swipeBack() {
        let from = app.coordinate(withNormalizedOffset: CGVector(dx: 0.005, dy: 0.5))
        from.press(forDuration: 0.05, thenDragTo: app.coordinate(withNormalizedOffset: CGVector(dx: 0.9, dy: 0.5)))
        Thread.sleep(forTimeInterval: 1)
    }

    func test1Member() throws {
        start()
        see("The social media network built for privacy.")
        Thread.sleep(forTimeInterval: 2.5)
        shot("1-welcome")
        try signIn("egzon@example.test")
        see("Ana Dimitrova")
        allowNews()
        Thread.sleep(forTimeInterval: 2)
        shot("3-home")

        for (name, there) in [("Search", "Search"), ("Notifications", "Mira Koleva"), ("Profile", "@egzon"), ("Home", "Ana Dimitrova"), ("Chats", "Friday dinner")] {
            tap(name)
            see(there)
            Thread.sleep(forTimeInterval: 1.5)
            shot("9-\(name.lowercased())")
        }
    }

    /// Goes on as the member from the first test, who is still signed in.
    func test2Chats() throws {
        start(keep: true)
        see("Ana Dimitrova")

        // Chats written on another device open with the PIN from there
        tap("Chats")
        see("Friday dinner")
        tap("Unlock your encrypted chats")
        see("Enter the PIN you set on the website")
        tap("At least 6 characters")
        type("246810")
        shot("4-pin")
        tap("Unlock")
        see("Your chats are end-to-end encrypted")
        shot("5-unlocked")
        swipeBack()
        see("Friday dinner")
        shot("6-chats")
        tap("Ana Dimitrova")
        see("See you there at 10")
        see("Save me some of that lemon cake")
        Thread.sleep(forTimeInterval: 1)
        shot("7-chat")
        tap("Message")
        type("Hello from the iPhone")
        tap("Send")
        see("Hello from the iPhone")
        see("Sent")
        shot("8-sent")
        tap("Back")

        // Still signed in after closing the app, and the new message is still readable
        app.terminate()
        start(keep: true)
        see("Ana Dimitrova")
        tap("Chats")
        see("Friday dinner")
        tap("Ana Dimitrova")
        see("Hello from the iPhone")
    }

    /// The list of devices, and what a lost iPhone shows once its owner signed it out somewhere else.
    func test2Devices() throws {
        start(keep: true)
        see("Ana Dimitrova")
        tap("Profile")
        tap("Settings")
        see("Privacy and safety")
        shot("settings")
        tap("Devices")
        see("This device")
        see("EMChat app on Samsung")
        Thread.sleep(forTimeInterval: 1)
        shot("devices")
        tap("Sign out")
        see("No other devices are listed.")

        XCTAssertEqual(try String(contentsOf: URL(string: "http://127.0.0.1:8131/_lost")!, encoding: .utf8), "signed out")
        see("Create account", 40)
        shot("devices-lost")
        app.terminate()
        start(keep: true)
        see("Create account")
    }

    func test3NewMember() throws {
        start()
        try signIn("newcomer@example.test", new: true)
        see("Create your profile")
        tap("Your name")
        type("New Member")
        shot("new-3-profile")
        app.swipeUp()
        tap("Create account")
        see("Protect your messages")
        tap("At least 6 characters")
        type("nova-482915\n") // the return key leads to the second field
        shot("new-4-pin")
        type("nova-482915")
        app.swipeUp()
        tap("Finish")
        see("Welcome to EMChat")
        allowNews()
        shot("new-5-home")
    }

    func test4Languages() {
        for (language, words) in [("de", "Konto erstellen"), ("sq", "Krijo llogari"), ("mk", "Создај сметка")] {
            start(language)
            see(words)
            Thread.sleep(forTimeInterval: 2)
            shot("language-\(language)")
            app.terminate()
        }
    }
}
