package com.example.data

private val CFA_PRESENT_REGEX = Regex("(?i)\\bF?\\s*CFA\\b|FCFA")

fun hasCfaIndicator(raw: String): Boolean {
    val trimmed = raw.trimEnd()
    return trimmed.isNotEmpty() &&
        (CFA_PRESENT_REGEX.containsMatchIn(trimmed) || trimmed.endsWith("cfa", ignoreCase = true))
}

fun formatAmountWithCfa(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (hasCfaIndicator(trimmed)) trimmed else "$trimmed CFA"
}
