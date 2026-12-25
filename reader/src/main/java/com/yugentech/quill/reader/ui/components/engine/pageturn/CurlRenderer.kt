package com.yugentech.quill.reader.ui.components.engine.pageturn

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import com.yugentech.quill.reader.ui.components.paper.PaperFrame
import com.yugentech.quill.reader.ui.components.paper.PaperGrain
import com.yugentech.quill.reader.ui.components.paper.PaperSheet
import com.yugentech.quill.reader.ui.components.paper.PaperShader
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/** Draws the turning page with OpenGL. Every call must come from the same thread. */
internal class CurlRenderer {

    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var config: EGLConfig? = null
    private var surface: EGLSurface = EGL14.EGL_NO_SURFACE

    private var program = 0

    /** The page, the one under it, the grain, and what the last page left on each. */
    private val textures = IntArray(5)
    private var grain: Bitmap? = null
    private var width = 0
    private var height = 0

    private val quad: FloatBuffer = ByteBuffer.allocateDirect(8 * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, 1f, 1f)); position(0) }

    fun attach(texture: SurfaceTexture, width: Int, height: Int) {
        if (display == EGL14.EGL_NO_DISPLAY) createContext()
        detach()
        surface = EGL14.eglCreateWindowSurface(
            display, config, texture, intArrayOf(EGL14.EGL_NONE), 0
        )
        check(surface != EGL14.EGL_NO_SURFACE) { "No EGL surface: ${EGL14.eglGetError()}" }
        check(EGL14.eglMakeCurrent(display, surface, surface, context)) {
            "Can't use the EGL surface: ${EGL14.eglGetError()}"
        }
        if (program == 0) createProgram()
        resize(width, height)
    }

    fun resize(width: Int, height: Int) {
        this.width = width
        this.height = height
    }

    fun detach() {
        if (surface == EGL14.EGL_NO_SURFACE) return
        EGL14.eglMakeCurrent(
            display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT
        )
        EGL14.eglDestroySurface(display, surface)
        surface = EGL14.EGL_NO_SURFACE
    }

    fun release() {
        detach()
        if (display == EGL14.EGL_NO_DISPLAY) return
        // Takes the program and the textures with it
        if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
        context = EGL14.EGL_NO_CONTEXT
        display = EGL14.EGL_NO_DISPLAY
        program = 0
        grain = null
    }

    fun upload(pictures: CurlPictures) {
        if (surface == EGL14.EGL_NO_SURFACE) return
        load(textures[0], pictures.page)
        pictures.under?.let { load(textures[1], it) }
        pictures.grain?.takeIf { it !== grain }?.let {
            load(textures[2], it)
            grain = it
        }
        pictures.pageGhost?.let { load(textures[3], it) }
        pictures.underGhost?.let { load(textures[4], it) }
    }

    fun draw(frame: CurlFrame?) {
        if (surface == EGL14.EGL_NO_SURFACE) return
        GLES20.glViewport(0, 0, width, height)
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        if (frame != null) drawPage(frame)
        check(EGL14.eglSwapBuffers(display, surface)) {
            "Can't show the page: ${EGL14.eglGetError()}"
        }
    }

    private fun drawPage(frame: CurlFrame) {
        val geometry = frame.geometry
        GLES20.glUseProgram(program)

        for ((unit, name) in SAMPLERS.withIndex()) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0 + unit)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textures[unit])
            GLES20.glUniform1i(uniform(name), unit)
        }
        setPaper(frame.paper, frame.hasPageGhost, frame.hasUnderGhost)

        GLES20.glUniform1f(uniform("uHasUnder"), if (frame.hasUnder) 1f else 0f)
        GLES20.glUniform1f(uniform("uMirror"), if (frame.mirrored) 1f else 0f)
        GLES20.glUniform2f(uniform("uSize"), width.toFloat(), height.toFloat())
        GLES20.glUniform2f(uniform("uSizeOfPage"), width.toFloat(), height.toFloat())
        GLES20.glUniform2f(uniform("uNormal"), geometry.normalX, geometry.normalY)
        GLES20.glUniform1f(uniform("uOffset"), geometry.offset)
        GLES20.glUniform1f(uniform("uRadius"), geometry.radius)
        GLES20.glUniform1f(uniform("uLift"), geometry.lift)
        GLES20.glUniform3f(uniform("uCone"), geometry.anchor, geometry.along, geometry.cone)
        GLES20.glUniform3f(
            uniform("uPaper"),
            Color.red(frame.paperColor) / 255f,
            Color.green(frame.paperColor) / 255f,
            Color.blue(frame.paperColor) / 255f
        )

        val position = GLES20.glGetAttribLocation(program, "aPosition")
        GLES20.glEnableVertexAttribArray(position)
        GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 0, quad)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(position)
    }

    private fun setPaper(paper: PaperFrame?, hasPageGhost: Boolean, hasUnderGhost: Boolean) {
        GLES20.glUniform1f(uniform("uOnPaper"), if (paper != null) 1f else 0f)
        if (paper == null) return
        val page = PaperSheet.placeOf(paper.pagePlace)
        val under = PaperSheet.placeOf(paper.underPlace)
        GLES20.glUniform2f(uniform("uPagePlace"), page[0], page[1])
        GLES20.glUniform2f(uniform("uUnderPlace"), under[0], under[1])
        GLES20.glUniform3fv(uniform("uInk"), 1, PaperSheet.rgb(PaperShader.INK), 0)
        GLES20.glUniform3fv(uniform("uTint"), 1, paper.tint, 0)
        GLES20.glUniform3fv(uniform("uLamp"), 1, paper.lamp, 0)
        GLES20.glUniform1f(uniform("uGrain"), PaperShader.GRAIN)
        GLES20.glUniform1f(uniform("uPress"), if (paper.full) 1f else 0f)
        GLES20.glUniform1f(uniform("uGhost"), paper.ghostStrength)
        GLES20.glUniform2f(
            uniform("uHasGhost"), if (hasPageGhost) 1f else 0f, if (hasUnderGhost) 1f else 0f
        )
    }

    private fun uniform(name: String) = GLES20.glGetUniformLocation(program, name)

    private fun load(texture: Int, bitmap: Bitmap) {
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
    }

    private fun createContext() {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) { "Can't start EGL" }

        val configs = arrayOfNulls<EGLConfig>(1)
        val count = IntArray(1)
        val attributes = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_NONE
        )
        check(
            EGL14.eglChooseConfig(display, attributes, 0, configs, 0, 1, count, 0) && count[0] > 0
        ) { "No EGL config" }
        config = configs[0]

        context = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT,
            intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
        )
        check(context != EGL14.EGL_NO_CONTEXT) { "No EGL context: ${EGL14.eglGetError()}" }
    }

    private fun createProgram() {
        val vertex = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragment = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_START + PaperShader.forOpenGl("Page", "Under") + FRAGMENT_SHADER)
        val linked = GLES20.glCreateProgram()
        GLES20.glAttachShader(linked, vertex)
        GLES20.glAttachShader(linked, fragment)
        GLES20.glLinkProgram(linked)
        val status = IntArray(1)
        GLES20.glGetProgramiv(linked, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "Page shader: ${GLES20.glGetProgramInfoLog(linked)}" }
        GLES20.glDeleteShader(vertex)
        GLES20.glDeleteShader(fragment)
        program = linked

        GLES20.glGenTextures(textures.size, textures, 0)
        for ((index, texture) in textures.withIndex()) {
            // The grain repeats, and may: its sides are a power of two
            val wrap = if (index == 2) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texture)
            // Clamped and without mipmaps, as OpenGL ES 2 asks of sizes that aren't powers of two
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        }
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        check(status[0] == GLES20.GL_TRUE) { "Page shader: ${GLES20.glGetShaderInfoLog(shader)}" }
        return shader
    }

    private companion object {
        val SAMPLERS = arrayOf("uPage", "uUnder", "uFibres", "uPageGhost", "uUnderGhost")

        const val VERTEX_SHADER = """
            attribute vec2 aPosition;
            uniform vec2 uSize;
            uniform float uMirror;
            varying vec2 vPoint;

            void main() {
                vec2 unit = vec2(aPosition.x * 0.5 + 0.5, 0.5 - aPosition.y * 0.5);
                if (uMirror > 0.5) unit.x = 1.0 - unit.x;
                vPoint = unit * uSize;
                gl_Position = vec4(aPosition, 0.0, 1.0);
            }
        """

        // What the paper's own part of the shader, which goes between this and the rest, asks for
        const val FRAGMENT_START = """
            precision highp float;

            uniform sampler2D uPage;
            uniform sampler2D uUnder;
            uniform sampler2D uFibres;
            uniform sampler2D uPageGhost;
            uniform sampler2D uUnderGhost;
            uniform vec2 uHasGhost;
            uniform vec2 uSizeOfPage;

            vec4 grain(vec2 point) { return texture2D(uFibres, point / ${PaperGrain.SIZE}.0); }
            vec4 pagePage(vec2 point) { return texture2D(uPage, point / uSizeOfPage); }
            vec4 pageUnder(vec2 point) { return texture2D(uUnder, point / uSizeOfPage); }
            vec4 ghostPage(vec2 point) {
                return uHasGhost.x > 0.5 ? texture2D(uPageGhost, point / uSizeOfPage) : vec4(1.0);
            }
            vec4 ghostUnder(vec2 point) {
                return uHasGhost.y > 0.5 ? texture2D(uUnderGhost, point / uSizeOfPage) : vec4(1.0);
            }
        """

        // Works backwards from each pixel of the screen: which points of the page, unrolled from
        // the cylinder, end up here? There can be two, the page's front and, above it, its back.
        // The result is premultiplied, and see-through wherever the page has been lifted away.
        const val FRAGMENT_SHADER = """
            const float PI = 3.14159265;

            varying vec2 vPoint;
            uniform float uHasUnder;
            uniform float uMirror;
            uniform float uOnPaper;
            uniform vec2 uPagePlace;
            uniform vec2 uUnderPlace;
            uniform vec2 uNormal;
            uniform float uOffset;
            uniform float uRadius;
            uniform float uLift;
            uniform vec3 uCone;

            // Where a point is on the page's picture, in pixels
            vec2 place(vec2 point) {
                return uMirror > 0.5 ? vec2(uSize.x - point.x, point.y) : point;
            }

            vec3 frontAt(vec2 point) {
                vec2 at = place(point);
                return uOnPaper > 0.5 ? sheetPage(at, uPagePlace) : pagePage(at).rgb;
            }

            vec3 underAt(vec2 point) {
                vec2 at = place(point);
                return uOnPaper > 0.5 ? sheetUnder(at, uUnderPlace) : pageUnder(at).rgb;
            }

            // How far a point lies beyond the page's edges (negative inside it)
            float beyond(vec2 point) {
                vec2 d = max(-point, point - uSize);
                return max(d.x, d.y);
            }

            float distanceToPage(vec2 point) {
                return length(max(max(-point, point - uSize), 0.0));
            }

            void main() {
                float d = dot(vPoint, uNormal) - uOffset;
                // Wider the further along the fold it is from the held corner
                float away = (dot(vPoint, vec2(-uNormal.y, uNormal.x)) - uCone.x) * uCone.y / uSize.y;
                float radius = max(uRadius * (1.0 + uCone.z * clamp(away, 0.0, 1.2)), 0.001);
                bool curled = uRadius > 0.5;

                float light = dot(uPaper, vec3(0.299, 0.587, 0.114));
                float dark = 1.0 - smoothstep(0.1, 0.45, light);

                // The page underneath, in the shadow of the one being turned
                vec4 color = uHasUnder > 0.5
                    ? vec4(underAt(vPoint), 1.0)
                    : vec4(0.0);
                if (curled && d > 0.0) {
                    float side = distanceToPage(vPoint + uNormal * (PI * 0.5 * radius - d));
                    float gap = max(d - radius, 0.0);
                    float shadow = uLift * exp(-side / (radius * 0.6)) *
                        (0.30 * exp(-gap / (radius * 0.25)) + 0.20 * exp(-gap / (radius * 0.9)));
                    color.rgb *= 1.0 - shadow;
                    color.a += shadow * (1.0 - color.a);
                }

                // The page's front: still flat before the fold, rising over the cylinder after it
                float shade = 1.0;
                if (curled && d < radius) {
                    // The part that has come over keeps the light from what's below it, on both
                    // sides of the fold: stopping at the fold would leave a bright strip there
                    float over = d > 0.0 ? radius * (PI - asin(d / radius)) : PI * radius - d;
                    float flap = distanceToPage(vPoint + uNormal * (over - d));
                    shade = 1.0 - uLift * 0.32 * exp(-flap / (radius * 0.55));
                }
                if (d <= 0.0) {
                    color = vec4(frontAt(vPoint) * shade, 1.0);
                } else if (curled && d < radius) {
                    float angle = asin(d / radius);
                    vec2 point = vPoint + uNormal * (radius * angle - d);
                    float cover = clamp(0.5 - beyond(point), 0.0, 1.0);
                    vec3 front = frontAt(point);
                    front *= shade * mix(0.55, 1.0, sqrt(max(cos(angle), 0.0)));
                    front += dark * 0.05 * sin(angle);
                    color = mix(color, vec4(front, 1.0), cover * clamp(radius - d, 0.0, 1.0));
                }

                // The page's back, on top of everything, with the print showing faintly through
                if (curled && d < radius) {
                    float along = d > 0.0 ? radius * (PI - asin(d / radius)) : PI * radius - d;
                    vec2 point = vPoint + uNormal * (along - d);
                    float edge = beyond(point);
                    float cover = clamp(0.5 - edge, 0.0, 1.0) * clamp(radius - d, 0.0, 1.0);

                    vec3 paper = mix(uPaper * 0.975, uPaper + 0.075, dark);
                    vec2 at = place(point);
                    vec3 back = mix(paper, pagePage(at).rgb, 0.13);
                    if (uOnPaper > 0.5) back = lit(back, grain(at + uPagePlace + 511.0), at);

                    float x = max(d, 0.0) / radius;
                    back *= 1.0 - 0.42 * x * x * x;
                    back *= 1.0 - 0.07 * exp(min(d, 0.0) / (radius * 1.3));
                    // A soft sheen where the paper bends. Dark paper needs more of it, as
                    // shadows alone can't shape something that's black already
                    float sheen = exp(-pow((x - 0.45) / 0.24, 2.0));
                    // (paper is matte, and has next to none)
                    back += sheen * mix(0.035, 0.11, dark) * (1.0 - 0.8 * uOnPaper);
                    // The paper's thickness, along its cut edge
                    back += (dark * 0.10 - (1.0 - dark) * 0.10) * smoothstep(-2.5, -0.5, edge);

                    color = mix(color, vec4(clamp(back, 0.0, 1.0), 1.0), cover);
                }

                gl_FragColor = color;
            }
        """
    }
}

/** What a turn is drawn from. */
internal class CurlPictures(
    /** The page that turns. */
    val page: Bitmap,
    /** The one lying under it, or null to see through to the app. */
    val under: Bitmap? = null,
    val grain: Bitmap? = null,
    val pageGhost: Bitmap? = null,
    val underGhost: Bitmap? = null
)

/** One picture of a page being turned. */
internal class CurlFrame(
    val geometry: CurlGeometry,
    val paperColor: Int,
    val hasUnder: Boolean,
    val mirrored: Boolean,
    /** How paper looks right now, or null for a page that's just a page. */
    val paper: PaperFrame? = null,
    val hasPageGhost: Boolean = false,
    val hasUnderGhost: Boolean = false
)
