//! Native Mermaid → SVG rendering for Obinot.
//!
//! Pure Rust (via `mermaid-svg`) exposed through UniFFI so Android and iOS
//! share the exact same renderer without a WebView or JavaScript runtime.

use mermaid_svg::{Theme, render_with};
use std::ffi::{CStr, CString};
use std::os::raw::c_char;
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
        Ok(Ok(svg)) => Ok(android_svg_compatible_markers(normalize_svg_dimensions(
            svg,
        ))),
        Ok(Err(err)) => Err(DiagramError::Render {
            detail: err.to_string(),
        }),
        Err(_) => Err(DiagramError::Internal {
            detail: "mermaid renderer panicked".to_string(),
        }),
    }
}

/// C ABI mirror of [`DiagramTheme`] for Kotlin/Native cinterop (iOS).
#[repr(C)]
pub struct ObinotDiagramTheme {
    pub background: *const c_char,
    pub surface: *const c_char,
    pub text: *const c_char,
    pub muted_text: *const c_char,
    pub border: *const c_char,
    pub accent: *const c_char,
    pub font_family: *const c_char,
    pub font_size: f64,
    pub dark: bool,
}

/// Flattens SVG `<text>` into vector `<path>` outlines using a bundled font.
///
/// Coil 3's SVG decoder on iOS is backed by Skia's SVG DOM, which does not
/// render `<text>` elements (no font manager is wired up), so diagram labels
/// disappear. Converting glyphs to paths keeps the SVG fully vector and
/// self-contained for zooming and works identically on Skia without fonts.
#[cfg(feature = "text-paths")]
fn flatten_text_to_paths(svg: &str) -> Result<String, String> {
    const FONT_DATA: &[u8] = include_bytes!("../assets/DejaVuSans.ttf");
    const FONT_FAMILY: &str = "DejaVu Sans";

    // mermaid-svg sets font-family="sans-serif" on the root <svg>; map known
    // generic/Apple families to the embedded font.
    let normalized = svg
        .replace(
            "font-family=\"sans-serif\"",
            &format!("font-family=\"{FONT_FAMILY}\""),
        )
        .replace(
            "font-family=\"Helvetica\"",
            &format!("font-family=\"{FONT_FAMILY}\""),
        );
    let mut options = usvg::Options::default();
    options.font_family = FONT_FAMILY.to_string();
    options.font_size = 14.0;

    let mut fontdb = usvg::fontdb::Database::new();
    fontdb.load_font_data(FONT_DATA.to_vec());
    fontdb.set_sans_serif_family(FONT_FAMILY);
    fontdb.set_serif_family(FONT_FAMILY);
    fontdb.set_monospace_family(FONT_FAMILY);
    let font_resolver = usvg::FontdbResolver::new(move || fontdb.clone());
    let resolvers = usvg::Resolvers {
        font: &font_resolver,
        ..usvg::Resolvers::default()
    };

    let tree = usvg::Tree::from_data(normalized.as_bytes(), &options, &resolvers)
        .map_err(|err| err.to_string())?;
    let write_options = usvg::WriteOptions {
        preserve_text: false,
        ..usvg::WriteOptions::default()
    };
    Ok(tree.to_string(&write_options))
}

unsafe fn c_string_or(ptr: *const c_char, fallback: &str) -> String {
    if ptr.is_null() {
        return fallback.to_string();
    }
    match unsafe { CStr::from_ptr(ptr) }.to_str() {
        Ok(value) if !value.is_empty() => value.to_string(),
        _ => fallback.to_string(),
    }
}

