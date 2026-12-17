package com.example.data

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Base64
import androidx.core.content.FileProvider
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import java.io.File

object PublicationBoostSourceType {
    const val PROVIDER = "PROVIDER"
    const val BOUTIQUE = "BOUTIQUE"
    const val PROFESSIONAL_STUDY = "PROFESSIONAL_STUDY"
    const val PARTNER_PUBLICATION = "PARTNER_PUBLICATION"
    const val PARTNER_PROFILE = "PARTNER_PROFILE"
}

enum class BoostDurationOption(
    val firestoreValue: String,
    val shortLabel: String,
    val priceCfa: Int,
    val labelRes: Int
) {
    THREE_DAYS("3_JOURS", "3 jours", 200, R.string.boost_duration_3_days),
    ONE_WEEK("1_SEMAINE", "1 semaine", 450, R.string.boost_duration_1_week),
    TWO_WEEKS("2_SEMAINES", "2 semaines", 800, R.string.boost_duration_2_weeks),
    ONE_MONTH("1_MOIS", "1 mois", 1500, R.string.boost_duration_1_month);

    companion object {
        const val MAX_PRICE_CFA = 1500

        fun fromIndex(index: Int): BoostDurationOption {
            return entries[index.coerceIn(0, entries.lastIndex)]
        }

        fun fromFirestore(value: String): BoostDurationOption {
            return entries.firstOrNull { it.firestoreValue == value }
                ?: if (value == "1_AN") ONE_MONTH else ONE_WEEK
        }
    }
}

object BoostRequestStatus {
    const val EN_ATTENTE_ADMIN = "EN_ATTENTE_ADMIN"
    const val EN_COURS = "EN_COURS"
    const val TERMINE = "TERMINE"
    const val PAIEMENT_REJETE = "PAIEMENT_REJETE"
}

object BoostPaymentStatus {
    const val EN_ATTENTE_WAVE = "EN_ATTENTE_WAVE"
    const val CONFIRME = "CONFIRME"
    const val REJETE = "REJETE"
}

@IgnoreExtraProperties
data class BoostRequestDoc(
    @DocumentId val id: String = "",
    val boostId: String = "",
    val userId: String = "",
    val userName: String = "",
    val userAccountPhone: String = "",
    val publicationId: String = "",
    val publicationType: String = "",
    val publicationTitle: String = "",
    val publicationCategory: String = "",
    val publicationDescription: String = "",
    val publicationPriceText: String = "",
    val publicationLocation: String = "",
    val publicationDetails: List<String> = emptyList(),
    val mainImageBase64: String = "",
    val platform: String = BoostAdPlatform.FACEBOOK.name,
    val durationKey: String = BoostDurationOption.ONE_WEEK.firestoreValue,
    val durationLabel: String = BoostDurationOption.ONE_WEEK.shortLabel,
    val priceCfa: Long = BoostDurationOption.ONE_WEEK.priceCfa.toLong(),
    val contactPhone: String = "",
    val contactSource: String = "MY_NUMBER",
    val websiteUrl: String = "",
    val hasVideo: Boolean = false,
    val videoFileName: String = "",
    val videoMimeType: String = "",
    val videoSizeBytes: Long = 0L,
    val paymentMethod: String = "WAVE",
    val paymentStatus: String = BoostPaymentStatus.EN_ATTENTE_WAVE,
    val waveReference: String = "",
    val status: String = BoostRequestStatus.EN_ATTENTE_ADMIN,
    val boostedPublicationUrl: String = "",
    val adminNote: String = "",
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val inProgressAt: Timestamp? = null,
    val completedAt: Timestamp? = null
) {
    fun effectiveTimestampMs(): Long {
        val ts = updatedAt ?: createdAt ?: return 0L
        return ts.seconds * 1000L + (ts.nanoseconds / 1_000_000L)
    }

    fun resolvedPlatform(): BoostAdPlatform = BoostAdPlatform.fromName(platform)

    fun toBoostPayload(): PublicationBoostPayload {
        val parsedDetails = publicationDetails.map { line ->
            val sep = line.indexOf(" : ")
            if (sep > 0) line.substring(0, sep) to line.substring(sep + 3) else "" to line
        }
        return PublicationBoostPayload(
            publicationId = publicationId,
            publicationType = publicationType,
            title = publicationTitle,
            categoryLabel = publicationCategory,
            description = publicationDescription,
            priceText = publicationPriceText,
            location = publicationLocation,
            details = parsedDetails,
            phone = contactPhone,
            firstImageBase64 = mainImageBase64,
            websiteUrl = websiteUrl
        )
    }
}

