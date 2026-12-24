package com.nexora.app

import java.net.Socket

/** Socket de la sesión aprobada, conservado para la señalización WebRTC. */
object SessionSocket {
    @Volatile private var active: Socket? = null

    @Synchronized fun attach(socket: Socket) {
        close()
        active = socket
    }

    @Synchronized fun get(): Socket? = active?.takeIf { it.isConnected && !it.isClosed }

    @Synchronized fun close() {
        try { active?.close() } catch (_: Exception) {}
        active = null
    }
}
