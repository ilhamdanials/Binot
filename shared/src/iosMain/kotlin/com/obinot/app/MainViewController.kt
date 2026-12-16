package com.obinot.app

import androidx.compose.ui.window.ComposeUIViewController
import com.obinot.app.data.IosImageLoader
import com.obinot.app.ui.ObinotComposeApp

/** Entry point used by the SwiftUI host (`MainViewControllerKt.MainViewController()`). */
fun MainViewController() = ComposeUIViewController {
    IosImageLoader.install()
    ObinotComposeApp()
}
