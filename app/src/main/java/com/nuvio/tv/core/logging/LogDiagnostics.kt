package com.nuvio.tv.core.logging

/**
 * Something private: only whether it is there and how long it is. The codes and the nonce of a sign-in
 * used to be written whole, and with them anybody reading the log could have taken the session.
 */
fun String?.rawForLog(): String = when {
    this == null -> "(null)"
    isEmpty() -> "(empty)"
    else -> "($length chars)"
}

/** An address without the keys it carries. */
fun String?.urlForLog(): String = redactedUrlForLog()

fun String?.bodySnippetForLog(maxLength: Int = Int.MAX_VALUE): String {
    val value = this ?: return "(null)"
    if (value.isBlank()) return value
    return if (value.length <= maxLength) value else "${value.take(maxLength)}..."
}

fun Throwable.diagnosticSummary(): String {
    val parts = mutableListOf<String>()
    var current: Throwable? = this
    while (current != null && parts.size < 6) {
        val name = current.javaClass.simpleName.ifBlank { current.javaClass.name }
        val message = current.message.bodySnippetForLog()
        parts.add("$name: $message")
        current = current.cause
    }
    return parts.joinToString(" <- ")
}
