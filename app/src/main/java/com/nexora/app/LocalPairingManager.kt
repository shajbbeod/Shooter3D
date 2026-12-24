package com.nexora.app

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.PrintWriter
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.Executors

/**
 * Descubrimiento y emparejamiento inicial para teléfonos conectados a la misma Wi-Fi.
 * No transmite imágenes: únicamente descubre el servicio y valida el PIN de la sesión.
 */
class LocalPairingManager(context: Context) {
    data class Peer(val name: String, val host: String, val port: Int)

    interface Listener {
        fun onPeerFound(peer: Peer)
        fun onPairRequest(peer: Peer)
        fun onPairResult(success: Boolean, message: String)
        fun onError(message: String)
    }

    private val appContext = context.applicationContext
    private val nsd = appContext.getSystemService(Context.NSD_SERVICE) as NsdManager
    private val wifiManager = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null
    private val executor = Executors.newCachedThreadPool()
    private var server: ServerSocket? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    @Volatile private var active = true
    @Volatile private var currentPin: String? = null
    @Volatile private var pendingSocket: Socket? = null
    @Volatile private var pendingPinValid: Boolean = false

    fun startHosting(deviceName: String, listener: Listener): String {
        stopDiscovery()
        stopHosting()
        active = true
        val pin = (100000 + SecureRandom().nextInt(900000)).toString()
        currentPin = pin
        executor.execute {
            try {
                val socketServer = ServerSocket(0)
                server = socketServer
                val service = NsdServiceInfo().apply {
                    serviceName = deviceName.take(40).ifBlank { "NEXORA" }
                    serviceType = SERVICE_TYPE
                    port = socketServer.localPort
                    setAttribute("v", "1")
                }
                val regListener = object : NsdManager.RegistrationListener {
                    override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                        listener.onError("No se pudo anunciar NEXORA en la red Wi-Fi ($errorCode).")
                    }
                    override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceRegistered(info: NsdServiceInfo) {}
                    override fun onServiceUnregistered(info: NsdServiceInfo) {}
                }
                registration = regListener
                nsd.registerService(service, NsdManager.PROTOCOL_DNS_SD, regListener)
                while (active && !socketServer.isClosed) {
                    val client = socketServer.accept()
                    executor.execute {
                        try {
                            val reader = BufferedReader(InputStreamReader(client.getInputStream()))
                            val request = reader.readLine() ?: ""
                            val parts = request.split("|")
                            if (parts.size == 2 && parts[0] == "NEXORA_PAIR") {
                                synchronized(this) {
                                    val previous = pendingSocket
                                    pendingSocket = client
                                    try { if (previous !== client) previous?.close() } catch (_: Exception) {}
                                    pendingPinValid = parts[1] == currentPin
                                }
                                listener.onPairRequest(Peer("Teléfono cercano", client.inetAddress.hostAddress ?: "", client.port))
                            } else {
                                client.close()
                            }
                        } catch (_: Exception) {
                            try { client.close() } catch (_: Exception) {}
                        }
                    }
                }
            } catch (e: Exception) {
                if (active) listener.onError("No se pudo iniciar la conexión local: ${e.message ?: "error de red"}.")
            }
        }
        return pin
    }

    fun approvePendingPair(approved: Boolean, listener: Listener) {
        val socket = pendingSocket
        if (socket == null) {
            listener.onPairResult(false, "La solicitud ya no está disponible.")
            return
        }
        executor.execute {
            try {
                val valid = approved && pendingPinValid
                PrintWriter(socket.getOutputStream(), true).println(if (valid) "NEXORA_OK" else "NEXORA_DENIED")
                socket.close()
                pendingSocket = null
                pendingPinValid = false
                listener.onPairResult(valid, if (valid) "Dispositivo emparejado en la red local." else "Solicitud rechazada o PIN incorrecto.")
            } catch (e: Exception) {
                listener.onPairResult(false, "No se pudo completar el emparejamiento.")
            }
        }
    }

    fun discover(listener: Listener) {
        stopDiscovery()
        active = true
        try {
            multicastLock = wifiManager.createMulticastLock("NEXORA-mdns").apply { setReferenceCounted(false); acquire() }
        } catch (_: Exception) {}
        val found = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) {}
            override fun onStartDiscoveryFailed(type: String, errorCode: Int) {
                listener.onError("No se pudo buscar dispositivos ($errorCode).")
                stopDiscovery()
            }
            override fun onStopDiscoveryFailed(type: String, errorCode: Int) { stopDiscovery() }
            override fun onDiscoveryStopped(type: String) {}
            override fun onServiceLost(info: NsdServiceInfo) {}
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceType != SERVICE_TYPE) return
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress ?: return
                        listener.onPeerFound(Peer(serviceInfo.serviceName, host, serviceInfo.port))
                    }
                })
            }
        }
        discovery = found
        try {
            nsd.discoverServices(SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, found)
        } catch (e: Exception) {
            listener.onError("No se pudo iniciar la búsqueda local.")
        }
    }

    fun requestPair(peer: Peer, pin: String, listener: Listener) {
        executor.execute {
            try {
                Socket(peer.host, peer.port).use { socket ->
                    socket.soTimeout = 10000
                    PrintWriter(socket.getOutputStream(), true).println("NEXORA_PAIR|$pin")
                    val response = BufferedReader(InputStreamReader(socket.getInputStream())).readLine()
                    val success = response == "NEXORA_OK"
                    listener.onPairResult(success, if (success) "Emparejamiento confirmado." else "El otro teléfono rechazó la solicitud o el PIN no coincide.")
                }
            } catch (e: Exception) {
                listener.onPairResult(false, "No se pudo conectar. Comprueba que ambos teléfonos estén en la misma Wi-Fi.")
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
        active = false
        try { pendingSocket?.close() } catch (_: Exception) {}
        pendingSocket = null
        pendingPinValid = false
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
    }

    companion object {
        private const val SERVICE_TYPE = "_nexora._tcp."
    }
}
