package io.github.aliomar139.nevermiss.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.text.SimpleDateFormat
import java.util.Date

/** Formats [timestamp] and updates when the phone's language changes. */
@Composable
internal fun shortTime(timestamp: Long, pattern: String): String {
    val locale = LocalConfiguration.current.locales[0]
    return remember(timestamp, pattern, locale) { SimpleDateFormat(pattern, locale).format(Date(timestamp)) }
}