@IgnoreExtraProperties
data class BoostVideoDoc(
    @DocumentId val id: String = "",
    val boostId: String = "",
    val ownerUid: String = "",
    val fileName: String = "",
    val mimeType: String = "video/mp4",
    val sizeBytes: Long = 0L,
    val videoBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

sealed interface BoostVideoPickResult {
    data class Success(
        val fileName: String,
        val mimeType: String,
        val sizeBytes: Long,
        val base64Data: String
    ) : BoostVideoPickResult

    data object TooLarge : BoostVideoPickResult
    data object ReadError : BoostVideoPickResult
}

const val MAX_BOOST_VIDEO_BYTES = 650 * 1024L

fun readBoostVideoFromUri(context: Context, uri: Uri): BoostVideoPickResult {
    return runCatching {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri)?.takeIf { it.startsWith("video/") } ?: "video/mp4"
        var fileName = "video_boost.mp4"
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val nameIdx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = c.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) {
                    c.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                }
                if (sizeIdx >= 0 && !c.isNull(sizeIdx)) {
                    val reportedSize = c.getLong(sizeIdx)
                    if (reportedSize > MAX_BOOST_VIDEO_BYTES) {
                        return BoostVideoPickResult.TooLarge
                    }
                }
            }
        }
        val bytes = resolver.openInputStream(uri)?.use { input ->
            val buffer = ByteArrayOutputStream()
            val chunk = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(chunk)
                if (read <= 0) break
                total += read
                if (total > MAX_BOOST_VIDEO_BYTES) {
                    return BoostVideoPickResult.TooLarge
                }
                buffer.write(chunk, 0, read)
            }
            buffer.toByteArray()
        } ?: return BoostVideoPickResult.ReadError

        if (bytes.isEmpty()) return BoostVideoPickResult.ReadError
        BoostVideoPickResult.Success(
            fileName = fileName,
            mimeType = mimeType,
            sizeBytes = bytes.size.toLong(),
            base64Data = Base64.encodeToString(bytes, Base64.NO_WRAP)
        )
    }.getOrElse {
        BoostVideoPickResult.ReadError
    }
}

fun openBoostVideoExternally(
    context: Context,
    videoDoc: BoostVideoDoc,
    onError: (String) -> Unit
) {
    if (videoDoc.videoBase64.isBlank()) {
        onError(context.getString(R.string.admin_boosts_video_missing))
        return
    }
    val uri = runCatching {
        val decoded = Base64.decode(videoDoc.videoBase64, Base64.DEFAULT)
        val dir = File(context.cacheDir, "boost_videos").apply { mkdirs() }
        val safeName = videoDoc.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "boost_video.mp4" }
        val target = File(dir, "${videoDoc.boostId.ifBlank { "tmp" }}_$safeName")
        target.writeBytes(decoded)
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", target)
    }.getOrNull()
    if (uri == null) {
        onError(context.getString(R.string.admin_boosts_video_missing))
        return
    }
    val mime = videoDoc.mimeType.ifBlank { "video/mp4" }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onError(context.getString(R.string.admin_boosts_no_video_app))
    }
}

fun isValidBoostWebsiteUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return true
    val lower = trimmed.lowercase()
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
    return normalizeExternalUrl(trimmed) != null
}

fun isValidMandatoryBoostFinalUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return false
    val lower = trimmed.lowercase()
    if (!lower.startsWith("http://") && !lower.startsWith("https://")) return false
    return normalizeExternalUrl(trimmed) != null
}

