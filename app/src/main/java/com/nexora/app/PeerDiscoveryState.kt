package com.nexora.app

/** Avoids publishing a resolved NSD result after its service has already disappeared. */
internal fun shouldPublishResolvedService(activeServiceNames: Set<String>, serviceName: String): Boolean =
    serviceName in activeServiceNames

/** Removes a discovered device when Android NSD reports that its service disappeared. */
internal fun removeDiscoveredPeer(
    peers: MutableList<LocalPairingManager.Peer>,
    serviceName: String
): Boolean = peers.removeAll { it.name == serviceName }
