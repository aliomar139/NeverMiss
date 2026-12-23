package io.github.aliomar139.nevermiss.domain.engine

/** What the previous listening session left on disk. */
data class RecorderSession(
    val listeningSince: Long? = null,
    val lastAlive: Long? = null,
    val disconnectedAt: Long? = null
) {
    /**
     * Finds when recording stopped before [connectedAt], or null if nothing was being recorded.
     *
     * Android reports a normal disconnect, but a killed process gets no callback. In that case
     * [processExitedAt] is used when it falls inside the session, then the last sign of life.
     */
    fun stoppedAt(connectedAt: Long, processExitedAt: Long?): Long? {
        disconnectedAt?.let { return it.takeIf { stopped -> stopped <= connectedAt } }
        val since = listeningSince ?: return null
        if (since > connectedAt) return null
        processExitedAt?.takeIf { it in since..connectedAt }?.let { return it }
        return (lastAlive ?: since).coerceIn(since, connectedAt)
    }
}
