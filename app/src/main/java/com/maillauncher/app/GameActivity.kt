package com.maillauncher.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.Matrix
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.min
import kotlin.math.sqrt

class GameActivity : Activity() {
    private val background = Color.rgb(13, 17, 24)
    private val accent = Color.rgb(91, 156, 235)
    private var glSurface: GLSurfaceView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        hideSystemUi()
        setContentView(createGameScreen())
    }

    override fun onResume() {
        super.onResume()
        glSurface?.onResume()
    }

    override fun onPause() {
        glSurface?.onPause()
        super.onPause()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
            )
    }

    private fun createGameScreen(): View {
        val root = FrameLayout(this).apply { setBackgroundColor(background) }

        val waiting = TextView(this).apply {
            text = "A INICIAR OPENGL ES…"
            textSize = 14f
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setPadding(dp(18), dp(76), dp(18), 0)
            setTextColor(Color.rgb(190, 200, 214))
            setTypeface(typeface, Typeface.BOLD)
            setShadowLayer(dp(4).toFloat(), 0f, 1f, Color.BLACK)
        }

        glSurface = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(FirstFrameRenderer { renderer, version ->
                runOnUiThread {
                    waiting.text = "GPU: $renderer\n$version\nDEMO 3D • MOTOR MINECRAFT POR INTEGRAR"
                    waiting.setTextColor(Color.rgb(190, 210, 235))
                }
            })
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
        root.addView(glSurface, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        root.addView(waiting, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val title = TextView(this).apply {
            text = "MAILLAUNCHER  •  ALPHA"
            textSize = 11f
            setTextColor(Color.rgb(145, 160, 180))
            setPadding(dp(14), dp(10), dp(14), dp(10))
            background = panel()
        }
        root.addView(title, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP or Gravity.START
        ).apply { setMargins(dp(14), dp(12), 0, 0) })

        val joystick = JoystickView().apply {
            contentDescription = "Joystick de movimento"
        }
        root.addView(joystick, FrameLayout.LayoutParams(dp(142), dp(142),
            Gravity.BOTTOM or Gravity.START).apply { setMargins(dp(28), 0, 0, dp(24)) })

        val jump = controlButton("↑", "PULAR", Gravity.BOTTOM or Gravity.END, 24, 28) {
            Toast.makeText(this, "A aguardar ligação ao motor", Toast.LENGTH_SHORT).show()
        }
        root.addView(jump)

        val crouch = controlButton("↓", "AGACHAR", Gravity.BOTTOM or Gravity.END, 24, 112) {
            Toast.makeText(this, "A aguardar ligação ao motor", Toast.LENGTH_SHORT).show()
        }
        root.addView(crouch)

        val inventory = controlButton("E", "INVENTÁRIO", Gravity.TOP or Gravity.END, 104, 14) {
            AlertDialog.Builder(this)
                .setTitle("Inventário")
                .setMessage("O inventário ficará disponível quando o motor do jogo estiver ligado.")
                .setPositiveButton("OK", null)
                .show()
        }
        root.addView(inventory)

        val back = TextView(this).apply {
            text = "×"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = panel()
            setOnClickListener { finish() }
        }
        root.addView(back, FrameLayout.LayoutParams(dp(42), dp(42),
            Gravity.TOP or Gravity.END).apply { setMargins(0, dp(12), dp(14), 0) })

        return root
    }

    private class FirstFrameRenderer(
        private val onFirstFrame: (String, String) -> Unit
    ) : GLSurfaceView.Renderer {
        private val projection = FloatArray(16)
        private val view = FloatArray(16)
        private val model = FloatArray(16)
        private val mvp = FloatArray(16)
        private val viewModel = FloatArray(16)
        private lateinit var vertices: FloatBuffer
        private var program = 0
        private var positionHandle = 0
        private var colorHandle = 0
        private var matrixHandle = 0
        private var reported = false
        private var startTime = 0L

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0.42f, 0.68f, 0.91f, 1f)
            GLES20.glEnable(GLES20.GL_DEPTH_TEST)
            val vertex = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
            val fragment = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
            program = GLES20.glCreateProgram()
            GLES20.glAttachShader(program, vertex)
            GLES20.glAttachShader(program, fragment)
            GLES20.glLinkProgram(program)
            val status = IntArray(1)
            GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] == 0) throw IllegalStateException(GLES20.glGetProgramInfoLog(program))
            GLES20.glDeleteShader(vertex)
            GLES20.glDeleteShader(fragment)
            positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
            colorHandle = GLES20.glGetAttribLocation(program, "aColor")
            matrixHandle = GLES20.glGetUniformLocation(program, "uMvp")
            vertices = ByteBuffer.allocateDirect(CUBE_VERTICES.size * 4)
                .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                    put(CUBE_VERTICES)
                    position(0)
                }
            startTime = System.nanoTime()
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES20.glViewport(0, 0, width, height)
            val ratio = width.toFloat() / height.coerceAtLeast(1)
            Matrix.frustumM(projection, 0, -ratio, ratio, -1f, 1f, 2f, 12f)
            Matrix.setLookAtM(view, 0, 3.2f, 2.4f, 4.4f, 0f, 0f, 0f, 0f, 1f, 0f)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            val elapsed = (System.nanoTime() - startTime) / 1_000_000_000f
            Matrix.setIdentityM(model, 0)
            Matrix.rotateM(model, 0, elapsed * 24f, 0.25f, 1f, 0f)
            Matrix.multiplyMM(viewModel, 0, view, 0, model, 0)
            Matrix.multiplyMM(mvp, 0, projection, 0, viewModel, 0)
            GLES20.glUseProgram(program)
            vertices.position(0)
            GLES20.glEnableVertexAttribArray(positionHandle)
            GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 28, vertices)
            vertices.position(3)
            GLES20.glEnableVertexAttribArray(colorHandle)
            GLES20.glVertexAttribPointer(colorHandle, 4, GLES20.GL_FLOAT, false, 28, vertices)
            GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvp, 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, CUBE_VERTICES.size / 7)
            GLES20.glDisableVertexAttribArray(positionHandle)
            GLES20.glDisableVertexAttribArray(colorHandle)
            if (!reported) {
                reported = true
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "GPU desconhecida"
                val version = GLES20.glGetString(GLES20.GL_VERSION) ?: "OpenGL ES"
                onFirstFrame(renderer, version)
            }
        }

        private fun compileShader(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            if (status[0] == 0) throw IllegalStateException(GLES20.glGetShaderInfoLog(shader))
            return shader
        }

        companion object {
            private const val VERTEX_SHADER = """
                uniform mat4 uMvp;
                attribute vec3 aPosition;
                attribute vec4 aColor;
                varying vec4 vColor;
                void main() {
                    gl_Position = uMvp * vec4(aPosition, 1.0);
                    vColor = aColor;
                }
            """
            private const val FRAGMENT_SHADER = """
                precision mediump float;
                varying vec4 vColor;
                void main() { gl_FragColor = vColor; }
            """
            private fun color(r: Float, g: Float, b: Float) = floatArrayOf(r, g, b, 1f)
            private fun face(a: FloatArray, b: FloatArray, c: FloatArray, d: FloatArray, color: FloatArray): FloatArray {
                fun v(p: FloatArray) = floatArrayOf(p[0], p[1], p[2], color[0], color[1], color[2], color[3])
                return v(a) + v(b) + v(c) + v(a) + v(c) + v(d)
            }
            private val CUBE_VERTICES =
                face(floatArrayOf(-1f,1f,1f), floatArrayOf(1f,1f,1f), floatArrayOf(1f,1f,-1f), floatArrayOf(-1f,1f,-1f), color(0.34f,0.72f,0.22f)) +
                face(floatArrayOf(-1f,-1f,-1f), floatArrayOf(1f,-1f,-1f), floatArrayOf(1f,-1f,1f), floatArrayOf(-1f,-1f,1f), color(0.38f,0.24f,0.13f)) +
                face(floatArrayOf(-1f,-1f,1f), floatArrayOf(1f,-1f,1f), floatArrayOf(1f,1f,1f), floatArrayOf(-1f,1f,1f), color(0.42f,0.55f,0.19f)) +
                face(floatArrayOf(1f,-1f,-1f), floatArrayOf(-1f,-1f,-1f), floatArrayOf(-1f,1f,-1f), floatArrayOf(1f,1f,-1f), color(0.30f,0.43f,0.17f)) +
                face(floatArrayOf(-1f,-1f,-1f), floatArrayOf(-1f,-1f,1f), floatArrayOf(-1f,1f,1f), floatArrayOf(-1f,1f,-1f), color(0.48f,0.30f,0.16f)) +
                face(floatArrayOf(1f,-1f,1f), floatArrayOf(1f,-1f,-1f), floatArrayOf(1f,1f,-1f), floatArrayOf(1f,1f,1f), color(0.34f,0.21f,0.12f))
        }
    }

    private fun controlButton(
        symbol: String,
        caption: String,
        gravity: Int,
        right: Int,
        bottom: Int,
        action: () -> Unit
    ): View {
        val view = TextView(this).apply {
            text = "$symbol\n$caption"
            textSize = if (symbol.length == 1) 15f else 11f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTypeface(typeface, Typeface.BOLD)
            background = panel()
            setOnClickListener(action)
        }
        return FrameLayout.LayoutParams(dp(76), dp(76), gravity).let { params ->
            params.setMargins(0, 0, dp(right), dp(bottom))
            view.layoutParams = params
            view
        }
    }

    private fun panel() = android.graphics.drawable.GradientDrawable().apply {
        setColor(Color.argb(175, 37, 48, 64))
        setStroke(dp(2), Color.argb(170, 120, 155, 195))
        cornerRadius = dp(18).toFloat()
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private inner class JoystickView : View(this@GameActivity) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var dx = 0f
        private var dy = 0f
        private var active = false

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val radius = min(width, height) * 0.46f
            paint.color = Color.argb(105, 130, 155, 185)
            canvas.drawCircle(cx, cy, radius, paint)
            paint.color = Color.argb(210, 45, 59, 78)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = dp(2).toFloat()
            canvas.drawCircle(cx, cy, radius, paint)
            paint.style = Paint.Style.FILL
            paint.color = if (active) accent else Color.rgb(190, 205, 222)
            canvas.drawCircle(cx + dx, cy + dy, radius * 0.38f, paint)
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {
            val radius = min(width, height) * 0.46f
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                    active = true
                    val x = event.x - width / 2f
                    val y = event.y - height / 2f
                    val length = sqrt(x * x + y * y)
                    val scale = if (length > radius) radius / length else 1f
                    dx = x * scale
                    dy = y * scale
                    invalidate()
                    return true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    active = false
                    dx = 0f
                    dy = 0f
                    invalidate()
                    return true
                }
            }
            return true
        }
    }
}
