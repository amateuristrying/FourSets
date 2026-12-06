package com.foursets.app.home

import android.content.Context
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES30
import android.os.Handler
import android.os.HandlerThread
import android.view.TextureView
import kotlin.math.cos
import kotlin.math.sin

/**
 * The supplied sculpt as a solid, depth-tested surface, rendered with OpenGL ES 3 on
 * its own thread. Like the iOS Metal view it draws only on demand (rotation, theme,
 * resize, activity), so an idle Home runs no render loop. A TextureView is used so the
 * body fades and scales with the Compose transitions around it.
 */
class AnatomyView(context: Context, private val model: BodyModel) : TextureView(context), TextureView.SurfaceTextureListener {
    @Volatile var yaw = 0f
        set(value) { if (field != value) { field = value; requestRender() } }
    @Volatile var dark = true
        set(value) { if (field != value) { field = value; requestRender() } }
    @Volatile var activity: FloatArray? = null
        set(value) { if (!field.contentEqualsNullable(value)) { field = value; requestRender() } }

    private val thread = HandlerThread("anatomy-gl").apply { start() }
    private val handler = Handler(thread.looper)
    private var renderer: Renderer? = null
    private var width = 0
    private var height = 0
    private val drawTask = Runnable { renderer?.draw(width, height, yaw, dark, activity) }

    init {
        isOpaque = false
        surfaceTextureListener = this
    }

    fun requestRender() {
        handler.removeCallbacks(drawTask)
        handler.post(drawTask)
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, w: Int, h: Int) {
        width = w; height = h
        handler.post {
            renderer = runCatching { Renderer(surface, model) }.getOrNull()
            renderer?.draw(width, height, yaw, dark, activity)
        }
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, w: Int, h: Int) {
        width = w; height = h
        requestRender()
    }

