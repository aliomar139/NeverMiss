package io.github.aliomar139.nevermiss.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.PersistableBundle
import android.widget.Toast
import androidx.core.content.FileProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

fun copySensitiveText(context: Context, label: String, text: String) {
    val clip = ClipData.newPlainText(label, text)
    clip.description.extras = PersistableBundle().apply {
        putBoolean("android.content.extra.IS_SENSITIVE", true)
    }
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(clip)
}

fun shareExport(
    context: Context,
    scope: CoroutineScope,
    mimeType: String,
    filename: String,
    content: suspend () -> String
) {
    scope.launch {
        try {
            val uri = withContext(Dispatchers.IO) {
                val directory = File(context.cacheDir, "exports").apply { mkdirs() }
                val file = File.createTempFile("history-", ".${filename.substringAfterLast('.')}", directory)
                try {
                    file.writeText(content())
                    val displayName = File(filename).name.replace('\\', '_')
                    FileProvider.getUriForFile(context, "${context.packageName}.exports", file, displayName)
                } catch (failure: Exception) {
                    file.delete()
                    throw failure
                }
            }
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                clipData = ClipData.newRawUri(filename, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Export Notifications"))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            Toast.makeText(context, "Could not export notifications", Toast.LENGTH_SHORT).show()
        }
    }
}