data class PublicationBoostPayload(
    val publicationId: String = "",
    val publicationType: String = "",
    val title: String,
    val categoryLabel: String = "",
    val description: String = "",
    val priceText: String = "",
    val location: String = "",
    val details: List<Pair<String, String>> = emptyList(),
    val phone: String = "",
    val firstImageBase64: String = "",
    val websiteUrl: String = ""
)

enum class BoostAdPlatform(
    val testTag: String,
    val officialAdUrl: String?,
    val displayLabel: String
) {
    FACEBOOK(
        testTag = "boost_platform_facebook",
        officialAdUrl = "https://adsmanager.facebook.com/",
        displayLabel = "Facebook"
    ),
    INSTAGRAM(
        testTag = "boost_platform_instagram",
        officialAdUrl = "https://business.facebook.com/latest/ads_manager",
        displayLabel = "Instagram"
    ),
    TIKTOK(
        testTag = "boost_platform_tiktok",
        officialAdUrl = "https://ads.tiktok.com/",
        displayLabel = "TikTok"
    ),
    GOOGLE_ADS(
        testTag = "boost_platform_google_ads",
        officialAdUrl = "https://ads.google.com/",
        displayLabel = "Google Ads"
    ),
    WHATSAPP(
        testTag = "boost_platform_whatsapp",
        officialAdUrl = "https://business.whatsapp.com/",
        displayLabel = "WhatsApp"
    );

    companion object {
        fun fromName(raw: String): BoostAdPlatform {
            if (raw.equals("OTHER_PLATFORMS", ignoreCase = true)) {
                return WHATSAPP
            }
            return entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FACEBOOK
        }
    }
}

fun BoutiqueListing.toBoostPayload(
    categoryLabel: String = when (BoutiqueCategory.fromFirestore(category)) {
        BoutiqueCategory.AFFICHES -> "Affiche publicitaire"
        BoutiqueCategory.LOCATION -> "Location"
        BoutiqueCategory.VENTE -> "Vente"
        BoutiqueCategory.IMMOBILIER -> {
            if (ImmobilierTransactionMode.fromFirestore(transactionType) == ImmobilierTransactionMode.A_VENDRE) {
                "Immobilier à vendre"
            } else {
                "Immobilier à louer"
            }
        }
        BoutiqueCategory.RESIDENCE -> "Résidence meublée"
        BoutiqueCategory.HOTEL -> "Hôtel"
        BoutiqueCategory.RESTAURANT -> "Restaurant"
    }
): PublicationBoostPayload {
    val resolvedTitle = title
        .ifBlank { propertyType }
        .ifBlank { categoryLabel }
        .ifBlank { category }

    val formattedPrice = if (priceText.isNotBlank()) formatAmountWithCfa(priceText) else ""
    val normalizedSocial = normalizeExternalUrl(socialLink).orEmpty()
    val extraDetails = buildList {
        if (propertyType.isNotBlank()) add("Type de bien" to propertyType)
        if (hasPassage && passagePrice.isNotBlank()) {
            add("Tarif passage" to formatAmountWithCfa(passagePrice))
        }
        if (hasJournee && journeePrice.isNotBlank()) {
            val label = if (BoutiqueCategory.fromFirestore(category) == BoutiqueCategory.RESIDENCE) {
                "Tarif nuitée / journée"
            } else {
                "Tarif journée"
            }
            add(label to formatAmountWithCfa(journeePrice))
        }
        if (servicesInfo.isNotBlank()) add("Services et équipements" to servicesInfo)
        if (ownerName.isNotBlank()) add("Annonceur" to ownerName)
        if (associatedPartnerName.isNotBlank()) add("Partenaire associé" to associatedPartnerName)
        normalizeExternalUrl(locationLink)?.let { add("Localisation" to it) }
        if (normalizedSocial.isNotBlank()) add("Lien" to normalizedSocial)
    }

    return PublicationBoostPayload(
        publicationId = id,
        publicationType = PublicationBoostSourceType.BOUTIQUE,
        title = resolvedTitle,
        categoryLabel = categoryLabel,
        description = description,
        priceText = formattedPrice,
        location = location,
        details = extraDetails,
        phone = if (showWhatsapp) contactPhone else "",
        firstImageBase64 = photoDataList.firstOrNull().orEmpty(),
        websiteUrl = normalizedSocial
    )
}

