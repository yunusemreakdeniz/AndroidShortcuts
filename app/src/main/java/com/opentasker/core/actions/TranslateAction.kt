package com.opentasker.core.actions

import com.opentasker.core.engine.ActionContext
import com.opentasker.core.engine.ActionResult
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * Translate Text, like Shortcuts. Android has no translator an app may use offline without Google
 * Play services, so the text goes to the free MyMemory service (translated.net) over HTTPS through
 * the same guarded request path as Get Contents of URL. The action's description says so.
 */
class TranslateTextAction(
    private val http: HttpRequestAction = HttpRequestAction(),
) : DeclaredAction(ActionCatalog.require("text.translate")) {

    override suspend fun run(ctx: ActionContext, args: Map<String, String>): ActionResult {
        val text = args["text"].orEmpty().trim()
        if (text.isEmpty()) return ActionResult.Failure("missing text")
        if (text.length > MAX_CHARS) return ActionResult.Failure("text is longer than $MAX_CHARS characters, the most the service translates at once")
        val to = languageOrNull(args["to"].orEmpty().ifBlank { "tr" }) ?: return ActionResult.Failure("target language must be a code such as tr or en")
        val from = args["from"].orEmpty().trim().let { if (it.isEmpty()) "autodetect" else languageOrNull(it) }
            ?: return ActionResult.Failure("source language must be a code such as en, or empty to detect it")
        val output = dialogOutput(args, "Translated") ?: return ActionResult.Failure("invalid output variable")
        val url = translationUrl(text, from, to)
        val fetched = http.run(ctx, mapOf("method" to "GET", "url" to url, "response_var" to output))
        if (fetched !is ActionResult.Success) return fetched
        val translated = parseTranslation(ctx.variables.get(output).orEmpty())
            ?: return ActionResult.Failure("the translation service sent an answer that could not be read")
        ctx.variables.set(output, translated)
        ctx.logger("Translate Text: ${text.length} → ${translated.length} characters ($from → $to)")
        return ActionResult.Success
    }

    internal companion object {
        const val MAX_CHARS = 500

        fun languageOrNull(code: String): String? =
            code.trim().takeIf { Regex("[A-Za-z]{2,3}(-[A-Za-z]{2,4})?").matches(it) }

        fun translationUrl(text: String, from: String, to: String): String =
            "https://api.mymemory.translated.net/get".toHttpUrl().newBuilder()
                .addQueryParameter("q", text)
                .addQueryParameter("langpair", "$from|$to")
                .build()
                .toString()

        /** The translated text, or null when the answer is not a successful MyMemory reply. */
        fun parseTranslation(body: String): String? = runCatching {
            val root = Json.parseToJsonElement(body).jsonObject
            val status = root["responseStatus"]?.jsonPrimitive?.let { it.intOrNull ?: it.contentOrNull?.toIntOrNull() }
            if (status != null && status != 200) return null
            (root["responseData"] as? JsonObject)?.get("translatedText")?.jsonPrimitive?.contentOrNull
                ?.takeIf(String::isNotBlank)
        }.getOrNull()
    }
}
