package com.example.data

import java.text.Normalizer
import java.util.Locale

data class FrenchTextSuggestion(
    val id: String,
    val originalFragment: String,
    val suggestedFragment: String,
    val startIndex: Int,
    val endIndex: Int,
    val isGrammarRule: Boolean
)

/**
 * Pure-Kotlin French orthographic & grammatical helper for free-text form inputs.
 * Detects common gender/number agreement errors (e.g. "un chemise" -> "une chemise"),
 * verb/expression mistakes, missing French accents, and frequent typing errors while
 * preserving the user's meaning and letting the user accept or keep their original text.
 */
object FrenchTextCorrectionHelper {

    private val frLocale = Locale.FRENCH

    private data class WordSpan(
        val text: String,
        val start: Int,
        val end: Int
    )

    // Nouns requiring feminine agreement (canonical accented form)
    private val feminineNouns: Set<String> = setOf(
        "chemise", "robe", "jupe", "veste", "chaussure", "sandale", "ceinture", "montre",
        "lunette", "perruque", "mèche", "tresse", "sacoche", "pochette",
        "maison", "villa", "chambre", "cuisine", "salle", "douche", "cour", "parcelle",
        "boutique", "entreprise", "société", "agence", "offre", "annonce", "demande",
        "proposition", "vente", "location", "voiture", "moto", "table", "chaise",
        "armoire", "machine", "télé", "télévision", "climatisation", "réparation",
        "installation", "construction", "peinture", "coiffure", "couture", "livraison",
        "disponibilité", "expérience", "formation", "étude", "université", "école",
        "attestation", "carte", "pièce", "photo", "image", "adresse", "ville", "commune",
        "zone", "semaine", "journée", "nuit", "heure", "année", "personne", "famille",
        "femme", "fille", "aide", "qualité", "garantie", "facture", "commande",
        "batterie", "clé", "clef", "porte", "fenêtre", "toiture", "plomberie",
        "électricité", "menuiserie", "maçonnerie", "mécanique", "sécurité", "propreté",
        "restauration", "boisson", "nourriture", "marchandise", "compétence", "spécialité",
        "référence", "solution", "activité", "prestation", "surface", "superficie",
        "boîte", "assurance", "visite", "clôture", "terrasse", "piscine", "caution"
    )

    // Nouns requiring masculine agreement (canonical accented form)
    private val masculineNouns: Set<String> = setOf(
        "pantalon", "boubou", "costume", "tissu", "téléphone", "ordinateur", "frigo",
        "réfrigérateur", "climatiseur", "ventilateur", "groupe", "véhicule", "camion",
        "appartement", "studio", "immeuble", "terrain", "bureau", "magasin", "atelier",
        "salon", "garage", "quartier", "secteur", "travail", "métier", "service",
        "produit", "article", "prix", "tarif", "loyer", "diplôme", "niveau", "domaine",
        "dossier", "message", "client", "prestataire", "partenaire", "emploi", "poste",
        "contrat", "jour", "mois", "an", "matin", "soir", "état", "besoin", "problème",
        "projet", "modèle", "moteur", "pneu", "sac", "lit", "canapé", "matelas", "bois",
        "fer", "ciment", "carreau", "meuble", "espace", "vélo", "scooter", "bus",
        "tableau", "écran", "clavier", "chargeur", "câble", "compteur", "robinet",
        "lavabo", "portail", "toit", "mur", "sol", "plafond", "jardin", "parking",
        "restaurant", "hôtel", "commerce", "transport", "nettoyage", "dépannage"
    )

    // Countable nouns that should take trailing -s after "des", "quelques", "plusieurs", "deux", etc.
    private val pluralizableS: Set<String> = setOf(
        "chemise", "robe", "jupe", "veste", "chaussure", "sandale", "montre", "lunette",
        "pantalon", "boubou", "costume", "téléphone", "ordinateur", "voiture", "moto",
        "maison", "villa", "chambre", "appartement", "studio", "pièce", "photo", "image",
        "service", "produit", "article", "client", "jour", "semaine", "année", "heure",
        "réparation", "installation", "commande", "facture", "vêtement", "meuble",
        "table", "chaise", "pneu", "sac", "dossier", "offre", "annonce", "compétence"
    )

    private val pluralDeterminers: Set<String> = setOf(
        "des", "les", "ces", "mes", "tes", "ses", "nos", "vos", "leurs",
        "quelques", "plusieurs", "deux", "trois", "quatre", "cinq", "six",
        "sept", "huit", "neuf", "dix", "tous", "toutes"
    )