fun ServiceProvider.toBoostPayload(): PublicationBoostPayload {
    val resolvedTitle = buildString {
        append(nom.trim())
        val role = metier.ifBlank { domaine }.trim()
        if (role.isNotEmpty() && !role.equals(nom.trim(), ignoreCase = true)) {
            if (isNotEmpty()) append(" — ")
            append(role)
        }
    }.ifBlank { metier.ifBlank { domaine } }

    val normalizedSocial = normalizeExternalUrl(socialLink).orEmpty()
    val extraDetails = buildList {
        if (domaine.isNotBlank()) add("Domaine" to domaine)
        if (metier.isNotBlank()) add("Métier / Service" to metier)
        if (experience.isNotBlank()) add("Expérience" to experience)
        if (dispo.isNotBlank()) add("Disponibilité" to dispo)
        if (zone.isNotBlank()) add("Zone d'intervention" to zone)
        if (opportunite.isNotBlank()) add("Opportunité / Services" to opportunite)
        if (associatedPartnerName.isNotBlank()) add("Partenaire associé" to associatedPartnerName)
        normalizeExternalUrl(locationLink)?.let { add("Localisation" to it) }
        if (normalizedSocial.isNotBlank()) add("Lien" to normalizedSocial)
    }

    return PublicationBoostPayload(
        publicationId = id,
        publicationType = PublicationBoostSourceType.PROVIDER,
        title = resolvedTitle,
        categoryLabel = domaine.ifBlank { metier },
        description = presentation,
        priceText = "",
        location = ville,
        details = extraDetails,
        phone = if (showWhatsapp) resolvedWhatsappPhone() else "",
        firstImageBase64 = photoDataList.firstOrNull().orEmpty(),
        websiteUrl = normalizedSocial
    )
}

fun ProfessionalStudyProfile.toBoostPayload(): PublicationBoostPayload {
    val resolvedTitle = listOf(fullName, specialty.ifBlank { studyField })
        .filter { it.isNotBlank() }
        .joinToString(" — ")
        .ifBlank { studyField.ifBlank { fullName } }

    val extraDetails = buildList {
        if (studyField.isNotBlank()) add("Domaine d'études" to studyField)
        if (institution.isNotBlank()) add("Établissement" to institution)
        if (educationLevel.isNotBlank()) add("Niveau / Diplôme" to educationLevel)
        if (specialty.isNotBlank()) add("Spécialité" to specialty)
        if (skills.isNotBlank()) add("Compétences" to skills)
        if (experiences.isNotBlank()) add("Expériences" to experiences)
    }

    return PublicationBoostPayload(
        publicationId = id,
        publicationType = PublicationBoostSourceType.PROFESSIONAL_STUDY,
        title = resolvedTitle,
        categoryLabel = studyField,
        description = description.ifBlank { experiences },
        priceText = "",
        location = city,
        details = extraDetails,
        phone = if (showWhatsapp) ownerPhone.ifBlank { phoneWhatsapp } else "",
        firstImageBase64 = photoBase64
    )
}