    /**
     * Never block the main thread here: the GL thread may itself be waiting in
     * eglSwapBuffers for the UI to consume a frame. Tear down on the GL thread and
     * release the SurfaceTexture there (returning false hands us that responsibility).
     */
    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        handler.removeCallbacks(drawTask)
        handler.post {
            renderer?.release()
            renderer = null
            surface.release()
        }
        return false
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        thread.quitSafely()
    }

    private class Renderer(surface: SurfaceTexture, model: BodyModel) {
        private val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        private val context: EGLContext
        private val eglSurface: EGLSurface
        private val program: Int
        private val buffers = IntArray(4)
        private val vao = IntArray(1)
        private val indexCount = model.indexCount
        private val radius = model.radius
        private val uViewport: Int
        private val uOrientation: Int
        private val uLevels: Int
        private val levels = FloatArray(11)

        init {
            val version = IntArray(2)
            check(EGL14.eglInitialize(display, version, 0, version, 1))
            val config = chooseConfig(samples = 4) ?: chooseConfig(samples = 0) ?: error("No EGL config")
            context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT,
                intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 3, EGL14.EGL_NONE), 0)
            eglSurface = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
            check(EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context))

            program = link(VERTEX, FRAGMENT)
            uViewport = GLES30.glGetUniformLocation(program, "uViewport")
            uOrientation = GLES30.glGetUniformLocation(program, "uOrientation")
            uLevels = GLES30.glGetUniformLocation(program, "uLevels")

            GLES30.glGenVertexArrays(1, vao, 0)
            GLES30.glBindVertexArray(vao[0])
            GLES30.glGenBuffers(4, buffers, 0)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[0])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, model.vertexCount * 24, model.vertices, GLES30.GL_STATIC_DRAW)
            GLES30.glEnableVertexAttribArray(0)
            GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 24, 0)
            GLES30.glEnableVertexAttribArray(1)
            GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 24, 12)
            val regionBuffer = java.nio.ByteBuffer.allocateDirect(model.vertexCount * 4).order(java.nio.ByteOrder.nativeOrder())
            regionBuffer.asFloatBuffer().put(model.regions)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[1])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, model.vertexCount * 4, regionBuffer, GLES30.GL_STATIC_DRAW)
            GLES30.glEnableVertexAttribArray(2)
            GLES30.glVertexAttribPointer(2, 1, GLES30.GL_FLOAT, false, 4, 0)
            val curvatureBuffer = java.nio.ByteBuffer.allocateDirect(model.vertexCount * 8).order(java.nio.ByteOrder.nativeOrder())
            curvatureBuffer.asFloatBuffer().put(model.curvature)
            GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, buffers[3])
            GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, model.vertexCount * 8, curvatureBuffer, GLES30.GL_STATIC_DRAW)
            GLES30.glEnableVertexAttribArray(3)
            GLES30.glVertexAttribPointer(3, 2, GLES30.GL_FLOAT, false, 8, 0)
            GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, buffers[2])
            GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, model.indexCount * 4, model.indices, GLES30.GL_STATIC_DRAW)
            GLES30.glBindVertexArray(0)
        }

        private fun chooseConfig(samples: Int): EGLConfig? {
            val attributes = mutableListOf(
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
                EGL14.EGL_DEPTH_SIZE, 24, EGL14.EGL_RENDERABLE_TYPE, EGLExt.EGL_OPENGL_ES3_BIT_KHR,
                EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            )
            if (samples > 0) attributes += listOf(EGL14.EGL_SAMPLE_BUFFERS, 1, EGL14.EGL_SAMPLES, samples)
            attributes += EGL14.EGL_NONE
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            val ok = EGL14.eglChooseConfig(display, attributes.toIntArray(), 0, configs, 0, 1, count, 0)
            return if (ok && count[0] > 0) configs[0] else null
        }

        fun draw(width: Int, height: Int, yaw: Float, dark: Boolean, activity: FloatArray?) {
            if (width <= 0 || height <= 0) return
            GLES30.glViewport(0, 0, width, height)
            GLES30.glClearColor(0f, 0f, 0f, 0f)
            GLES30.glClearDepthf(1f)
            GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)
            GLES30.glEnable(GLES30.GL_DEPTH_TEST)
            GLES30.glDepthFunc(GLES30.GL_LESS)
            GLES30.glDisable(GLES30.GL_CULL_FACE)
            GLES30.glUseProgram(program)
            val w = width.toFloat(); val h = height.toFloat()
            val scale = minOf(h * 0.90f, w / (radius * 2 + 0.04f))
            GLES30.glUniform4f(uViewport, w, h, scale, if (dark) 1f else 0f)
            GLES30.glUniform4f(uOrientation, cos(yaw), sin(yaw), if (activity == null) 0f else 1f, radius)
            levels.fill(0f)
            activity?.copyInto(levels, endIndex = minOf(activity.size, 11))
            GLES30.glUniform1fv(uLevels, 11, levels, 0)
            GLES30.glBindVertexArray(vao[0])
            GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_INT, 0)
            GLES30.glBindVertexArray(0)
            EGL14.eglSwapBuffers(display, eglSurface)
        }

        fun release() {
            GLES30.glDeleteBuffers(4, buffers, 0)
            GLES30.glDeleteVertexArrays(1, vao, 0)
            GLES30.glDeleteProgram(program)
            EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
            EGL14.eglDestroySurface(display, eglSurface)
            EGL14.eglDestroyContext(display, context)
            EGL14.eglReleaseThread()
        }

        private fun compile(type: Int, source: String): Int {
            val shader = GLES30.glCreateShader(type)
            GLES30.glShaderSource(shader, source)
            GLES30.glCompileShader(shader)
            val status = IntArray(1)
            GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
            check(status[0] != 0) { GLES30.glGetShaderInfoLog(shader) }
            return shader
        }

        private fun link(vertex: String, fragment: String): Int {
            val program = GLES30.glCreateProgram()
            GLES30.glAttachShader(program, compile(GLES30.GL_VERTEX_SHADER, vertex))
            GLES30.glAttachShader(program, compile(GLES30.GL_FRAGMENT_SHADER, fragment))
            GLES30.glBindAttribLocation(program, 0, "aPosition")
            GLES30.glBindAttribLocation(program, 1, "aNormal")
            GLES30.glBindAttribLocation(program, 2, "aRegion")
            GLES30.glBindAttribLocation(program, 3, "aCurvature")
            GLES30.glLinkProgram(program)
            val status = IntArray(1)
            GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
            check(status[0] != 0) { GLES30.glGetProgramInfoLog(program) }
            return program
        }
    }

    companion object {
        // Kept in step with AnatomyShaders.metal.txt: same camera, lights, curvature
        // shading and activity colours.
        private const val VERTEX = """#version 300 es
in vec3 aPosition;
in vec3 aNormal;
in float aRegion;
in vec2 aCurvature;
uniform vec4 uViewport;    // width, height, uniform model scale, dark mode
uniform vec4 uOrientation; // cos(yaw), sin(yaw), activity on, model radius
uniform float uLevels[11];
out vec3 vNormal;
out vec2 vCurvature;
out float vDepth;
out float vHeight;
out float vEffort;
out float vCoverage;
vec3 turn(vec3 p) {
    return vec3(uOrientation.x * p.x + uOrientation.y * p.z, p.y, -uOrientation.y * p.x + uOrientation.x * p.z);
}
void main() {
    vec3 p = turn(aPosition);
    gl_Position = vec4(p.x * uViewport.z * 2.0 / uViewport.x,
                       -0.92 + p.y * uViewport.z * 2.0 / uViewport.y, 0.5 - p.z * 0.8, 1.0);
    vNormal = turn(aNormal);
    vCurvature = aCurvature;
    vDepth = clamp(p.z / max(uOrientation.w, 0.01) * 0.5 + 0.5, 0.0, 1.0);
    vHeight = aPosition.y;
    int region = int(floor(aRegion + 0.5));
    vEffort = 0.0;
    vCoverage = 0.0;
    if (region >= 0 && region < 11) { vEffort = uLevels[region]; vCoverage = 1.0; }
}
"""
        private const val FRAGMENT = """#version 300 es
precision highp float;
in vec3 vNormal;
in vec2 vCurvature;
in float vDepth;
in float vHeight;
in float vEffort;
in float vCoverage;
uniform vec4 uViewport;
uniform vec4 uOrientation;
out vec4 fragColor;
void main() {
    vec3 n = normalize(vNormal);
    vec3 view = vec3(0.0, 0.0, 1.0);
    // Studio rig: warm key from upper left, soft fill from the right, cool back light.
    vec3 keyDirection = normalize(vec3(-0.55, 0.70, 0.62));
    vec3 fillDirection = normalize(vec3(0.80, 0.10, 0.45));
    vec3 backDirection = normalize(vec3(0.35, 0.55, -0.75));
    float keyDot = dot(n, keyDirection);
    float key = clamp((keyDot + 0.12) / 1.12, 0.0, 1.0);      // slightly wrapped
    key = key * key * (3.0 - 2.0 * key);                       // firmer terminator
    float fill = max(0.0, dot(n, fillDirection));
    float facing = max(0.0, dot(n, view));
    float rim = pow(1.0 - facing, 2.6) * (0.35 + 0.65 * max(0.0, dot(n, backDirection) + 0.4));
    float sky = n.y * 0.5 + 0.5;

    // Groove (+) and ridge (−) definition from the mesh curvature.
    float groove = clamp(vCurvature.x * 0.30 + vCurvature.y * 0.62, 0.0, 1.6);
    float ridge = clamp(-(vCurvature.x * 0.55 + vCurvature.y * 0.45), 0.0, 1.3);
    float occlusion = 1.0 - 0.70 * smoothstep(0.12, 1.3, groove);
    float specular = pow(max(0.0, dot(n, normalize(keyDirection + view))), 34.0) * (1.0 - 0.7 * smoothstep(0.0, 1.0, groove));
    float depth = mix(0.72, 1.0, vDepth);                     // far side recedes
    float feet = smoothstep(0.0, 0.25, vHeight);              // grounded, darker toward the floor

    vec3 color;
    if (uViewport.w > 0.5) {
        vec3 lime = vec3(0.91, 1.0, 0.42);
        float ambient = mix(0.025, 0.075, sky);
        float light = (ambient + key * 0.74 + fill * 0.10) * occlusion * depth * mix(0.75, 1.0, feet);
        color = lime * light;
        color += lime * ridge * 0.16 * key;
        color += vec3(0.82, 0.95, 0.30) * rim * 0.34;
        color += vec3(0.96, 1.0, 0.72) * specular * 0.30;
    } else {
        // Graphite clay on white: a lighter body with deep crevices reads as sculpted form.
        vec3 clay = vec3(0.47, 0.48, 0.50);
        float ambient = mix(0.12, 0.27, sky);
        float light = (ambient + key * 0.96 + fill * 0.14) * occlusion * depth * mix(0.8, 1.0, feet);
        color = clay * light;
        color += vec3(0.14) * ridge * key;
        color += vec3(0.36, 0.37, 0.39) * specular;
        color = mix(color, vec3(0.06, 0.065, 0.07), pow(1.0 - facing, 3.0) * 0.55);  // dark contour
    }
    if (uOrientation.z > 0.5 && vCoverage > 0.0) {
        float t = clamp(vEffort, 0.0, 1.0);
        vec3 red = vec3(1.0, 0.27, 0.22);
        vec3 amber = vec3(1.0, 0.77, 0.24);
        vec3 green = vec3(0.24, 0.92, 0.48);
        vec3 activityColor = t < 0.5 ? mix(red, amber, t * 2.0) : mix(amber, green, (t - 0.5) * 2.0);
        vec3 mapped = activityColor * (0.14 + key * 0.62 + fill * 0.13) * occlusion * depth
            + rim * activityColor * 0.20 + specular * 0.15;
        color = mix(color, mapped, 0.86);
    }
    fragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
"""
    }
}

private fun FloatArray?.contentEqualsNullable(other: FloatArray?): Boolean =
    if (this == null || other == null) this === other else this.contentEquals(other)
