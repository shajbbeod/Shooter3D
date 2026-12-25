package com.nexora.app

/** Removes a discovered device when Android NSD reports that its service disappeared. */
internal fun removeDiscoveredPeer(
    peers: MutableList<LocalPairingManager.Peer>,
    serviceName: String
): Boolean = peers.removeAll { it.name == serviceName }
