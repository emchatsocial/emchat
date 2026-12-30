import BackgroundTasks
import Shared
import UIKit
import UserNotifications

/// Starts the app and passes on what the iPhone tells it. All screens are in the shared part.
@main
final class EMChatApp: UIResponder, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    private static let news = "social.emchat.news"
    private(set) var phone: IPhone!

    func application(_ application: UIApplication, didFinishLaunchingWithOptions options: [UIApplication.LaunchOptionsKey: Any]?) -> Bool {
        phone = IPhone(server: Bundle.main.object(forInfoDictionaryKey: "EMChatServer") as! String, safe: Keychain(), locks: CryptoLocks())
        UNUserNotificationCenter.current().delegate = self
        BGTaskScheduler.shared.register(forTaskWithIdentifier: Self.news, using: .main) { task in
            self.plan()
            task.expirationHandler = { task.setTaskCompleted(success: false) }
            self.phone.news { task.setTaskCompleted(success: true) }
        }
        return true
    }

    func application(_ application: UIApplication, configurationForConnecting session: UISceneSession, options: UIScene.ConnectionOptions) -> UISceneConfiguration {
        let scene = UISceneConfiguration(name: nil, sessionRole: session.role)
        scene.delegateClass = Screen.self
        return scene
    }

    /// Asks the iPhone to look for news in 15 minutes at the earliest. When it really happens is up to the iPhone.
    func plan() {
        let next = BGAppRefreshTaskRequest(identifier: Self.news)
        next.earliestBeginDate = Date(timeIntervalSinceNow: 15 * 60)
        try? BGTaskScheduler.shared.submit(next)
    }

    func userNotificationCenter(_ center: UNUserNotificationCenter, didReceive response: UNNotificationResponse) async {
        phone.tapped(id: response.notification.request.identifier)
    }
}

final class Screen: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?
    private var app: EMChatApp { UIApplication.shared.delegate as! EMChatApp }

    func scene(_ scene: UIScene, willConnectTo session: UISceneSession, options: UIScene.ConnectionOptions) {
        guard let scene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: scene)
        window.backgroundColor = UIColor(named: "Launch")
        window.rootViewController = app.phone.screen()
        window.makeKeyAndVisible()
        self.window = window
    }

    func sceneDidBecomeActive(_ scene: UIScene) { app.phone.opened() }

    func sceneDidEnterBackground(_ scene: UIScene) {
        app.phone.closed()
        app.plan()
    }
}
