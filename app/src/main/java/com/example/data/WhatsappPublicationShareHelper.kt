package com.example.data

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

data class PublicationWhatsappSharePayload(
    val phone: String,
    val title: String,
    val details: List<Pair<String, String>> = emptyList(),
    val firstImageBase64: String = ""
)

fun normalizeWhatsappInternationalDigits(rawPhone: String): String? {
    return extractPrimaryWhatsappInternationalDigits(rawPhone)
}

fun BoutiqueListing.toWhatsappSharePayload(
    categoryLabel: String,
    fallbackPhone: String = ""
): PublicationWhatsappSharePayload {
    val resolvedTitle = title
        .ifBlank { propertyType }
        .ifBlank { categoryLabel }
        .ifBlank { category }
    val resolvedPhone = contactPhone.ifBlank { fallbackPhone }

    val details = buildList {
        if (categoryLabel.isNotBlank()) add("Catégorie" to categoryLabel)
        if (ownerName.isNotBlank()) add("Propriétaire" to ownerName)
        if (priceText.isNotBlank()) add("Prix" to formatAmountWithCfa(priceText))
        if (propertyType.isNotBlank()) add("Type de bien" to propertyType)
        if (hasPassage && passagePrice.isNotBlank()) {
            add("Tarif passage" to formatAmountWithCfa(passagePrice))
        }
        if (hasJournee && journeePrice.isNotBlank()) {
            val journeeLabel = if (BoutiqueCategory.fromFirestore(category) == BoutiqueCategory.RESIDENCE) {
                "Tarif nuitée / journée"
            } else {
                "Tarif journée"
            }
            add(journeeLabel to formatAmountWithCfa(journeePrice))
        }
        if (location.isNotBlank()) add("Localisation" to location)
        if (resolvedPhone.isNotBlank()) add("Téléphone / Contact" to resolvedPhone)
        if (description.isNotBlank()) add("Description" to description)
        if (servicesInfo.isNotBlank()) add("Services et équipements" to servicesInfo)
        if (associatedPartnerName.isNotBlank()) add("Partenaire associé" to associatedPartnerName)
        normalizeExternalUrl(locationLink)?.let { add("Lien de localisation" to it) }
        normalizeExternalUrl(socialLink)?.let { add("Lien / réseau social" to it) }
    }

    return PublicationWhatsappSharePayload(
        phone = resolvedPhone,
        title = resolvedTitle,
        details = details,
        firstImageBase64 = photoDataList.firstOrNull().orEmpty()
    )
}

fun ServiceProvider.toWhatsappSharePayload(): PublicationWhatsappSharePayload {
    val resolvedTitle = metier
        .ifBlank { domaine }
        .ifBlank { nom }
    val resolvedPhone = resolvedWhatsappPhone()

    val details = buildList {
        if (nom.isNotBlank()) add("Prestataire" to nom)
        if (domaine.isNotBlank()) add("Domaine" to domaine)
        if (metier.isNotBlank()) add("Métier / Service" to metier)
        if (ville.isNotBlank()) add("Ville" to ville)
        if (experience.isNotBlank()) add("Expérience" to experience)
        if (dispo.isNotBlank()) add("Disponibilité" to dispo)
        if (zone.isNotBlank()) add("Zone d'intervention" to zone)
        if (resolvedPhone.isNotBlank()) add("Téléphone / Contact" to resolvedPhone)
        if (presentation.isNotBlank()) add("Présentation" to presentation)
        if (opportunite.isNotBlank()) add("Opportunité / Services" to opportunite)
        add("Statut" to if (isOnline) "En ligne" else "Hors ligne")
        if (associatedPartnerName.isNotBlank()) add("Partenaire associé" to associatedPartnerName)
        normalizeExternalUrl(locationLink)?.let { add("Lien de localisation" to it) }
        normalizeExternalUrl(socialLink)?.let { add("Lien / réseau social" to it) }
    }

    return PublicationWhatsappSharePayload(
        phone = resolvedPhone,
        title = resolvedTitle,
        details = details,
        firstImageBase64 = photoDataList.firstOrNull().orEmpty()
    )
}

