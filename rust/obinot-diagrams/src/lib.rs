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
    #[error("parse error: {detail}")]
    Parse { detail: String },
    #[error("render error: {detail}")]
    Render { detail: String },
    #[error("internal error: {detail}")]
    Internal { detail: String },
}

/// Render Mermaid source to a self-contained SVG string.
///
/// Returns [`DiagramError`] for empty input, parse/render failures or if the
/// renderer panics (the panic is caught so it never crosses the FFI boundary).
#[uniffi::export]
pub fn render_mermaid(code: String, theme: DiagramTheme) -> Result<String, DiagramError> {
    if code.trim().is_empty() {
        return Err(DiagramError::Parse {
            detail: "diagram source is empty".to_string(),
        });
    }
    let mermaid_theme = to_mermaid_theme(&theme);
    let outcome = catch_unwind(AssertUnwindSafe(|| render_with(&code, &mermaid_theme)));
    match outcome {
        Ok(Ok(svg)) => Ok(normalize_svg_dimensions(svg)),
        Ok(Err(err)) => Err(DiagramError::Render {
            detail: err.to_string(),
        }),
        Err(_) => Err(DiagramError::Internal {
            detail: "mermaid renderer panicked".to_string(),
        }),
    }
}

/// Mermaid emite `<svg width="100%" viewBox="0 0 W H">` sin `height`.
/// AndroidSVG (el decoder que usa Coil) necesita dimensiones numéricas en la
/// raíz para poder crear el bitmap; con porcentajes falla y la imagen queda
/// vacía. Aquí fijamos `width`/`height` a partir del `viewBox`.
fn normalize_svg_dimensions(svg: String) -> String {
    let Some(tag_start) = svg.find("<svg") else {
        return svg;
    };
    let Some(tag_rel_end) = svg[tag_start..].find('>') else {
        return svg;
    };
    let tag_end = tag_start + tag_rel_end;
    let original_tag = &svg[tag_start..=tag_end];

    let Some(view_box) = extract_svg_attr(original_tag, "viewBox") else {
        return svg;
    };
    let parts: Vec<&str> = view_box.split_whitespace().collect();
    if parts.len() != 4 {
        return svg;
    }
    let (Ok(width), Ok(height)) = (parts[2].parse::<f64>(), parts[3].parse::<f64>()) else {
        return svg;
    };
    if !(width.is_finite() && height.is_finite() && width > 0.0 && height > 0.0) {
        return svg;
    }

    let mut new_tag = original_tag.to_string();
    new_tag = remove_svg_attr(&new_tag, "width");
    new_tag = remove_svg_attr(&new_tag, "height");
    if extract_svg_attr(&new_tag, "style").is_some_and(|style| style.contains("max-width")) {
        new_tag = remove_svg_attr(&new_tag, "style");
    }

    let Some(close_idx) = new_tag.rfind('>') else {
        return svg;
    };
    let insert_pos = if new_tag[..close_idx].ends_with('/') {
        close_idx - 1
    } else {
        close_idx
    };
    let attrs = format!(
        " width=\"{}\" height=\"{}\"",
        format_svg_number(width),
        format_svg_number(height)
    );
    new_tag.insert_str(insert_pos, &attrs);

    let mut result = String::with_capacity(svg.len() + attrs.len());
    result.push_str(&svg[..tag_start]);
    result.push_str(&new_tag);
    result.push_str(&svg[tag_end + 1..]);
    result
}

fn find_svg_attr_start(tag: &str, name: &str) -> Option<usize> {
    let needle = format!("{}=\"", name);
    let mut from = 0;
    while let Some(rel) = tag[from..].find(&needle) {
        let idx = from + rel;
        let boundary_ok = idx == 0
            || tag[..idx]
                .chars()
                .next_back()
                .is_some_and(|c| c.is_whitespace() || c == '<');
        if boundary_ok {
            return Some(idx);
        }
        from = idx + needle.len();
    }
    None
}

fn extract_svg_attr(tag: &str, name: &str) -> Option<String> {
    let start = find_svg_attr_start(tag, name)?;
    let value_start = start + name.len() + 2;
    let rest = &tag[value_start..];
    let end = rest.find('"')?;
    Some(rest[..end].to_string())
}

fn remove_svg_attr(tag: &str, name: &str) -> String {
    let Some(start) = find_svg_attr_start(tag, name) else {
        return tag.to_string();
    };
    let value_start = start + name.len() + 2;
    let Some(end_rel) = tag[value_start..].find('"') else {
        return tag.to_string();
    };
    let end = value_start + end_rel + 1;
    let remove_start = if start > 0 && tag.as_bytes()[start - 1] == b' ' {
        start - 1
    } else {
        start
    };
    let mut out = String::with_capacity(tag.len());
    out.push_str(&tag[..remove_start]);
    out.push_str(&tag[end..]);
    out
}

fn format_svg_number(value: f64) -> String {
    let rounded = (value * 100.0).round() / 100.0;
    if (rounded - rounded.round()).abs() < 1e-9 {
        format!("{}", rounded.round() as i64)
    } else {
        format!("{:.2}", rounded)
            .trim_end_matches('0')
            .trim_end_matches('.')
            .to_string()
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
        assert!(
            svg.trim_start().starts_with("<svg"),
            "svg must start with <svg"
        );
        assert!(svg.contains("</svg>"));
        assert!(
            !svg.contains("width=\"100%\""),
            "svg must have numeric width"
        );
        assert!(svg.contains("width=\""), "svg must have width");
        assert!(svg.contains("height=\""), "svg must have height");
    }

    #[test]
    fn normalizes_percentage_svg_dimensions_from_viewbox() {
        let svg = r#"<svg width="100%" viewBox="0 0 236.5 370" style="max-width: 236.5px;"><rect/></svg>"#;
        let normalized = normalize_svg_dimensions(svg.to_string());
        assert!(normalized.contains("width=\"236.5\""));
        assert!(normalized.contains("height=\"370\""));
        assert!(!normalized.contains("width=\"100%\""));
        assert!(!normalized.contains("max-width"));
        assert!(normalized.contains("viewBox=\"0 0 236.5 370\""));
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
        let result = render_mermaid("flowchart TD\n    A --> ".to_string(), light());
        assert!(result.is_err());
    }
}
