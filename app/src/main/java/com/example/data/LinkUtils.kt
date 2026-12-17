package com.example.data

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.example.R
import java.net.URI
import java.util.Locale

private val BLOCKED_URL_SCHEMES = listOf(
    "javascript:",
    "data:",
    "file:",
    "content:",
    "vbscript:",
    "intent:",
    "about:"
)

fun normalizeExternalUrl(raw: String): String? {
    val trimmed = raw.trim().take(500)
    if (trimmed.isBlank()) return null

    val lower = trimmed.lowercase(Locale.ROOT)
    if (BLOCKED_URL_SCHEMES.any { lower.startsWith(it) }) return null
    if (trimmed.any { it.isWhitespace() }) return null

    val candidate = if ("://" in trimmed) {
        val scheme = trimmed.substringBefore("://").lowercase(Locale.ROOT)
        if (scheme != "http" && scheme != "https") return null
        scheme + "://" + trimmed.substringAfter("://")
    } else {
        // Require a domain-like structure with at least one dot and a TLD/host before path
        val hostPart = trimmed.substringBefore('/').substringBefore('?').substringBefore('#')
        if (!hostPart.contains('.') || hostPart.startsWith('.') || hostPart.endsWith('.')) {
            return null
        }
        "https://$trimmed"
    }

    val parsed = runCatching { URI(candidate) }.getOrNull() ?: return null
    val scheme = parsed.scheme?.lowercase(Locale.ROOT) ?: return null
    if (scheme != "http" && scheme != "https") return null
    val host = parsed.host?.trim()?.lowercase(Locale.ROOT).orEmpty()
    if (host.isBlank() || !host.contains('.') || host.startsWith('.') || host.endsWith('.')) {
        return null
    }
    return candidate.take(500)
}

fun sanitizeExternalUrlForStorage(raw: String): String {
    val trimmed = raw.trim().take(500)
    if (trimmed.isBlank()) return ""
    return normalizeExternalUrl(trimmed) ?: ""
}

fun detectLinkPlatformLabel(rawUrl: String): String {
    val normalized = normalizeExternalUrl(rawUrl) ?: return "VISITER LE LIEN"
    val host = runCatching { URI(normalized).host?.lowercase(Locale.ROOT).orEmpty() }
        .getOrDefault("")
    if (host.isBlank()) return "VISITER LE LIEN"

    fun matchesDomain(domain: String): Boolean {
        return host == domain || host.endsWith(".$domain")
    }

    return when {
        matchesDomain("facebook.com") || matchesDomain("fb.com") || matchesDomain("fb.watch") -> "Facebook"
        matchesDomain("tiktok.com") -> "TikTok"
        matchesDomain("instagram.com") || matchesDomain("instagr.am") -> "Instagram"
        matchesDomain("youtube.com") || matchesDomain("youtu.be") -> "YouTube"
        matchesDomain("whatsapp.com") || matchesDomain("wa.me") -> "WhatsApp"
        matchesDomain("linkedin.com") || matchesDomain("lnkd.in") -> "LinkedIn"
        matchesDomain("x.com") || matchesDomain("twitter.com") -> "X (Twitter)"
        matchesDomain("snapchat.com") -> "Snapchat"
        matchesDomain("telegram.me") || matchesDomain("t.me") -> "Telegram"
        else -> "VISITER LE LIEN"
    }
}

fun openExternalLinkSafely(
    context: Context,
    rawUrl: String,
    onError: (String) -> Unit
) {
    val normalized = normalizeExternalUrl(rawUrl)
    if (normalized == null) {
        onError(context.getString(R.string.link_invalid_or_unavailable))
        return
    }
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError(context.getString(R.string.link_no_browser))
    }
}

fun formatPublicationWhatsappPrefillMessage(
    context: Context? = null,
    publicationTitle: String
): String {
    val cleanTitle = publicationTitle.trim()
    if (context != null) {
        return if (cleanTitle.isNotEmpty()) {
            context.getString(R.string.whatsapp_publication_prefill_message_format, cleanTitle)
        } else {
            context.getString(R.string.whatsapp_publication_prefill_message_fallback)
        }
    }
    return if (cleanTitle.isNotEmpty()) {
        "Bonjour, je vous contacte depuis RELATION MG. Je suis intéressé(e) par votre service : $cleanTitle. J'aimerais avoir plus d'informations."
    } else {
        "Bonjour, je vous contacte depuis RELATION MG. Je suis intéressé(e) par votre service. J'aimerais avoir plus d'informations."
    }
}

private const val WHATSAPP_MAX_PREFILL_MESSAGE_LENGTH = 1500

internal fun extractPrimaryWhatsappInternationalDigits(rawPhone: String): String? {
    val segments = rawPhone.split('/', ',', ';', '|', '\n')
    val candidateDigits = segments
        .map { segment -> segment.filter { it.isDigit() } }
        .firstOrNull { it.length >= 8 }
        ?: rawPhone.filter { it.isDigit() }
    if (candidateDigits.length < 8) return null
    return when {
        candidateDigits.startsWith("00") -> {
            val stripped = candidateDigits.removePrefix("00")
            if (stripped.length >= 8) stripped else null
        }
        candidateDigits.length in 8..10 -> "225$candidateDigits"
        else -> candidateDigits
    }
}

internal fun truncateWhatsappPrefillMessage(
    prefilledMessage: String,
    maxLength: Int = WHATSAPP_MAX_PREFILL_MESSAGE_LENGTH
): String {
    val cleanMessage = prefilledMessage.trim()
    if (cleanMessage.length <= maxLength) return cleanMessage
    return cleanMessage.take((maxLength - 3).coerceAtLeast(1)).trimEnd() + "..."
}

fun buildWhatsappUri(rawPhone: String, prefilledMessage: String = ""): Uri? {
    val internationalDigits = extractPrimaryWhatsappInternationalDigits(rawPhone) ?: return null
    val builder = Uri.parse("https://wa.me/$internationalDigits").buildUpon()
    val cleanMessage = truncateWhatsappPrefillMessage(prefilledMessage)
    if (cleanMessage.isNotEmpty()) {
        builder.appendQueryParameter("text", cleanMessage)
    }
    return builder.build()
}

fun buildWhatsappDirectAppUri(rawPhone: String, prefilledMessage: String = ""): Uri? {
    val internationalDigits = extractPrimaryWhatsappInternationalDigits(rawPhone) ?: return null
    val builder = Uri.parse("whatsapp://send").buildUpon()
        .appendQueryParameter("phone", internationalDigits)
    val cleanMessage = truncateWhatsappPrefillMessage(prefilledMessage)
    if (cleanMessage.isNotEmpty()) {
        builder.appendQueryParameter("text", cleanMessage)
    }
    return builder.build()
}
