package com.obinot.app.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * iOS math renderer: a lightweight LaTeX pretty-printer (Unicode fractions,
 * scripts, greek letters, operators, \ce chemistry). No WebView/CDN is needed,
 * so it works fully offline.
 */
@Composable
actual fun RaTeXBlockMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    onCopy: (String) -> Unit,
    modifier: Modifier
) {
    val pretty = remember(latex) { prettyLatex(latex) }
    Box(modifier = modifier.padding(8.dp), contentAlignment = Alignment.Center) {
        Text(
            text = pretty,
            color = textColor,
            fontSize = (fontSizeDp * 0.85f).sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
actual fun RaTeXInlineMath(
    latex: String,
    textColor: Color,
    fontSizeDp: Float,
    modifier: Modifier
) {
    val pretty = remember(latex) { prettyLatex(latex) }
    Text(
        text = pretty,
        color = textColor,
        fontSize = (fontSizeDp * 0.85f).sp,
        modifier = modifier
    )
}

private val SUPERSCRIPTS = mapOf(
    '0' to '⁰', '1' to '¹', '2' to '²', '3' to '³', '4' to '⁴',
    '5' to '⁵', '6' to '⁶', '7' to '⁷', '8' to '⁸', '9' to '⁹',
    '+' to '⁺', '-' to '⁻', '−' to '⁻', '=' to '⁼', '(' to '⁽', ')' to '⁾',
    'n' to 'ⁿ', 'i' to 'ⁱ', 'x' to 'ˣ', 'y' to 'ʸ', 'a' to 'ᵃ', 'b' to 'ᵇ',
    'c' to 'ᶜ', 'd' to 'ᵈ', 'e' to 'ᵉ', 'k' to 'ᵏ', 'm' to 'ᵐ', 'p' to 'ᵖ',
    's' to 'ˢ', 't' to 'ᵗ', '°' to '°'
)

private val SUBSCRIPTS = mapOf(
    '0' to '₀', '1' to '₁', '2' to '₂', '3' to '₃', '4' to '₄',
    '5' to '₅', '6' to '₆', '7' to '₇', '8' to '₈', '9' to '₉',
    '+' to '₊', '-' to '₋', '−' to '₋', '=' to '₌', '(' to '₍', ')' to '₎',
    'a' to 'ₐ', 'e' to 'ₑ', 'h' to 'ₕ', 'i' to 'ᵢ', 'j' to 'ⱼ', 'k' to 'ₖ',
    'l' to 'ₗ', 'm' to 'ₘ', 'n' to 'ₙ', 'o' to 'ₒ', 'p' to 'ₚ', 'r' to 'ᵣ',
    's' to 'ₛ', 't' to 'ₜ', 'u' to 'ᵤ', 'v' to 'ᵥ', 'x' to 'ₓ'
)

private val LATEX_SYMBOLS = mapOf(
    // Greek lowercase
    "alpha" to "α", "beta" to "β", "gamma" to "γ", "delta" to "δ",
    "epsilon" to "ε", "varepsilon" to "ε", "zeta" to "ζ", "eta" to "η",
    "theta" to "θ", "vartheta" to "ϑ", "iota" to "ι", "kappa" to "κ",
    "lambda" to "λ", "mu" to "μ", "nu" to "ν", "xi" to "ξ", "pi" to "π",
    "rho" to "ρ", "sigma" to "σ", "tau" to "τ", "upsilon" to "υ",
    "phi" to "φ", "varphi" to "φ", "chi" to "χ", "psi" to "ψ", "omega" to "ω",
    // Greek uppercase
    "Gamma" to "Γ", "Delta" to "Δ", "Theta" to "Θ", "Lambda" to "Λ",
    "Xi" to "Ξ", "Pi" to "Π", "Sigma" to "Σ", "Phi" to "Φ", "Psi" to "Ψ",
    "Omega" to "Ω",
    // Operators & relations
    "times" to "×", "cdot" to "·", "div" to "÷", "pm" to "±", "mp" to "∓",
    "leq" to "≤", "le" to "≤", "geq" to "≥", "ge" to "≥", "neq" to "≠",
    "ne" to "≠", "approx" to "≈", "equiv" to "≡", "sim" to "∼", "propto" to "∝",
    "infty" to "∞", "to" to "→", "rightarrow" to "→", "leftarrow" to "←",
    "Rightarrow" to "⇒", "Leftarrow" to "⇐", "leftrightarrow" to "↔",
    "Leftrightarrow" to "⇔", "implies" to "⟹", "iff" to "⟺",
    "sum" to "∑", "prod" to "∏", "int" to "∫", "iint" to "∬", "oint" to "∮",
    "partial" to "∂", "nabla" to "∇", "in" to "∈", "notin" to "∉",
    "subseteq" to "⊆", "subset" to "⊂", "supseteq" to "⊇", "cup" to "∪",
    "cap" to "∩", "forall" to "∀", "exists" to "∃", "emptyset" to "∅",
    "ldots" to "…", "cdots" to "⋯", "dots" to "…", "circ" to "°",
    "degree" to "°", "angle" to "∠", "perp" to "⊥", "parallel" to "∥",
    "therefore" to "∴", "because" to "∵", "hbar" to "ℏ", "ell" to "ℓ",
    "Re" to "ℜ", "Im" to "ℑ", "aleph" to "ℵ", "prime" to "′",
    // Function names
    "sin" to "sin", "cos" to "cos", "tan" to "tan", "cot" to "cot",
    "sec" to "sec", "csc" to "csc", "arcsin" to "arcsin", "arccos" to "arccos",
    "arctan" to "arctan", "sinh" to "sinh", "cosh" to "cosh", "tanh" to "tanh",
    "log" to "log", "ln" to "ln", "exp" to "exp", "lim" to "lim",
    "max" to "max", "min" to "min", "sup" to "sup", "inf" to "inf",
    "det" to "det", "dim" to "dim", "ker" to "ker", "gcd" to "gcd",
    // Spacing / escapes
    "quad" to "  ", "qquad" to "  ", "," to "", ";" to " ", ":" to " ",
    "!" to "", " " to " ", "\\" to "\n", "{" to "{", "}" to "}",
    "_" to "_", "%" to "%", "&" to "&", "#" to "#", "$" to "$"
)

private fun prettyLatex(latex: String): String {
    if (latex.isBlank()) return latex
    return LatexPrettyPrinter(latex).render().replace(Regex("[ \\t]+"), " ").trim()
}

private class LatexPrettyPrinter(private val src: String) {
    private var pos = 0

    fun render(): String = renderSequence(null)

    private fun renderNested(raw: String): String =
        if (raw.isEmpty()) "" else LatexPrettyPrinter(raw).render().trim()

    private fun skipSpaces() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun renderSequence(stopAt: Char?): String {
        val out = StringBuilder()
        while (pos < src.length) {
            val c = src[pos]
            if (stopAt != null && c == stopAt) {
                pos++
                break
            }
            when {
                c == '\\' -> {
                    pos++
                    out.append(renderCommand())
                }
                c == '{' -> {
                    pos++
                    out.append(renderSequence('}'))
                }
                c == '}' -> pos++
                c == '^' || c == '_' -> {
                    val isSup = c == '^'
                    pos++
                    val atom = readArgRaw()
                    out.append(wrapScript(atom, isSup))
                }
                c == '&' -> pos++
                c == '~' -> {
                    pos++
                    out.append(' ')
                }
                c.isWhitespace() -> {
                    while (pos < src.length && src[pos].isWhitespace()) pos++
                    if (out.isNotEmpty() && out.last() != ' ') out.append(' ')
                }
                else -> {
                    pos++
                    out.append(c)
                }
            }
        }
        return out.toString()
    }

    private fun renderCommand(): String {
        val name = readCommandName()
        return when (name) {
            "frac", "dfrac", "tfrac" -> {
                val num = renderNested(readArgRaw())
                val den = renderNested(readArgRaw())
                if (num.length <= 2 && den.length <= 2) "$num/$den" else "($num)/($den)"
            }
            "sqrt" -> {
                skipSpaces()
                var index: String? = null
                if (pos < src.length && src[pos] == '[') {
                    val end = src.indexOf(']', pos)
                    if (end > pos) {
                        index = src.substring(pos + 1, end)
                        pos = end + 1
                    }
                }
                val arg = renderNested(readArgRaw())
                when {
                    index != null -> "√[$index]($arg)"
                    arg.length <= 1 -> "√$arg"
                    else -> "√($arg)"
                }
            }
            "ce", "pu" -> chemistryFormat(readArgRaw())
            "text", "textrm", "textbf", "textit", "mbox" -> readArgRaw()
            "mathrm", "mathbf", "mathit", "mathbb", "mathcal", "operatorname",
            "mathsf", "mathtt", "boldsymbol", "mathfrak" -> renderNested(readArgRaw())
            "left", "right", "big", "Big", "bigg", "Bigg", "bigl", "bigr",
            "Bigl", "Bigr", "biggl", "biggr" -> {
                skipSpaces()
                if (pos >= src.length) {
                    ""
                } else {
                    val next = src[pos]
                    when {
                        next == '.' -> { pos++; "" }
                        next == '\\' -> { pos++; renderCommand() }
                        else -> { pos++; next.toString() }
                    }
                }
            }
            "begin", "end" -> {
                readArgRaw()
                ""
            }
            else -> LATEX_SYMBOLS[name] ?: name
        }
    }

    private fun readCommandName(): String {
        if (pos >= src.length) return ""
        val start = pos
        if (src[pos].isLetter()) {
            while (pos < src.length && src[pos].isLetter()) pos++
        } else {
            pos++
        }
        return src.substring(start, pos)
    }

    private fun readArgRaw(): String {
        skipSpaces()
        if (pos >= src.length) return ""
        if (src[pos] == '{') {
            pos++
            val start = pos
            var depth = 1
            while (pos < src.length) {
                when (src[pos]) {
                    '{' -> depth++
                    '}' -> {
                        depth--
                        if (depth == 0) {
                            val content = src.substring(start, pos)
                            pos++
                            return content
                        }
                    }
                }
                pos++
            }
            return src.substring(start)
        }
        if (src[pos] == '\\') {
            val start = pos
            pos++
            readCommandName()
            return src.substring(start, pos)
        }
        val start = pos
        pos++
        return src.substring(start, pos)
    }

    private fun wrapScript(atomRaw: String, sup: Boolean): String {
        val atom = renderNested(atomRaw).trim()
        if (atom.isEmpty()) return ""
        val table = if (sup) SUPERSCRIPTS else SUBSCRIPTS
        if (atom.all { it in table }) {
            return atom.map { table.getValue(it) }.joinToString("")
        }
        return if (sup) "^{$atom}" else "_{$atom}"
    }

    private fun chemistryFormat(raw: String): String {
        val out = StringBuilder()
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("<=>", i) -> { out.append('⇌'); i += 3 }
                raw.startsWith("<->", i) -> { out.append('↔'); i += 3 }
                raw.startsWith("->", i) -> { out.append('→'); i += 2 }
                raw.startsWith("<-", i) -> { out.append('←'); i += 2 }
                raw[i] == '^' -> {
                    i++
                    val charge = if (i < raw.length && raw[i] == '{') {
                        val end = raw.indexOf('}', i)
                        if (end > i) {
                            val value = raw.substring(i + 1, end)
                            i = end + 1
                            value
                        } else {
                            i++
                            ""
                        }
                    } else {
                        val start = i
                        while (i < raw.length && (raw[i].isDigit() || raw[i] == '+' || raw[i] == '-')) i++
                        raw.substring(start, i)
                    }
                    val sup = if (charge.isNotEmpty() && charge.all { it in SUPERSCRIPTS }) {
                        charge.map { SUPERSCRIPTS.getValue(it) }.joinToString("")
                    } else {
                        "^($charge)"
                    }
                    out.append(sup)
                }
                raw[i] == '{' || raw[i] == '}' -> i++
                raw[i].isDigit() && out.isNotEmpty() && !out.last().isDigit() && out.last() != ' ' -> {
                    val start = i
                    while (i < raw.length && raw[i].isDigit()) i++
                    val digits = raw.substring(start, i)
                    out.append(digits.map { SUBSCRIPTS[it] ?: it }.joinToString(""))
                }
                else -> {
                    out.append(raw[i])
                    i++
                }
            }
        }
        return out.toString()
    }
}
