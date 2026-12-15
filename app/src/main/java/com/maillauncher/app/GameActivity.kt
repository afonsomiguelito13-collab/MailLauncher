package com.maillauncher.app

import android.app.Activity
import android.app.AlertDialog
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import java.util.Locale
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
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

        glSurface = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setRenderer(FirstFrameRenderer { renderer, version ->
                runOnUiThread {
                    waiting.text = "OPENGL ES ATIVO\n$renderer\n$version\n\nÀ ESPERA DO RENDERIZADOR MINECRAFT"
                    waiting.setTextColor(Color.rgb(190, 210, 235))
                }
            })
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
        root.addView(glSurface, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))

        val waiting = TextView(this).apply {
            text = "A INICIAR OPENGL ES…"
            textSize = 14f
            gravity = Gravity.CENTER
            textAlignment = View.TEXT_ALIGNMENT_CENTER
            setTextColor(Color.rgb(190, 200, 214))
            setTypeface(typeface, Typeface.BOLD)
            setShadowLayer(dp(4).toFloat(), 0f, 1f, Color.BLACK)
        }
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
        private var reported = false

        override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
            GLES20.glClearColor(0.055f, 0.075f, 0.105f, 1f)
        }

        override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
            GLES20.glViewport(0, 0, width, height)
        }

        override fun onDrawFrame(gl: GL10?) {
            GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
            if (!reported) {
                reported = true
                val renderer = GLES20.glGetString(GLES20.GL_RENDERER) ?: "GPU desconhecida"
                val version = GLES20.glGetString(GLES20.GL_VERSION) ?: "OpenGL ES"
                onFirstFrame(renderer, version)
            }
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
