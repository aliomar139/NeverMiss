package io.github.aliomar139.nevermiss.ui.components

import io.github.aliomar139.nevermiss.ui.theme.Spacing

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withLink
import androidx.core.net.toUri
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import io.github.aliomar139.nevermiss.ui.theme.BrandAccent
import java.util.regex.Pattern

private val URL_REGEX: Pattern = Pattern.compile(
    "((https?)://|(www\\.))([\\w_-]+(?:(?:\\.[\\w_-]+)+))([\\w.,@?^=%&:/~+#-]*[\\w@?^=%&/~+#-])?",
    Pattern.CASE_INSENSITIVE
)

/**
 * Extracts all URLs found in the provided string.
 */
fun extractUrls(text: String): List<String> {
    if (text.isBlank()) return emptyList()
    val matcher = URL_REGEX.matcher(text)
    val urls = mutableListOf<String>()
    while (matcher.find()) {
        var url = matcher.group()
        if (url.startsWith("www.", ignoreCase = true)) {
            url = "https://$url"
        }
        if (!urls.contains(url)) {
            urls.add(url)
        }
    }
    return urls
}

/**
 * Safely opens a URL in an external browser.
 */
fun openUrl(context: Context, url: String) {
    try {
        val targetUrl = if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
            "https://$url"
        } else {
            url
        }
        val intent = Intent(Intent.ACTION_VIEW, targetUrl.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No app can open this link", Toast.LENGTH_SHORT).show()
    }
}

/** Turns every URL in [text] into a link that opens in the browser. */
fun buildUrlAnnotatedString(text: String, linkColor: Color, onOpen: (String) -> Unit): AnnotatedString {
    val matcher = URL_REGEX.matcher(text)
    val styles = TextLinkStyles(
        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline, fontWeight = FontWeight.SemiBold)
    )
    return buildAnnotatedString {
        var lastIndex = 0
        while (matcher.find()) {
            append(text.substring(lastIndex, matcher.start()))
            val shown = matcher.group()
            val target = if (shown.startsWith("www.", ignoreCase = true)) "https://$shown" else shown
            withLink(LinkAnnotation.Url(target, styles) { onOpen(target) }) { append(shown) }
            lastIndex = matcher.end()
        }
        append(text.substring(lastIndex))
    }
}

@Composable
fun ClickableUrlText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    color: Color = MaterialTheme.colorScheme.onSurface,
    linkColor: Color = BrandAccent,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip
) {
    val context = LocalContext.current
    val linked = remember(text, linkColor) {
        buildUrlAnnotatedString(text, linkColor) { openUrl(context, it) }
    }
    Text(text = linked, modifier = modifier, style = style, color = color, maxLines = maxLines, overflow = overflow)
}

/**
 * Interactive list of chips for quick action on detected links.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UrlActionChips(
    urls: List<String>,
    onCopyUrl: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (urls.isEmpty()) return
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        Text(
            text = if (urls.size == 1) "Link" else "Links (${urls.size})",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
            verticalArrangement = Arrangement.spacedBy(Spacing.sm)
        ) {
            urls.forEach { url ->
                val displayUrl = if (url.length > 36) url.take(33) + "..." else url

                AssistChip(
                    onClick = { openUrl(context, url) },
                    label = {
                        Text(
                            text = displayUrl,
                            fontSize = MaterialTheme.typography.labelMedium.fontSize,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = "Open link",
                            tint = BrandAccent,
                            modifier = Modifier.size(Spacing.lg)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copy link",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(Spacing.md)
                        )
                    },
                    shape = MaterialTheme.shapes.small,
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = BrandAccent.copy(alpha = 0.08f),
                        labelColor = BrandAccent
                    )
                )
            }
        }
    }
}
