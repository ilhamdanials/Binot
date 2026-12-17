@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.obinot.core

import com.obinot.core.diagrams.ObinotDiagramTheme
import com.obinot.core.diagrams.obinot_free_string
import com.obinot.core.diagrams.obinot_render_mermaid
import kotlinx.cinterop.alloc
import kotlinx.cinterop.cstr
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString

/** Real iOS Mermaid renderer backed by the Rust crate via C ABI cinterop. */
internal fun renderMermaidNative(code: String, colors: DiagramColors): String = memScoped {
    val theme = alloc<ObinotDiagramTheme>()
    theme.background = colors.background.cstr.ptr
    theme.surface = colors.surface.cstr.ptr
    theme.text = colors.text.cstr.ptr
    theme.muted_text = colors.mutedText.cstr.ptr
    theme.border = colors.border.cstr.ptr
    theme.accent = colors.accent.cstr.ptr
    theme.font_family = colors.fontFamily.cstr.ptr
    theme.font_size = colors.fontSize
    theme.dark = colors.dark

    val resultPtr = obinot_render_mermaid(code.cstr.ptr, theme.ptr)
    val svg = if (resultPtr == null) {
        null
    } else {
        val text = resultPtr.toKString()
        obinot_free_string(resultPtr)
        text
    }
    svg ?: throw IllegalStateException("Mermaid render failed on iOS")
}
