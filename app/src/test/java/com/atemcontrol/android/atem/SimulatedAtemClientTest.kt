package com.atemcontrol.android.atem

import org.junit.Assert.assertEquals
import org.junit.Test

class SimulatedAtemClientTest {

    @Test
    fun `connect, switch program and preview, cut, aux routing, and rename input`() {
        val client = SimulatedAtemClient()
        client.connect(AtemDiscoveryManager.DEMO_DEVICES.first())

        assertEquals(ConnectionState.CONNECTED, client.state.value.connectionState)
        assertEquals(1, client.state.value.activeMe.programInput)
        assertEquals(2, client.state.value.activeMe.previewInput)

        client.setPreviewInput(0, 4)
        assertEquals(4, client.state.value.activeMe.previewInput)

        client.performCut(0)
        assertEquals(4, client.state.value.activeMe.programInput)
        assertEquals(1, client.state.value.activeMe.previewInput)

        client.setAuxSource(0, 3)
        assertEquals(3, client.state.value.auxOutputs[0]?.sourceInputId)

        client.renameInput(4, "Close Up", "CU")
        assertEquals("Close Up", client.state.value.inputs[4]?.longName)
        assertEquals("CU", client.state.value.inputs[4]?.shortName)
    }
}
