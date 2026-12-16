package com.obinot.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Root Compose Multiplatform entry point shared by every platform.
 *
 * Placeholder for phase 5c-2 while the core screens (History/Result) move to
 * commonMain. Android keeps its own MainActivity/UI meanwhile; SwiftUI hosts
 * the rest of the iOS UI natively (5c-3).
 */
@Composable
fun ObinotComposeApp() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Obinot")
            }
        }
    }
}
