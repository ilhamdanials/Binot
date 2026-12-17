package com.obinot.app.platform

/** In-app UI language override is only implemented on Android (locale tags). */
expect val supportsInAppLanguage: Boolean

/** Fast (on-device realtime transcription) recording mode. */
expect val supportsFastRecordMode: Boolean

/** Live transcript while recording in Accurate mode. */
expect val supportsLiveTranscript: Boolean

/** Background recording service / notification. */
expect val supportsBackgroundRecording: Boolean

/** In-app custom file picker sheet (ObinotFilePickerSheet). */
expect val supportsCustomPickerSheet: Boolean

/** In-app APK update check/download/install flow. */
expect val supportsInAppUpdate: Boolean
