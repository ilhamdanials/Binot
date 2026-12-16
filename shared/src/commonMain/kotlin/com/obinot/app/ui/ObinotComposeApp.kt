package com.obinot.app.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.obinot.core.sharedCoreVersion

/**
 * Root Compose Multiplatform entry point shared by every platform.
 *
 * Placeholder for phase 5c-1 (verifies that Compose Multiplatform builds and
 * runs on iOS). The core screens (note list + editor/viewer) move here in the
 * next step of Phase 5c; Android keeps its own MainActivity/UI meanwhile.
 */
@Composable
fun ObinotComposeApp() {
    MaterialTheme {
        Surface(modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Obinot — shared core ${sharedCoreVersion()}")
            }
        }
    }
}
