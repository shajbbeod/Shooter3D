package com.nexora.app

import android.app.Activity
import android.os.Bundle
import android.view.WindowManager
import android.widget.Toast
import org.webrtc.SurfaceViewRenderer

class ScreenViewerActivity : Activity() {
    private var session: WebRtcScreenSession? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val renderer = SurfaceViewRenderer(this)
        renderer.setScalingType(org.webrtc.RendererCommon.ScalingType.SCALE_ASPECT_FIT)
        setContentView(renderer)
        try {
            session = WebRtcScreenSession.viewer(this, renderer).also { active ->
                active.onError = { message ->
                    runOnUiThread {
                        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                        finish()
                    }
                }
                active.start()
            }
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "No se pudo abrir el vídeo.", Toast.LENGTH_LONG).show()
            finish()
        }
    }

    override fun onDestroy() {
        session?.close()
        session = null
        super.onDestroy()
    }
}