/// Renders a Mermaid diagram and returns a newly allocated UTF-8 SVG string,
/// or NULL on error. Free the result with [`obinot_free_string`].
#[unsafe(no_mangle)]
pub extern "C" fn obinot_render_mermaid(
    code: *const c_char,
    theme: *const ObinotDiagramTheme,
) -> *mut c_char {
    let rendered = catch_unwind(AssertUnwindSafe(|| -> Option<String> {
        if code.is_null() {
            return None;
        }
        let code_str = unsafe { CStr::from_ptr(code) }.to_str().ok()?.to_string();
        let defaults = DiagramTheme::default();
        let theme_value = if theme.is_null() {
            defaults
        } else {
            let raw = unsafe { &*theme };
            DiagramTheme {
                background: unsafe { c_string_or(raw.background, &defaults.background) },
                surface: unsafe { c_string_or(raw.surface, &defaults.surface) },
                text: unsafe { c_string_or(raw.text, &defaults.text) },
                muted_text: unsafe { c_string_or(raw.muted_text, &defaults.muted_text) },
                border: unsafe { c_string_or(raw.border, &defaults.border) },
                accent: unsafe { c_string_or(raw.accent, &defaults.accent) },
                font_family: unsafe { c_string_or(raw.font_family, &defaults.font_family) },
                font_size: if raw.font_size.is_finite() && raw.font_size > 0.0 {
                    raw.font_size
                } else {
                    defaults.font_size
                },
                dark: raw.dark,
            }
        };
        let svg = render_mermaid(code_str, theme_value).ok()?;
        #[cfg(feature = "text-paths")]
        let svg = flatten_text_to_paths(&svg).unwrap_or(svg);
        Some(svg)
    }));

    let svg = match rendered {
        Ok(Some(svg)) => svg,
        _ => return std::ptr::null_mut(),
    };
    match CString::new(svg) {
        Ok(value) => value.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

/// Frees a string previously returned by [`obinot_render_mermaid`].
#[unsafe(no_mangle)]
pub extern "C" fn obinot_free_string(ptr: *mut c_char) {
    if ptr.is_null() {
        return;
    }
    unsafe {
        let _ = CString::from_raw(ptr);
    }
}

/// AndroidSVG 1.4 (the SVG decoder used by Coil on Android) does not understand
/// `orient="auto-start-reverse"` on `<marker>` and throws
/// `SVGParseException: Invalid float value`. `mermaid-svg` uses
/// `auto-start-reverse` so one marker id can serve both `marker-start` and
/// `marker-end`. Rewrite each such marker into two `orient="auto"` markers:
/// the original one (used by `marker-end`) and a horizontally mirrored copy
/// with id `<id>-start` (used by `marker-start`), which renders the same.
fn android_svg_compatible_markers(svg: String) -> String {
    const AUTO_REV: &str = "orient=\"auto-start-reverse\"";
    const MARKER_OPEN: &str = "<marker";
    const MARKER_CLOSE: &str = "</marker>";
    if !svg.contains(AUTO_REV) {
        return svg;
    }

    let mut out = String::with_capacity(svg.len() + 512);
    let mut start_refs: Vec<(String, String)> = Vec::new();
    let mut pos = 0usize;
    while let Some(rel) = svg[pos..].find(MARKER_OPEN) {
        let tag_start = pos + rel;
        let after_name = tag_start + MARKER_OPEN.len();
        // Ignore tags that merely start with "<marker" (e.g. "<markers>").
        let next = svg[after_name..].chars().next();
        if !matches!(next, Some(c) if c.is_whitespace() || c == '>') {
            out.push_str(&svg[pos..after_name]);
            pos = after_name;
            continue;
        }
        let Some(rel_open_end) = svg[after_name..].find('>') else {
            break;
        };
        let open_end = after_name + rel_open_end + 1;
        let open_tag = &svg[tag_start..open_end];
        if !open_tag.contains(AUTO_REV) {
            out.push_str(&svg[pos..open_end]);
            pos = open_end;
            continue;
        }
        let Some(rel_body_end) = svg[open_end..].find(MARKER_CLOSE) else {
            break;
        };
        let body_end = open_end + rel_body_end;
        let marker_end = body_end + MARKER_CLOSE.len();
        let body = &svg[open_end..body_end];

        out.push_str(&svg[pos..tag_start]);
        let fixed_open = open_tag.replace(AUTO_REV, "orient=\"auto\"");
        out.push_str(&fixed_open);
        out.push_str(body);
        out.push_str(MARKER_CLOSE);

        if let Some(id) = extract_svg_attr(open_tag, "id") {
            if !id.is_empty() {
                let start_ref = format!("marker-start=\"url(#{id})\"");
                if svg.contains(&start_ref) {
                    let width = extract_svg_attr(open_tag, "viewBox")
                        .and_then(|vb| vb.split_whitespace().nth(2)?.parse::<f64>().ok());
                    if let Some(width) = width {
                        let start_id = format!("{id}-start");
                        let mirrored_open =
                            mirror_marker_open_tag(&fixed_open, open_tag, &id, &start_id, width);
                        out.push_str(&mirrored_open);
                        out.push_str(&format!(
                            "<g transform=\"translate({},0) scale(-1,1)\">{body}</g>",
                            format_svg_number(width)
                        ));
                        out.push_str(MARKER_CLOSE);
                        start_refs.push((start_ref, format!("marker-start=\"url(#{start_id})\"")));
                    }
                }
            }
        }
        pos = marker_end;
    }
    out.push_str(&svg[pos..]);

    let mut result = out;
    for (old_ref, new_ref) in start_refs {
        result = result.replace(&old_ref, &new_ref);
    }
    result
}

/// Build the `marker-start` twin of a marker: same definition, new id,
/// original `orient="auto"` tag, and `refX` mirrored across the viewBox width
/// (the marker body itself is mirrored by the caller with a transform).
fn mirror_marker_open_tag(
    fixed_open: &str,
    original_open: &str,
    id: &str,
    start_id: &str,
    view_box_width: f64,
) -> String {
    let mut tag = fixed_open.replacen(&format!("id=\"{id}\""), &format!("id=\"{start_id}\""), 1);
    match extract_svg_attr(original_open, "refX") {
        Some(raw) => {
            if let Ok(ref_x) = raw.parse::<f64>() {
                let mirrored = format_svg_number(view_box_width - ref_x);
                tag = tag.replacen(
                    &format!("refX=\"{raw}\""),
                    &format!("refX=\"{mirrored}\""),
                    1,
                );
            }
        }
        None => {
            if let Some(close_idx) = tag.rfind('>') {
                let ref_x = format_svg_number(view_box_width);
                tag.insert_str(close_idx, &format!(" refX=\"{ref_x}\""));
            }
        }
    }
    tag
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

    #[test]
    fn rewrites_auto_start_reverse_markers_for_android_svg() {
        let svg = render_mermaid(
            "graph TD\n    A[Start] --> B{Decision}\n    B -->|Yes| C[Execute]\n    B -->|No| D[End]"
                .to_string(),
            light(),
        )
        .expect("flowchart should render");
        assert!(
            !svg.contains("auto-start-reverse"),
            "AndroidSVG cannot parse auto-start-reverse"
        );
        assert!(svg.contains("orient=\"auto\""));
        // Edges only reference the marker from `marker-end`: no mirrored copy.
        assert!(!svg.contains("arrow-filled-start"));
    }

    #[test]
    fn emits_mirrored_marker_copy_for_marker_start() {
        let svg = render_mermaid("flowchart LR\n    A <--> B".to_string(), light())
            .expect("bidirectional flowchart should render");
        assert!(!svg.contains("auto-start-reverse"));
        assert!(svg.contains("marker-start=\"url(#arrow-filled-start)\""));
        assert!(svg.contains("marker-end=\"url(#arrow-filled)\""));
        assert!(
            svg.contains("id=\"arrow-filled-start\" viewBox=\"0 0 10 10\" refX=\"0\""),
            "refX must be mirrored across the viewBox width"
        );
        assert!(svg.contains("transform=\"translate(10,0) scale(-1,1)\""));
    }

    #[test]
    fn c_abi_renders_and_frees() {
        let code = std::ffi::CString::new("graph TD\n    A --> B").unwrap();
        let ptr = obinot_render_mermaid(code.as_ptr(), std::ptr::null());
        assert!(!ptr.is_null(), "C ABI should return an SVG pointer");
        let svg = unsafe { std::ffi::CStr::from_ptr(ptr) }
            .to_str()
            .unwrap()
            .to_string();
        assert!(svg.trim_start().starts_with("<svg"));
        obinot_free_string(ptr);
        assert!(obinot_render_mermaid(std::ptr::null(), std::ptr::null()).is_null());
    }

    #[test]
    fn sequence_diagram_has_no_auto_start_reverse() {
        let svg = render_mermaid(
            "sequenceDiagram\n    Alice->>Bob: Hello\n    Bob-->>Alice: Hi".to_string(),
            light(),
        )
        .expect("sequence diagram should render");
        assert!(!svg.contains("auto-start-reverse"));
        assert!(svg.contains("orient=\"auto\""));
    }

    #[cfg(feature = "text-paths")]
    #[test]
    fn c_abi_flattens_text_to_paths_for_ios_skia() {
        let mut theme = DiagramTheme::default();
        theme.font_family = "sans-serif".to_string();
        let code =
            std::ffi::CString::new("graph TD\n    Inicio -->|Sí!| Decisión\n    Decisión --> Fin")
                .unwrap();
        let raw_theme = ObinotDiagramTheme {
            background: theme.background.as_ptr() as *const c_char,
            surface: theme.surface.as_ptr() as *const c_char,
            text: theme.text.as_ptr() as *const c_char,
            muted_text: theme.muted_text.as_ptr() as *const c_char,
            border: theme.border.as_ptr() as *const c_char,
            accent: theme.accent.as_ptr() as *const c_char,
            font_family: theme.font_family.as_ptr() as *const c_char,
            font_size: theme.font_size,
            dark: theme.dark,
        };
        let ptr = obinot_render_mermaid(code.as_ptr(), &raw_theme);
        assert!(!ptr.is_null(), "C ABI should return an SVG pointer");
        let svg = unsafe { std::ffi::CStr::from_ptr(ptr) }
            .to_str()
            .unwrap()
            .to_string();
        obinot_free_string(ptr);
        assert!(
            !svg.contains("<text"),
            "text must be converted to paths for iOS Skia rendering"
        );
        assert!(svg.contains("<path"), "flattened svg must contain paths");
        assert!(svg.trim_start().starts_with("<svg"));
    }
}