fun ProfessionalStudyProfile.toWhatsappSharePayload(): PublicationWhatsappSharePayload {
    val resolvedTitle = studyField
        .ifBlank { specialty }
        .ifBlank { fullName }
    val resolvedPhone = phoneWhatsapp.ifBlank { ownerPhone }

    val details = buildList {
        if (fullName.isNotBlank()) add("Nom et prénom" to fullName)
        if (studyField.isNotBlank()) add("Domaine d'études" to studyField)
        if (institution.isNotBlank()) add("Établissement" to institution)
        if (educationLevel.isNotBlank()) add("Niveau / Diplôme" to educationLevel)
        if (specialty.isNotBlank()) add("Spécialité" to specialty)
        if (skills.isNotBlank()) add("Compétences" to skills)
        if (city.isNotBlank()) add("Ville" to city)
        if (resolvedPhone.isNotBlank()) add("Téléphone / Contact" to resolvedPhone)
        if (experiences.isNotBlank()) add("Expériences professionnelles" to experiences)
        if (description.isNotBlank()) add("Présentation" to description)
        if (cvFileName.isNotBlank()) add("CV" to "Joint (${cvFileName})")
    }

    return PublicationWhatsappSharePayload(
        phone = resolvedPhone,
        title = resolvedTitle,
        details = details,
        firstImageBase64 = photoBase64
    )
}

fun PartnerPublication.toWhatsappSharePayload(
    fallbackPhone: String = "",
    fallbackCompanyName: String = ""
): PublicationWhatsappSharePayload {
    val resolvedCompany = companyName.ifBlank { fallbackCompanyName }
    val resolvedCategory = categoryTag.ifBlank {
        PartnerActivityType.fromFirestore(activityType).title
    }
    val resolvedTitle = title
        .ifBlank { categoryTag }
        .ifBlank { resolvedCompany }
    val resolvedPhone = contactPhone.ifBlank { ownerPhone }.ifBlank { fallbackPhone }

    val details = buildList {
        if (resolvedCategory.isNotBlank()) add("Catégorie" to resolvedCategory)
        if (resolvedCompany.isNotBlank()) add("Partenaire / Entreprise" to resolvedCompany)
        if (hasPrice && priceText.isNotBlank()) {
            add("Prix" to formatAmountWithCfa(priceText))
        }
        if (city.isNotBlank()) add("Localisation" to city)
        if (resolvedPhone.isNotBlank()) add("Téléphone / Contact" to resolvedPhone)
        if (description.isNotBlank()) add("Description" to description)
        extraDetails.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) {
                add(key to value)
            }
        }
        if (associatedPartnerName.isNotBlank() && associatedPartnerName != resolvedCompany) {
            add("Partenaire associé" to associatedPartnerName)
        }
        normalizeExternalUrl(locationLink)?.let { add("Lien de localisation" to it) }
        normalizeExternalUrl(socialLink)?.let { add("Lien / réseau social" to it) }
    }

    return PublicationWhatsappSharePayload(
        phone = resolvedPhone,
        title = resolvedTitle,
        details = details,
        firstImageBase64 = photoDataList.firstOrNull().orEmpty()
    )
}

fun PartnerPublicProfile.toWhatsappSharePayload(
    resolvedActivityLabel: String = activityLabel.ifBlank {
        PartnerActivityType.fromFirestore(activityType).title
    }
): PublicationWhatsappSharePayload {
    val details = buildList {
        if (resolvedActivityLabel.isNotBlank()) add("Activité" to resolvedActivityLabel)
        if (city.isNotBlank()) add("Ville" to city)
        if (publicPhone.isNotBlank()) add("Téléphone / Contact" to publicPhone)
        if (publicDescription.isNotBlank()) add("Présentation" to publicDescription)
        if (offeredServices.isNotBlank()) add("Services proposés" to offeredServices)
        if (offeredProducts.isNotBlank()) add("Produits & biens proposés" to offeredProducts)
        publicExtraFields.forEach { (key, value) ->
            if (key.isNotBlank() && value.isNotBlank()) {
                add(key to value)
            }
        }
        if (otherContacts.isNotBlank()) add("Autres contacts" to otherContacts)
        normalizeExternalUrl(website)?.let { add("Site web" to it) }
    }

    return PublicationWhatsappSharePayload(
        phone = publicPhone,
        title = companyName,
        details = details,
        firstImageBase64 = logoBase64
    )
}

