package com.yugentech.quill.reader.ui.components.paper

/**
 * How paper looks, in the part of the language that OpenGL's shaders and Android's own have in
 * common. The page at rest is drawn by one and the page being turned by the other, and the eye
 * catches any difference between them the moment a turn begins: so there's only this one version.
 *
 * Points are in the page's pixels. Each side adds `grain(point)`, and for every page it draws
 * `page@(point)` and `ghost@(point)`, with its own name for that page in place of the @.
 */
internal object PaperShader {

    /** What the text and the bare page are drawn with, before any of this. */
    const val INK = 0xFF2C2A27.toInt()
    const val PAPER = 0xFFEFECE4.toInt()

    /** How strongly the last page shows through paper, and how strongly e-ink remembers it. */
    const val SHOWS_THROUGH = 0.045f
    const val LEFT_BEHIND = 0.035f

    /** How much light and shade the fibres have. On book paper it's only just there. */
    const val GRAIN = 0.034f

    private const val UNIFORMS = """
        uniform vec2 uSize;
        uniform vec3 uInk;
        uniform vec3 uPaper;
        uniform vec3 uTint;
        uniform vec3 uLamp;
        uniform float uGrain;
        uniform float uGhost;
        uniform float uPress;
    """

    private const val SURFACE = """
        float brightness(vec3 color) { return dot(color, vec3(0.299, 0.587, 0.114)); }

        // 0 for ink, 1 for bare paper
        float toneOf(vec3 color) {
            float ink = brightness(uInk);
            return clamp((brightness(color) - ink) / (brightness(uPaper) - ink), 0.0, 1.0);
        }

        // Looks random, but is spread evenly: what shades are made of when there are few of them
        float scatter(vec2 point) {
            vec2 cell = floor(point);
            return fract(52.9829189 * fract(dot(cell, vec2(0.06711056, 0.00583715))));
        }

        vec2 slopeOf(vec4 fibre) { return (fibre.rg * 255.0 - 128.0) / 127.0; }

        // The paper's surface under the lamp: fibres have a lit side and a shaded one, and the
        // end of the page nearer the lamp is brighter
        vec3 lit(vec3 color, vec4 fibre, vec2 point) {
            float relief = -dot(slopeOf(fibre), uLamp.xy) / max(uLamp.z, 0.45);
            float nearer = dot(point / uSize - 0.5, uLamp.xy) * uPress;
            float light = 1.0 + uGrain * relief + 0.045 * nearer + 0.03 * (fibre.b - 0.5);
            return color * uTint * light;
        }
    """

    private const val SHEET = """
        vec3 sheet@(vec2 point, vec2 place) {
            vec4 fibre = grain(point + place);
            if (uPress < 0.5) return lit(page@(point).rgb, fibre, point);

            // Ink creeps along the fibres, so letters don't have perfect edges
            vec2 at = point + slopeOf(fibre) * 0.55;
            vec3 color = page@(at).rgb;
            float tone = toneOf(color);
            // Highlights keep some of their colour, as on a colour e-ink screen
            vec3 dye = (color - mix(uInk, uPaper, tone)) * 0.65;

            // Sixteen shades, with the ones between made of dots. Paper takes ink unevenly
            float level = floor(tone * 15.0 + mix(0.5, scatter(point), 0.8)) / 15.0;
            float ink = (1.0 - level) * (1.0 - 0.14 * fibre.b);

            // The letters are pressed in: the side of them facing the lamp catches its light
            vec2 toward = normalize(uLamp.xy + vec2(0.0001, 0.0)) * 1.3;
            float bank = toneOf(page@(at - toward).rgb) - toneOf(page@(at + toward).rgb);

            vec3 result = mix(uPaper, uInk, ink) * (1.0 + 0.05 * bank);
            result *= 1.0 - uGhost * (1.0 - toneOf(ghost@(point).rgb));
            result = lit(result, fibre, point) + dye;
            // Too small to see, but it keeps the soft light from showing in steps
            return result + (scatter(point + 37.0) - 0.5) / 255.0;
        }
    """

    /** For a page being turned: [pages] names each page it can draw. */
    fun forOpenGl(vararg pages: String): String =
        UNIFORMS + SURFACE + pages.joinToString("") { SHEET.replace("@", it) }

    /** For the page at rest. It can also be shown for a moment with its black and white swapped. */
    const val AT_REST = UNIFORMS + """
        uniform shader content;
        uniform shader fibres;
        uniform shader last;
        uniform vec2 uPlace;
        uniform float uSwap;

        vec4 grain(vec2 point) { return vec4(fibres.eval(point)); }
        // Past its edges there is nothing, which would look like ink
        vec4 page(vec2 point) { return vec4(content.eval(clamp(point, vec2(0.5), uSize - 0.5))); }
        vec4 ghost(vec2 point) { return vec4(last.eval(point)); }
    """ + SURFACE + "\n%SHEET%\n" + """
        half4 main(float2 point) {
            float shown = float(content.eval(point).a);
            if (shown <= 0.0) return half4(0.0);
            vec3 result = sheet(point, uPlace);
            if (uSwap > 0.0) result = mix(result, uInk + uPaper - result, uSwap);
            return half4(half3(clamp(result, 0.0, 1.0)), 1.0) * half(shown);
        }
    """

    fun atRest(): String = AT_REST.replace("%SHEET%", SHEET.replace("@", ""))
}