    // Unambiguous single-word spelling, accent, and typo corrections
    // (excludes unaccented words that are themselves distinct valid French words like "a", "ou", "sur", "la", "du")
    private val wordCorrections: Map<String, String> = mapOf(
        // Accents & professions
        "electricien" to "électricien",
        "electriciene" to "électricienne",
        "electricienne" to "électricienne",
        "electricite" to "électricité",
        "electrique" to "électrique",
        "electromenager" to "électroménager",
        "mecanicien" to "mécanicien",
        "mecanicienne" to "mécanicienne",
        "mecanique" to "mécanique",
        "macon" to "maçon",
        "maconnerie" to "maçonnerie",
        "plombier" to "plombier",
        "plombiere" to "plombière",
        "menuisier" to "menuisier",
        "etancheite" to "étanchéité",
        "etanche" to "étanche",
        "depannage" to "dépannage",
        "depanner" to "dépanner",
        "reparation" to "réparation",
        "reparations" to "réparations",
        "reparer" to "réparer",
        "renovation" to "rénovation",
        "decoration" to "décoration",
        "demenagement" to "déménagement",
        "menage" to "ménage",
        "securite" to "sécurité",
        "serrurier" to "serrurier",
        "ingenieur" to "ingénieur",
        "ingenierie" to "ingénierie",
        "comptabilite" to "comptabilité",
        "secretariat" to "secrétariat",
        "secretaire" to "secrétaire",
        "medecin" to "médecin",
        "patisserie" to "pâtisserie",
        "esthetique" to "esthétique",
        "beaute" to "beauté",
        "sante" to "santé",
        "metier" to "métier",
        "metiers" to "métiers",
        "specialite" to "spécialité",
        "specialise" to "spécialisé",
        "specialisee" to "spécialisée",
        "competence" to "compétence",
        "competences" to "compétences",
        "competent" to "compétent",
        "competente" to "compétente",
        "experience" to "expérience",
        "experiences" to "expériences",
        "experimente" to "expérimenté",
        "experimentee" to "expérimentée",
        "qualifie" to "qualifié",
        "qualifiee" to "qualifiée",
        "certifie" to "certifié",
        "certifiee" to "certifiée",
        "disponibilite" to "disponibilité",
        "disponnible" to "disponible",
        "disponibe" to "disponible",
        "disponble" to "disponible",
        "professionel" to "professionnel",
        "proffessionnel" to "professionnel",
        "professionelle" to "professionnelle",
        "proffessionnelle" to "professionnelle",
        "serieux" to "sérieux",
        "serieuse" to "sérieuse",
        "honnete" to "honnête",
        "efficasse" to "efficace",
        "immediatement" to "immédiatement",
        "immediat" to "immédiat",
        // Studies & CV
        "etude" to "étude",
        "etudes" to "études",
        "etudiant" to "étudiant",
        "etudiante" to "étudiante",
        "etablissement" to "établissement",
        "universite" to "université",
        "lycee" to "lycée",
        "college" to "collège",
        "diplome" to "diplôme",
        "diplomes" to "diplômes",
        "annee" to "année",
        "annees" to "années",
        "journee" to "journée",
        "soiree" to "soirée",
        // Commerce, housing, auto
        "residence" to "résidence",
        "residences" to "résidences",
        "hotel" to "hôtel",
        "hotels" to "hôtels",
        "telephone" to "téléphone",
        "telephones" to "téléphones",
        "television" to "télévision",
        "tele" to "télé",
        "refrigerateur" to "réfrigérateur",
        "vetement" to "vêtement",
        "vetements" to "vêtements",
        "equipement" to "équipement",
        "equipements" to "équipements",
        "materiel" to "matériel",
        "vehicule" to "véhicule",
        "vehicules" to "véhicules",
        "kilometrage" to "kilométrage",
        "boite" to "boîte",
        "modele" to "modèle",
        "apartement" to "appartement",
        "appartemment" to "appartement",
        "fenetre" to "fenêtre",
        "cloture" to "clôture",
        "piece" to "pièce",
        "pieces" to "pièces",
        "cle" to "clé",
        "batiment" to "bâtiment",
        "batiments" to "bâtiments",
        "societe" to "société",
        "societes" to "sociétés",
        "entreprisse" to "entreprise",
        "clientele" to "clientèle",
        "negociable" to "négociable",
        "negocier" to "négocier",
        "qualite" to "qualité",
        "etat" to "état",
        "ocasion" to "occasion",
        "occassion" to "occasion",
        "payement" to "paiement",
        "numero" to "numéro",
        "numeros" to "numéros",
        "addresse" to "adresse",
        "proximite" to "proximité",
        "derriere" to "derrière",
        "precis" to "précis",
        "precise" to "précise",
        "different" to "différent",
        "differente" to "différente",
        "general" to "général",
        "generale" to "générale",
        "special" to "spécial",
        "speciale" to "spéciale",
        "interesse" to "intéressé",
        "interessee" to "intéressée",
        "systeme" to "système",
        "probleme" to "problème",
        "problemes" to "problèmes",
        "reseau" to "réseau",
        "camera" to "caméra",
        "video" to "vidéo",
        "evenement" to "événement",
        "ceremonie" to "cérémonie",
        "restorant" to "restaurant",
        "canape" to "canapé",
        "meche" to "mèche",
        "meches" to "mèches",
        // Common typos & everyday French words
        "bonjour" to "bonjour",
        "bonjou" to "bonjour",
        "bonsoir" to "bonsoir",
        "mercis" to "merci",
        "toujour" to "toujours",
        "beaucou" to "beaucoup",
        "beaucoups" to "beaucoup",
        "bcp" to "beaucoup",
        "tres" to "très",
        "deja" to "déjà",
        "bientot" to "bientôt",
        "apres" to "après",
        "aujourdhui" to "aujourd'hui",
        "realiser" to "réaliser",
        "realisation" to "réalisation",
        "verifie" to "vérifié",
        "verifiee" to "vérifiée",
        "verification" to "vérification",
        "referencement" to "référencement",
        "reference" to "référence",
        "activite" to "activité",
        "activites" to "activités",
        "publicite" to "publicité",
        "opportunite" to "opportunité",
        "opportunites" to "opportunités",
        "proposition" to "proposition",
        "presente" to "présente",
        "presentation" to "présentation",
        "reside" to "réside",
        "reserve" to "réservé",
        "reservation" to "réservation",
        "debouchage" to "débouchage",
        "excelent" to "excellent",
        "excelente" to "excellente",
        "infromatique" to "informatique",
        "serivce" to "service",
        "chemse" to "chemise",
        "travaille" to "travaille" // handled specifically after determiner if noun!
    ).filter { it.key != it.value }

