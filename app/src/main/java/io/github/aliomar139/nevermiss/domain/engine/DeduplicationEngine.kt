package io.github.aliomar139.nevermiss.domain.engine

import java.security.MessageDigest
import java.util.LinkedHashMap

class DeduplicationEngine {
    private data class Alert(val title: String, val text: String, val postedAt: Long)

    private val recentAlerts = object : LinkedHashMap<String, Alert>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Alert>): Boolean = size > 128
    }
    private val snapshots = object : LinkedHashMap<String, List<String>>(128, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<String>>): Boolean =
            size > 128
    }

    fun computeFingerprint(vararg fields: String?): String {
        val encoded = buildString {
            for (field in fields) {
                if (field == null) append("-1:") else append(field.length).append(':').append(field)
            }
        }
        val bytes = MessageDigest.getInstance("SHA-256").digest(encoded.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    @Synchronized
    fun extractNovelMessages(key: String, lines: List<String>): List<String> {
        val previous = snapshots.put(key, lines) ?: return lines
        for (size in minOf(previous.size, lines.size) downTo 1) {
            if (previous.takeLast(size) == lines.take(size)) return lines.drop(size)
            if (previous.take(size) == lines.takeLast(size)) return lines.dropLast(size)
        }
        return lines
    }

    @Synchronized
    fun isRecentReplay(key: String, title: String, text: String, postedAt: Long): Boolean {
        val previous = recentAlerts[key] ?: return false
        // shortcut: a plain alert has no message ID; coalesce only rapid identical updates until one is available.
        return previous.title == title && previous.text == text && postedAt - previous.postedAt in 0..2_000L
    }

    @Synchronized
    fun rememberAlert(key: String, title: String, text: String, postedAt: Long) {
        recentAlerts[key] = Alert(title, text, postedAt)
    }

    @Synchronized
    fun forgetSnapshot(key: String) {
        snapshots.remove(key)
        recentAlerts.remove(key)
    }
}