fun PartnerPublication.toBoostPayload(
    fallbackPhone: String = "",
    fallbackCompanyName: String = ""
): PublicationBoostPayload {
    val resolvedCompany = companyName.ifBlank { fallbackCompanyName }
    val resolvedCategory = categoryTag.ifBlank {
        PartnerActivityType.fromFirestore(activityType).title
    }
    val resolvedTitle = title
        .ifBlank { categoryTag }
        .ifBlank { resolvedCompany }
    val formattedPrice = if (hasPrice && priceText.isNotBlank()) {
        formatAmountWithCfa(priceText)
    } else {
        ""
    }
    val normalizedSocial = normalizeExternalUrl(socialLink).orEmpty()
    val extraList = buildList {
        if (resolvedCompany.isNotBlank()) add("Partenaire" to resolvedCompany)
        extraDetails.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) {
                add(key to value)
            }
        }
        normalizeExternalUrl(locationLink)?.let { add("Localisation" to it) }
        if (normalizedSocial.isNotBlank()) add("Lien" to normalizedSocial)
    }

    return PublicationBoostPayload(
        publicationId = id,
        publicationType = PublicationBoostSourceType.PARTNER_PUBLICATION,
        title = resolvedTitle,
        categoryLabel = resolvedCategory,
        description = description,
        priceText = formattedPrice,
        location = city,
        details = extraList,
        phone = if (showWhatsapp) ownerPhone.ifBlank { contactPhone }.ifBlank { fallbackPhone } else "",
        firstImageBase64 = photoDataList.firstOrNull().orEmpty(),
        websiteUrl = normalizedSocial
    )
}

fun PartnerPublicProfile.toBoostPayload(
    resolvedActivityLabel: String = activityLabel.ifBlank {
        PartnerActivityType.fromFirestore(activityType).title
    }
): PublicationBoostPayload {
    val normalizedWebsite = normalizeExternalUrl(website).orEmpty()
    val extraList = buildList {
        if (offeredServices.isNotBlank()) add("Services proposés" to offeredServices)
        if (offeredProducts.isNotBlank()) add("Produits & biens proposés" to offeredProducts)
        publicExtraFields.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) {
                add(key to value)
            }
        }
        if (otherContacts.isNotBlank()) add("Autres contacts" to otherContacts)
        if (normalizedWebsite.isNotBlank()) add("Site web" to normalizedWebsite)
    }

    return PublicationBoostPayload(
        publicationId = partnerId.ifBlank { id },
        publicationType = PublicationBoostSourceType.PARTNER_PROFILE,
        title = companyName,
        categoryLabel = resolvedActivityLabel,
        description = publicDescription,
        priceText = "",
        location = city,
        details = extraList,
        phone = publicPhone,
        firstImageBase64 = logoBase64,
        websiteUrl = normalizedWebsite
    )
}

fun formatBoostAdCopy(payload: PublicationBoostPayload): String {
    return buildString {
        if (payload.title.isNotBlank()) {
            append(payload.title.trim())
        }
        if (payload.categoryLabel.isNotBlank()) {
            if (isNotEmpty()) append('\n')
            append("Catégorie : ").append(payload.categoryLabel.trim())
        }
        if (payload.priceText.isNotBlank()) {
            if (isNotEmpty()) append('\n')
            append("Prix : ").append(payload.priceText.trim())
        }
        if (payload.location.isNotBlank()) {
            if (isNotEmpty()) append('\n')
            append("Lieu : ").append(payload.location.trim())
        }
        if (payload.description.isNotBlank()) {
            if (isNotEmpty()) append("\n\n")
            append(payload.description.trim())
        }
        payload.details.forEach { (label, value) ->
            val cleanVal = value.trim()
            if (cleanVal.isNotEmpty()) {
                if (isNotEmpty()) append('\n')
                if (label.isNotBlank()) {
                    append("• ").append(label.trim()).append(" : ").append(cleanVal)
                } else {
                    append("• ").append(cleanVal)
                }
            }
        }
        if (payload.phone.isNotBlank()) {
            if (isNotEmpty()) append('\n')
            append("Contact : ").append(payload.phone.trim())
        }
        if (isNotEmpty()) append("\n\n")
        append("Publié sur RELATION MG")
    }.trim()
}

fun copyBoostTextToClipboard(
    context: Context,
    payload: PublicationBoostPayload
): String {
    val adCopy = formatBoostAdCopy(payload)
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("RELATION_MG_BOOST", adCopy))
    }
    return adCopy
}

