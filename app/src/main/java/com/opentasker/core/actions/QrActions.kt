package com.opentasker.core.actions

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.NotFoundException
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.opentasker.core.engine.ActionContext
import com.opentasker.core.engine.ActionResult
import java.io.File
import java.security.MessageDigest

/** Make QR Code: draws text (a link, Wi-Fi details, anything) as a QR code PNG in Photos/. */
class MakeQrCodeAction : DeclaredAction(ActionCatalog.require("qr.create")) {
    override suspend fun run(ctx: ActionContext, args: Map<String, String>): ActionResult {
        val text = args["text"].orEmpty()
        if (text.isBlank()) return ActionResult.Failure("missing text")
        if (text.length > MAX_QR_CHARS) return ActionResult.Failure("text is too long for a QR code (at most $MAX_QR_CHARS characters)")
        val output = dialogOutput(args, "Qr") ?: return ActionResult.Failure("invalid output variable")
        val base = File(ctx.app.filesDir, "user_files").canonicalFile
        val dir = File(base, "Photos").apply { mkdirs() }
        // The same text always makes the same file, so running the step again is harmless.
        val target = File(dir, "qr_${shortHash(text)}.png")
        val pixels = renderQr(text) ?: return ActionResult.Failure("text is too long for a QR code")
        target.outputStream().use { pixels.compress(Bitmap.CompressFormat.PNG, 100, it) }
        pixels.recycle()
        ctx.variables.set(output, target.relativeTo(base).invariantSeparatorsPath)
        ctx.logger("Make QR Code: ${text.length} character(s)")
        return ActionResult.Success
    }

    private companion object {
        const val MAX_QR_CHARS = 2000
    }
}

/** Read QR Code: finds a QR code (or another common barcode) in an image and returns its text. */
class ReadQrCodeAction : DeclaredAction(ActionCatalog.require("qr.read")) {
    override suspend fun run(ctx: ActionContext, args: Map<String, String>): ActionResult {
        val path = args["path"]?.trim()?.takeIf(String::isNotEmpty) ?: return ActionResult.Failure("missing image path")
        val output = dialogOutput(args, "Qr") ?: return ActionResult.Failure("invalid output variable")
        val base = File(ctx.app.filesDir, "user_files").canonicalFile
        val source = resolveSandboxTarget(base, path, mustExist = true)?.takeIf { it.isFile }
            ?: return ActionResult.Failure("no image at $path in the shortcut files")
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.path, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return ActionResult.Failure("$path is not an image Android can read")
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DECODE_SIDE) sample *= 2
        val bitmap = BitmapFactory.decodeFile(source.path, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return ActionResult.Failure("$path could not be decoded")
        val text = try {
            decodeQr(bitmap)
        } finally {
            bitmap.recycle()
        } ?: return ActionResult.Failure("no QR code was found in the image")
        ctx.variables.set(output, text)
        ctx.logger("Read QR Code: ${text.length} character(s)")
        return ActionResult.Success
    }

    private companion object {
        const val MAX_DECODE_SIDE = 1600
    }
}

private fun shortHash(text: String): String =
    MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).take(6).joinToString("") { "%02x".format(it) }

/** A crisp black-on-white QR code with a quiet zone, or null when the text does not fit. */
internal fun renderQr(text: String, size: Int = 768): Bitmap? {
    val (pixels, side) = qrPixels(text, size) ?: return null
    return Bitmap.createBitmap(pixels, side, side, Bitmap.Config.ARGB_8888)
}

/** The QR code as ARGB pixels and its side length; kept free of Android types so tests can run it. */
internal fun qrPixels(text: String, size: Int): Pair<IntArray, Int>? {
    val matrix = try {
        QRCodeWriter().encode(
            text,
            BarcodeFormat.QR_CODE,
            size,
            size,
            mapOf(EncodeHintType.CHARACTER_SET to "UTF-8", EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M, EncodeHintType.MARGIN to 2),
        )
    } catch (_: com.google.zxing.WriterException) {
        return null
    } catch (_: IllegalArgumentException) {
        return null
    }
    val pixels = IntArray(matrix.width * matrix.height) { i ->
        if (matrix.get(i % matrix.width, i / matrix.width)) BLACK else WHITE
    }
    return pixels to matrix.width
}

internal fun decodeQr(bitmap: Bitmap): String? {
    val pixels = IntArray(bitmap.width * bitmap.height)
    bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    return decodeQrPixels(pixels, bitmap.width, bitmap.height)
}

/** Tries the sharper binarizer first, then the one that copes better with uneven light. */
internal fun decodeQrPixels(pixels: IntArray, width: Int, height: Int): String? {
    val source = RGBLuminanceSource(width, height, pixels)
    val hints = mapOf(DecodeHintType.TRY_HARDER to true, DecodeHintType.CHARACTER_SET to "UTF-8")
    val reader = MultiFormatReader().apply { setHints(hints) }
    for (binary in listOf(BinaryBitmap(HybridBinarizer(source)), BinaryBitmap(GlobalHistogramBinarizer(source)))) {
        try {
            return reader.decodeWithState(binary).text
        } catch (_: NotFoundException) {
            reader.reset()
        } catch (_: com.google.zxing.ReaderException) {
            reader.reset()
        }
    }
    return null
}

private const val BLACK = 0xFF000000.toInt()
private const val WHITE = 0xFFFFFFFF.toInt()
