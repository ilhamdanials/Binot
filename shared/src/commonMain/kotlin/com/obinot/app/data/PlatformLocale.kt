package com.obinot.app.data

/**
 * ISO language code of the device's current locale (e.g. "es", "en").
 * Used by SettingsRepository (AI language resolution) and NoteImagesRepository
 * (Wikipedia language selection) now that both live in commonMain.
 */
internal expect fun platformDefaultLanguage(): String
