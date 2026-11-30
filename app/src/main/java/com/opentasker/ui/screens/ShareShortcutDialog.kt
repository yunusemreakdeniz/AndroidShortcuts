package com.opentasker.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.opentasker.app.BuildConfig
import com.opentasker.app.R
import com.opentasker.core.actions.renderQr
import com.opentasker.core.model.Task
import com.opentasker.core.transfer.ShortcutShareCode
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Largest code drawn as a QR: beyond this a phone camera struggles to read the dense pattern. */
private const val MAX_QR_CODE_CHARS = 1800

/**
 * Share a shortcut like Shortcuts' "Copy iCloud Link": a QR code to scan from another phone, or the
 * same code as text to send in any chat. The receiver shares it to Kısayollar (or pastes it into
 * import) and reviews it before it is saved.
 */
@Composable
internal fun ShareShortcutDialog(task: Task, onDismiss: () -> Unit) {
    val context = LocalContext.current
    var code by remember(task) { mutableStateOf<String?>(null) }
    var qr by remember(task) { mutableStateOf<Bitmap?>(null) }
    var failed by remember(task) { mutableStateOf(false) }
    LaunchedEffect(task) {
        withContext(Dispatchers.Default) {
            runCatching { ShortcutShareCode.forTask(task, BuildConfig.VERSION_NAME) }
                .onSuccess { made ->
                    code = made
                    if (made.length <= MAX_QR_CODE_CHARS) qr = renderQr(made, 640)
                }
                .onFailure { failed = true }
        }
    }
    val message = stringResource(R.string.shortcut_share_message, task.name)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.shortcut_share_title, task.name)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val image = qr
                when {
                    failed -> Text(stringResource(R.string.shortcut_share_failed))
                    code == null -> CircularProgressIndicator()
                    image != null -> Box(
                        modifier = Modifier
                            .background(Color.White, RoundedCornerShape(16.dp))
                            .padding(8.dp),
                    ) {
                        Image(image.asImageBitmap(), contentDescription = stringResource(R.string.shortcut_share_qr), modifier = Modifier.size(240.dp))
                    }
                    else -> Text(stringResource(R.string.shortcut_share_too_big_for_qr))
                }
                Text(
                    stringResource(R.string.shortcut_share_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            TextButton(enabled = code != null, onClick = {
                val text = "$message\n${code.orEmpty()}"
                context.startActivity(
                    Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }) { Text(stringResource(R.string.shortcut_share_send)) }
        },
        dismissButton = {
            TextButton(enabled = code != null, onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(task.name, code.orEmpty()))
                onDismiss()
            }) { Text(stringResource(R.string.shortcut_share_copy)) }
        },
    )
}
