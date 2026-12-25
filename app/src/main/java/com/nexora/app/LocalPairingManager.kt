package com.nexora.app

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.PrintWriter
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledFuture
import java.util.concurrent.TimeUnit

/**
 * Descubrimiento y emparejamiento inicial en la misma Wi-Fi.
 * Solo valida el PIN y el consentimiento; no transmite imágenes ni vídeo.
 */
class LocalPairingManager(context: Context) {
    data class Peer(val name: String, val host: String, val port: Int)

    interface Listener {
        fun onPeerFound(peer: Peer)
        fun onPeerLost(serviceName: String)
        fun onPairRequest(peer: Peer)
        fun onPairResult(success: Boolean, message: String)
        fun onError(message: String)
    }

    private val appContext = context.applicationContext
    private val nsd = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private val mainHandler = Handler(Looper.getMainLooper())
    private val executor = Executors.newCachedThreadPool()
    private val scheduler = Executors.newSingleThreadScheduledExecutor()

    @Volatile private var hosting = false
    @Volatile private var currentPin: String? = null
    @Volatile private var server: ServerSocket? = null
    @Volatile private var pendingSocket: Socket? = null
    @Volatile private var pendingPinValid = false
    private var pendingTimeout: ScheduledFuture<*>? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    private fun post(block: () -> Unit) = mainHandler.post(block)

    fun startHosting(deviceName: String, listener: Listener): String {
        stopDiscovery()
        stopHosting()
        hosting = true
        val pin = (100000 + SecureRandom().nextInt(900000)).toString()
        currentPin = pin

        executor.execute {
            try {
                val socketServer = ServerSocket(0)
                if (!hosting) {
                    socketServer.close()
                    return@execute
                }
                server = socketServer
                val service = NsdServiceInfo().apply {
                    serviceName = deviceName.take(40).ifBlank { "NEXORA" }
                    serviceType = SERVICE_TYPE
                    port = socketServer.localPort
                    setAttribute("v", "1")
                }
                val regListener = object : NsdManager.RegistrationListener {
                    override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                        post { listener.onError("No se pudo anunciar NEXORA en la red Wi-Fi ($errorCode).") }
                    }
                    override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceRegistered(info: NsdServiceInfo) {}
                    override fun onServiceUnregistered(info: NsdServiceInfo) {}
                }
                registration = regListener
                nsd.registerService(service, NsdManager.PROTOCOL_DNS_SD, regListener)

                while (hosting && !socketServer.isClosed) {
                    val client = socketServer.accept()
                    executor.execute {
                        try {
                            client.soTimeout = REQUEST_TIMEOUT_MS.toInt()
                            val request = BufferedReader(InputStreamReader(client.getInputStream(), Charsets.UTF_8)).readLine().orEmpty()
                            val parts = request.split("|")
                            if (parts.size == 2 && parts[0] == "NEXORA_PAIR" && parts[1].length == 6 && parts[1].all(Char::isDigit)) {
                                synchronized(this) {
                                    pendingTimeout?.cancel(false)
                                    try { pendingSocket?.close() } catch (_: Exception) {}
                                    pendingSocket = client
                                    pendingPinValid = parts[1] == currentPin
                                    pendingTimeout = scheduler.schedule({
                                        val expired = synchronized(this) {
                                            if (pendingSocket === client) {
                                                pendingSocket = null
                                                pendingPinValid = false
                                                try { client.close() } catch (_: Exception) {}
                                                true
                                            } else false
                                        }
                                        if (expired) post { listener.onPairResult(false, "La solicitud expiró. Pide que vuelvan a intentar.") }
                                    }, REQUEST_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                                }
                                post {
                                    listener.onPairRequest(Peer("Teléfono cercano", client.inetAddress.hostAddress ?: "", client.port))
                                }
                            } else {
                                client.close()
                            }
                        } catch (_: Exception) {
                            try { client.close() } catch (_: Exception) {}
                        }
                    }
                }
            } catch (e: Exception) {
                if (hosting) post { listener.onError("No se pudo iniciar la conexión local: ${e.message ?: "error de red"}.") }
            }
        }
        return pin
    }

