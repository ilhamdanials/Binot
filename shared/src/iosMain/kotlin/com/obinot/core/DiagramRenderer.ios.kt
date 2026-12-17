package com.obinot.core

internal actual suspend fun platformRenderMermaid(code: String, colors: DiagramColors): String =
    renderMermaidNative(code, colors)
