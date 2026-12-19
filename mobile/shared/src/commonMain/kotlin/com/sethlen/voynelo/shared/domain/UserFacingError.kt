package com.sethlen.voynelo.shared.domain // pragma: allowlist secret

/**
 * Stable English tokens for mobile error wrappers.
 * Platforms map these tokens onto catalog strings. Raw client, parser, and
 * framework details stay out of the returned text.
 */
fun extractPublishedErrorMessage(raw: String): String {
    val trimmed = raw.trim()
    if (!trimmed.startsWith("{")) return trimmed
    val key = "\"message\""
    val keyAt = trimmed.indexOf(key)
    if (keyAt < 0) return trimmed
    var index = keyAt + key.length
    while (index < trimmed.length && trimmed[index].isWhitespace()) index++
    if (index >= trimmed.length || trimmed[index] != ':') return trimmed
    index++
    while (index < trimmed.length && trimmed[index].isWhitespace()) index++
    if (index >= trimmed.length || trimmed[index] != '"') return trimmed
    index++
    val message = StringBuilder()
    while (index < trimmed.length) {
        val char = trimmed[index]
        if (char == '\\' && index + 1 < trimmed.length) {
            message.append(trimmed[index + 1])
            index += 2
            continue
        }
        if (char == '"') {
            val extracted = message.toString().trim()
            return extracted.ifEmpty { trimmed }
        }
        message.append(char)
        index++
    }
    return trimmed
}

fun userFacingNetworkDetail(raw: String): String = "Network failure"

fun userFacingParseDetail(raw: String): String = "The response could not be read."

fun userFacingHttpDetail(raw: String): String {
    val extracted = extractPublishedErrorMessage(raw)
    return if (isPublishedHttpMessage(extracted)) extracted else "The server returned an error."
}

fun isPublishedHttpMessage(message: String): Boolean {
    val trimmed = message.trim()
    val lower = trimmed.lowercase()
    return trimmed.isNotEmpty() &&
        trimmed.length <= 180 &&
        !trimmed.startsWith("{") &&
        !trimmed.startsWith("<") &&
        '\n' !in trimmed &&
        '\r' !in trimmed &&
        "exception" !in lower &&
        !lower.startsWith("no static resource") &&
        "failed to convert" !in lower &&
        !lower.startsWith("json parse error") &&
        "\tat " !in trimmed
}
