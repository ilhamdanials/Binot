package com.obinot.app.platform

// iOS follows the system language via NSBundle; runtime locale override is not wired.
actual val supportsInAppLanguage: Boolean = false
// No on-device speech recognizer is wired; recording always uses Accurate/AI mode.
actual val supportsFastRecordMode: Boolean = false
actual val supportsLiveTranscript: Boolean = false
// No foreground service/notification; keep the option hidden until properly supported.
actual val supportsBackgroundRecording: Boolean = false
// iOS always uses the native UIDocumentPickerViewController.
actual val supportsCustomPickerSheet: Boolean = false
// iOS updates are distributed as an unsigned IPA from GitHub Releases.
actual val supportsInAppUpdate: Boolean = false