fun formatPublicationWhatsappShareMessage(
    context: Context? = null,
    payload: PublicationWhatsappSharePayload
): String {
    val intro = context?.getString(R.string.whatsapp_publication_share_intro)
        ?: "Bonjour, je vous contacte depuis RELATION MG concernant votre publication. Je souhaiterais avoir plus d'informations."
    val cleanTitle = payload.title.trim()
    val cleanDetails = payload.details.mapNotNull { (rawLabel, rawValue) ->
        val label = rawLabel.trim()
        val value = rawValue.trim()
        if (value.isEmpty()) null else label to value
    }

    if (cleanTitle.isEmpty() && cleanDetails.isEmpty()) {
        return intro
    }

    return buildString {
        append(intro)
        append("\n\n")
        if (cleanTitle.isNotEmpty()) {
            append("Titre : ")
            append(cleanTitle)
        }
        cleanDetails.forEach { (label, value) ->
            if (isNotEmpty() && !endsWith("\n")) append('\n')
            if (label.isNotEmpty()) {
                append("• ")
                append(label)
                append(" : ")
                append(value)
            } else {
                append("• ")
                append(value)
            }
        }
    }
}

fun buildWhatsappDirectViewIntents(
    rawPhone: String,
    prefilledMessage: String,
    addNewTaskFlag: Boolean = false
): List<Intent> {
    val directAppUri = buildWhatsappDirectAppUri(
        rawPhone = rawPhone,
        prefilledMessage = prefilledMessage
    )
    val webUri = buildWhatsappUri(
        rawPhone = rawPhone,
        prefilledMessage = prefilledMessage
    )
    val packagesToTry = listOf("com.whatsapp", "com.whatsapp.w4b")

    return buildList {
        if (directAppUri != null) {
            packagesToTry.forEach { pkg ->
                add(
                    Intent(Intent.ACTION_VIEW, directAppUri).apply {
                        setPackage(pkg)
                        if (addNewTaskFlag) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
        if (webUri != null) {
            packagesToTry.forEach { pkg ->
                add(
                    Intent(Intent.ACTION_VIEW, webUri).apply {
                        setPackage(pkg)
                        if (addNewTaskFlag) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
            add(
                Intent(Intent.ACTION_VIEW, webUri).apply {
                    if (addNewTaskFlag) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

private fun stageMainImageForOpenedWhatsappChat(
    context: Context,
    imageUri: Uri,
    title: String
) {
    listOf("com.whatsapp", "com.whatsapp.w4b").forEach { pkg ->
        runCatching {
            context.grantUriPermission(pkg, imageUri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    runCatching {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newUri(
                context.contentResolver,
                title.ifBlank { "Image publication" },
                imageUri
            )
        )
    }
    CoroutineScope(Dispatchers.IO).launch {
        ImageCompressionHelper.saveWhatsappShareImageToGallery(
            context = context.applicationContext ?: context,
            imageUri = imageUri,
            title = title
        )
    }
}

fun openWhatsappForPublication(
    context: Context,
    payload: PublicationWhatsappSharePayload,
    noPhoneMsg: String,
    noWhatsappMsg: String,
    onError: (String) -> Unit
) {
    val internationalDigits = normalizeWhatsappInternationalDigits(payload.phone)
    if (internationalDigits == null) {
        onError(noPhoneMsg)
        return
    }

    val fullMessage = formatPublicationWhatsappShareMessage(
        context = context,
        payload = payload
    )
    val directIntents = buildWhatsappDirectViewIntents(
        rawPhone = payload.phone,
        prefilledMessage = fullMessage,
        addNewTaskFlag = context !is Activity
    )
    if (directIntents.isEmpty()) {
        onError(noPhoneMsg)
        return
    }

    val imageUri = ImageCompressionHelper.createWhatsappShareImageUri(
        context = context,
        rawBase64 = payload.firstImageBase64
    )
    if (imageUri != null) {
        stageMainImageForOpenedWhatsappChat(
            context = context,
            imageUri = imageUri,
            title = payload.title
        )
    }

    for (intent in directIntents) {
        try {
            context.startActivity(intent)
            if (imageUri != null) {
                runCatching {
                    Toast.makeText(
                        context,
                        context.getString(R.string.whatsapp_image_ready_hint),
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            return
        } catch (_: ActivityNotFoundException) {
            // Try next direct WhatsApp target
        } catch (_: SecurityException) {
            // Try next direct WhatsApp target
        }
    }
    onError(noWhatsappMsg)
}
