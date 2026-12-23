package io.github.aliomar139.nevermiss

import io.github.aliomar139.nevermiss.domain.engine.RecorderSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecorderSessionTest {
    @Test
    fun `first connection has no gap`() {
        assertNull(RecorderSession().stoppedAt(connectedAt = 1_000, processExits = listOf(500)))
    }

    @Test
    fun `clean disconnect uses the reported time`() {
        val session = RecorderSession(listeningSince = 100, lastAlive = 200, disconnectedAt = 300)
        assertEquals(300L, session.stoppedAt(connectedAt = 1_000, processExits = listOf(400)))
    }

    @Test
    fun `killed process uses the exit time Android kept`() {
        val session = RecorderSession(listeningSince = 100, lastAlive = 200)
        assertEquals(700L, session.stoppedAt(connectedAt = 1_000, processExits = listOf(700)))
    }

    @Test
    fun `gap starts at the first exit even if the process ran again without recording`() {
        val session = RecorderSession(listeningSince = 100, lastAlive = 200)
        assertEquals(400L, session.stoppedAt(connectedAt = 1_000, processExits = listOf(900, 400, 50)))
    }

    @Test
    fun `exit from before this session is ignored`() {
        val session = RecorderSession(listeningSince = 100, lastAlive = 200)
        assertEquals(200L, session.stoppedAt(connectedAt = 1_000, processExits = listOf(50)))
    }

    @Test
    fun `killed process without an exit time falls back to the last sign of life`() {
        assertEquals(200L, RecorderSession(listeningSince = 100, lastAlive = 200).stoppedAt(1_000, emptyList()))
        assertEquals(100L, RecorderSession(listeningSince = 100).stoppedAt(1_000, emptyList()))
    }

    @Test
    fun `clock moved backwards is not reported as a gap`() {
        assertNull(RecorderSession(listeningSince = 5_000).stoppedAt(1_000, emptyList()))
        assertNull(RecorderSession(listeningSince = 100, disconnectedAt = 5_000).stoppedAt(1_000, emptyList()))
    }
}
