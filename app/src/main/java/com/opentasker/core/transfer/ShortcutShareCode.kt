package com.opentasker.core.transfer

import com.opentasker.core.model.DEFAULT_PROJECT_ID
import com.opentasker.core.model.Task
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.ByteArrayOutputStream
import java.util.Base64
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/**
 * A shortcut as one short line of text, so it fits a chat message or a QR code, like an iCloud
 * shortcut link: "KISAYOL1:" + URL-safe Base64 of the gzipped bundle JSON. The receiving app
 * turns it back into an ordinary bundle and shows the usual import review before anything is saved.
 */
object ShortcutShareCode {
    const val PREFIX = "KISAYOL1:"
    private val CODE = Regex("""KISAYOL1:([A-Za-z0-9_-]+)""")

    /** The share code for one shortcut, with no automations or variables attached. */
    fun forTask(task: Task, appVersion: String, exportedAtEpochMs: Long = System.currentTimeMillis()): String {
        val bundle = OpenTaskerBundleCodec.build(
            appVersion = appVersion,
            exportedAtEpochMs = exportedAtEpochMs,
            profiles = emptyList(),
            tasks = listOf(task.copy(projectId = DEFAULT_PROJECT_ID)),
            name = task.name,
        )
        return encode(OpenTaskerBundleCodec.encode(bundle))
    }

    fun encode(json: String): String {
        val bytes = ByteArrayOutputStream()
        GZIPOutputStream(bytes).use { it.write(json.toByteArray(Charsets.UTF_8)) }
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes.toByteArray())
    }

    /** True when [text] carries a share code anywhere, such as inside a forwarded message. */
    fun contains(text: String): Boolean = CODE.containsMatchIn(text)

    /** The bundle JSON inside [text]'s share code, or null when there is none. Refuses oversize payloads. */
    fun decodeOrNull(text: String, maxBytes: Int = MAX_JSON_BYTES): String? {
        val code = CODE.find(text)?.groupValues?.get(1) ?: return null
        val zipped = runCatching { Base64.getUrlDecoder().decode(code) }.getOrNull() ?: return null
        return runCatching {
            GZIPInputStream(zipped.inputStream()).use { input ->
                val out = ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                    require(out.size() <= maxBytes) { "shared shortcut is too large" }
                }
                out.toString(Charsets.UTF_8.name())
            }
        }.getOrNull()
    }

    /** Matches the pasted-text import budget. */
    const val MAX_JSON_BYTES = 8 * 1024 * 1024

    /** A code shared into the app, waiting for the main screen to open its import review. */
    val pending = MutableStateFlow<String?>(null)
}
