import SwiftUI
import UIKit
import UserNotifications
import shared

final class PintarAppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        // Once PM provides GoogleService-Info.plist and FirebaseMessaging SPM is linked,
        // initialize FirebaseApp.configure() here and forward FCM registration tokens via
        // ComposeUIKt.onPushTokenUpdated(token:).
        return true
    }

    func application(
        _ application: UIApplication,
        continue userActivity: NSUserActivity,
        restorationHandler: @escaping ([UIUserActivityRestoring]?) -> Void
    ) -> Bool {
        guard userActivity.activityType == NSUserActivityTypeBrowsingWeb,
              let url = userActivity.webpageURL else {
            return false
        }
        ComposeUIKt.handleIncomingUrl(url: url.absoluteString)
        return true
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        ComposeUIKt.onPushReceived()
        completionHandler([.banner, .list, .sound])
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        didReceive response: UNNotificationResponse,
        withCompletionHandler completionHandler: @escaping () -> Void
    ) {
        let userInfo = response.notification.request.content.userInfo
        if let deepLinkPath = userInfo["deep_link_path"] as? String {
            ComposeUIKt.handleNotificationTap(
                notificationType: userInfo["type"] as? String,
                deepLinkPath: deepLinkPath,
                refType: userInfo["ref_type"] as? String,
                refId: userInfo["ref_id"] as? String,
                notificationId: userInfo["notification_id"] as? String
            )
        }
        completionHandler()
    }
}

@main
struct iOSApp: App {
    @UIApplicationDelegateAdaptor(PintarAppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            RootView()
                .ignoresSafeArea() // Compose handles the system bars and the keyboard itself
                .onOpenURL { url in
                    ComposeUIKt.handleIncomingUrl(url: url.absoluteString)
                }
                .onContinueUserActivity(NSUserActivityTypeBrowsingWeb) { activity in
                    if let url = activity.webpageURL {
                        ComposeUIKt.handleIncomingUrl(url: url.absoluteString)
                    }
                }
                .onReceive(NotificationCenter.default.publisher(for: UIApplication.willEnterForegroundNotification)) { _ in
                    ComposeUIKt.onAppForegrounded()
                }
        }
    }
}