    fun approvePendingPair(approved: Boolean, listener: Listener) {
        val (socket, validPin) = synchronized(this) {
            val currentSocket = pendingSocket
            val pinWasValid = pendingPinValid
            pendingSocket = null
            pendingPinValid = false
            pendingTimeout?.cancel(false)
            pendingTimeout = null
            currentSocket to pinWasValid
        }
        if (socket == null) {
            post { listener.onPairResult(false, "La solicitud ya no está disponible.") }
            return
        }
        executor.execute {
            try {
                val accepted = approved && validPin
                PrintWriter(OutputStreamWriter(socket.getOutputStream(), Charsets.UTF_8), true).println(if (accepted) "NEXORA_OK" else "NEXORA_DENIED")
                if (accepted) { socket.soTimeout = 0; SessionSocket.attach(socket) } else socket.close()
                post {
                    listener.onPairResult(
                        accepted,
                        if (accepted) "Dispositivo emparejado en la red local."
                        else if (approved) "PIN incorrecto. Comprueba el código e inténtalo de nuevo."
                        else "Solicitud rechazada."
                    )
                }
            } catch (_: Exception) {
                try { socket.close() } catch (_: Exception) {}
                post { listener.onPairResult(false, "No se pudo completar el emparejamiento.") }
            }
        }
    }

    fun discover(listener: Listener) {
        stopDiscovery()
        try {
            multicastLock = wifiManager.createMulticastLock("NEXORA-mdns").apply {
                setReferenceCounted(false)
                acquire()
            }
        } catch (_: Exception) {}

        val activeServiceNames = java.util.Collections.synchronizedSet(mutableSetOf<String>())
        val found = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) {}
            override fun onStartDiscoveryFailed(type: String, errorCode: Int) {
                post { listener.onError("No se pudo buscar dispositivos ($errorCode).") }
                stopDiscovery()
            }
            override fun onStopDiscoveryFailed(type: String, errorCode: Int) { stopDiscovery() }
            override fun onDiscoveryStopped(type: String) {}
            override fun onServiceLost(info: NsdServiceInfo) {
                activeServiceNames.remove(info.serviceName)
                post { listener.onPeerLost(info.serviceName) }
            }
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceType != SERVICE_TYPE) return
                activeServiceNames.add(info.serviceName)
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress ?: return
                        if (shouldPublishResolvedService(activeServiceNames, serviceInfo.serviceName)) {
                            post { listener.onPeerFound(Peer(serviceInfo.serviceName, host, serviceInfo.port)) }
                        }
                    }
                })
            }
        }
        discovery = found
        try {
            nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, found)
        } catch (_: Exception) {
            post { listener.onError("No se pudo iniciar la búsqueda local.") }
            stopDiscovery()
        }
    }

    fun requestPair(peer: Peer, pin: String, listener: Listener) {
        executor.execute {
            try {
                val socket = Socket()
                try {
                    socket.connect(InetSocketAddress(peer.host, peer.port), CONNECT_TIMEOUT_MS)
                    socket.soTimeout = REQUEST_TIMEOUT_MS.toInt()
                    PrintWriter(socket.getOutputStream(), true, Charsets.UTF_8).println("NEXORA_PAIR|$pin")
                    val response = BufferedReader(InputStreamReader(socket.getInputStream(), Charsets.UTF_8)).readLine()
                    val success = response == "NEXORA_OK"
                    if (success) {
                        socket.soTimeout = 0
                        SessionSocket.attach(socket)
                    } else {
                        socket.close()
                    }
                    post {
                        listener.onPairResult(
                            success,
                            if (success) "Emparejamiento confirmado. Preparando vídeo…"
                            else "El otro teléfono rechazó la solicitud o el PIN no coincide."
                        )
                    }
                } catch (e: Exception) {
                    try { socket.close() } catch (_: Exception) {}
                    throw e
                }
            } catch (_: Exception) {
                post { listener.onPairResult(false, "No se pudo conectar. Comprueba que ambos teléfonos estén en la misma Wi-Fi y vuelve a intentarlo.") }
            }
        }
    }

    fun stopDiscovery() {
        discovery?.let {
            try { nsd.stopServiceDiscovery(it) } catch (_: Exception) {}
        }
        discovery = null
        try { multicastLock?.let { if (it.isHeld) it.release() } } catch (_: Exception) {}
        multicastLock = null
    }

    fun stopHosting() {
        hosting = false
        synchronized(this) {
            pendingTimeout?.cancel(false)
            pendingTimeout = null
            try { pendingSocket?.close() } catch (_: Exception) {}
            pendingSocket = null
            pendingPinValid = false
        }
        try { server?.close() } catch (_: Exception) {}
        server = null
        registration?.let {
            try { nsd.unregisterService(it) } catch (_: Exception) {}
        }
        registration = null
        currentPin = null
    }

    fun close() {
        stopDiscovery()
        stopHosting()
        executor.shutdownNow()
        scheduler.shutdownNow()
    }

    companion object {
        private const val SERVICE_TYPE = "_nexora._tcp."
        private const val CONNECT_TIMEOUT_MS = 8000
        private const val REQUEST_TIMEOUT_MS = 15000L
    }
}
