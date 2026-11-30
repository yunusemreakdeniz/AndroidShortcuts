package com.opentasker.core.transfer

import java.nio.charset.StandardCharsets

const val OPEN_TASKER_BUNDLE_TEXT_MAX_BYTES = 8 * 1024 * 1024

/** Decodes clipboard/QR text through the same bounded bundle codec as file imports. */
object OpenTaskerBundleTextImport {
    fun decode(rawText: String): OpenTaskerBundle {
        return OpenTaskerBundleCodec.decode(normalize(rawText))
    }

    internal fun normalize(rawText: String): String {
        val pasted = rawText.removePrefix("\uFEFF").trim()
        // A shared shortcut ("KISAYOL1:…", maybe inside a chat message) unpacks to bundle JSON.
        val text = if (ShortcutShareCode.contains(pasted)) {
            requireNotNull(ShortcutShareCode.decodeOrNull(pasted)) { "The shared shortcut code is damaged or incomplete." }
        } else {
            pasted
        }
        require(text.isNotEmpty()) { "OpenTasker bundle text is empty." }
        require(text.length <= OPEN_TASKER_BUNDLE_TEXT_MAX_BYTES) {
            "OpenTasker bundle text is larger than 8 MB."
        }
        require(text.toByteArray(StandardCharsets.UTF_8).size <= OPEN_TASKER_BUNDLE_TEXT_MAX_BYTES) {
            "OpenTasker bundle text is larger than 8 MB."
        }
        return text
    }
}
