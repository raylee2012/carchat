package com.example.carchat.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AsrInputGateTest {

    @Test
    fun resultIsAcceptedOnlyDuringActiveSession() {
        val gate = AsrInputGate()

        assertNull(gate.acceptResult("迟到结果"))

        gate.startSession()
        assertEquals("识别中", gate.acceptResult("识别中"))

        gate.cancelSession()
        assertNull(gate.acceptResult("发送后的迟到结果"))
    }

    @Test
    fun nullResultIsNeverWrittenToInput() {
        val gate = AsrInputGate()

        gate.startSession()

        assertNull(gate.acceptResult(null))
    }
}