fun prepareBoostMediaUri(
    context: Context,
    firstImageBase64: String
): Uri? {
    if (firstImageBase64.isBlank()) return null
    return ImageCompressionHelper.createWhatsappShareImageUri(
        context = context,
        rawBase64 = firstImageBase64,
        prefix = "boost_pub"
    )
}

fun buildBoostShareChooserIntent(
    context: Context,
    payload: PublicationBoostPayload,
    adCopy: String,
    imageUri: Uri?
): Intent {
    val addNewTask = context !is Activity
    val sendIntent = if (imageUri != null) {
        Intent(Intent.ACTION_SEND).apply {
            type = "image/jpeg"
            putExtra(Intent.EXTRA_STREAM, imageUri)
            putExtra(Intent.EXTRA_SUBJECT, payload.title)
            putExtra(Intent.EXTRA_TEXT, adCopy)
            clipData = ClipData.newRawUri("publication_boost_image", imageUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, payload.title)
            putExtra(Intent.EXTRA_TEXT, adCopy)
            if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    return Intent.createChooser(
        sendIntent,
        context.getString(R.string.pub_boost_share_creative_cta)
    ).apply {
        if (addNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}

fun shareBoostCreative(
    context: Context,
    payload: PublicationBoostPayload,
    onFeedback: (String) -> Unit
) {
    val adCopy = copyBoostTextToClipboard(context, payload)
    val imageUri = prepareBoostMediaUri(context, payload.firstImageBase64)
    val chooser = buildBoostShareChooserIntent(context, payload, adCopy, imageUri)
    try {
        context.startActivity(chooser)
        onFeedback(context.getString(R.string.pub_boost_shared_msg))
    } catch (_: ActivityNotFoundException) {
        onFeedback(context.getString(R.string.pub_boost_no_browser))
    }
}

fun launchBoostPlatform(
    context: Context,
    payload: PublicationBoostPayload,
    platform: BoostAdPlatform,
    onFeedback: (String) -> Unit
) {
    copyBoostTextToClipboard(context, payload)
    prepareBoostMediaUri(context, payload.firstImageBase64)
    val url = platform.officialAdUrl ?: return
    val platformLabel = when (platform) {
        BoostAdPlatform.FACEBOOK -> context.getString(R.string.pub_boost_platform_facebook)
        BoostAdPlatform.INSTAGRAM -> context.getString(R.string.pub_boost_platform_instagram)
        BoostAdPlatform.TIKTOK -> context.getString(R.string.pub_boost_platform_tiktok)
        BoostAdPlatform.GOOGLE_ADS -> context.getString(R.string.pub_boost_platform_google_ads)
        BoostAdPlatform.WHATSAPP -> context.getString(R.string.pub_boost_platform_whatsapp)
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
        if (context !is Activity) {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }
    try {
        context.startActivity(intent)
        onFeedback(context.getString(R.string.pub_boost_copied_msg, platformLabel))
    } catch (_: ActivityNotFoundException) {
        onFeedback(context.getString(R.string.pub_boost_no_browser))
    }
}

fun formatAdminBoostFullInfo(req: BoostRequestDoc): String {
    return buildString {
        append("=== DEMANDE DE BOOSTAGE RELATION MG ===\n")
        append("Publication : ").append(req.publicationTitle.ifBlank { "Publication" }).append('\n')
        if (req.publicationType.isNotBlank()) {
            append("Type : ").append(req.publicationType.trim()).append('\n')
        }
        if (req.publicationCategory.isNotBlank()) {
            append("Catégorie : ").append(req.publicationCategory.trim()).append('\n')
        }
        if (req.publicationPriceText.isNotBlank()) {
            append("Prix : ").append(req.publicationPriceText.trim()).append('\n')
        }
        if (req.publicationLocation.isNotBlank()) {
            append("Localisation : ").append(req.publicationLocation.trim()).append('\n')
        }
        if (req.publicationDescription.isNotBlank()) {
            append("\nDescription :\n").append(req.publicationDescription.trim()).append('\n')
        }
        val cleanDetails = req.publicationDetails.map { it.trim() }.filter { it.isNotEmpty() }
        if (cleanDetails.isNotEmpty()) {
            append("\nInformations supplémentaires :\n")
            cleanDetails.forEach { line ->
                append("• ").append(line).append('\n')
            }
        }
        append("\n--- Campagne & Contact ---\n")
        append("Plateforme : ").append(req.resolvedPlatform().displayLabel).append('\n')
        append("Durée : ").append(req.durationLabel).append('\n')
        append("Montant : ").append(req.priceCfa).append(" F CFA\n")
        append("Contact boostage : ").append(req.contactPhone.ifBlank { "-" }).append('\n')
        if (req.websiteUrl.isNotBlank()) {
            append("Site web : ").append(req.websiteUrl.trim()).append('\n')
        }
        if (req.hasVideo) {
            val sizeKo = (req.videoSizeBytes / 1024L).coerceAtLeast(1L)
            val vidName = req.videoFileName.ifBlank { "video_boost.mp4" }
            append("Vidéo jointe : ").append(vidName).append(" (").append(sizeKo).append(" Ko)\n")
        }
        append("Demandeur : ").append(req.userName.ifBlank { "Utilisateur RELATION MG" })
        if (req.userAccountPhone.isNotBlank()) {
            append(" (Compte : ").append(req.userAccountPhone.trim()).append(')')
        }
        append('\n')
        append("Paiement : ").append(req.paymentMethod).append(" · ").append(req.paymentStatus)
        if (req.waveReference.isNotBlank()) {
            append(" · Réf : ").append(req.waveReference.trim())
        }
        append('\n')
        append("Statut : ").append(req.status)
        if (req.boostedPublicationUrl.isNotBlank()) {
            append("\nLien boosté : ").append(req.boostedPublicationUrl.trim())
        }
    }.trim()
}

fun copyAdminBoostFullInfoToClipboard(
    context: Context,
    req: BoostRequestDoc
): String {
    val text = formatAdminBoostFullInfo(req)
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("RELATION_MG_ADMIN_BOOST", text))
    }
    return text
}

fun saveBoostImageToDevice(
    context: Context,
    rawBase64: String,
    titleHint: String
): Result<String> {
    val clean = if (rawBase64.contains(",")) rawBase64.substringAfter(",") else rawBase64
    if (clean.isBlank()) {
        return Result.failure(IllegalArgumentException("Image indisponible."))
    }
    return runCatching {
        val decoded = Base64.decode(clean, Base64.DEFAULT)
        if (decoded.isEmpty()) error("Données image vides.")
        val isJpeg = decoded.size >= 2 &&
            decoded[0] == 0xFF.toByte() &&
            decoded[1] == 0xD8.toByte()
        val jpegBytes = if (isJpeg) {
            decoded
        } else {
            val bmp = BitmapFactory.decodeByteArray(decoded, 0, decoded.size)
                ?: error("Format d'image invalide.")
            try {
                ByteArrayOutputStream().use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    out.toByteArray()
                }
            } finally {
                bmp.recycle()
            }
        }
        val sanitizedTitle = titleHint
            .replace(Regex("[^a-zA-Z0-9_-]"), "_")
            .trim('_')
            .take(28)
            .ifBlank { "publication" }
        val fileName = "RELATION_MG_Boost_${sanitizedTitle}_${System.currentTimeMillis()}.jpg"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    "${Environment.DIRECTORY_PICTURES}/RELATION_MG"
                )
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(
                MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY),
                values
            ) ?: error("Impossible de créer le fichier dans la galerie.")
            try {
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(jpegBytes)
                } ?: error("Impossible d'écrire l'image.")
                val completedValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, completedValues, null, null)
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                throw e
            }
            "Pictures/RELATION_MG"
        } else {
            val dir = File(
                context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.cacheDir,
                "RELATION_MG"
            ).apply { mkdirs() }
            val outFile = File(dir, fileName)
            outFile.writeBytes(jpegBytes)
            runCatching {
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(outFile.absolutePath),
                    arrayOf("image/jpeg"),
                    null
                )
            }
            outFile.name
        }
    }
}