    // Known valid French words so fuzzy edit-distance doesn't touch valid words
    private val validFrenchWords: Set<String> = buildSet {
        addAll(feminineNouns)
        addAll(masculineNouns)
        addAll(pluralizableS)
        addAll(wordCorrections.values)
        addAll(
            listOf(
                "bonjour", "bonsoir", "salut", "merci", "svp", "oui", "non", "avec", "sans",
                "pour", "dans", "sur", "sous", "entre", "vers", "chez", "depuis", "pendant",
                "avant", "après", "très", "bien", "bon", "bonne", "bons", "bonnes", "beau",
                "belle", "beaux", "belles", "grand", "grande", "petit", "petite", "nouveau",
                "nouvelle", "neuf", "neuve", "propre", "rapide", "sérieux", "sérieuse",
                "disponible", "disponibles", "dispo", "urgent", "urgente", "urgents", "urgentes",
                "prix", "tarif", "tarifs",
                "francs", "cfa", "fcfa", "abidjan", "cocody", "yopougon", "plateau",
                "marcory", "koumassi", "treichville", "adjamé", "abobo", "bouaké", "daloa",
                "korhogo", "yamoussoukro", "livraison", "livraisons", "gratuite", "gratuit", "gratuits", "gratuites", "payant",
                "vendre", "louer", "acheter", "chercher", "trouver", "contacter", "contactez", "appeler", "appelez",
                "écrire", "écrivez", "envoyer", "envoyez", "proposer", "proposez", "présenter", "travailler", "réparer",
                "installer", "construire", "nettoyer", "coiffer", "coudre", "conduire",
                "livre", "livrer", "commande", "commandes", "commander", "vente", "ventes", "location", "locations", "boutique", "boutiques",
                "partenaire", "partenaires", "prestataire", "prestataires", "client", "clients", "cliente", "clientes",
                "femme", "femmes", "homme", "hommes", "enfant", "enfants", "jeune", "jeunes", "équipe", "équipes", "travail", "travailler", "travaille",
                "fais", "fait", "suis", "est", "sont", "sommes", "avez", "avons", "ont",
                "peux", "peut", "pouvez", "pouvons", "veux", "veut", "voulez", "voulons",
                "dois", "doit", "devez", "devons", "cherche", "propose", "vends", "vend",
                "achète", "offre", "offres", "donne", "prend", "prends", "parle", "écris",
                "tous", "toutes", "tout", "toute", "plus", "moins", "aussi", "encore",
                "toujours", "jamais", "souvent", "parfois", "beaucoup", "peu", "trop",
                "comme", "mais", "donc", "car", "parce", "quand", "alors", "puis", "ensuite",
                "ici", "là", "près", "loin", "haut", "bas", "droite", "gauche", "centre",
                "quartier", "quartiers", "rue", "avenue", "boulevard", "carrefour", "marché", "école", "écoles",
                "université", "universités", "diplôme", "diplômes", "niveau", "niveaux", "bac", "bts", "licence", "master",
                "expérience", "expériences", "formation", "formations", "stage", "stages", "emploi", "emplois", "poste", "postes",
                "salaire", "heure", "heures", "jour", "jours", "semaine", "semaines", "mois", "année", "années",
                "matin", "midi", "soir", "nuit", "week", "end", "weekend", "samedi", "dimanche",
                "lundi", "mardi", "mercredi", "jeudi", "vendredi", "whatsapp", "appel",
                "appels", "message", "messages", "numéro", "numéros", "contact", "contacts", "mail",
                "gmail", "site", "lien", "liens", "page", "compte", "profil", "profils", "photo", "photos",
                "vidéo", "vidéos", "image", "images", "couleur", "couleurs", "taille", "tailles",
                "blanc", "blanche", "blancs", "blanches", "noir", "noire", "noirs", "noires",
                "rouge", "rouges", "bleu", "bleue", "bleus", "bleues", "vert", "verte", "verts", "vertes",
                "jaune", "jaunes", "orange", "gris", "grise", "marron", "rose", "roses",
                "beige", "coton", "cuir", "bois", "métal", "plastique", "verre",
                "originale", "original", "originaux", "originales", "qualité", "qualités", "garantie", "garanties", "négociable", "négociables", "fixe", "fixes",
                "abordable", "abordables", "professionnel", "professionnelle", "professionnels", "professionnelles",
                "compétent", "compétente", "compétents", "compétentes", "qualifié", "qualifiée", "qualifiés", "qualifiées",
                "expérimenté", "expérimentée", "expérimentés", "expérimentées", "certifié", "certifiée", "certifiés", "certifiées",
                "intéressé", "intéressée", "intéressés", "intéressées", "sérieux", "sérieuse", "sérieuses",
                "moderne", "modernes", "climatisé", "climatisée", "climatisés", "climatisées", "meublé", "meublée", "meublés", "meublées", "équipé",
                "équipée", "équipés", "équipées", "sécurisé", "sécurisée", "sécurisés", "sécurisées", "calme", "calmes", "proche", "proches", "accessible", "accessibles",
                "automatique", "automatiques", "manuelle", "manuelles", "essence", "diesel", "gazoil", "neuf", "neufs", "neuve", "neuves",
                "occasion", "état", "états", "parfait", "parfaite", "parfaits", "parfaites", "excellent", "excellente", "excellents", "excellentes",
                "divers", "diverses", "plusieurs", "quelques", "nouveaux", "nouvelles", "beaux", "belles", "grands", "grandes", "petits", "petites", "bons", "bonnes",
                "informatique", "bureautique", "maintenance", "comptabilité", "commerce",
                "marketing", "logistique", "transport", "bâtiment", "plomberie",
                "électricité", "menuiserie", "maçonnerie", "mécanique", "carrosserie",
                "peinture", "soudure", "climatisation", "froid", "coiffure", "couture",
                "esthétique", "cuisine", "restaurant", "restaurants", "pâtisserie", "traiteur",
                "nettoyage", "gardiennage", "sécurité", "jardinage", "déménagement",
                "rapide", "rapides", "efficace", "efficaces", "honnête", "honnêtes"
            )
        )
    }

