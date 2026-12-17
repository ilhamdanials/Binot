package com.obinot.app

import androidx.compose.ui.window.ComposeUIViewController
import com.obinot.app.data.IosImageLoader
import com.obinot.app.ui.IosComposeApp

/** Entry point used by the SwiftUI host (`MainViewControllerKt.MainViewController(onOpenSettings:)`). */
fun MainViewController(onOpenSettings: () -> Unit) = ComposeUIViewController {
    IosImageLoader.install()
    IosComposeApp(onOpenSettings = onOpenSettings)
}
