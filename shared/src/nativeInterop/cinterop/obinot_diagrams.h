#ifndef OBINOT_DIAGRAMS_H
#define OBINOT_DIAGRAMS_H

#include <stdbool.h>
#include <stddef.h>

#ifdef __cplusplus
extern "C" {
#endif

typedef struct ObinotDiagramTheme {
    const char *background;
    const char *surface;
    const char *text;
    const char *muted_text;
    const char *border;
    const char *accent;
    const char *font_family;
    double font_size;
    bool dark;
} ObinotDiagramTheme;

/// Renders Mermaid source to an SVG string. Returns NULL on failure.
/// The returned string must be released with obinot_free_string.
char *obinot_render_mermaid(const char *code, const ObinotDiagramTheme *theme);

/// Releases a string returned by obinot_render_mermaid.
void obinot_free_string(char *ptr);

#ifdef __cplusplus
}
#endif

#endif
