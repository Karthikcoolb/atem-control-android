package com.atemcontrol.android.data

import com.atemcontrol.android.atem.AtemInput
import com.atemcontrol.android.atem.InternalPortType
import org.junit.Assert.assertEquals
import org.junit.Test

class ButtonLayoutMapperTest {

    private val sampleInputs = mapOf(
        0 to AtemInput(0, "Black", "BLK", internalPortType = InternalPortType.BLACK),
        1 to AtemInput(1, "Camera 1", "CAM1", internalPortType = InternalPortType.EXTERNAL),
        2 to AtemInput(2, "Camera 2", "CAM2", internalPortType = InternalPortType.EXTERNAL),
        3010 to AtemInput(3010, "Media Player 1", "MP1", internalPortType = InternalPortType.MEDIA_PLAYER_FILL),
        10010 to AtemInput(10010, "Program", "PGM", internalPortType = InternalPortType.ME_OUTPUT)
    )

    @Test
    fun `default layout orders cameras first and excludes ME_OUTPUT`() {
        val buttons = ButtonLayoutMapper.buildOrderedButtons(sampleInputs, emptyMap())
        assertEquals(listOf("1", "2", "BLK", "MP1"), buttons.map { it.buttonNumber })
    }

    @Test
    fun `custom layout applies labels, order, and visibility`() {
        val customs = mapOf(
            2 to ButtonCustomization(
                inputId = 2,
                customShortLabel = "HOST",
                displayNumber = "A",
                orderIndex = 0,
                visible = true
            ),
            0 to ButtonCustomization(
                inputId = 0,
                visible = false
            )
        )
        val buttons = ButtonLayoutMapper.buildOrderedButtons(sampleInputs, customs, includeHidden = false)
        assertEquals(listOf("A", "1", "MP1"), buttons.map { it.buttonNumber })
        assertEquals("HOST", buttons.first().shortLabel)
    }
}
