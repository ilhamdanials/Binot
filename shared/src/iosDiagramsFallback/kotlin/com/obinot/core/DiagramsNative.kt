package com.obinot.core

/**
 * Fallback used when the Rust `obinot-diagrams` static libraries for iOS have
 * not been built (for example a simulator-only checkout without Cargo). The UI
 * shows the normal diagram error card instead of failing the build.
 */
internal fun renderMermaidNative(code: String, colors: DiagramColors): String =
    throw UnsupportedOperationException(
        "Mermaid rendering on iOS requires building rust/obinot-diagrams for aarch64-apple-ios and aarch64-apple-ios-sim"
    )
