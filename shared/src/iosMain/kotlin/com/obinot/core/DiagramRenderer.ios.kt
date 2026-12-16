package com.obinot.core

internal actual suspend fun platformRenderMermaid(code: String, colors: DiagramColors): String =
    throw UnsupportedOperationException(
        "Mermaid rendering on iOS is wired in 5c-4 via the Rust XCFramework + UniFFI Swift bindings"
    )
