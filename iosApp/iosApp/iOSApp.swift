import SwiftUI

@main
struct iOSApp: App {
    var body: some Scene {
        WindowGroup {
            RootView()
                .ignoresSafeArea(.all, edges: .bottom) // Compose has own keyboard handler
        }
    }
}