    // Safe high-value fuzzy dictionary (words >= 6 chars where 1-char typo is unambiguous)
    private val fuzzyTargetVocabulary: List<String> = listOf(
        "chemise", "pantalon", "chaussure", "vêtement", "téléphone", "ordinateur",
        "appartement", "résidence", "boutique", "entreprise", "société", "partenaire",
        "prestataire", "disponible", "disponibilité", "expérience", "compétence",
        "professionnel", "professionnelle", "électricien", "mécanicien", "plombier",
        "menuisier", "climatisation", "réparation", "installation", "construction",
        "livraison", "informatique", "comptabilité", "secrétariat", "maintenance",
        "dépannage", "nettoyage", "gardiennage", "restaurant", "négociable",
        "kilométrage", "automatique", "assurance", "attestation", "université",
        "établissement", "spécialité", "présentation", "opportunité", "description",
        "soumission", "commission", "publication", "vérification", "confirmation",
        "proposition", "excellent", "excellente", "impeccable", "rapidement",
        "immédiatement", "contactez", "contacter", "intéressé", "intéressée",
        "abordable", "garantie", "qualité", "sérieux", "sérieuse"
    )

    private val phraseRules: List<Pair<Regex, (MatchResult) -> String?>> = listOf(
        // Common French contractions / elisions
        Regex("\\b(j)\\s+(ai)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "j'ai")
        },
        Regex("\\b(c)\\s+(est)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "c'est")
        },
        Regex("\\b(n)\\s+(est)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "n'est")
        },
        Regex("\\b(d)\\s+(un)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "d'un")
        },
        Regex("\\b(d)\\s+(une)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "d'une")
        },
        Regex("\\b(d)\\s+(accord)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "d'accord")
        },
        Regex("\\b(qu)\\s+(il|elle|on|un|une)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "qu'${m.groupValues[2].lowercase(frLocale)}")
        },
        Regex("\\bs\\s*il\\s+vous\\s+plait\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "s'il vous plaît")
        },
        // Preposition "à" in unmistakable fixed idioms
        Regex("\\ba\\s+(vendre|louer|partir|domicile|proximit[eé]|discuter|n[eé]gocier|temps|l['’]heure)\\b", RegexOption.IGNORE_CASE) to { m ->
            val rest = m.groupValues[1].lowercase(frLocale)
                .replace("proximite", "proximité")
                .replace("negocier", "négocier")
            preserveLeadCase(m.value, "à $rest")
        },
        Regex("\\bmise\\s+a\\s+jour\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "mise à jour")
        },
        // Frequent verb/pronoun errors
        Regex("\\bje\\s+fait\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je fais")
        },
        Regex("\\bje\\s+vend\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je vends")
        },
        Regex("\\bje\\s+prend\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je prends")
        },
        Regex("\\bje\\s+comprend\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je comprends")
        },
        Regex("\\bje\\s+connait\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je connais")
        },
        Regex("\\bje\\s+(veu|veut)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je veux")
        },
        Regex("\\bje\\s+(peu|peut)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je peux")
        },
        Regex("\\bje\\s+doit\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "je dois")
        },
        Regex("\\bvous\\s+pouver\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "vous pouvez")
        },
        Regex("\\bvous\\s+vouler\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "vous voulez")
        },
        Regex("\\bvous\\s+aver\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "vous avez")
        },
        Regex("\\bnous\\s+(feson|faison)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "nous faisons")
        },
        Regex("\\bnous\\s+proposon\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "nous proposons")
        },
        Regex("\\bnous\\s+vendon\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "nous vendons")
        },
        // Tout / Tous / Toute / Toutes agreements
        Regex("\\btout\\s+les\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "tous les")
        },
        Regex("\\btoute\\s+les\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "toutes les")
        },
        Regex("\\btous\\s+le\\s+monde\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "tout le monde")
        },
        // "besoin un/une ..." -> "besoin d'un/d'une ..."
        Regex("\\bbesoin\\s+(un|une)\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "besoin d'${m.groupValues[1].lowercase(frLocale)}")
        },
        // "bon/mon/un/le/ce/du travaille" -> "... travail"
        Regex("\\b(un|le|mon|ton|son|ce|du|bon|petit|grand)\\s+travaille\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "${m.groupValues[1].lowercase(frLocale)} travail")
        },
        // "très bon etat" -> "très bon état"
        Regex("\\b(bon|mauvais)\\s+etat\\b", RegexOption.IGNORE_CASE) to { m ->
            preserveLeadCase(m.value, "${m.groupValues[1].lowercase(frLocale)} état")
        }
    )

    /**
     * Analyzes [text] and returns ordered, non-overlapping orthographic & grammatical suggestions.
     */
    fun analyzeText(text: String, maxSuggestions: Int = 3): List<FrenchTextSuggestion> {
        if (text.isBlank()) return emptyList()

        val candidates = mutableListOf<FrenchTextSuggestion>()
        val coveredRanges = mutableListOf<IntRange>()

        fun isOverlapping(start: Int, end: Int): Boolean {
            return coveredRanges.any { start < it.last && end > it.first }
        }

        fun addCandidate(
            start: Int,
            end: Int,
            original: String,
            suggested: String,
            isGrammar: Boolean
        ) {
            if (start < 0 || end > text.length || start >= end) return
            if (original == suggested) return
            if (isOverlapping(start, end)) return
            coveredRanges.add(start until end)
            candidates.add(
                FrenchTextSuggestion(
                    id = "$start:$end:$suggested",
                    originalFragment = original,
                    suggestedFragment = suggested,
                    startIndex = start,
                    endIndex = end,
                    isGrammarRule = isGrammar
                )
            )
        }

        // 1. Phrase / expression rules first
        for ((regex, builder) in phraseRules) {
            for (match in regex.findAll(text)) {
                val replacement = builder(match) ?: continue
                if (replacement != match.value) {
                    addCandidate(
                        start = match.range.first,
                        end = match.range.last + 1,
                        original = match.value,
                        suggested = replacement,
                        isGrammar = true
                    )
                }
            }
        }

        // 2. Tokenize words for determiner-noun agreement & single-word spell/accent checks
        val words = tokenizeWords(text)

        // Two-word determiner + noun agreement (gender, elision, plural)
        for (i in 0 until words.size - 1) {
            val w1 = words[i]
            val w2 = words[i + 1]
            // Must only be separated by simple whitespace (no punctuation or newline break)
            val between = text.substring(w1.end, w2.start)
            if (between.isEmpty() || !between.all { it == ' ' }) continue
            if (isOverlapping(w1.start, w2.end)) continue

            val detLower = w1.text.lowercase(frLocale)
            val rawNounLower = w2.text.lowercase(frLocale)
            val canonicalNoun = wordCorrections[rawNounLower] ?: rawNounLower

            // Skip plural agreement checks if there is a third word adjective/etc.? No, check direct det + noun:
            val agreementFix = computeDeterminerNounAgreement(detLower, rawNounLower, canonicalNoun)
            if (agreementFix != null) {
                val originalSlice = text.substring(w1.start, w2.end)
                val formatted = preserveLeadCase(originalSlice, agreementFix)
                if (formatted != originalSlice) {
                    addCandidate(
                        start = w1.start,
                        end = w2.end,
                        original = originalSlice,
                        suggested = formatted,
                        isGrammar = true
                    )
                }
            }
        }

        // 3. Single-word accent / typo / safe fuzzy checks
        for (w in words) {
            if (isOverlapping(w.start, w.end)) continue
            if (w.text.length <= 2) continue
            // Skip URLs, emails, all-caps acronyms, numbers
            if (w.text.any { it.isDigit() }) continue
            if (isLikelyUrlOrEmailToken(text, w.start, w.end)) continue

            val lower = w.text.lowercase(frLocale)
            if (lower == "travaille" || lower == "bonjour") continue
            if (lower in validFrenchWords) continue
            if (lower.endsWith("s") && lower.dropLast(1) in validFrenchWords) continue

            val directFix = wordCorrections[lower]
            val suggestion = when {
                directFix != null -> directFix
                // Skip capitalized proper nouns in the middle of a sentence if not in direct dictionary
                w.text.first().isUpperCase() && !isSentenceStart(text, w.start) -> null
                lower.length >= 6 -> findFuzzyCorrection(lower)
                else -> null
            }

            if (suggestion != null && suggestion != lower) {
                val formatted = preserveWordCase(w.text, suggestion)
                if (formatted != w.text) {
                    addCandidate(
                        start = w.start,
                        end = w.end,
                        original = w.text,
                        suggested = formatted,
                        isGrammar = false
                    )
                }
            }
        }

        return candidates
            .sortedBy { it.startIndex }
            .take(maxSuggestions)
    }

    /**
     * Applies a single [suggestion] cleanly onto [fullText].
     */
    fun applySuggestion(fullText: String, suggestion: FrenchTextSuggestion): String {
        if (suggestion.startIndex < 0 || suggestion.endIndex > fullText.length ||
            suggestion.startIndex > suggestion.endIndex
        ) {
            return fullText
        }
        val slice = fullText.substring(suggestion.startIndex, suggestion.endIndex)
        if (slice != suggestion.originalFragment) return fullText
        return buildString(fullText.length + 8) {
            append(fullText, 0, suggestion.startIndex)
            append(suggestion.suggestedFragment)
            append(fullText, suggestion.endIndex, fullText.length)
        }
    }

    /**
     * Applies multiple non-overlapping [suggestions] onto [fullText].
     */
    fun applyAllSuggestions(fullText: String, suggestions: List<FrenchTextSuggestion>): String {
        var result = fullText
        for (s in suggestions.sortedByDescending { it.startIndex }) {
            result = applySuggestion(result, s)
        }
        return result
    }

    private fun computeDeterminerNounAgreement(
        detLower: String,
        rawNounLower: String,
        canonicalNoun: String
    ): String? {
        // Plural agreement first
        if (detLower in pluralDeterminers && canonicalNoun in pluralizableS) {
            return "$detLower ${canonicalNoun}s"
        }

        // Handle "quelque <pluralizable>s" -> "quelques <noun>s"
        if (detLower == "quelque" && rawNounLower.endsWith("s") && rawNounLower.length > 3) {
            val singular = rawNounLower.dropLast(1)
            val canonSing = wordCorrections[singular] ?: singular
            if (canonSing in pluralizableS) {
                return "quelques ${canonSing}s"
            }
        }

        val isFemNoun = canonicalNoun in feminineNouns
        val isMascNoun = canonicalNoun in masculineNouns
        if (!isFemNoun && !isMascNoun) return null

        val startsWithVowelOrH = startsWithVowelOrSilentH(canonicalNoun)

        if (isFemNoun) {
            return when (detLower) {
                "un" -> "une $canonicalNoun"
                "le" -> if (startsWithVowelOrH) "l'$canonicalNoun" else "la $canonicalNoun"
                "la" -> if (startsWithVowelOrH) "l'$canonicalNoun" else if (rawNounLower != canonicalNoun) "la $canonicalNoun" else null
                "ce" -> "cette $canonicalNoun"
                "cet" -> "cette $canonicalNoun"
                "du" -> if (startsWithVowelOrH) "de l'$canonicalNoun" else "de la $canonicalNoun"
                "au" -> if (startsWithVowelOrH) "à l'$canonicalNoun" else "à la $canonicalNoun"
                "mon" -> if (startsWithVowelOrH) (if (rawNounLower != canonicalNoun) "mon $canonicalNoun" else null) else "ma $canonicalNoun"
                "ton" -> if (startsWithVowelOrH) (if (rawNounLower != canonicalNoun) "ton $canonicalNoun" else null) else "ta $canonicalNoun"
                "son" -> if (startsWithVowelOrH) (if (rawNounLower != canonicalNoun) "son $canonicalNoun" else null) else "sa $canonicalNoun"
                "ma" -> if (startsWithVowelOrH) "mon $canonicalNoun" else if (rawNounLower != canonicalNoun) "ma $canonicalNoun" else null
                "ta" -> if (startsWithVowelOrH) "ton $canonicalNoun" else if (rawNounLower != canonicalNoun) "ta $canonicalNoun" else null
                "sa" -> if (startsWithVowelOrH) "son $canonicalNoun" else if (rawNounLower != canonicalNoun) "sa $canonicalNoun" else null
                "bon" -> "bonne $canonicalNoun"
                "petit" -> "petite $canonicalNoun"
                "grand" -> "grande $canonicalNoun"
                "nouveau" -> "nouvelle $canonicalNoun"
                "beau" -> "belle $canonicalNoun"
                "premier" -> "première $canonicalNoun"
                "dernier" -> "dernière $canonicalNoun"
                "tout" -> "toute $canonicalNoun"
                else -> null
            }
        }

        // Masculine noun
        return when (detLower) {
            "une" -> "un $canonicalNoun"
            "la" -> if (startsWithVowelOrH) "l'$canonicalNoun" else "le $canonicalNoun"
            "le" -> if (startsWithVowelOrH) "l'$canonicalNoun" else if (rawNounLower != canonicalNoun) "le $canonicalNoun" else null
            "cette" -> if (startsWithVowelOrH) "cet $canonicalNoun" else "ce $canonicalNoun"
            "ce" -> if (startsWithVowelOrH) "cet $canonicalNoun" else if (rawNounLower != canonicalNoun) "ce $canonicalNoun" else null
            "ma" -> "mon $canonicalNoun"
            "ta" -> "ton $canonicalNoun"
            "sa" -> "son $canonicalNoun"
            "bonne" -> "bon $canonicalNoun"
            "petite" -> "petit $canonicalNoun"
            "grande" -> "grand $canonicalNoun"
            "nouvelle" -> if (startsWithVowelOrH) "nouvel $canonicalNoun" else "nouveau $canonicalNoun"
            "belle" -> if (startsWithVowelOrH) "bel $canonicalNoun" else "beau $canonicalNoun"
            "première" -> "premier $canonicalNoun"
            "dernière" -> "dernier $canonicalNoun"
            "toute" -> "tout $canonicalNoun"
            else -> null
        }
    }

    private fun startsWithVowelOrSilentH(word: String): Boolean {
        val norm = stripAccents(word.lowercase(frLocale))
        if (norm.isEmpty()) return false
        return norm[0] in charArrayOf('a', 'e', 'i', 'o', 'u', 'y', 'h')
    }

    private fun findFuzzyCorrection(wordLower: String): String? {
        val normInput = stripAccents(wordLower)
        var bestMatch: String? = null
        var bestScore = Int.MAX_VALUE

        for (candidate in fuzzyTargetVocabulary) {
            val normCand = stripAccents(candidate)
            // Never flag regular French plural/feminine inflections as typos
            if (normInput == "${normCand}s" || normInput == "${normCand}e" || normInput == "${normCand}es") {
                return null
            }
            if (kotlin.math.abs(normInput.length - normCand.length) > 1) continue
            // Require matching first letter to avoid aggressive false positives
            if (normInput.firstOrNull() != normCand.firstOrNull()) continue

            val dist = damerauLevenshtein(normInput, normCand)
            if (dist == 1) {
                return candidate
            }
            if (dist < bestScore) {
                bestScore = dist
                bestMatch = candidate
            }
        }
        return if (bestScore <= 1) bestMatch else null
    }

    private fun damerauLevenshtein(a: String, b: String): Int {
        val n = a.length
        val m = b.length
        if (n == 0) return m
        if (m == 0) return n
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                var d = minOf(
                    dp[i - 1][j] + 1,
                    dp[i][j - 1] + 1,
                    dp[i - 1][j - 1] + cost
                )
                if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                    d = minOf(d, dp[i - 2][j - 2] + cost)
                }
                dp[i][j] = d
            }
        }
        return dp[n][m]
    }

    private fun tokenizeWords(text: String): List<WordSpan> {
        val list = mutableListOf<WordSpan>()
        var i = 0
        while (i < text.length) {
            if (text[i].isLetter()) {
                val start = i
                i++
                while (i < text.length && text[i].isLetter()) {
                    i++
                }
                list.add(WordSpan(text.substring(start, i), start, i))
            } else {
                i++
            }
        }
        return list
    }

    private fun isLikelyUrlOrEmailToken(fullText: String, start: Int, end: Int): Boolean {
        val before = if (start > 0) fullText[start - 1] else ' '
        val after = if (end < fullText.length) fullText[end] else ' '
        if (before == '@' || before == '/' || before == '.' || after == '@' || after == '/') {
            return true
        }
        val snippetStart = maxOf(0, start - 10)
        val prefix = fullText.substring(snippetStart, start).lowercase(Locale.ROOT)
        return prefix.contains("http") || prefix.contains("www.")
    }

    private fun isSentenceStart(text: String, index: Int): Boolean {
        var i = index - 1
        while (i >= 0 && text[i].isWhitespace()) {
            if (text[i] == '\n') return true
            i--
        }
        if (i < 0) return true
        return text[i] == '.' || text[i] == '!' || text[i] == '?'
    }

    private fun preserveLeadCase(original: String, replacement: String): String {
        if (original.isEmpty() || replacement.isEmpty()) return replacement
        if (original.all { !it.isLetter() || it.isUpperCase() } && original.any { it.isLetter() }) {
            return replacement.uppercase(frLocale)
        }
        return if (original.first().isUpperCase()) {
            replacement.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(frLocale) else ch.toString()
            }
        } else {
            replacement
        }
    }

    private fun preserveWordCase(original: String, replacement: String): String {
        if (original.isEmpty() || replacement.isEmpty()) return replacement
        if (original.all { it.isUpperCase() }) {
            return replacement.uppercase(frLocale)
        }
        return if (original.first().isUpperCase()) {
            replacement.replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(frLocale) else ch.toString()
            }
        } else {
            replacement
        }
    }

    private fun stripAccents(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        val sb = StringBuilder(decomposed.length)
        for (ch in decomposed) {
            if (Character.getType(ch) != Character.NON_SPACING_MARK.toInt()) {
                sb.append(ch)
            }
        }
        return sb.toString()
    }
}
