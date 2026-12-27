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

        // Panel discreto del receptor: cerrado deja solo una pestaña en el borde derecho.
        val panel = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(18, 18, 18, 18)
            setBackgroundColor(Color.argb(238, 8, 28, 48))
            visibility = View.GONE
        }
        val panelTitle = TextView(this).apply {
            text = "CONTROLES"
            textSize = 12f
            setTextColor(Color.rgb(139, 210, 255))
            typeface = Typeface.DEFAULT_BOLD
        }
        panel.addView(panelTitle)
        val audioSwitch = android.widget.Switch(this).apply {
            text = "Audio del emisor"
            setTextColor(Color.WHITE)
            isChecked = true
        }
        panel.addView(audioSwitch)
        val volumeLabel = TextView(this).apply {
            text = "Volumen"
            textSize = 12f
            setTextColor(Color.LTGRAY)
        }
        panel.addView(volumeLabel)
        val volume = android.widget.SeekBar(this).apply { max = 100; progress = 80 }
        panel.addView(volume)
        val stopView = TextView(this).apply {
            text = "Desconectar"
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setPadding(12, 18, 12, 8)
            isClickable = true
            setOnClickListener { showDisconnectAnimation("Has cerrado la visualización.") }
        }
        panel.addView(stopView)
        val panelParams = FrameLayout.LayoutParams(230, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.RIGHT or Gravity.CENTER_VERTICAL).apply { rightMargin = 52 }
        root.addView(panel, panelParams)
        val panelHandle = TextView(this).apply {
            text = "‹"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(20, 92, 150))
            alpha = 0.62f
            contentDescription = "Abrir controles de audio"
            isClickable = true
            isFocusable = true
        }
        val handleParams = FrameLayout.LayoutParams(42, 76,
            Gravity.RIGHT or Gravity.CENTER_VERTICAL).apply { rightMargin = 0 }
        root.addView(panelHandle, handleParams)
        panelHandle.setOnClickListener {
            val opening = panel.visibility != View.VISIBLE
            panel.visibility = if (opening) View.VISIBLE else View.GONE
            panelHandle.text = if (opening) "›" else "‹"
            panelHandle.alpha = if (opening) 1f else 0.62f
        }
        audioSwitch.setOnCheckedChangeListener { _, enabled -> session?.setRemoteAudioPlaybackEnabled(enabled) }
        volume.setOnSeekBarChangeListener(object : android.widget.SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) session?.setRemoteAudioVolume(progress / 100f)
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })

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
