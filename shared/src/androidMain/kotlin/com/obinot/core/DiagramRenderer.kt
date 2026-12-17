package com.obinot.core

import com.obinot.core.diagrams.DiagramTheme
import com.obinot.core.diagrams.renderMermaid

internal actual suspend fun platformRenderMermaid(code: String, colors: DiagramColors): String =
    renderMermaid(
        code,
        DiagramTheme(
            background = colors.background,
            surface = colors.surface,
            text = colors.text,
            mutedText = colors.mutedText,
            border = colors.border,
            accent = colors.accent,
            fontFamily = colors.fontFamily,
            fontSize = colors.fontSize,
            dark = colors.dark
        )
    )
