package com.opentasker.core.actions

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import com.opentasker.app.R
import com.opentasker.core.engine.ActionContext
import com.opentasker.core.engine.ActionResult
import java.io.File

/** Quick Look, like Shortcuts: shows a photo, a PDF's first page or a text file from the shortcut files. */
class QuickLookAction : DeclaredAction(ActionCatalog.require("file.preview")) {
    override suspend fun run(ctx: ActionContext, args: Map<String, String>): ActionResult {
        val path = args["path"]?.trim()?.takeIf(String::isNotEmpty) ?: return ActionResult.Failure("missing file path")
        val base = File(ctx.app.filesDir, "user_files").canonicalFile
        val file = resolveSandboxTarget(base, path, mustExist = true)?.takeIf { it.isFile }
            ?: return ActionResult.Failure("no file at $path in the shortcut files")
        val outcome = InteractiveDialogCoordinator.ask(ctx.app) {
            putExtra(InteractiveDialogCoordinator.EXTRA_KIND, InteractiveDialogCoordinator.KIND_PREVIEW)
            putExtra(InteractiveDialogCoordinator.EXTRA_TITLE, file.name)
            putExtra(QuickLookSheet.EXTRA_PATH, file.relativeTo(base).invariantSeparatorsPath)
        }
        return when (val answer = (outcome as? InteractiveDialogCoordinator.Outcome.Answered)?.answer) {
            is InteractiveDialogCoordinator.DialogAnswer.Failed -> ActionResult.Failure(answer.reason)
            null -> ActionResult.Failure("the preview could not be shown")
            else -> {
                ctx.logger("Quick Look: ${file.name}")
                ActionResult.Success
            }
        }
    }
}

/** What a file is shown as. */
internal enum class PreviewKind { IMAGE, PDF, TEXT, OTHER }

internal fun previewKindOf(name: String): PreviewKind = when (name.substringAfterLast('.', "").lowercase()) {
    "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif" -> PreviewKind.IMAGE
    "pdf" -> PreviewKind.PDF
    "txt", "md", "csv", "json", "xml", "html", "htm", "log", "ics", "vcf", "yaml", "yml" -> PreviewKind.TEXT
    else -> PreviewKind.OTHER
}

internal class QuickLookSheet(
    private val activity: Activity,
    private val onDone: (InteractiveDialogCoordinator.DialogAnswer) -> Unit,
) {
    private var dialog: AlertDialog? = null
    private var bitmap: Bitmap? = null

    fun show(relativePath: String) {
        val base = File(activity.filesDir, "user_files").canonicalFile
        val file = resolveSandboxTarget(base, relativePath, mustExist = true)?.takeIf { it.isFile }
            ?: return onDone(InteractiveDialogCoordinator.DialogAnswer.Failed("no file at $relativePath"))
        val content = when (previewKindOf(file.name)) {
            PreviewKind.IMAGE -> loadImage(file)?.let(::imageView)
            PreviewKind.PDF -> firstPdfPage(file)?.let(::imageView)
            PreviewKind.TEXT -> textView(file)
            PreviewKind.OTHER -> null
        }
        if (content == null) {
            // Nothing to draw here, so hand it to an app that can open it, as Quick Look would.
            openExternally(file)
            return
        }
        val night = (activity.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
            android.content.res.Configuration.UI_MODE_NIGHT_YES
        val theme = if (night) android.R.style.Theme_DeviceDefault_Dialog_Alert else android.R.style.Theme_DeviceDefault_Light_Dialog_Alert
        dialog = AlertDialog.Builder(activity, theme)
            .setTitle(file.name)
            .setView(content)
            .setPositiveButton(R.string.quick_look_done) { _, _ -> finish() }
            .setNeutralButton(R.string.quick_look_open) { _, _ -> openExternally(file) }
            .setOnCancelListener { finish() }
            .create()
            .also { it.show() }
    }

    private fun finish() {
        close()
        onDone(InteractiveDialogCoordinator.DialogAnswer.Accepted())
    }

    fun close() {
        dialog?.setOnCancelListener(null)
        dialog?.dismiss()
        dialog = null
        bitmap?.recycle()
        bitmap = null
    }

    private fun openExternally(file: File) {
        val uri = runCatching {
            androidx.core.content.FileProvider.getUriForFile(activity, "${activity.packageName}.files", file)
        }.getOrNull()
        val view = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, uri?.let { runCatching { activity.contentResolver.getType(it) }.getOrNull() } ?: "*/*")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        close()
        val opened = uri != null && runCatching { activity.startActivity(Intent.createChooser(view, file.name)) }.isSuccess
        onDone(
            if (opened) {
                InteractiveDialogCoordinator.DialogAnswer.Accepted()
            } else {
                InteractiveDialogCoordinator.DialogAnswer.Failed("no app can open ${file.name}")
            },
        )
    }

    private fun loadImage(file: File): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, bounds)
        if (bounds.outWidth <= 0) return null
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
        return BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    private fun firstPdfPage(file: File): Bitmap? = runCatching {
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
            PdfRenderer(fd).use { renderer ->
                renderer.openPage(0).use { page ->
                    val scale = MAX_SIDE.toFloat() / maxOf(page.width, page.height)
                    val out = Bitmap.createBitmap((page.width * scale).toInt(), (page.height * scale).toInt(), Bitmap.Config.ARGB_8888)
                    out.eraseColor(Color.WHITE)
                    page.render(out, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    out
                }
            }
        }
    }.getOrNull()

    private fun imageView(image: Bitmap): ImageView {
        bitmap = image
        return ImageView(activity).apply {
            setImageBitmap(image)
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            val pad = (12 * resources.displayMetrics.density).toInt()
            setPadding(pad, pad, pad, 0)
        }
    }

    private fun textView(file: File): ScrollView? {
        val text = runCatching {
            file.inputStream().use { input -> String(input.readNBytesCompat(MAX_TEXT_BYTES), Charsets.UTF_8) }
        }.getOrNull() ?: return null
        val pad = (20 * activity.resources.displayMetrics.density).toInt()
        return ScrollView(activity).apply {
            addView(
                TextView(activity).apply {
                    setText(if (file.length() > MAX_TEXT_BYTES) text + "\n…" else text)
                    setTextIsSelectable(true)
                    setPadding(pad, pad / 2, pad, 0)
                },
            )
        }
    }

    companion object {
        const val EXTRA_PATH = "com.opentasker.dialog.PREVIEW_PATH"
        private const val MAX_SIDE = 2048
        private const val MAX_TEXT_BYTES = 200_000
    }
}

private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (out.size() < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (read < 0) break
        out.write(buffer, 0, read)
    }
    return out.toByteArray()
}
