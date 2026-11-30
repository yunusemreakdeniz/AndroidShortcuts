package com.opentasker.ui.screens

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.opentasker.app.R

/**
 * Friendly names for the variables steps write by default ("Choice", "Input"…), shown in the
 * user's language like Shortcuts' magic variables. Only the label changes; the stored name and
 * every `{{ Choice }}` reference stay as they are.
 */
private val DEFAULT_VARIABLE_LABELS: Map<String, Int> = mapOf(
    "battery" to R.string.var_label_battery,
    "choice" to R.string.var_label_choice,
    "chosen" to R.string.var_label_chosen,
    "clipboard" to R.string.var_label_clipboard,
    "contact" to R.string.var_label_contact,
    "date" to R.string.var_label_date,
    "datetime" to R.string.var_label_date,
    "device" to R.string.var_label_device,
    "dictation" to R.string.var_label_dictation,
    "dictionary" to R.string.var_label_dictionary,
    "file" to R.string.var_label_file,
    "formatted" to R.string.var_label_formatted,
    "image" to R.string.var_label_image,
    "input" to R.string.var_label_input,
    "item" to R.string.var_label_item,
    "network" to R.string.var_label_network,
    "pdf" to R.string.var_label_pdf,
    "qr" to R.string.var_label_qr,
    "translated" to R.string.var_label_translated,
    "recording" to R.string.var_label_recording,
    "photo" to R.string.var_label_photo,
    "random" to R.string.var_label_random,
    "result" to R.string.var_label_result,
    "shortcutresult" to R.string.var_label_shortcut_result,
    "url" to R.string.var_label_url,
    "data" to R.string.var_label_data,
    "joined" to R.string.var_label_joined,
    "length" to R.string.var_label_length,
    "match" to R.string.var_label_match,
    "parts" to R.string.var_label_parts,
    "substring" to R.string.var_label_substring,
)

/** The label resource for a default variable name and whether it is the "_index" form, or null for user names. */
internal fun variableLabelRes(name: String): Pair<Int, Boolean>? {
    val index = name.endsWith("_index")
    val base = if (index) name.removeSuffix("_index") else name
    val res = DEFAULT_VARIABLE_LABELS[base.lowercase()] ?: return null
    return res to index
}

@Composable
internal fun variableDisplayName(name: String): String {
    val (res, index) = variableLabelRes(name) ?: return name
    val label = stringResource(res)
    return if (index) stringResource(R.string.var_label_index, label) else label
}

/** One piece of an If condition: a variable pill, plain text or an operator word. */
internal data class ConditionPart(val text: String, val variable: Boolean = false, @StringRes val word: Int? = null)

private val OPERATORS = listOf(
    "!~R" to R.string.cond_not_matches_regex,
    "~R" to R.string.cond_matches_regex,
    "!~" to R.string.cond_not_matches,
    "==" to R.string.cond_eq,
    "!=" to R.string.cond_ne,
    "<=" to R.string.cond_le,
    ">=" to R.string.cond_ge,
    "~" to R.string.cond_matches,
    "<" to R.string.cond_lt,
    ">" to R.string.cond_gt,
)

private val SINGLE_REFERENCE = Regex("""^\{\{\s*([A-Za-z_][A-Za-z0-9_.]*)\s*\}\}$""")

/**
 * Reads a simple condition like `{{ Choice }} == Kahve` as words: [Seçim] "is" Kahve. Returns
 * null for anything more complex (and/or, maths), which then shows as typed.
 */
internal fun conditionParts(condition: String): List<ConditionPart>? {
    val text = condition.trim()
    if (text.isEmpty() || "&&" in text || "||" in text) return null
    fun side(value: String): ConditionPart? {
        val v = value.trim()
        if (v.isEmpty()) return null
        SINGLE_REFERENCE.find(v)?.let { return ConditionPart(it.groupValues[1], variable = true) }
        return if ("{{" in v) null else ConditionPart(v.removeSurrounding("\""))
    }
    for ((suffix, word) in listOf(" is_set" to R.string.cond_is_set, " not_set" to R.string.cond_not_set)) {
        if (text.endsWith(suffix)) {
            val left = side(text.removeSuffix(suffix)) ?: return null
            return listOf(left, ConditionPart("", word = word))
        }
    }
    // The first operator found in the text, longest token first at the same position.
    val hit = OPERATORS
        .mapNotNull { (token, word) -> text.indexOf(" $token ").takeIf { it > 0 }?.let { Triple(it, token, word) } }
        .minWithOrNull(compareBy<Triple<Int, String, Int>> { it.first }.thenByDescending { it.second.length })
        ?: return null
    val left = side(text.substring(0, hit.first)) ?: return null
    val right = side(text.substring(hit.first + hit.second.length + 2)) ?: return null
    return listOf(left, ConditionPart("", word = hit.third), right)
}
