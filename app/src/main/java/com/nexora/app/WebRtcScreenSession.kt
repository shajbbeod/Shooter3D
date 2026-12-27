package com.nexora.app

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.content.res.Configuration
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioPlaybackCaptureConfiguration
import android.media.AudioRecord
import android.media.AudioTrack
import android.os.Build
import org.webrtc.DataChannel
import java.nio.ByteBuffer
import android.view.OrientationEventListener
import org.json.JSONObject
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.ScreenCapturerAndroid
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceViewRenderer
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import org.webrtc.VideoSink
import org.webrtc.VideoFrame
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.io.OutputStreamWriter
import java.net.Socket
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference

/**
 * Peer-to-peer screen video. WebRTC transports media using DTLS-SRTP encryption;
 * the local TCP socket is used only for SDP/ICE signaling after PIN approval.
 */
class WebRtcScreenSession private constructor(
    private val context: Context,
    private val socket: Socket,
    private val broadcaster: Boolean,
    private val permissionData: Intent?,
    private val renderer: SurfaceViewRenderer?
) {
    private val main = Handler(Looper.getMainLooper())
    private val disconnectCheck = Runnable {
        if (!closed && peer?.iceConnectionState() == PeerConnection.IceConnectionState.DISCONNECTED) {
            fail("La conexión de vídeo permaneció desconectada. Comprueba que ambos teléfonos sigan en la misma Wi-Fi.")
        }
    }
    private val executor = Executors.newCachedThreadPool()
    private val writerExecutor = Executors.newSingleThreadExecutor()
    private val writeLock = Any()
    private val pendingCandidates = ConcurrentLinkedQueue<IceCandidate>()
    private val firstFrame = java.util.concurrent.atomic.AtomicBoolean(false)
    @Volatile private var remoteSink: VideoSink? = null
    @Volatile private var remoteDescriptionSet = false
    @Volatile private var closed = false
    private var egl: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peer: PeerConnection? = null
    private var capturer: ScreenCapturerAndroid? = null
    private var surfaceHelper: SurfaceTextureHelper? = null
    private var videoSource: VideoSource? = null
    private var localTrack: VideoTrack? = null
    private var orientationListener: OrientationEventListener? = null
    private var audioRecord: AudioRecord? = null
    private var audioTrack: AudioTrack? = null
    private var audioCaptureThread: Thread? = null
    private var audioDataChannel: DataChannel? = null
    private val audioPlaybackExecutor = Executors.newSingleThreadExecutor()
    @Volatile private var audioEnabled = true
    @Volatile private var audioVolume = 0.8f
    @Volatile private var lastLandscape: Boolean? = null

    fun start() {
        executor.execute {
            try {
                socket.soTimeout = 0
                initializeFactory()
                createPeer()
                startSignalingReader()
                if (broadcaster) startCaptureAndOffer()
                else main.post { onStatus?.invoke("Conectado al teléfono. Esperando oferta de vídeo…") }
            } catch (error: Exception) {
                main.post { onError?.invoke(error.message ?: "No se pudo iniciar el vídeo.") }
                close()
            }
        }
    }

    @Volatile var onError: ((String) -> Unit)? = null
    @Volatile var onStatus: ((String) -> Unit)? = null
    @Volatile var onFirstFrame: (() -> Unit)? = null
    @Volatile var onRemoteOrientation: ((Boolean) -> Unit)? = null

    private fun initializeFactory() {
        egl = EglBase.create()
        PeerConnectionFactory.initialize(
            PeerConnectionFactory.InitializationOptions.builder(context)
                .createInitializationOptions()
        )
        val eglContext = egl!!.eglBaseContext
        factory = PeerConnectionFactory.builder()
            .setVideoEncoderFactory(DefaultVideoEncoderFactory(eglContext, true, true))
            .setVideoDecoderFactory(DefaultVideoDecoderFactory(eglContext))
            .createPeerConnectionFactory()
        runOnMainThreadBlocking {
            renderer?.init(eglContext, null)
            renderer?.setEnableHardwareScaler(true)
            renderer?.setMirror(false)
        }
    }

    private fun createPeer() {
        val iceServers = listOf(
            PeerConnection.IceServer.builder("stun:stun.l.google.com:19302").createIceServer()
        )
        val config = PeerConnection.RTCConfiguration(iceServers).apply {
            sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
        }
        peer = factory?.createPeerConnection(config, object : PeerConnection.Observer {
            override fun onSignalingChange(state: PeerConnection.SignalingState) {
                main.post { onStatus?.invoke("Señalización: " + state.name) }
            }
            override fun onIceConnectionChange(state: PeerConnection.IceConnectionState) {
                main.post { onStatus?.invoke("Red de vídeo: " + state.name) }
                when (state) {
                    PeerConnection.IceConnectionState.CONNECTED,
                    PeerConnection.IceConnectionState.COMPLETED -> main.removeCallbacks(disconnectCheck)
                    PeerConnection.IceConnectionState.DISCONNECTED -> {
                        main.removeCallbacks(disconnectCheck)
                        main.postDelayed(disconnectCheck, 8000L)
                    }
                    PeerConnection.IceConnectionState.FAILED ->
                        main.post { fail("No se pudo establecer la conexión de vídeo. Comprueba la red Wi-Fi.") }
                    else -> Unit
                }
            }
            override fun onIceConnectionReceivingChange(receiving: Boolean) {}
            override fun onIceGatheringChange(state: PeerConnection.IceGatheringState) {}
            override fun onIceCandidate(candidate: IceCandidate) {
                send(JSONObject().put("type", "ice")
                    .put("sdp", candidate.sdp)
                    .put("mid", candidate.sdpMid)
                    .put("line", candidate.sdpMLineIndex))
            }
            override fun onIceCandidatesRemoved(candidates: Array<IceCandidate>) {}
            override fun onAddStream(stream: org.webrtc.MediaStream) {
                stream.videoTracks.firstOrNull()?.let { attachRemoteTrack(it) }
            }
            override fun onRemoveStream(stream: org.webrtc.MediaStream) {}
            override fun onDataChannel(channel: org.webrtc.DataChannel) { if (!broadcaster) attachAudioChannel(channel) }
            override fun onRenegotiationNeeded() {}
            override fun onAddTrack(receiver: org.webrtc.RtpReceiver, streams: Array<org.webrtc.MediaStream>) {
                (receiver.track() as? VideoTrack)?.let { attachRemoteTrack(it) }
            }
            override fun onTrack(transceiver: org.webrtc.RtpTransceiver) {
                (transceiver.receiver.track() as? VideoTrack)?.let { attachRemoteTrack(it) }
            }
        }) ?: error("No se pudo crear la conexión WebRTC.")
    }

    private fun attachRemoteTrack(track: VideoTrack) {
        main.post { onStatus?.invoke("Pista de vídeo recibida; esperando imagen…") }
        renderer?.let { view ->
            val sink = object : VideoSink {
                override fun onFrame(frame: VideoFrame) {
                    if (firstFrame.compareAndSet(false, true)) {
                        main.post { onFirstFrame?.invoke() }
                    }
                    view.onFrame(frame)
                }
            }
            remoteSink = sink
            main.post { track.addSink(sink) }
        }
    }

    private fun startCaptureAndOffer() {
        val permission = permissionData ?: error("Falta el permiso de captura de Android.")
        val source = factory!!.createVideoSource(true)
        videoSource = source
        surfaceHelper = SurfaceTextureHelper.create("NEXORA-ScreenCapture", egl!!.eglBaseContext)
        capturer = ScreenCapturerAndroid(permission, object : android.media.projection.MediaProjection.Callback() {
            override fun onStop() {
                main.post { onError?.invoke("La captura de pantalla fue detenida.") }
                close()
            }
        })
        capturer!!.initialize(surfaceHelper, context, source.capturerObserver)
        val initialLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        lastLandscape = initialLandscape
        val initialWidth = if (initialLandscape) 854 else 480
        val initialHeight = if (initialLandscape) 480 else 854
        capturer!!.startCapture(initialWidth, initialHeight, 24)
        if (Build.VERSION.SDK_INT >= 29) {
            audioDataChannel = peer!!.createDataChannel("NEXORA_AUDIO", DataChannel.Init())
            startPlaybackAudioCapture()
        } else { main.post { onStatus?.invoke("Audio interno requiere Android 10 o superior; el vídeo sigue disponible.") } }
        send(JSONObject().put("type", "orientation").put("landscape", initialLandscape))
        orientationListener = object : OrientationEventListener(context) {
            override fun onOrientationChanged(degrees: Int) {
                if (degrees == ORIENTATION_UNKNOWN) return
                val landscape = degrees in 60..120 || degrees in 240..300
                if (lastLandscape == landscape) return
                lastLandscape = landscape
                val width = if (landscape) 854 else 480
                val height = if (landscape) 480 else 854
                try { capturer?.changeCaptureFormat(width, height, 24) } catch (_: Exception) {}
                send(JSONObject().put("type", "orientation").put("landscape", landscape))
            }
        }.also { it.enable() }
        localTrack = factory!!.createVideoTrack("NEXORA_SCREEN", source).also {
            it.setEnabled(true)
            peer!!.addTrack(it, listOf("NEXORA_STREAM"))
        }
        peer!!.createOffer(object : BaseSdpObserver() {
            override fun onCreateSuccess(description: SessionDescription) {
                peer?.setLocalDescription(object : BaseSdpObserver() {
                    override fun onSetSuccess() {
                        send(JSONObject().put("type", "offer").put("sdp", description.description))
                    }
                    override fun onSetFailure(error: String) { fail("No se pudo preparar la oferta: $error") }
                }, description)
            }
            override fun onCreateFailure(error: String) { fail("No se pudo crear la oferta: $error") }
        }, MediaConstraints())
    }

    fun setAudioEnabled(enabled: Boolean) { audioEnabled = enabled }
    fun setAudioVolume(volume: Float) { audioVolume = volume.coerceIn(0f, 1f) }

    // Controles locales del receptor: no detienen ni alteran la imagen recibida.
    fun setRemoteAudioPlaybackEnabled(enabled: Boolean) {
        try {
            if (enabled) audioTrack?.setVolume(remoteAudioVolume)
            else audioTrack?.setVolume(0f)
        } catch (_: Exception) {}
    }
    @Volatile private var remoteAudioVolume = 0.8f
    fun setRemoteAudioVolume(volume: Float) {
        remoteAudioVolume = volume.coerceIn(0f, 1f)
        try { audioTrack?.setVolume(remoteAudioVolume) } catch (_: Exception) {}
    }

    @androidx.annotation.RequiresApi(29)
    private fun startPlaybackAudioCapture() {
        try {
            val projection = capturer?.mediaProjection ?: throw IllegalStateException("No se pudo obtener la sesión autorizada de captura.")
            val config = AudioPlaybackCaptureConfiguration.Builder(projection)
                .addMatchingUsage(AudioAttributes.USAGE_MEDIA)
                .addMatchingUsage(AudioAttributes.USAGE_GAME)
                .addMatchingUsage(AudioAttributes.USAGE_UNKNOWN).build()
            val format = AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_IN_MONO).build()
            val minSize = AudioRecord.getMinBufferSize(48000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val record = AudioRecord.Builder().setAudioFormat(format)
                .setBufferSizeInBytes(minSize.coerceAtLeast(3840) * 2)
                .setAudioPlaybackCaptureConfig(config).build()
            if (record.state != AudioRecord.STATE_INITIALIZED) { record.release(); throw IllegalStateException("Android no pudo iniciar la captura de audio interno.") }
            audioRecord = record
            record.startRecording()
            audioCaptureThread = Thread({
                val pcm = ByteArray(1920)
                while (!closed && record.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                    val count = record.read(pcm, 0, pcm.size, AudioRecord.READ_BLOCKING)
                    if (count <= 0 || !audioEnabled) continue
                    val channel = audioDataChannel ?: continue
                    if (channel.state() != DataChannel.State.OPEN || channel.bufferedAmount() > 65536L) continue
                    val scaled = ByteArray(count)
                    var i = 0
                    while (i + 1 < count) {
                        val sample = ((pcm[i].toInt() and 0xff) or (pcm[i + 1].toInt() shl 8)).toShort()
                        val adjusted = (sample * audioVolume).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        scaled[i] = adjusted.toByte()
                        scaled[i + 1] = (adjusted.toInt() shr 8).toByte()
                        i += 2
                    }
                    try { channel.send(DataChannel.Buffer(ByteBuffer.wrap(scaled), false)) } catch (_: Exception) {}
                }
            }, "NEXORA-AudioCapture").apply { isDaemon = true; start() }
        } catch (error: Exception) {
            main.post { onStatus?.invoke("Audio interno no disponible: " + (error.message ?: "permiso o app no compatible") + ". El vídeo continúa.") }
        }
    }

    private fun attachAudioChannel(channel: DataChannel) {
        audioDataChannel = channel
        val minSize = AudioTrack.getMinBufferSize(48000, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val track = AudioTrack.Builder()
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(48000).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
            .setBufferSizeInBytes(minSize.coerceAtLeast(3840) * 2).setTransferMode(AudioTrack.MODE_STREAM).build()
        audioTrack = track
        track.play()
        channel.registerObserver(object : DataChannel.Observer {
            override fun onBufferedAmountChange(previousAmount: Long) {}
            override fun onStateChange() {}
            override fun onMessage(buffer: DataChannel.Buffer) {
                if (buffer.binary) {
                    val bytes = ByteArray(buffer.data.remaining())
                    buffer.data.get(bytes)
                    audioPlaybackExecutor.execute {
                        try { if (track.playState == AudioTrack.PLAYSTATE_PLAYING) track.write(bytes, 0, bytes.size, AudioTrack.WRITE_BLOCKING) } catch (_: Exception) {}
                    }
                }
            }
        })
    }

    private fun startSignalingReader() {
        main.post { onStatus?.invoke("Esperando señal del teléfono emisor…") }
        executor.execute {
            try {
                val reader = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8))
                while (!closed) {
                    val line = reader.readLine() ?: break
                    handleSignal(JSONObject(line))
                }
                if (!closed) main.post { onError?.invoke("El otro teléfono cerró la sesión.") }
            } catch (error: Exception) {
                if (!closed) main.post { onError?.invoke("Se perdió la señalización: ${error.message ?: "error de red"}") }
            }
        }
    }

    private fun handleSignal(message: JSONObject) {
        when (message.optString("type")) {
            "offer" -> {
                if (broadcaster) return
                val description = SessionDescription(SessionDescription.Type.OFFER, message.getString("sdp"))
                peer?.setRemoteDescription(object : BaseSdpObserver() {
                    override fun onSetSuccess() {
                        remoteDescriptionSet = true
                        drainCandidates()
                        peer?.createAnswer(object : BaseSdpObserver() {
                            override fun onCreateSuccess(answer: SessionDescription) {
                                peer?.setLocalDescription(object : BaseSdpObserver() {
                                    override fun onSetSuccess() {
                                        send(JSONObject().put("type", "answer").put("sdp", answer.description))
                                    }
                                    override fun onSetFailure(error: String) { fail("No se pudo responder: $error") }
                                }, answer)
                            }
                            override fun onCreateFailure(error: String) { fail("No se pudo crear la respuesta: $error") }
                        }, MediaConstraints())
                    }
                    override fun onSetFailure(error: String) { fail("Oferta inválida: $error") }
                }, description)
            }
            "answer" -> {
                if (!broadcaster) return
                val description = SessionDescription(SessionDescription.Type.ANSWER, message.getString("sdp"))
                peer?.setRemoteDescription(object : BaseSdpObserver() {
                    override fun onSetSuccess() {
                        remoteDescriptionSet = true
                        drainCandidates()
                    }
                    override fun onSetFailure(error: String) { fail("Respuesta inválida: $error") }
                }, description)
            }
            "orientation" -> {
                if (!broadcaster && message.has("landscape")) {
                    val landscape = message.optBoolean("landscape")
                    main.post { onRemoteOrientation?.invoke(landscape) }
                }
            }
            "ice" -> {
                val candidate = IceCandidate(
                    message.optString("mid"),
                    message.optInt("line"),
                    message.optString("sdp")
                )
                if (remoteDescriptionSet) peer?.addIceCandidate(candidate)
                else pendingCandidates.add(candidate)
            }
        }
    }

    private fun drainCandidates() {
        while (true) {
            val candidate = pendingCandidates.poll() ?: break
            peer?.addIceCandidate(candidate)
        }
    }

    private fun send(message: JSONObject) {
        if (closed) return
        writerExecutor.execute {
            try {
                synchronized(writeLock) {
                    val writer = PrintWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true)
                    writer.println(message.toString())
                    if (writer.checkError()) throw IllegalStateException("No se pudo enviar señalización.")
                }
            } catch (error: Exception) {
                fail("No se pudo enviar señalización: ${error.message ?: "error"}")
            }
        }
    }

    /** SurfaceViewRenderer requires initialization and release on Android's main thread. */
    private fun runOnMainThreadBlocking(action: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            action()
            return
        }
        val latch = CountDownLatch(1)
        val failure = AtomicReference<Throwable?>(null)
        main.post {
            try { action() } catch (error: Throwable) { failure.set(error) }
            finally { latch.countDown() }
        }
        latch.await()
        failure.get()?.let { throw IllegalStateException("Falló una operación del visor en el hilo principal.", it) }
    }

    private fun fail(message: String) {
        main.post { onError?.invoke(message) }
        close()
    }

    fun close() {
        if (closed) return
        closed = true
        main.removeCallbacks(disconnectCheck)
        orientationListener?.disable()
        orientationListener = null
        try { audioRecord?.stop() } catch (_: Exception) {}
        try { audioRecord?.release() } catch (_: Exception) {}
        audioRecord = null
        try { audioTrack?.pause(); audioTrack?.flush(); audioTrack?.release() } catch (_: Exception) {}
        audioTrack = null
        try { audioDataChannel?.close(); audioDataChannel?.dispose() } catch (_: Exception) {}
        audioDataChannel = null
        audioCaptureThread?.interrupt()
        audioCaptureThread = null
        audioPlaybackExecutor.shutdownNow()
        executor.execute {
            try { capturer?.stopCapture() } catch (_: Exception) {}
            try { capturer?.dispose() } catch (_: Exception) {}
            try { surfaceHelper?.dispose() } catch (_: Exception) {}
            try { peer?.close() } catch (_: Exception) {}
            try { peer?.dispose() } catch (_: Exception) {}
            try { localTrack?.dispose() } catch (_: Exception) {}
            try { videoSource?.dispose() } catch (_: Exception) {}
            try { factory?.dispose() } catch (_: Exception) {}
            try { runOnMainThreadBlocking { renderer?.release() } } catch (_: Exception) {}
            try { egl?.release() } catch (_: Exception) {}
            SessionSocket.close()
            writerExecutor.shutdown()
            executor.shutdown()
        }
    }

    private abstract class BaseSdpObserver : SdpObserver {
        override fun onCreateSuccess(description: SessionDescription) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(error: String) {}
        override fun onSetFailure(error: String) {}
    }

    companion object {
        fun broadcaster(context: Context, permissionData: Intent): WebRtcScreenSession {
            val socket = SessionSocket.get() ?: error("No existe una sesión aprobada.")
            return WebRtcScreenSession(context.applicationContext, socket, true, permissionData, null)
        }
        fun viewer(context: Context, renderer: SurfaceViewRenderer): WebRtcScreenSession {
            val socket = SessionSocket.get() ?: error("No existe una sesión aprobada.")
            return WebRtcScreenSession(context.applicationContext, socket, false, null, renderer)
        }
    }
}
