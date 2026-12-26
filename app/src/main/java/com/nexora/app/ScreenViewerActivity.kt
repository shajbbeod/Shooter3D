package com.nexora.app

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import org.webrtc.SurfaceViewRenderer

class ScreenViewerActivity : Activity() {
    private var session: WebRtcScreenSession? = null
    private lateinit var disconnectOverlay: TextView
    private lateinit var connectionStatus: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private var disconnecting = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val renderer = SurfaceViewRenderer(this).apply {
            setScalingType(org.webrtc.RendererCommon.ScalingType.SCALE_ASPECT_FIT)
        }
        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.rgb(6, 20, 38))
            addView(renderer, FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            ))
        }

        connectionStatus = TextView(this).apply {
            text = "Iniciando conexión…"
            textSize = 14f
            setTextColor(Color.WHITE)
            setPadding(28, 18, 28, 18)
            setBackgroundColor(Color.rgb(12, 38, 62))
            gravity = Gravity.CENTER
        }
        root.addView(connectionStatus, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP
        ))

        val disconnectButton = TextView(this).apply {
            text = "Desconectar"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(44, 24, 44, 24)
            setBackgroundColor(Color.rgb(20, 92, 150))
            contentDescription = "Desconectar de la pantalla compartida"
            isClickable = true
            isFocusable = true
            setOnClickListener {
                showDisconnectAnimation("Has cerrado la visualización.")
            }
        }
        val buttonParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        ).apply {
            bottomMargin = 48
        }
        root.addView(disconnectButton, buttonParams)

        disconnectOverlay = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 19f
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
            setBackgroundColor(Color.rgb(6, 20, 38))
            text = "Conexión finalizada"
            alpha = 0f
            scaleX = 0.88f
            scaleY = 0.88f
            visibility = View.GONE
        }
        root.addView(disconnectOverlay, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.MATCH_PARENT,
            FrameLayout.LayoutParams.MATCH_PARENT
        ))
        setContentView(root)

        try {
            session = WebRtcScreenSession.viewer(this, renderer).also { active ->
                active.onError = { message -> runOnUiThread { showDisconnectAnimation(message) } }
                active.onStatus = { message -> runOnUiThread {
                    if (!disconnecting) connectionStatus.text = message
                } }
                active.onFirstFrame = { runOnUiThread {
                    if (!disconnecting) connectionStatus.text = "EN DIRECTO · Pantalla recibida"
                } }
                active.onRemoteOrientation = { landscape -> runOnUiThread {
                    if (!disconnecting && !isFinishing) {
                        val target = if (landscape) ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
                                     else ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        if (requestedOrientation != target) requestedOrientation = target
                    }
                } }
                active.start()
            }
        } catch (error: Exception) {
            showDisconnectAnimation(error.message ?: "No se pudo abrir el vídeo.")
        }
    }

    private fun showDisconnectAnimation(message: String) {
        if (disconnecting || isFinishing || isDestroyed) return
        disconnecting = true
        session?.close()
        session = null
        disconnectOverlay.text = "Conexión finalizada\n$message"
        disconnectOverlay.visibility = View.VISIBLE
        disconnectOverlay.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(420L)
            .withEndAction { mainHandler.postDelayed({ if (!isFinishing) finish() }, 650L) }
            .start()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        session?.close()
        session = null
        super.onDestroy()
    }
}
