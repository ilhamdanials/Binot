//! Native Mermaid → SVG rendering for Obinot.
//!
//! Pure Rust (via `mermaid-svg`) exposed through UniFFI so Android and iOS
//! share the exact same renderer without a WebView or JavaScript runtime.

use mermaid_svg::{Theme, render_with};
use std::panic::{AssertUnwindSafe, catch_unwind};

/// Theme colors supplied by the app. Hex strings like `#RRGGBB`.
#[derive(uniffi::Record, Clone, Debug)]
pub struct DiagramTheme {
    pub background: String,
    pub surface: String,
    pub text: String,
    pub muted_text: String,
    pub border: String,
    pub accent: String,
    pub font_family: String,
    pub font_size: f64,
    pub dark: bool,
}

impl Default for DiagramTheme {
    fn default() -> Self {
        Self {
            background: "#FFFFFF".to_string(),
            surface: "#F5F5F5".to_string(),
            text: "#111111".to_string(),
            muted_text: "#5F5F66".to_string(),
            border: "#C9C9CE".to_string(),
            accent: "#6C4DFF".to_string(),
            font_family: "sans-serif".to_string(),
            font_size: 14.0,
            dark: false,
        }
    }
}

#[derive(Debug, thiserror::Error, uniffi::Error)]
pub enum DiagramError {
    #[error("parse error: {message}")]
    Parse { message: String },
    #[error("render error: {message}")]
    Render { message: String },
    #[error("internal error: {message}")]
    Internal { message: String },
}

/// Render Mermaid source to a self-contained SVG string.
///
/// Returns [`DiagramError`] for empty input, parse/render failures or if the
/// renderer panics (the panic is caught so it never crosses the FFI boundary).
#[uniffi::export]
pub fn render_mermaid(code: String, theme: DiagramTheme) -> Result<String, DiagramError> {
    if code.trim().is_empty() {
        return Err(DiagramError::Parse {
            message: "diagram source is empty".to_string(),
        });
    }
    let mermaid_theme = to_mermaid_theme(&theme);
    let outcome = catch_unwind(AssertUnwindSafe(|| render_with(&code, &mermaid_theme)));
    match outcome {
        Ok(Ok(svg)) => Ok(svg),
        Ok(Err(err)) => Err(DiagramError::Render {
            message: err.to_string(),
        }),
        Err(_) => Err(DiagramError::Internal {
            message: "mermaid renderer panicked".to_string(),
        }),
    }
}

fn to_mermaid_theme(theme: &DiagramTheme) -> Theme {
    let base = if theme.dark {
        Theme::dark()
    } else {
        Theme::default_theme()
    };
    Theme {
        fg: theme.text.clone().into(),
        fg_muted: theme.muted_text.clone().into(),
        bg: theme.background.clone().into(),
        actor_fill: theme.surface.clone().into(),
        actor_stroke: theme.border.clone().into(),
        actor_text_color: Some(theme.text.clone().into()),
        lifeline: theme.border.clone().into(),
        arrow_stroke: theme.accent.clone().into(),
        signal_text_color: Some(theme.text.clone().into()),
        note_fill: theme.surface.clone().into(),
        note_stroke: theme.border.clone().into(),
        activation_fill: theme.accent.clone().into(),
        activation_stroke: theme.accent.clone().into(),
        frame_label_fill: theme.surface.clone().into(),
        title_color: Some(theme.text.clone().into()),
        flow_node_fill: theme.surface.clone().into(),
        flow_node_stroke: theme.border.clone().into(),
        flow_edge_stroke: theme.accent.clone().into(),
        flow_label_bg: theme.background.clone().into(),
        flow_cluster_fill: theme.background.clone().into(),
        flow_cluster_stroke: theme.border.clone().into(),
        font_family: theme.font_family.clone().into(),
        font_size: theme.font_size,
        ..base
    }
}

uniffi::setup_scaffolding!();

#[cfg(test)]
mod tests {
    use super::*;

    fn light() -> DiagramTheme {
        DiagramTheme::default()
    }

    fn dark() -> DiagramTheme {
        DiagramTheme {
            dark: true,
            ..DiagramTheme::default()
        }
    }

    #[test]
    fn renders_flowchart_to_svg() {
        let svg = render_mermaid(
            "graph TD\n    A[Start] --> B{Decision}\n    B -->|Yes| C[Execute]\n    B -->|No| D[End]"
                .to_string(),
            light(),
        )
        .expect("flowchart should render");
        assert!(svg.trim_start().starts_with("<svg"), "svg must start with <svg");
        assert!(svg.contains("</svg>"));
    }

    #[test]
    fn renders_sequence_diagram_dark_theme() {
        let svg = render_mermaid(
            "sequenceDiagram\n    Alice->>Bob: Hello\n    Bob-->>Alice: Hi".to_string(),
            dark(),
        )
        .expect("sequence diagram should render");
        assert!(svg.contains("<svg"));
        assert!(svg.contains("Alice"));
    }

    #[test]
    fn renders_pie_and_class_diagrams() {
        let pie = render_mermaid("pie\n    \"A\" : 1\n    \"B\" : 2".to_string(), light());
        assert!(pie.is_ok());
        let class_diagram = render_mermaid(
            "classDiagram\n    class Animal\n    Animal <|-- Dog".to_string(),
            light(),
        );
        assert!(class_diagram.is_ok());
    }

    #[test]
    fn empty_input_returns_parse_error() {
        let result = render_mermaid("   \n".to_string(), light());
        assert!(matches!(result, Err(DiagramError::Parse { .. })));
    }

    #[test]
    fn invalid_diagram_returns_error_without_panicking() {
        let result = render_mermaid(
            "flowchart TD\n    A --> ".to_string(),
            light(),
        );
        assert!(result.is_err());
    }
}
