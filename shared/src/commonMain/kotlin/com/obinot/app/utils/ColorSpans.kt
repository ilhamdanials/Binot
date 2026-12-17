package com.obinot.app.utils

/**
 * Deprecated and unused.
 *
 * Text colors are no longer injected into the AI prompt nor parsed out of the
 * generated Markdown. Markdown styling (headings, blockquotes, inline code,
 * code blocks, links, bold/emphasis) now derives directly from
 * [androidx.compose.material3.MaterialTheme.colorScheme], so it follows the
 * app theme and wallpaper Dynamic Color automatically.
 *
 * The `NoteEntity.colorSpans` column and the `.binot` / `.obinotbak` fields are
 * intentionally kept for database and backup backward compatibility.
 */
@Deprecated("Color spans are no longer used; style Markdown from MaterialTheme.colorScheme instead.")
@Suppress("DEPRECATION")
object ColorSpans
