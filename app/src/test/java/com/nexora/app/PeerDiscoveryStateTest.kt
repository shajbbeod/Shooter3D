package com.nexora.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PeerDiscoveryStateTest {
    @Test
    fun removesPeerWhenItsNsdServiceIsLost() {
        val peers = mutableListOf(
            LocalPairingManager.Peer("NEXORA-A", "192.168.1.2", 41000),
            LocalPairingManager.Peer("NEXORA-B", "192.168.1.3", 41001)
        )

        val removed = removeDiscoveredPeer(peers, "NEXORA-A")

        assertTrue(removed)
        assertEquals(listOf("NEXORA-B"), peers.map { it.name })
    }

    @Test
    fun ignoresResolveResultAfterServiceHasDisappeared() {
        val activeServices = mutableSetOf("NEXORA-B")

        assertFalse(shouldPublishResolvedService(activeServices, "NEXORA-A"))
        assertTrue(shouldPublishResolvedService(activeServices, "NEXORA-B"))
    }

    @Test
    fun returnsFalseWhenLostServiceIsNotInList() {
        val peers = mutableListOf(LocalPairingManager.Peer("NEXORA-B", "192.168.1.3", 41001))

        val removed = removeDiscoveredPeer(peers, "NEXORA-A")

        assertFalse(removed)
        assertEquals(1, peers.size)
    }
}
