package io.github.aliomar139.nevermiss.domain.model

const val INSTAGRAM_PACKAGE = "com.instagram.android"

data class RecordedChat(val key: String, val name: String, val sourceName: String? = null)

private val senderPrefix = Regex("""^(@?[\p{L}\p{M}\p{N}_.’' -]{1,50}):\s+\S""")

fun instagramPreviewSender(text: String): String? =
    senderPrefix.find(text.trim())?.groupValues?.get(1)?.trim()?.takeIf { it.any(Char::isLetter) }

fun NotificationItem.recordedChat(): RecordedChat? {
    if (packageName == INSTAGRAM_PACKAGE) {
        val name = sender?.trim()?.takeIf {
            it.isNotEmpty() && it != title.trim() && it != conversationName?.trim()
        } ?: instagramPreviewSender(text)
        if (name != null) {
            val sourceName = (conversationName ?: title).takeUnless { it == name || it == appName }
            val sourceId = conversationId ?: sourceName.orEmpty()
            // Keep identical display names in different known source threads separate.
            val key = "$packageName:sender:${sourceId.length}:$sourceId:${name.lowercase()}"
            return RecordedChat(key, name, sourceName)
        }
    }
    val id = conversationId?.takeIf(String::isNotBlank) ?: return null
    return RecordedChat("${packageName}_$id", conversationName ?: title)
}
