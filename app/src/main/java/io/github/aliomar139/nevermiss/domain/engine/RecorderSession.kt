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
     * the first of [processExits] inside the session is used, then the last sign of life. Later exits
     * don't count: the process can start again for the app's screen or a cleanup without recording.
     */
    fun stoppedAt(connectedAt: Long, processExits: List<Long>): Long? {
        disconnectedAt?.let { return it.takeIf { stopped -> stopped <= connectedAt } }
        val since = listeningSince ?: return null
        if (since > connectedAt) return null
        processExits.filter { it in since..connectedAt }.minOrNull()?.let { return it }
        return (lastAlive ?: since).coerceIn(since, connectedAt)
    }
}
