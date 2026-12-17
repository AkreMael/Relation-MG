const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function pastDate(msOffset = 1000) {
  return new Date(Date.now() - msOffset);
}

function makeProviderPayload(ownerUid, isOnline = true, visibility = "pending_validation") {
  const ts = pastDate();
  const modStatus =
    visibility === "public"
      ? "ACCEPTEE"
      : visibility === "rejected"
      ? "REFUSEE"
      : "EN_ATTENTE_VALIDATION";
  return {
    ownerUid,
    visibility,
    moderationStatus: modStatus,
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: visibility === "pending_validation" ? "" : "admin_uid_1",
    nom: "Mimi Traoré",
    ville: "Abidjan",
    domaine: "Restauration et alimentation",
    metier: "Cuisine et traiteur",
    experience: "1 à 3 ans",
    dispo: "Immédiatement disponible",
    zone: "Abidjan et environs",
    presentation: "Plats africains et européens faits maison.",
    opportunite: "Commandes événementielles et particuliers",
    photoDataList: ["data_base64_sample_jpeg_string_12345"],
    isOnline,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read users, providers, or conversations", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("providers").where("visibility", "==", "public").get());
  await assertFails(
    unauthDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
});

test("User profile PII is strictly isolated to owner", async () => {
  const now = pastDate();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Alice Koné",
      ville: "Cocody",
      whatsapp: "0701020304",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Alice Koné",
      ville: "Cocody",
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner can save selfie and identity verification documents
  const updateTime = pastDate(200);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selfiePhotoBase64: "base64_selfie_jpeg_data",
      idDocTypes: ["CNI", "Permis"],
      idRectoBase64: "base64_id_recto_data",
      idVersoBase64: "base64_id_verso_data",
      idTermsAccepted: true,
      idVerified: false,
      idStatus: "EN ATTENTE DE VALIDATION",
      idRejectionReason: "",
      idReviewedBy: "",
      idReviewedAt: null,
      updatedAt: updateTime,
    })
  );

  // Owner can save FCM token (valid size) and reject oversized FCM token (> 512 chars)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fcmToken: "fcm_device_token_sample_abc123",
      updatedAt: updateTime,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      fcmToken: "t".repeat(513),
      updatedAt: updateTime,
    })
  );

  // Oversized selfie (> 350000 chars) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selfiePhotoBase64: "x".repeat(350001),
      updatedAt: updateTime,
    })
  );

  // Bob cannot read or update Alice's private profile / ID docs
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      idVerified: true,
      updatedAt: updateTime,
    })
  );
});

test("Signed-in user submits provider as pending_validation; Admin approves or refuses; owner can resubmit refused provider", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  // Owner cannot bypass Admin validation by creating with visibility='public'
  await assertFails(
    aliceDb.collection("providers").doc("prov_bypass").set(makeProviderPayload(ALICE_UID, true, "public"))
  );

  // Valid create enters pending_validation
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_alice_1").set(makeProviderPayload(ALICE_UID, true, "pending_validation"))
  );

  // Spoofing ownerUid fails
  await assertFails(
    aliceDb.collection("providers").doc("prov_spoof").set(makeProviderPayload(BOB_UID, true, "pending_validation"))
  );

  // Bob CANNOT read pending_validation provider directly
  await assertFails(bobDb.collection("providers").doc("prov_alice_1").get());

  // Bob can query public providers, unfiltered list fails for non-admin
  await assertSucceeds(bobDb.collection("providers").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("providers").get());

  // Alice can query her own pending providers, and cannot self-approve
  await assertSucceeds(aliceDb.collection("providers").where("ownerUid", "==", ALICE_UID).get());
  await assertFails(
    aliceDb.collection("providers").doc("prov_alice_1").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      updatedAt: pastDate(50),
    })
  );

  // Admin can refuse with reason & message, then Alice sees refused & can resubmit to pending_validation
  await assertSucceeds(
    adminDb.collection("providers").doc("prov_alice_1").update({
      visibility: "rejected",
      moderationStatus: "REFUSEE",
      rejectionReason: "Photos non conformes ou floues",
      rejectionMessage: "Merci d'ajouter une photo plus nette.",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(40),
    })
  );
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_alice_1").update({
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      presentation: "Plats africains faits maison avec photos nettes.",
      updatedAt: pastDate(30),
    })
  );

  // Admin accepts -> Bob can now read it
  await assertSucceeds(
    adminDb.collection("providers").doc("prov_alice_1").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(20),
    })
  );
  await assertSucceeds(bobDb.collection("providers").doc("prov_alice_1").get());

  // Bob cannot edit or delete Alice's provider
  await assertFails(
    bobDb.collection("providers").doc("prov_alice_1").update({ isOnline: false })
  );
  await assertFails(bobDb.collection("providers").doc("prov_alice_1").delete());

  // Alice (owner) can permanently delete her provider
  await assertSucceeds(aliceDb.collection("providers").doc("prov_alice_1").delete());
});

test("Relative provider validates whatsappNumber and whatsappSource for RELATIVE_NUMBER and MY_NUMBER", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const validRelativeCustom = {
    ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
    targetType: "RELATIVE",
    contactPhone: "+2250102030405",
    ownerPhone: "+2250701020304",
    whatsappNumber: "+2250701020304",
    whatsappSource: "RELATIVE_NUMBER",
    showWhatsapp: true,
    totalFee: 480,
  };
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_rel_custom_ok").set(validRelativeCustom)
  );

  const validRelativeMyNumber = {
    ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
    targetType: "RELATIVE",
    contactPhone: "+2250102030405",
    ownerPhone: "+2250500112233",
    whatsappNumber: "+2250500112233",
    whatsappSource: "MY_NUMBER",
    showWhatsapp: true,
    totalFee: 480,
  };
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_rel_my_ok").set(validRelativeMyNumber)
  );

  await assertFails(
    aliceDb.collection("providers").doc("prov_rel_bad_source").set({
      ...validRelativeCustom,
      whatsappSource: "UNKNOWN_SOURCE",
    })
  );

  await assertFails(
    aliceDb.collection("providers").doc("prov_rel_missing_number").set({
      ...validRelativeCustom,
      whatsappNumber: "",
    })
  );
});

test("Visitor can start conversation with online provider in atomic batch, and offline provider blocks new conversation", async () => {
  const now = pastDate(2000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("providers").doc("prov_online").set(makeProviderPayload(ALICE_UID, true, "public"));
    await ctx.firestore().collection("providers").doc("prov_offline").set(makeProviderPayload(CHARLIE_UID, false, "public"));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const convId = `${ALICE_UID}_${BOB_UID}`;

  // Batch create conversation + first message with online provider succeeds
  const batch = bobDb.batch();
  const convRef = bobDb.collection("conversations").doc(convId);
  const msgRef = convRef.collection("messages").doc("msg_1");
  batch.set(convRef, {
    participantUids: [BOB_UID, ALICE_UID],
    visitorUid: BOB_UID,
    workerUid: ALICE_UID,
    visitorName: "Bob Yao",
    workerName: "Mimi Traoré",
    providerId: "prov_online",
    providerService: "Cuisine et traiteur",
    lastMessageText: "Bonjour, je souhaite commander 5 plats.",
    lastSenderUid: BOB_UID,
    lastSenderName: "Bob Yao",
    unreadByUid: ALICE_UID,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(msgRef, {
    participantUids: [BOB_UID, ALICE_UID],
    senderUid: BOB_UID,
    senderName: "Bob Yao",
    text: "Bonjour, je souhaite commander 5 plats.",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Starting a NEW conversation with an OFFLINE provider fails
  const offlineBatch = bobDb.batch();
  const offConvRef = bobDb.collection("conversations").doc(`${BOB_UID}_${CHARLIE_UID}`);
  offlineBatch.set(offConvRef, {
    participantUids: [BOB_UID, CHARLIE_UID],
    visitorUid: BOB_UID,
    workerUid: CHARLIE_UID,
    visitorName: "Bob Yao",
    workerName: "Charlie",
    providerId: "prov_offline",
    providerService: "Plomberie",
    lastMessageText: "Besoin d'aide",
    lastSenderUid: BOB_UID,
    lastSenderName: "Bob Yao",
    unreadByUid: CHARLIE_UID,
    createdAt: now,
    updatedAt: now,
  });
  await assertFails(offlineBatch.commit());

  // Alice (worker) can read conversations and reply
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("conversations").where("participantUids", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    aliceDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .where("participantUids", "array-contains", ALICE_UID)
      .get()
  );

  // Alice replies
  const replyTime = pastDate(500);
  const replyBatch = aliceDb.batch();
  replyBatch.update(aliceDb.collection("conversations").doc(convId), {
    lastMessageText: "Disponible dès aujourd'hui !",
    lastSenderUid: ALICE_UID,
    lastSenderName: "Mimi Traoré",
    unreadByUid: BOB_UID,
    updatedAt: replyTime,
  });
  replyBatch.set(aliceDb.collection("conversations").doc(convId).collection("messages").doc("msg_2"), {
    participantUids: [BOB_UID, ALICE_UID],
    senderUid: ALICE_UID,
    senderName: "Mimi Traoré",
    text: "Disponible dès aujourd'hui !",
    createdAt: replyTime,
  });
  await assertSucceeds(replyBatch.commit());

  // Charlie cannot read Alice & Bob's conversation or messages
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  await assertFails(charlieDb.collection("conversations").doc(convId).get());
  await assertFails(
    charlieDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .doc("msg_1")
      .get()
  );
  await assertFails(
    charlieDb
      .collection("conversations")
      .doc(convId)
      .collection("messages")
      .get()
  );
});

test("Account binding enforces 1-to-1 Gmail and phone uniqueness and immutability", async () => {
  const crypto = require("node:crypto");
  const aliceEmail = "bnitolemiraculleux@gmail.com";
  const bobEmail = "bob.autre@gmail.com";
  const aliceEmailHash = crypto.createHash("sha256").update(aliceEmail).digest("hex");
  const bobEmailHash = crypto.createHash("sha256").update(bobEmail).digest("hex");
  const phoneNorm = "0506616396";
  const now = pastDate(1000);

  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: aliceEmail })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: bobEmail })
    .firestore();

  // Atomic batch binding for Alice succeeds
  const aliceBatch = aliceDb.batch();
  aliceBatch.set(aliceDb.collection("phone_bindings").doc(phoneNorm), {
    phoneNormalized: phoneNorm,
    ownerUid: ALICE_UID,
    emailHash: aliceEmailHash,
    createdAt: now,
  });
  aliceBatch.set(aliceDb.collection("email_bindings").doc(aliceEmailHash), {
    emailHash: aliceEmailHash,
    ownerUid: ALICE_UID,
    createdAt: now,
  });
  aliceBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    nom: "Maël Akre",
    ville: "Bassam",
    whatsapp: phoneNorm,
    email: aliceEmail,
    phoneNormalized: phoneNorm,
    isAccountBound: true,
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(aliceBatch.commit());

  // Cannot list phone_bindings or email_bindings
  await assertFails(bobDb.collection("phone_bindings").get());
  await assertFails(bobDb.collection("email_bindings").get());

  // Bob cannot overwrite Alice's phone binding or create duplicate phone binding
  await assertFails(
    bobDb.collection("phone_bindings").doc(phoneNorm).set({
      phoneNormalized: phoneNorm,
      ownerUid: BOB_UID,
      emailHash: bobEmailHash,
      createdAt: now,
    })
  );

  // Alice cannot bypass binding by changing phone or email once bound
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      phoneNormalized: "0700000000",
      whatsapp: "0700000000",
      updatedAt: pastDate(100),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAccountBound: false,
      updatedAt: pastDate(100),
    })
  );

  // Alice can still update nom/ville or selfie when preserving bound email/phone
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ville: "Grand-Bassam",
      updatedAt: pastDate(100),
    })
  );
});

test("Boutique listings enforce schema, WhatsApp fee rules, pending_validation -> admin moderation, resubmit, and owner-only deletion", async () => {
  const now = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const makeBoutiquePayload = (overrides = {}) => ({
    ownerUid: ALICE_UID,
    ownerName: "Alice Koné",
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    category: "LOCATION",
    title: "Groupe électrogène",
    description: "Pour tous vos événements et services.",
    priceText: "20 000 FCFA",
    propertyType: "",
    transactionType: "",
    location: "",
    contactPhone: "0701020304",
    showWhatsapp: false,
    totalFee: 150,
    photoDataList: ["base64_boutique_image_sample_123"],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  });

  // Unauthenticated cannot read boutique_listings
  await assertFails(
    unauthDb.collection("boutique_listings").where("visibility", "==", "public").get()
  );

  // Non-admin cannot create directly as public
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_bypass").set(
      makeBoutiquePayload({ visibility: "public", moderationStatus: "ACCEPTEE" })
    )
  );

  // Valid LOCATION without WhatsApp (150 F CFA) enters pending_validation
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_loc_1").set(makeBoutiquePayload())
  );

  // Bob CANNOT see pending_validation listing before Admin approves
  await assertFails(bobDb.collection("boutique_listings").doc("boutique_loc_1").get());

  // Admin refuses -> Alice updates and resubmits -> Admin accepts
  await assertSucceeds(
    adminDb.collection("boutique_listings").doc("boutique_loc_1").update({
      visibility: "rejected",
      moderationStatus: "REFUSEE",
      rejectionReason: "Prix ou tarif incohérent",
      rejectionMessage: "Précisez le tarif par jour.",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(50),
    })
  );
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_loc_1").update({
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      priceText: "20 000 FCFA / jour",
      updatedAt: pastDate(40),
    })
  );
  await assertSucceeds(
    adminDb.collection("boutique_listings").doc("boutique_loc_1").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(20),
    })
  );

  // Fee mismatch rejected (showWhatsapp=true requires 340, not 150)
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_bad_fee").set(
      makeBoutiquePayload({ showWhatsapp: true, totalFee: 150 })
    )
  );

  // Valid IMMOBILIER with WhatsApp (340 F CFA) and 3 photos succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_immo_1").set(
      makeBoutiquePayload({
        category: "IMMOBILIER",
        title: "Villa 4 pièces",
        propertyType: "Maison",
        transactionType: "A_LOUER",
        priceText: "250 000 FCFA / mois",
        location: "Cocody Angré",
        showWhatsapp: true,
        totalFee: 340,
        photoDataList: ["img1_sample_data", "img2_sample_data", "img3_sample_data"],
      })
    )
  );

  // LOCATION with 3 photos rejected (max 2 for non-Immobilier)
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_too_many").set(
      makeBoutiquePayload({
        photoDataList: ["img1_sample_data", "img2_sample_data", "img3_sample_data"],
      })
    )
  );

  // Valid AFFICHES without price succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_affiche_1").set(
      makeBoutiquePayload({
        category: "AFFICHES",
        title: "Grand concert live",
        priceText: "",
      })
    )
  );

  // Valid RESIDENCE without formulas (optional) + 3 photos + location succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_residence_1").set(
      makeBoutiquePayload({
        category: "RESIDENCE",
        title: "Résidence Les Palmiers",
        description: "Suites climatisées avec piscine et parking sécurisé.",
        priceText: "",
        location: "Cocody Riviera 3",
        hasPassage: false,
        passagePrice: "",
        hasJournee: false,
        journeePrice: "",
        servicesInfo: "",
        showWhatsapp: false,
        totalFee: 150,
        photoDataList: ["img1_sample_data", "img2_sample_data", "img3_sample_data"],
      })
    )
  );

  // Valid RESIDENCE with both Passage and Nue nuit prices + WhatsApp (340 F CFA) succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_residence_2").set(
      makeBoutiquePayload({
        category: "RESIDENCE",
        title: "Résidence Étoile d'Assinie",
        description: "Suites meublées vue lagune.",
        priceText: "Passage : 15 000 F CFA · Nue nuit : 45 000 F CFA",
        location: "Assinie Mafia",
        hasPassage: true,
        passagePrice: "15 000 F CFA",
        hasJournee: true,
        journeePrice: "45 000 F CFA",
        servicesInfo: "",
        showWhatsapp: true,
        totalFee: 340,
        photoDataList: ["img1_sample_data"],
      })
    )
  );

  // RESIDENCE with hasPassage=true but missing passagePrice fails
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_residence_bad_passage").set(
      makeBoutiquePayload({
        category: "RESIDENCE",
        title: "Résidence Sans Prix Passage",
        location: "Cocody",
        hasPassage: true,
        passagePrice: "",
      })
    )
  );

  // RESIDENCE without location fails
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_residence_no_loc").set(
      makeBoutiquePayload({
        category: "RESIDENCE",
        title: "Résidence Sans Lieu",
        location: "",
      })
    )
  );

  // Valid HOTEL with Passage, Journée, servicesInfo, location, and 3 photos succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_hotel_1").set(
      makeBoutiquePayload({
        category: "HOTEL",
        title: "Hôtel Ivoire Palace",
        description: "Chambres climatisées et suites panoramiques.",
        priceText: "Passage : 20 000 F CFA · Journée : 50 000 F CFA",
        location: "Plateau, Abidjan",
        hasPassage: true,
        passagePrice: "20 000 F CFA",
        hasJournee: true,
        journeePrice: "50 000 F CFA",
        servicesInfo: "Wifi, Petit-déjeuner, Piscine, Navette aéroport",
        showWhatsapp: true,
        totalFee: 340,
        photoDataList: ["img1_sample_data", "img2_sample_data", "img3_sample_data"],
      })
    )
  );

  // HOTEL without servicesInfo fails
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_hotel_no_services").set(
      makeBoutiquePayload({
        category: "HOTEL",
        title: "Hôtel Sans Services",
        location: "Marcory",
        servicesInfo: "",
      })
    )
  );

  // Valid RESTAURANT with name, description, tarifs, and photos succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_restaurant_1").set(
      makeBoutiquePayload({
        category: "RESTAURANT",
        title: "Chez Tantie Awa",
        description: "Cuisine ivoirienne traditionnelle et grillades au feu de bois.",
        priceText: "Plats dès 2 500 F CFA · Menu 5 000 F CFA",
        hasPassage: false,
        passagePrice: "",
        hasJournee: false,
        journeePrice: "",
        servicesInfo: "",
        showWhatsapp: false,
        totalFee: 150,
        photoDataList: ["img1_sample_data", "img2_sample_data"],
      })
    )
  );

  // RESTAURANT without priceText (tarifs) fails
  await assertFails(
    aliceDb.collection("boutique_listings").doc("boutique_restaurant_no_tarifs").set(
      makeBoutiquePayload({
        category: "RESTAURANT",
        title: "Restaurant Sans Tarif",
        description: "Spécialités locales.",
        priceText: "",
      })
    )
  );

  // Bob can read public boutique listings, cannot delete Alice's
  await assertSucceeds(
    bobDb.collection("boutique_listings").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("boutique_listings").doc("boutique_loc_1").delete());

  // Bob can start a conversation with Alice anchored on her boutique listing
  const convId = `${ALICE_UID}_${BOB_UID}`;
  const batch = bobDb.batch();
  const convRef = bobDb.collection("conversations").doc(convId);
  batch.set(convRef, {
    participantUids: [BOB_UID, ALICE_UID],
    visitorUid: BOB_UID,
    workerUid: ALICE_UID,
    visitorName: "Bob Yao",
    workerName: "Alice Koné",
    providerId: "boutique_loc_1",
    providerService: "Groupe électrogène",
    lastMessageText: "Est-il disponible ce samedi ?",
    lastSenderUid: BOB_UID,
    lastSenderName: "Bob Yao",
    unreadByUid: ALICE_UID,
    createdAt: now,
    updatedAt: now,
  });
  batch.set(convRef.collection("messages").doc("msg_b1"), {
    participantUids: [BOB_UID, ALICE_UID],
    senderUid: BOB_UID,
    senderName: "Bob Yao",
    text: "Est-il disponible ce samedi ?",
    createdAt: now,
  });
  await assertSucceeds(batch.commit());

  // Alice (owner) can delete her boutique listing
  await assertSucceeds(aliceDb.collection("boutique_listings").doc("boutique_loc_1").delete());
});

test("Partnership module enforces private data isolation, admin verified email, space activation, and 150 F CFA payment-gated publications", async () => {
  const now = pastDate(2000);
  const partnerId = "partner_alice_1";
  const activationPaymentId = "pay_act_alice_1";
  const publicationId = "pub_alice_1";
  const pubPaymentId = "pay_pub_alice_1";

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  // Unverified spoofed admin email must be denied admin privileges
  const spoofAdminDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "filantmael225@gmail.com",
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  // 1. Alice submits a partnership request WITH Mon espace (290 + 1000 = 1290 F CFA) in atomic batch
  const submitBatch = aliceDb.batch();
  submitBatch.set(aliceDb.collection("partnership_requests").doc(partnerId), {
    partnerId,
    ownerUid: ALICE_UID,
    activityType: "AGENCE_IMMOBILIERE",
    companyName: "Ivoire Immo Prestige",
    managerName: "Alice Kouassi",
    city: "Abidjan",
    phone: "0701020304",
    spaceRequested: true,
    activationFeeCfa: 1290,
    status: "EN_ATTENTE",
    adminNote: "",
    rejectionReason: "",
    rejectionMessage: "",
    createdAt: now,
    updatedAt: now,
  });
  submitBatch.set(aliceDb.collection("partner_private").doc(partnerId), {
    partnerId,
    ownerUid: ALICE_UID,
    activityType: "AGENCE_IMMOBILIERE",
    companyName: "Ivoire Immo Prestige",
    managerName: "Alice Kouassi",
    address: "Cocody Rue des Jardins, Lot 14",
    city: "Abidjan",
    phone: "0701020304",
    gmail: "secret.alice@gmail.com",
    allowPublicGmail: false,
    privateExtraFields: { rccm: "CI-ABJ-2026-B-123" },
    createdAt: now,
    updatedAt: now,
  });
  submitBatch.set(aliceDb.collection("partner_public").doc(partnerId), {
    partnerId,
    ownerUid: ALICE_UID,
    activityType: "AGENCE_IMMOBILIERE",
    companyName: "Ivoire Immo Prestige",
    activityLabel: "Agence immobilière",
    city: "Abidjan",
    publicDescription: "Vente et location de villas et terrains.",
    offeredServices: "Gestion locative, Vente",
    offeredProducts: "Villas, Terrains",
    publicPhone: "0701020304",
    publicGmail: "",
    allowPublicGmail: false,
    website: "https://ivoireimmo.ci",
    otherContacts: "",
    logoBase64: "",
    publicExtraFields: { biens: "Maisons, Appartements, Terrains" },
    publicActive: false,
    spaceEnabled: false,
    createdAt: now,
    updatedAt: now,
  });
  submitBatch.set(aliceDb.collection("partner_spaces").doc(partnerId), {
    partnerId,
    ownerUid: ALICE_UID,
    activityType: "AGENCE_IMMOBILIERE",
    companyName: "Ivoire Immo Prestige",
    spaceEnabled: false,
    activationFeeCfa: 1290,
    activationPaymentStatus: "EN_ATTENTE_WAVE",
    activationPaymentId,
    createdAt: now,
    updatedAt: now,
  });
  submitBatch.set(aliceDb.collection("partnership_payments").doc(activationPaymentId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Ivoire Immo Prestige",
    type: "ACTIVATION_ESPACE",
    publicationId: "",
    amountCfa: 1290,
    status: "EN_ATTENTE_WAVE",
    waveReference: "",
    confirmedBy: "",
    createdAt: now,
    updatedAt: now,
  });
  submitBatch.set(aliceDb.collection("partnership_quotas").doc(ALICE_UID), {
    ownerUid: ALICE_UID,
    createdCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(submitBatch.commit());

  // 2. Bob (visitor) CANNOT read partner_private, partnership_requests, partner_spaces, partnership_payments, or inactive partner_public
  await assertFails(bobDb.collection("partner_private").doc(partnerId).get());
  await assertFails(bobDb.collection("partnership_requests").doc(partnerId).get());
  await assertFails(bobDb.collection("partner_spaces").doc(partnerId).get());
  await assertFails(bobDb.collection("partnership_payments").doc(activationPaymentId).get());
  await assertFails(bobDb.collection("partner_public").doc(partnerId).get());

  // 3. Alice CANNOT self-approve her public profile or self-enable Mon espace
  await assertFails(
    aliceDb.collection("partner_public").doc(partnerId).update({
      publicActive: true,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("partner_spaces").doc(partnerId).update({
      spaceEnabled: true,
      updatedAt: pastDate(500),
    })
  );

  // 4. Spoofed unverified admin email CANNOT accept request or edit form config
  await assertFails(
    spoofAdminDb.collection("partnership_requests").doc(partnerId).update({
      status: "ACCEPTEE",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    spoofAdminDb.collection("partnership_form_configs").doc("ENTREPRISE").set({
      activityType: "ENTREPRISE",
      fields: [],
      spaceActivationFeeCfa: 1000,
      publicationFeeCfa: 150,
      updatedByUid: CHARLIE_UID,
      updatedAt: now,
    })
  );

  // 5. Verified Admin CAN read private coordinates, manage form config, confirm payment, and activate partner + space
  await assertSucceeds(adminDb.collection("partner_private").doc(partnerId).get());
  await assertSucceeds(
    adminDb.collection("partnership_form_configs").doc("AGENCE_IMMOBILIERE").set({
      activityType: "AGENCE_IMMOBILIERE",
      fields: [{ id: "biens", label: "Types de biens", requiredField: true, privateField: false }],
      spaceActivationFeeCfa: 1000,
      publicationFeeCfa: 150,
      updatedByUid: "admin_uid_1",
      updatedAt: now,
    })
  );

  const approveBatch = adminDb.batch();
  approveBatch.update(adminDb.collection("partnership_requests").doc(partnerId), {
    status: "ACCEPTEE",
    adminNote: "Dossier validé",
    updatedAt: pastDate(400),
  });
  approveBatch.update(adminDb.collection("partner_public").doc(partnerId), {
    publicActive: true,
    spaceEnabled: true,
    updatedAt: pastDate(400),
  });
  approveBatch.update(adminDb.collection("partner_spaces").doc(partnerId), {
    spaceEnabled: true,
    activationPaymentStatus: "CONFIRME",
    updatedAt: pastDate(400),
  });
  approveBatch.update(adminDb.collection("partnership_payments").doc(activationPaymentId), {
    status: "CONFIRME",
    waveReference: "WAVE-ADMIN-OK",
    confirmedBy: "admin_uid_1",
    updatedAt: pastDate(400),
  });
  await assertSucceeds(approveBatch.commit());

  // 6. Now Bob CAN view active public partner card, and CANNOT create a publication directly with visibility='public'
  await assertSucceeds(bobDb.collection("partner_public").where("publicActive", "==", true).get());
  await assertSucceeds(bobDb.collection("partner_public").doc(partnerId).get());

  // Partner CANNOT publish directly as 'public' bypassing payment
  await assertFails(
    aliceDb.collection("partner_publications").doc("pub_bypass").set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Ivoire Immo Prestige",
      activityType: "AGENCE_IMMOBILIERE",
      categoryTag: "Villa",
      title: "Villa Cocody",
      description: "Belle villa 5 pièces",
      hasPrice: false,
      priceText: "",
      city: "Abidjan",
      contactPhone: "0701020304",
      photoDataList: ["base64_photo_sample_123456"],
      extraDetails: { option: "À louer" },
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: "fake_pay",
      paymentStatus: "CONFIRME",
      createdAt: now,
      updatedAt: now,
    })
  );

  // 7. Partner creates publication as pending_payment + 150 F CFA payment EN_ATTENTE_WAVE
  const createPubBatch = aliceDb.batch();
  createPubBatch.set(aliceDb.collection("partner_publications").doc(publicationId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Ivoire Immo Prestige",
    activityType: "AGENCE_IMMOBILIERE",
    categoryTag: "Villa",
    title: "Villa 4 pièces Angré",
    description: "Disponible avec jardin.",
    hasPrice: false,
    priceText: "",
    city: "Abidjan",
    contactPhone: "0701020304",
    photoDataList: ["base64_photo_sample_123456"],
    extraDetails: { transaction: "À vendre" },
    visibility: "pending_payment",
    moderationStatus: "EN_ATTENTE_PAIEMENT",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    hiddenByAdmin: false,
    feeCfa: 150,
    paymentId: pubPaymentId,
    paymentStatus: "EN_ATTENTE_WAVE",
    createdAt: now,
    updatedAt: now,
  });
  createPubBatch.set(aliceDb.collection("partnership_payments").doc(pubPaymentId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Ivoire Immo Prestige",
    type: "PUBLICATION_PARTENAIRE",
    publicationId,
    amountCfa: 150,
    status: "EN_ATTENTE_WAVE",
    waveReference: "",
    confirmedBy: "",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(createPubBatch.commit());

  // Pending publication MUST NOT be readable by Bob
  await assertFails(bobDb.collection("partner_publications").doc(publicationId).get());

  // Promoting publication WITHOUT confirming linked payment FAILS
  await assertFails(
    aliceDb.collection("partner_publications").doc(publicationId).update({
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      paymentStatus: "CONFIRME",
      updatedAt: pastDate(200),
    })
  );

  // 8. Atomic batch confirming 150 F CFA Wave reference moves publication to 'pending_validation' (NOT 'public'!)
  const confirmPubBatch = aliceDb.batch();
  const confirmTime = pastDate(100);
  confirmPubBatch.update(aliceDb.collection("partnership_payments").doc(pubPaymentId), {
    status: "CONFIRME",
    waveReference: "WV98765432",
    confirmedBy: ALICE_UID,
    updatedAt: confirmTime,
  });
  confirmPubBatch.update(aliceDb.collection("partner_publications").doc(publicationId), {
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    paymentStatus: "CONFIRME",
    updatedAt: confirmTime,
  });
  await assertSucceeds(confirmPubBatch.commit());

  // Bob STILL CANNOT read publication while it is pending Admin validation
  await assertFails(bobDb.collection("partner_publications").doc(publicationId).get());

  // 9. Admin can refuse partner publication -> owner can resubmit in batch with new payment -> Admin accepts
  await assertSucceeds(
    adminDb.collection("partner_publications").doc(publicationId).update({
      visibility: "rejected",
      moderationStatus: "REFUSEE",
      rejectionReason: "Informations incomplètes ou imprécises",
      rejectionMessage: "Précisez la superficie exacte du terrain.",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(60),
    })
  );
  await assertFails(bobDb.collection("partner_publications").doc(publicationId).get());

  const resubmitPaymentId = "pay_pub_alice_resubmit";
  const resubmitBatch = aliceDb.batch();
  resubmitBatch.update(aliceDb.collection("partner_publications").doc(publicationId), {
    title: "Villa 4 pièces Angré (450m²)",
    visibility: "pending_payment",
    moderationStatus: "EN_ATTENTE_PAIEMENT",
    paymentStatus: "EN_ATTENTE_WAVE",
    paymentId: resubmitPaymentId,
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    updatedAt: pastDate(55),
  });
  resubmitBatch.set(aliceDb.collection("partnership_payments").doc(resubmitPaymentId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Ivoire Immo Prestige",
    type: "PUBLICATION_PARTENAIRE",
    publicationId,
    amountCfa: 150,
    status: "EN_ATTENTE_WAVE",
    waveReference: "",
    confirmedBy: "",
    createdAt: pastDate(55),
    updatedAt: pastDate(55),
  });
  await assertSucceeds(resubmitBatch.commit());

  const confirmResubmitBatch = aliceDb.batch();
  confirmResubmitBatch.update(aliceDb.collection("partnership_payments").doc(resubmitPaymentId), {
    status: "CONFIRME",
    waveReference: "WV55667788",
    confirmedBy: ALICE_UID,
    updatedAt: pastDate(52),
  });
  confirmResubmitBatch.update(aliceDb.collection("partner_publications").doc(publicationId), {
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    paymentStatus: "CONFIRME",
    updatedAt: pastDate(52),
  });
  await assertSucceeds(confirmResubmitBatch.commit());

  // 10. Admin accepts -> NOW Bob CAN read the public publication!
  await assertSucceeds(
    adminDb.collection("partner_publications").doc(publicationId).update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(50),
    })
  );

  await assertSucceeds(bobDb.collection("partner_publications").doc(publicationId).get());
  await assertSucceeds(
    bobDb
      .collection("partner_publications")
      .where("visibility", "==", "public")
      .where("hiddenByAdmin", "==", false)
      .get()
  );

  // Outsider cannot delete payment record, whereas Admin can delete obsolete payment dossiers
  await assertFails(bobDb.collection("partnership_payments").doc(pubPaymentId).delete());
  await assertSucceeds(adminDb.collection("partnership_payments").doc(pubPaymentId).delete());
});

test("Optional associatedPartner fields are allowed on providers, boutique_listings, and partner_publications within size bounds", async () => {
  const now = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  const provPayload = {
    ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
    associatedPartnerId: "partner_alice_1",
    associatedPartnerName: "Ivoire Immo Prestige",
    associatedPartnerLogo: "logo_b64_sample_123",
  };
  await assertSucceeds(aliceDb.collection("providers").doc("prov_assoc_ok").set(provPayload));

  // Oversized associatedPartnerLogo (> 350000 chars) rejected
  await assertFails(
    aliceDb.collection("providers").doc("prov_assoc_oversize").set({
      ...provPayload,
      associatedPartnerLogo: "x".repeat(350001),
    })
  );

  // Boutique listing with optional associatedPartner succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_assoc_ok").set({
      ownerUid: ALICE_UID,
      ownerName: "Alice Koné",
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      category: "VENTE",
      title: "Terrain titré Bingerville",
      description: "Lot de 500m2 avec ACD.",
      priceText: "15 000 000 F CFA",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0701020304",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["base64_boutique_image_sample_123"],
      associatedPartnerId: "partner_alice_1",
      associatedPartnerName: "Ivoire Immo Prestige",
      associatedPartnerLogo: "logo_b64_sample_123",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Partner onboarding enforces 290 F CFA simple / 1290 F CFA with space and isolates per-partner wallets", async () => {
  const now = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  // Simple partner request at 0 F CFA or old 150 F CFA must be rejected (minimum is now 290 F CFA)
  await assertFails(
    aliceDb.collection("partnership_requests").doc("partner_free_bad").set({
      partnerId: "partner_free_bad",
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Zero Fee SARL",
      managerName: "Alice Kouassi",
      city: "Abidjan",
      phone: "0701020304",
      spaceRequested: false,
      activationFeeCfa: 0,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("partnership_payments").doc("pay_underpaid_150").set({
      partnerId: "partner_underpaid_150",
      ownerUid: ALICE_UID,
      companyName: "Old Tariff SARL",
      type: "MISE_EN_LIGNE_PARTENAIRE",
      publicationId: "",
      amountCfa: 150,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  // Creating a new partnership WITH spaceRequested=true below 1290 F CFA (e.g. 1000 or 1150) MUST be rejected
  const underpaidSpaceBatch = aliceDb.batch();
  underpaidSpaceBatch.set(aliceDb.collection("partnership_requests").doc("partner_space_underpaid"), {
    partnerId: "partner_space_underpaid",
    ownerUid: ALICE_UID,
    activityType: "ENTREPRISE",
    companyName: "Underpaid Space SARL",
    managerName: "Alice Kouassi",
    city: "Abidjan",
    phone: "0701020304",
    spaceRequested: true,
    activationFeeCfa: 1150,
    status: "EN_ATTENTE",
    adminNote: "",
    rejectionReason: "",
    rejectionMessage: "",
    createdAt: now,
    updatedAt: now,
  });
  underpaidSpaceBatch.set(aliceDb.collection("partnership_quotas").doc(ALICE_UID), {
    ownerUid: ALICE_UID,
    createdCount: 1,
    updatedAt: now,
  });
  await assertFails(underpaidSpaceBatch.commit());

  // Simple partner listing at 290 F CFA + 0 F CFA wallet initialization succeeds
  const simplePartnerId = "partner_simple_290";
  const simplePayId = "pay_simple_290";
  const simpleBatch = aliceDb.batch();
  simpleBatch.set(aliceDb.collection("partnership_requests").doc(simplePartnerId), {
    partnerId: simplePartnerId,
    ownerUid: ALICE_UID,
    activityType: "ENTREPRISE",
    companyName: "Horizon Tech CI",
    managerName: "Alice Kouassi",
    city: "Abidjan",
    phone: "0701020304",
    spaceRequested: false,
    activationFeeCfa: 290,
    status: "EN_ATTENTE",
    adminNote: "",
    rejectionReason: "",
    rejectionMessage: "",
    createdAt: now,
    updatedAt: now,
  });
  simpleBatch.set(aliceDb.collection("partner_spaces").doc(simplePartnerId), {
    partnerId: simplePartnerId,
    ownerUid: ALICE_UID,
    activityType: "ENTREPRISE",
    companyName: "Horizon Tech CI",
    spaceEnabled: false,
    activationFeeCfa: 290,
    activationPaymentStatus: "EN_ATTENTE_WAVE",
    activationPaymentId: simplePayId,
    createdAt: now,
    updatedAt: now,
  });
  simpleBatch.set(aliceDb.collection("partnership_payments").doc(simplePayId), {
    partnerId: simplePartnerId,
    ownerUid: ALICE_UID,
    companyName: "Horizon Tech CI",
    type: "MISE_EN_LIGNE_PARTENAIRE",
    publicationId: "",
    amountCfa: 290,
    status: "EN_ATTENTE_WAVE",
    waveReference: "",
    confirmedBy: "",
    createdAt: now,
    updatedAt: now,
  });
  simpleBatch.set(aliceDb.collection("partner_wallets").doc(simplePartnerId), {
    partnerId: simplePartnerId,
    ownerUid: ALICE_UID,
    companyName: "Horizon Tech CI",
    balanceCfa: 0,
    totalEarnedCfa: 0,
    creditedPublicationsCount: 0,
    createdAt: now,
    updatedAt: now,
  });
  simpleBatch.set(aliceDb.collection("partnership_quotas").doc(ALICE_UID), {
    ownerUid: ALICE_UID,
    createdCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(simpleBatch.commit());

  // Partner CANNOT inflate their own wallet balance or read another user's wallet
  await assertFails(
    aliceDb.collection("partner_wallets").doc(simplePartnerId).update({
      balanceCfa: 1500,
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("partner_wallets").doc(simplePartnerId).get());
  await assertFails(
    aliceDb.collection("partner_wallet_transactions").doc("forged_tx").set({
      partnerId: simplePartnerId,
      partnerOwnerUid: ALICE_UID,
      amountCfa: 150,
      sourceType: "BOUTIQUE",
      sourcePublicationId: "boutique_x",
      sourceTitle: "Annonce test",
      creditedByUid: ALICE_UID,
      createdAt: now,
    })
  );

  // Admin can credit +150 F CFA and record immutable transaction
  const creditTime = pastDate(300);
  const creditBatch = adminDb.batch();
  creditBatch.update(adminDb.collection("partner_wallets").doc(simplePartnerId), {
    balanceCfa: 150,
    totalEarnedCfa: 150,
    creditedPublicationsCount: 1,
    updatedAt: creditTime,
  });
  creditBatch.set(adminDb.collection("partner_wallet_transactions").doc("boutique_boutique_x"), {
    partnerId: simplePartnerId,
    partnerOwnerUid: ALICE_UID,
    amountCfa: 150,
    sourceType: "BOUTIQUE",
    sourcePublicationId: "boutique_x",
    sourceTitle: "Groupe électrogène 5kVA",
    creditedByUid: "admin_uid_1",
    createdAt: creditTime,
  });
  await assertSucceeds(creditBatch.commit());

  // Alice can read her own wallet & transaction; Bob cannot read or delete; Admin can delete transaction row
  await assertSucceeds(aliceDb.collection("partner_wallets").doc(simplePartnerId).get());
  await assertSucceeds(aliceDb.collection("partner_wallet_transactions").doc("boutique_boutique_x").get());
  await assertFails(bobDb.collection("partner_wallet_transactions").doc("boutique_boutique_x").get());
  await assertFails(bobDb.collection("partner_wallet_transactions").doc("boutique_boutique_x").delete());
  await assertSucceeds(adminDb.collection("partner_wallet_transactions").doc("boutique_boutique_x").delete());
});

test("Partner wallet payment allows exact atomic debit when balance is sufficient and strictly blocks overdraft or forged payments", async () => {
  const now = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  const partnerId = "partner_wallet_payer";
  const initialPubPayId = "pay_init_ok";
  const txPubPayId = "pay_pub_wallet_150";
  const newPubId = "pub_wallet_paid_150";
  const overdraftPayId = "pay_wallet_overdraft";
  const secondDossierPartnerId = "partner_from_wallet_150";
  const secondDossierPayId = "pay_dossier_wallet_150";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("partner_spaces").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Prestige Services CI",
      spaceEnabled: true,
      activationFeeCfa: 1290,
      activationPaymentStatus: "CONFIRME",
      activationPaymentId: initialPubPayId,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("partner_wallets").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Prestige Services CI",
      balanceCfa: 450,
      totalEarnedCfa: 450,
      creditedPublicationsCount: 3,
      createdAt: now,
      updatedAt: now,
    });
  });

  // 1. Bob CANNOT debit Alice's wallet
  const bobStealBatch = bobDb.batch();
  bobStealBatch.update(bobDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 150,
    updatedAt: pastDate(900),
  });
  bobStealBatch.set(bobDb.collection("partner_wallet_transactions").doc("paydebit_steal"), {
    partnerId,
    partnerOwnerUid: BOB_UID,
    transactionType: "DEBIT",
    amountCfa: 150,
    sourceType: "PROVIDER",
    sourcePublicationId: "prov_bob",
    sourceTitle: "Vol",
    creditedByUid: BOB_UID,
    createdAt: pastDate(900),
  });
  await assertFails(bobStealBatch.commit());

  // 2. Forged DEBIT tx without decrementing wallet balance MUST fail
  await assertFails(
    aliceDb.collection("partner_wallet_transactions").doc("paydebit_forged").set({
      partnerId,
      partnerOwnerUid: ALICE_UID,
      transactionType: "DEBIT",
      amountCfa: 150,
      sourceType: "PARTNER_PUBLICATION",
      sourcePublicationId: newPubId,
      sourceTitle: "Offre sans débit",
      creditedByUid: ALICE_UID,
      createdAt: pastDate(850),
    })
  );

  // 3. Forged CONFIRME payment without paydebit_<paymentId> tx MUST fail
  await assertFails(
    aliceDb.collection("partnership_payments").doc("pay_no_debit").set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Prestige Services CI",
      type: "PUBLICATION_PARTENAIRE",
      publicationId: newPubId,
      amountCfa: 150,
      status: "CONFIRME",
      waveReference: `WALLET-${partnerId}`,
      confirmedBy: ALICE_UID,
      createdAt: pastDate(850),
      updatedAt: pastDate(850),
    })
  );

  // 4. Atomic partner publication paid via wallet (450 -> 300) SUCCEEDS and is IMMEDIATELY auto-accepted online
  const walletPubTime = pastDate(800);
  const walletPubBatch = aliceDb.batch();
  walletPubBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 300,
    updatedAt: walletPubTime,
  });
  walletPubBatch.set(aliceDb.collection("partner_wallet_transactions").doc(`paydebit_${txPubPayId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 150,
    sourceType: "PARTNER_PUBLICATION",
    sourcePublicationId: newPubId,
    sourceTitle: "Terrain Cocody",
    creditedByUid: ALICE_UID,
    createdAt: walletPubTime,
  });
  walletPubBatch.set(aliceDb.collection("partnership_payments").doc(txPubPayId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Prestige Services CI",
    type: "PUBLICATION_PARTENAIRE",
    publicationId: newPubId,
    amountCfa: 150,
    status: "CONFIRME",
    waveReference: `WALLET-${partnerId}`,
    confirmedBy: ALICE_UID,
    createdAt: walletPubTime,
    updatedAt: walletPubTime,
  });
  walletPubBatch.set(aliceDb.collection("partner_publications").doc(newPubId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Prestige Services CI",
    activityType: "ENTREPRISE",
    categoryTag: "Offre",
    title: "Terrain Cocody",
    description: "Superbe terrain disponible immédiatement.",
    hasPrice: true,
    priceText: "5 000 000 F CFA",
    city: "Abidjan",
    contactPhone: "0701020304",
    photoDataList: ["base64_photo_sample_123456"],
    extraDetails: {},
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "AUTO_WALLET",
    hiddenByAdmin: false,
    feeCfa: 150,
    paymentId: txPubPayId,
    paymentStatus: "CONFIRME",
    createdAt: walletPubTime,
    updatedAt: walletPubTime,
  });
  await assertSucceeds(walletPubBatch.commit());

  // Immediately readable by another visitor (bob) without admin validation
  const bobAutoPubSnap = await assertSucceeds(bobDb.collection("partner_publications").doc(newPubId).get());
  assert.equal(bobAutoPubSnap.data().visibility, "public");
  assert.equal(bobAutoPubSnap.data().moderationStatus, "ACCEPTEE");
  assert.equal(bobAutoPubSnap.data().validatedBy, "AUTO_WALLET");

  // 5. Overdraft attempt (balance is now 300 F, trying to pay 340 F) MUST FAIL (negative balance forbidden)
  const overdraftTime = pastDate(700);
  const overdraftBatch = aliceDb.batch();
  overdraftBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: -40,
    updatedAt: overdraftTime,
  });
  overdraftBatch.set(aliceDb.collection("partner_wallet_transactions").doc(`paydebit_${overdraftPayId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 340,
    sourceType: "PROVIDER",
    sourcePublicationId: "prov_overdraft",
    sourceTitle: "Plombier pro",
    creditedByUid: ALICE_UID,
    createdAt: overdraftTime,
  });
  await assertFails(overdraftBatch.commit());

  // 6. Atomic simple partnership onboarding (300 -> 10 at 290 F CFA) paid from existing wallet SUCCEEDS
  const onboardTime = pastDate(600);
  const onboardBatch = aliceDb.batch();
  onboardBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 10,
    updatedAt: onboardTime,
  });
  onboardBatch.set(aliceDb.collection("partner_wallet_transactions").doc(`paydebit_${secondDossierPayId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 290,
    sourceType: "PARTNERSHIP_ONBOARDING",
    sourcePublicationId: secondDossierPartnerId,
    sourceTitle: "Prestige Deux",
    creditedByUid: ALICE_UID,
    createdAt: onboardTime,
  });
  onboardBatch.set(aliceDb.collection("partnership_payments").doc(secondDossierPayId), {
    partnerId: secondDossierPartnerId,
    ownerUid: ALICE_UID,
    companyName: "Prestige Deux",
    type: "MISE_EN_LIGNE_PARTENAIRE",
    publicationId: "",
    amountCfa: 290,
    status: "CONFIRME",
    waveReference: `WALLET-${partnerId}`,
    confirmedBy: ALICE_UID,
    createdAt: onboardTime,
    updatedAt: onboardTime,
  });
  onboardBatch.set(aliceDb.collection("partner_spaces").doc(secondDossierPartnerId), {
    partnerId: secondDossierPartnerId,
    ownerUid: ALICE_UID,
    activityType: "ENTREPRISE",
    companyName: "Prestige Deux",
    spaceEnabled: false,
    activationFeeCfa: 290,
    activationPaymentStatus: "CONFIRME",
    activationPaymentId: secondDossierPayId,
    createdAt: onboardTime,
    updatedAt: onboardTime,
  });
  onboardBatch.set(aliceDb.collection("partner_wallets").doc(secondDossierPartnerId), {
    partnerId: secondDossierPartnerId,
    ownerUid: ALICE_UID,
    companyName: "Prestige Deux",
    balanceCfa: 0,
    totalEarnedCfa: 0,
    creditedPublicationsCount: 0,
    createdAt: onboardTime,
    updatedAt: onboardTime,
  });
  await assertSucceeds(onboardBatch.commit());
});

test("Admin ACCEPTER and CONFIRMER succeed reliably (including legacy docs) and atomically credit +150 F CFA to associated partners", async () => {
  const createdTime = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const partnerId = "partner_legacy_0";
  const payLegacyId = "pay_legacy_0";
  const payPubId = "pay_pub_admin_150";
  const partnerPubId = "partner_pub_assoc_150";
  const provId = "prov_assoc_reward";
  const boutiqueId = "boutique_assoc_reward";

  // Seed legacy 0-fee partnership request/payment + already-accepted partner + publications with associatedPartnerId
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("partnership_requests").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Bati Pro Legacy",
      managerName: "Alice",
      city: "Abidjan",
      phone: "0701020304",
      spaceRequested: false,
      activationFeeCfa: 0,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    await db.collection("partner_public").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Bati Pro Legacy",
      activityLabel: "BTP",
      city: "Abidjan",
      publicDescription: "Services généraux BTP.",
      offeredServices: "Maçonnerie",
      offeredProducts: "",
      publicPhone: "0701020304",
      publicGmail: "",
      allowPublicGmail: false,
      website: "",
      otherContacts: "",
      logoBase64: "logo_b64_ok",
      publicExtraFields: {},
      publicActive: false,
      spaceEnabled: false,
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    await db.collection("partner_spaces").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Bati Pro Legacy",
      spaceEnabled: false,
      activationFeeCfa: 0,
      activationPaymentStatus: "EN_ATTENTE_WAVE",
      activationPaymentId: payLegacyId,
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    await db.collection("partnership_payments").doc(payLegacyId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Bati Pro Legacy",
      type: "MISE_EN_LIGNE_PARTENAIRE",
      publicationId: "",
      amountCfa: 0,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    await db.collection("partnership_payments").doc(payPubId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Bati Pro Legacy",
      type: "PUBLICATION_PARTENAIRE",
      publicationId: partnerPubId,
      amountCfa: 150,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    await db.collection("partner_publications").doc(partnerPubId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Bati Pro Legacy",
      activityType: "ENTREPRISE",
      categoryTag: "Offre",
      title: "Devis rénovation maison",
      description: "Devis complet et rapide.",
      hasPrice: false,
      priceText: "",
      city: "Abidjan",
      contactPhone: "0701020304",
      photoDataList: ["base64_photo_sample_123456"],
      associatedPartnerId: partnerId,
      associatedPartnerName: "Bati Pro Legacy",
      associatedPartnerLogo: "logo_b64_ok",
      extraDetails: {},
      visibility: "pending_payment",
      moderationStatus: "EN_ATTENTE_PAIEMENT",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: payPubId,
      paymentStatus: "EN_ATTENTE_WAVE",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
  });

  // 1. Non-admin CANNOT run Admin ACCEPTER or Admin CONFIRMER
  await assertFails(
    bobDb.collection("partnership_requests").doc(partnerId).update({
      status: "ACCEPTEE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    bobDb.collection("partnership_payments").doc(payLegacyId).update({
      status: "CONFIRME",
      waveReference: "FORGED",
      confirmedBy: BOB_UID,
      updatedAt: pastDate(1500),
    })
  );

  // 2. Admin ACCEPTER on legacy 0-fee partnership request + wallet init SUCCEEDS
  const t1 = pastDate(1400);
  const acceptReqBatch = adminDb.batch();
  acceptReqBatch.update(adminDb.collection("partnership_requests").doc(partnerId), {
    status: "ACCEPTEE",
    adminNote: "Validé admin",
    rejectionReason: "",
    rejectionMessage: "",
    updatedAt: t1,
  });
  acceptReqBatch.update(adminDb.collection("partner_public").doc(partnerId), {
    publicActive: true,
    spaceEnabled: false,
    updatedAt: t1,
  });
  acceptReqBatch.update(adminDb.collection("partner_spaces").doc(partnerId), {
    spaceEnabled: false,
    updatedAt: t1,
  });
  acceptReqBatch.set(adminDb.collection("partner_wallets").doc(partnerId), {
    partnerId,
    ownerUid: ALICE_UID,
    companyName: "Bati Pro Legacy",
    balanceCfa: 0,
    totalEarnedCfa: 0,
    creditedPublicationsCount: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  await assertSucceeds(acceptReqBatch.commit());

  // 3. Admin CONFIRMER on legacy 0-fee payment AND publication payment SUCCEED
  const t2 = pastDate(1300);
  const confirmLegacyBatch = adminDb.batch();
  confirmLegacyBatch.update(adminDb.collection("partnership_payments").doc(payLegacyId), {
    status: "CONFIRME",
    waveReference: "ADMIN-CONFIRME",
    confirmedBy: "admin_uid_1",
    updatedAt: t2,
  });
  confirmLegacyBatch.update(adminDb.collection("partner_spaces").doc(partnerId), {
    activationPaymentStatus: "CONFIRME",
    updatedAt: t2,
  });
  await assertSucceeds(confirmLegacyBatch.commit());

  const confirmPubBatch = adminDb.batch();
  confirmPubBatch.update(adminDb.collection("partnership_payments").doc(payPubId), {
    status: "CONFIRME",
    waveReference: "ADMIN-CONFIRME",
    confirmedBy: "admin_uid_1",
    updatedAt: t2,
  });
  confirmPubBatch.update(adminDb.collection("partner_publications").doc(partnerPubId), {
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    paymentStatus: "CONFIRME",
    updatedAt: t2,
  });
  await assertSucceeds(confirmPubBatch.commit());

  // 4. Even if Admin confirmed payment first, Alice submitting her Wave ref afterwards does NOT fail
  await assertSucceeds(
    aliceDb.collection("partnership_payments").doc(payLegacyId).update({
      waveReference: "WAVE-ALICE-77",
      updatedAt: pastDate(1250),
    })
  );

  // 5. Bob creates a pending provider & boutique listing with associatedPartnerId = partnerId
  await assertSucceeds(
    bobDb.collection("providers").doc(provId).set({
      ...makeProviderPayload(BOB_UID, true, "pending_validation"),
      associatedPartnerId: partnerId,
      associatedPartnerName: "Bati Pro Legacy",
      associatedPartnerLogo: "logo_b64_ok",
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );
  await assertSucceeds(
    bobDb.collection("boutique_listings").doc(boutiqueId).set({
      ownerUid: BOB_UID,
      ownerName: "Bob Konan",
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      category: "VENTE",
      title: "Lot fer à béton",
      description: "Qualité supérieure pour chantier.",
      priceText: "5 500 F CFA",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0709080706",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["base64_boutique_image_sample_123"],
      associatedPartnerId: partnerId,
      associatedPartnerName: "Bati Pro Legacy",
      associatedPartnerLogo: "logo_b64_ok",
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // 6. Admin ACCEPTER on provider + atomic +150 F CFA wallet credit (0 -> 150)
  const t3 = pastDate(1100);
  const acceptProvBatch = adminDb.batch();
  acceptProvBatch.update(adminDb.collection("providers").doc(provId), {
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "admin_uid_1",
    updatedAt: t3,
  });
  acceptProvBatch.update(adminDb.collection("partner_wallets").doc(partnerId), {
    partnerId,
    balanceCfa: 150,
    totalEarnedCfa: 150,
    creditedPublicationsCount: 1,
    companyName: "Bati Pro Legacy",
    updatedAt: t3,
  });
  acceptProvBatch.set(adminDb.collection("partner_wallet_transactions").doc(`provider_${provId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "CREDIT",
    amountCfa: 150,
    sourceType: "PROVIDER",
    sourcePublicationId: provId,
    sourceTitle: "Maçonnerie",
    creditedByUid: "admin_uid_1",
    createdAt: t3,
  });
  await assertSucceeds(acceptProvBatch.commit());

  // 7. Admin ACCEPTER on boutique listing + atomic +150 F CFA wallet credit (150 -> 300)
  const t4 = pastDate(1000);
  const acceptBoutiqueBatch = adminDb.batch();
  acceptBoutiqueBatch.update(adminDb.collection("boutique_listings").doc(boutiqueId), {
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "admin_uid_1",
    updatedAt: t4,
  });
  acceptBoutiqueBatch.update(adminDb.collection("partner_wallets").doc(partnerId), {
    partnerId,
    balanceCfa: 300,
    totalEarnedCfa: 300,
    creditedPublicationsCount: 2,
    companyName: "Bati Pro Legacy",
    updatedAt: t4,
  });
  acceptBoutiqueBatch.set(adminDb.collection("partner_wallet_transactions").doc(`boutique_${boutiqueId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "CREDIT",
    amountCfa: 150,
    sourceType: "BOUTIQUE",
    sourcePublicationId: boutiqueId,
    sourceTitle: "Lot fer à béton",
    creditedByUid: "admin_uid_1",
    createdAt: t4,
  });
  await assertSucceeds(acceptBoutiqueBatch.commit());

  // 8. Admin ACCEPTER on partner_publication + atomic +150 F CFA wallet credit (300 -> 450)
  const t5 = pastDate(900);
  const acceptPartnerPubBatch = adminDb.batch();
  acceptPartnerPubBatch.update(adminDb.collection("partner_publications").doc(partnerPubId), {
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "admin_uid_1",
    updatedAt: t5,
  });
  acceptPartnerPubBatch.update(adminDb.collection("partner_wallets").doc(partnerId), {
    partnerId,
    balanceCfa: 450,
    totalEarnedCfa: 450,
    creditedPublicationsCount: 3,
    companyName: "Bati Pro Legacy",
    updatedAt: t5,
  });
  acceptPartnerPubBatch.set(adminDb.collection("partner_wallet_transactions").doc(`partnerpub_${partnerPubId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "CREDIT",
    amountCfa: 150,
    sourceType: "PARTNER_PUBLICATION",
    sourcePublicationId: partnerPubId,
    sourceTitle: "Devis rénovation maison",
    creditedByUid: "admin_uid_1",
    createdAt: t5,
  });
  await assertSucceeds(acceptPartnerPubBatch.commit());

  const walletSnap = await aliceDb.collection("partner_wallets").doc(partnerId).get();
  assert.equal(walletSnap.data().balanceCfa, 450);
  assert.equal(walletSnap.data().totalEarnedCfa, 450);
  assert.equal(walletSnap.data().creditedPublicationsCount, 3);
});

test("Real admin transactions (runTransaction with tx.get on missing tx/wallet/secondary docs) succeed for admin and fail for non-admin", async () => {
  const createdTime = pastDate(3000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  // Admin authenticated via Google Sign-In claim (even if email_verified is omitted or false)
  const googleAdminDb = testEnv.authenticatedContext("admin_google_uid", {
    email: "FilantMael225@gmail.com",
    firebase: { sign_in_provider: "google.com" },
  }).firestore();

  const partnerId = "partner_tx_1";
  const provId = "prov_tx_1";
  const boutiqueId = "boutique_tx_1";
  const partnerPubId = "partner_pub_tx_1";
  const payPubId = "pay_pub_tx_1";
  const reqOnlyPartnerId = "partner_req_only_tx";
  const payConfirmOnlyId = "pay_confirm_only_tx";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();

    // Partner whose wallet has legacy createdAt: null and missing ownerUid
    await db.collection("partnership_requests").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Bati Tx Pro",
      managerName: "Alice",
      city: "Abidjan",
      phone: "0701020304",
      spaceRequested: true,
      activationFeeCfa: 1290,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    await db.collection("partner_public").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Bati Tx Pro",
      activityLabel: "BTP",
      city: "Abidjan",
      publicDescription: "Entreprise BTP complète.",
      offeredServices: "Construction",
      offeredProducts: "",
      publicPhone: "0701020304",
      publicGmail: "",
      allowPublicGmail: false,
      website: "",
      otherContacts: "",
      logoBase64: "logo_b64_ok",
      publicExtraFields: {},
      publicActive: false,
      spaceEnabled: false,
      createdAt: createdTime,
      updatedAt: createdTime,
    });
    // Legacy partner_wallets doc with createdAt: null and missing ownerUid
    await db.collection("partner_wallets").doc(partnerId).set({
      partnerId,
      companyName: "Bati Tx Pro",
      balanceCfa: 0,
      totalEarnedCfa: 0,
      creditedPublicationsCount: 0,
      createdAt: null,
      updatedAt: createdTime,
    });

    // Request-only partner without partner_spaces or partner_wallets yet
    await db.collection("partnership_requests").doc(reqOnlyPartnerId).set({
      partnerId: reqOnlyPartnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Req Only Sarl",
      managerName: "Alice",
      city: "Bouaké",
      phone: "0701020305",
      spaceRequested: false,
      activationFeeCfa: 290,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: createdTime,
      updatedAt: createdTime,
    });

    // Onboarding payment for CONFIRMER when partner_spaces and partner_wallets don't exist
    await db.collection("partnership_payments").doc(payConfirmOnlyId).set({
      partnerId: reqOnlyPartnerId,
      ownerUid: ALICE_UID,
      companyName: "Req Only Sarl",
      type: "MISE_EN_LIGNE_PARTENAIRE",
      publicationId: "",
      amountCfa: 290,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: createdTime,
      updatedAt: createdTime,
    });

    // Pending provider, boutique listing, and partner publication associated with partnerId
    await db.collection("providers").doc(provId).set({
      ...makeProviderPayload(BOB_UID, true, "pending_validation"),
      associatedPartnerId: partnerId,
      associatedPartnerName: "Bati Tx Pro",
      associatedPartnerLogo: "logo_b64_ok",
      createdAt: createdTime,
      updatedAt: createdTime,
    });

    await db.collection("boutique_listings").doc(boutiqueId).set({
      ownerUid: BOB_UID,
      ownerName: "Bob Konan",
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      category: "VENTE",
      title: "Ciment Bélier 50kg",
      description: "Sac de ciment haute qualité.",
      priceText: "4 800 F CFA",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0709080706",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["base64_boutique_image_sample_123"],
      associatedPartnerId: partnerId,
      associatedPartnerName: "Bati Tx Pro",
      associatedPartnerLogo: "logo_b64_ok",
      createdAt: createdTime,
      updatedAt: createdTime,
    });

    await db.collection("partnership_payments").doc(payPubId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Bati Tx Pro",
      type: "PUBLICATION_PARTENAIRE",
      publicationId: partnerPubId,
      amountCfa: 150,
      status: "CONFIRME",
      waveReference: "WAVE-9988",
      confirmedBy: ALICE_UID,
      createdAt: createdTime,
      updatedAt: createdTime,
    });

    await db.collection("partner_publications").doc(partnerPubId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Bati Tx Pro",
      activityType: "ENTREPRISE",
      categoryTag: "Offre",
      title: "Terrassement clé en main",
      description: "Devis gratuit sous 24h.",
      hasPrice: false,
      priceText: "",
      city: "Abidjan",
      contactPhone: "0701020304",
      photoDataList: ["base64_photo_sample_123456"],
      associatedPartnerId: partnerId,
      associatedPartnerName: "Bati Tx Pro",
      associatedPartnerLogo: "logo_b64_ok",
      extraDetails: {},
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: payPubId,
      paymentStatus: "CONFIRME",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
  });

  // Non-admin CANNOT run ACCEPTER transaction on provider or CONFIRMER on payment
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      await tx.get(bobDb.collection("providers").doc(provId));
      await tx.get(bobDb.collection("partner_wallet_transactions").doc(`provider_${provId}`));
      tx.update(bobDb.collection("providers").doc(provId), {
        visibility: "public",
        moderationStatus: "ACCEPTEE",
        rejectionReason: "",
        rejectionMessage: "",
        validatedBy: BOB_UID,
        updatedAt: pastDate(200),
      });
    })
  );
  // Non-admin Bob CANNOT run CONFIRMER on Alice's payment, and Alice CANNOT spoof admin rejection or activate her own space
  await assertFails(
    bobDb.runTransaction(async (tx) => {
      await tx.get(bobDb.collection("partnership_payments").doc(payConfirmOnlyId));
      tx.update(bobDb.collection("partnership_payments").doc(payConfirmOnlyId), {
        status: "CONFIRME",
        waveReference: "ADMIN-CONFIRME",
        confirmedBy: BOB_UID,
        updatedAt: pastDate(200),
      });
    })
  );
  await assertFails(
    aliceDb.runTransaction(async (tx) => {
      await tx.get(aliceDb.collection("partnership_payments").doc(payConfirmOnlyId));
      tx.update(aliceDb.collection("partnership_payments").doc(payConfirmOnlyId), {
        status: "REJETE",
        waveReference: "ADMIN-REJETE",
        confirmedBy: "admin_spoof",
        updatedAt: pastDate(200),
      });
    })
  );

  // 1. Admin ACCEPTER on requestOnly (reads missing partner_spaces and missing partner_wallets inside tx.get!)
  await assertSucceeds(
    googleAdminDb.runTransaction(async (tx) => {
      const reqRef = googleAdminDb.collection("partnership_requests").doc(reqOnlyPartnerId);
      const pubRef = googleAdminDb.collection("partner_public").doc(reqOnlyPartnerId);
      const spaceRef = googleAdminDb.collection("partner_spaces").doc(reqOnlyPartnerId);
      const walletRef = googleAdminDb.collection("partner_wallets").doc(reqOnlyPartnerId);

      const reqSnap = await tx.get(reqRef);
      const pubSnap = await tx.get(pubRef);
      const spaceSnap = await tx.get(spaceRef);
      const walletSnap = await tx.get(walletRef);
      assert.equal(reqSnap.exists, true);
      assert.equal(pubSnap.exists, false);
      assert.equal(spaceSnap.exists, false);
      assert.equal(walletSnap.exists, false);

      const now = pastDate(500);
      tx.update(reqRef, {
        status: "ACCEPTEE",
        adminNote: "Accepté admin",
        rejectionReason: "",
        rejectionMessage: "",
        updatedAt: now,
      });
      tx.set(walletRef, {
        partnerId: reqOnlyPartnerId,
        ownerUid: ALICE_UID,
        companyName: "Req Only Sarl",
        balanceCfa: 0,
        totalEarnedCfa: 0,
        creditedPublicationsCount: 0,
        createdAt: now,
        updatedAt: now,
      });
    })
  );

  // 2. Admin CONFIRMER on onboarding payment (reads missing partner_spaces, missing partner_public, existing wallet)
  await assertSucceeds(
    googleAdminDb.runTransaction(async (tx) => {
      const payRef = googleAdminDb.collection("partnership_payments").doc(payConfirmOnlyId);
      const spaceRef = googleAdminDb.collection("partner_spaces").doc(reqOnlyPartnerId);
      const partnerPubRef = googleAdminDb.collection("partner_public").doc(reqOnlyPartnerId);
      const walletRef = googleAdminDb.collection("partner_wallets").doc(reqOnlyPartnerId);

      const paySnap = await tx.get(payRef);
      await tx.get(spaceRef);
      await tx.get(partnerPubRef);
      await tx.get(walletRef);
      assert.equal(paySnap.exists, true);

      tx.update(payRef, {
        status: "CONFIRME",
        waveReference: "ADMIN-CONFIRME",
        confirmedBy: "admin_google_uid",
        updatedAt: pastDate(450),
      });
    })
  );

  // 3. Admin ACCEPTER on provider (reads missing partner_wallet_transactions/{id}, missing partner_spaces/{id}, repairs legacy wallet createdAt: null & missing ownerUid)
  await assertSucceeds(
    googleAdminDb.runTransaction(async (tx) => {
      const provRef = googleAdminDb.collection("providers").doc(provId);
      const txRef = googleAdminDb.collection("partner_wallet_transactions").doc(`provider_${provId}`);
      const walletRef = googleAdminDb.collection("partner_wallets").doc(partnerId);
      const partnerPubRef = googleAdminDb.collection("partner_public").doc(partnerId);
      const partnerReqRef = googleAdminDb.collection("partnership_requests").doc(partnerId);
      const partnerSpaceRef = googleAdminDb.collection("partner_spaces").doc(partnerId);

      const provSnap = await tx.get(provRef);
      const txSnap = await tx.get(txRef);
      const walletSnap = await tx.get(walletRef);
      await tx.get(partnerPubRef);
      await tx.get(partnerReqRef);
      await tx.get(partnerSpaceRef);

      assert.equal(provSnap.exists, true);
      assert.equal(txSnap.exists, false);
      assert.equal(walletSnap.exists, true);

      const now = pastDate(400);
      tx.update(provRef, {
        visibility: "public",
        moderationStatus: "ACCEPTEE",
        rejectionReason: "",
        rejectionMessage: "",
        validatedBy: "admin_google_uid",
        updatedAt: now,
      });
      tx.update(walletRef, {
        partnerId,
        ownerUid: ALICE_UID,
        balanceCfa: 150,
        totalEarnedCfa: 150,
        creditedPublicationsCount: 1,
        companyName: "Bati Tx Pro",
        createdAt: now,
        updatedAt: now,
      });
      tx.set(txRef, {
        partnerId,
        partnerOwnerUid: ALICE_UID,
        transactionType: "CREDIT",
        amountCfa: 150,
        sourceType: "PROVIDER",
        sourcePublicationId: provId,
        sourceTitle: "Cuisine et traiteur",
        creditedByUid: "admin_google_uid",
        createdAt: now,
      });
    })
  );

  // 4. Admin ACCEPTER on boutique listing (tx.get on missing partner_wallet_transactions/{id})
  await assertSucceeds(
    googleAdminDb.runTransaction(async (tx) => {
      const boutRef = googleAdminDb.collection("boutique_listings").doc(boutiqueId);
      const txRef = googleAdminDb.collection("partner_wallet_transactions").doc(`boutique_${boutiqueId}`);
      const walletRef = googleAdminDb.collection("partner_wallets").doc(partnerId);
      await tx.get(boutRef);
      await tx.get(txRef);
      const walletSnap = await tx.get(walletRef);
      await tx.get(googleAdminDb.collection("partner_public").doc(partnerId));
      await tx.get(googleAdminDb.collection("partnership_requests").doc(partnerId));
      await tx.get(googleAdminDb.collection("partner_spaces").doc(partnerId));

      const now = pastDate(300);
      const curBal = walletSnap.data().balanceCfa;
      tx.update(boutRef, {
        visibility: "public",
        moderationStatus: "ACCEPTEE",
        rejectionReason: "",
        rejectionMessage: "",
        validatedBy: "admin_google_uid",
        updatedAt: now,
      });
      tx.update(walletRef, {
        partnerId,
        balanceCfa: curBal + 150,
        totalEarnedCfa: walletSnap.data().totalEarnedCfa + 150,
        creditedPublicationsCount: walletSnap.data().creditedPublicationsCount + 1,
        companyName: "Bati Tx Pro",
        updatedAt: now,
      });
      tx.set(txRef, {
        partnerId,
        partnerOwnerUid: ALICE_UID,
        transactionType: "CREDIT",
        amountCfa: 150,
        sourceType: "BOUTIQUE",
        sourcePublicationId: boutiqueId,
        sourceTitle: "Ciment Bélier 50kg",
        creditedByUid: "admin_google_uid",
        createdAt: now,
      });
    })
  );

  // 5. Admin ACCEPTER on partner_publication (tx.get on missing partner_wallet_transactions/{id})
  await assertSucceeds(
    googleAdminDb.runTransaction(async (tx) => {
      const pubRef = googleAdminDb.collection("partner_publications").doc(partnerPubId);
      const txRef = googleAdminDb.collection("partner_wallet_transactions").doc(`partnerpub_${partnerPubId}`);
      const walletRef = googleAdminDb.collection("partner_wallets").doc(partnerId);
      await tx.get(pubRef);
      await tx.get(txRef);
      const walletSnap = await tx.get(walletRef);
      await tx.get(googleAdminDb.collection("partner_public").doc(partnerId));
      await tx.get(googleAdminDb.collection("partnership_requests").doc(partnerId));
      await tx.get(googleAdminDb.collection("partner_spaces").doc(partnerId));

      const now = pastDate(200);
      tx.update(pubRef, {
        visibility: "public",
        moderationStatus: "ACCEPTEE",
        rejectionReason: "",
        rejectionMessage: "",
        validatedBy: "admin_google_uid",
        updatedAt: now,
      });
      tx.update(walletRef, {
        partnerId,
        balanceCfa: walletSnap.data().balanceCfa + 150,
        totalEarnedCfa: walletSnap.data().totalEarnedCfa + 150,
        creditedPublicationsCount: walletSnap.data().creditedPublicationsCount + 1,
        companyName: "Bati Tx Pro",
        updatedAt: now,
      });
      tx.set(txRef, {
        partnerId,
        partnerOwnerUid: ALICE_UID,
        transactionType: "CREDIT",
        amountCfa: 150,
        sourceType: "PARTNER_PUBLICATION",
        sourcePublicationId: partnerPubId,
        sourceTitle: "Terrassement clé en main",
        creditedByUid: "admin_google_uid",
        createdAt: now,
      });
    })
  );

  // Verify live queries work for regular users and wallet reached 450 F CFA
  const publicProvs = await assertSucceeds(
    bobDb.collection("providers").where("visibility", "==", "public").get()
  );
  assert.equal(publicProvs.docs.some((d) => d.id === provId), true);

  const finalWallet = await assertSucceeds(
    aliceDb.collection("partner_wallets").doc(partnerId).get()
  );
  assert.equal(finalWallet.data().balanceCfa, 450);
  assert.equal(finalWallet.data().ownerUid, ALICE_UID);

  // 6. Admin REFUSER also succeeds
  await assertSucceeds(
    googleAdminDb.collection("partnership_requests").doc(partnerId).update({
      status: "REFUSEE",
      adminNote: "Documents incomplets",
      rejectionReason: "Pièces manquantes",
      rejectionMessage: "Veuillez compléter votre dossier.",
      updatedAt: pastDate(100),
    })
  );
});

test("Wallet-paid providers, boutique listings, and pending/rejected partner publications auto-publish immediately while blocking bypasses and replay", async () => {
  const seedTime = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();

  const partnerId = "partner_auto_wallet";
  const provId = "prov_auto_wallet";
  const provTxId = "paydebit_prov_auto_1";
  const boutId = "bout_auto_wallet";
  const boutTxId = "paydebit_bout_auto_1";
  const pendingPubId = "ppub_pending_to_wallet";
  const pendingPayId = "pay_pending_to_wallet";
  const rejectedBoutId = "bout_rejected_to_wallet";
  const rejectedBoutTxId = "paydebit_bout_rej_1";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("partner_spaces").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Auto Pub Sarl",
      spaceEnabled: true,
      activationFeeCfa: 1000,
      activationPaymentStatus: "CONFIRME",
      activationPaymentId: "pay_act_auto",
      createdAt: seedTime,
      updatedAt: seedTime,
    });
    await db.collection("partner_wallets").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Auto Pub Sarl",
      balanceCfa: 2000,
      totalEarnedCfa: 2000,
      creditedPublicationsCount: 14,
      createdAt: seedTime,
      updatedAt: seedTime,
    });
    await db.collection("partnership_payments").doc(pendingPayId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Auto Pub Sarl",
      type: "PUBLICATION_PARTENAIRE",
      publicationId: pendingPubId,
      amountCfa: 150,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: seedTime,
      updatedAt: seedTime,
    });
    await db.collection("partner_publications").doc(pendingPubId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Auto Pub Sarl",
      activityType: "ENTREPRISE",
      categoryTag: "Offre",
      title: "Formation express",
      description: "Formation pratique certifiée.",
      hasPrice: false,
      priceText: "",
      city: "Abidjan",
      contactPhone: "0701020304",
      photoDataList: ["base64_photo_sample_123456"],
      extraDetails: {},
      visibility: "pending_payment",
      moderationStatus: "EN_ATTENTE_PAIEMENT",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: pendingPayId,
      paymentStatus: "EN_ATTENTE_WAVE",
      createdAt: seedTime,
      updatedAt: seedTime,
    });
    await db.collection("boutique_listings").doc(rejectedBoutId).set({
      ownerUid: ALICE_UID,
      ownerName: "Auto Pub Sarl",
      visibility: "rejected",
      moderationStatus: "REFUSEE",
      rejectionReason: "Photo floue",
      rejectionMessage: "Ajoutez une meilleure photo.",
      validatedBy: "admin_uid",
      category: "VENTE",
      title: "Ordinateur portable",
      description: "Core i7 très propre.",
      priceText: "180 000 F",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0701020304",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["base64_photo_sample_123456"],
      createdAt: seedTime,
      updatedAt: seedTime,
    });
  });

  // 1. Atomic wallet payment on ServiceProvider (290 F CFA) auto-publishes immediately
  const t1 = pastDate(1500);
  const provBatch = aliceDb.batch();
  provBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 1710,
    updatedAt: t1,
  });
  provBatch.set(aliceDb.collection("partner_wallet_transactions").doc(provTxId), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 290,
    sourceType: "PROVIDER",
    sourcePublicationId: provId,
    sourceTitle: "Architecte d'intérieur",
    creditedByUid: ALICE_UID,
    createdAt: t1,
  });
  provBatch.set(aliceDb.collection("providers").doc(provId), {
    ownerUid: ALICE_UID,
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "AUTO_WALLET",
    walletDebitTxId: provTxId,
    nom: "Alice Konan",
    ville: "Abidjan",
    domaine: "Architecture",
    metier: "Architecte d'intérieur",
    experience: "5 ans",
    dispo: "Immédiate",
    zone: "Cocody",
    presentation: "Aménagement complet d'espaces professionnels et privés.",
    opportunite: "Devis rapide sous 24h.",
    photoDataList: ["base64_photo_sample_123456"],
    isOnline: true,
    createdAt: t1,
    updatedAt: t1,
  });
  await assertSucceeds(provBatch.commit());
  const bobProvSnap = await assertSucceeds(bobDb.collection("providers").doc(provId).get());
  assert.equal(bobProvSnap.data().visibility, "public");
  assert.equal(bobProvSnap.data().validatedBy, "AUTO_WALLET");

  // 2. Atomic wallet payment on BoutiqueListing with WhatsApp (340 F CFA) auto-publishes immediately
  const t2 = pastDate(1400);
  const boutBatch = aliceDb.batch();
  boutBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 1370,
    updatedAt: t2,
  });
  boutBatch.set(aliceDb.collection("partner_wallet_transactions").doc(boutTxId), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 340,
    sourceType: "BOUTIQUE",
    sourcePublicationId: boutId,
    sourceTitle: "Villa Duplex Assinie",
    creditedByUid: ALICE_UID,
    createdAt: t2,
  });
  boutBatch.set(aliceDb.collection("boutique_listings").doc(boutId), {
    ownerUid: ALICE_UID,
    ownerName: "Auto Pub Sarl",
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "AUTO_WALLET",
    walletDebitTxId: boutTxId,
    category: "VENTE",
    title: "Villa Duplex Assinie",
    description: "Villa moderne avec piscine.",
    priceText: "85 000 000 F",
    propertyType: "",
    transactionType: "",
    location: "",
    contactPhone: "0701020304",
    showWhatsapp: true,
    totalFee: 340,
    photoDataList: ["base64_photo_sample_123456"],
    createdAt: t2,
    updatedAt: t2,
  });
  await assertSucceeds(boutBatch.commit());
  const bobBoutSnap = await assertSucceeds(bobDb.collection("boutique_listings").doc(boutId).get());
  assert.equal(bobBoutSnap.data().visibility, "public");
  assert.equal(bobBoutSnap.data().validatedBy, "AUTO_WALLET");

  // 3. Pending partner publication paid with wallet transitions pending_payment -> public/ACCEPTEE
  const t3 = pastDate(1300);
  const pendBatch = aliceDb.batch();
  pendBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 1220,
    updatedAt: t3,
  });
  pendBatch.set(aliceDb.collection("partner_wallet_transactions").doc(`paydebit_${pendingPayId}`), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 150,
    sourceType: "PARTNER_PUBLICATION",
    sourcePublicationId: pendingPubId,
    sourceTitle: "Formation express",
    creditedByUid: ALICE_UID,
    createdAt: t3,
  });
  pendBatch.update(aliceDb.collection("partnership_payments").doc(pendingPayId), {
    status: "CONFIRME",
    waveReference: `WALLET-${partnerId}`,
    confirmedBy: ALICE_UID,
    updatedAt: t3,
  });
  pendBatch.update(aliceDb.collection("partner_publications").doc(pendingPubId), {
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "AUTO_WALLET",
    paymentStatus: "CONFIRME",
    updatedAt: t3,
  });
  await assertSucceeds(pendBatch.commit());

  // 4. Rejected boutique listing resubmitted and paid with wallet auto-publishes immediately
  const t4 = pastDate(1200);
  const rejBoutBatch = aliceDb.batch();
  rejBoutBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 1070,
    updatedAt: t4,
  });
  rejBoutBatch.set(aliceDb.collection("partner_wallet_transactions").doc(rejectedBoutTxId), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 150,
    sourceType: "BOUTIQUE",
    sourcePublicationId: rejectedBoutId,
    sourceTitle: "Ordinateur portable corrigé",
    creditedByUid: ALICE_UID,
    createdAt: t4,
  });
  rejBoutBatch.update(aliceDb.collection("boutique_listings").doc(rejectedBoutId), {
    ownerName: "Auto Pub Sarl",
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "AUTO_WALLET",
    walletDebitTxId: rejectedBoutTxId,
    category: "VENTE",
    title: "Ordinateur portable corrigé",
    description: "Core i7 état neuf avec facture.",
    priceText: "180 000 F",
    propertyType: "",
    transactionType: "",
    location: "",
    contactPhone: "0701020304",
    showWhatsapp: false,
    totalFee: 150,
    photoDataList: ["base64_photo_sample_123456"],
    updatedAt: t4,
  });
  await assertSucceeds(rejBoutBatch.commit());

  // 5. NEGATIVE: Non-wallet create (forging visibility='public' without debit tx) MUST FAIL
  await assertFails(
    aliceDb.collection("providers").doc("prov_fake_public").set({
      ownerUid: ALICE_UID,
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "AUTO_WALLET",
      walletDebitTxId: "paydebit_nonexistent",
      nom: "Fraudeur",
      ville: "Abidjan",
      domaine: "Divers",
      metier: "Plombier",
      experience: "2 ans",
      dispo: "Immédiate",
      zone: "Marcory",
      presentation: "Test fraude sans débit réel.",
      opportunite: "Aucun.",
      photoDataList: ["base64_photo_sample_123456"],
      isOnline: true,
      createdAt: pastDate(1100),
      updatedAt: pastDate(1100),
    })
  );

  // 6. NEGATIVE: Replaying an already-committed walletDebitTxId on another boutique listing MUST FAIL
  await assertFails(
    aliceDb.collection("boutique_listings").doc("bout_replay_attack").set({
      ownerUid: ALICE_UID,
      ownerName: "Auto Pub Sarl",
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "AUTO_WALLET",
      walletDebitTxId: boutTxId,
      category: "VENTE",
      title: "Annonce rejouée",
      description: "Tentative de réutilisation d'un débit existant.",
      priceText: "5 000 F",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0701020304",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["base64_photo_sample_123456"],
      createdAt: pastDate(1050),
      updatedAt: pastDate(1050),
    })
  );

  // 7. NEGATIVE: Underpaying wallet (paying 150 F instead of 290 F for provider) MUST FAIL
  const underpayTime = pastDate(1000);
  const underpayBatch = aliceDb.batch();
  underpayBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 920,
    updatedAt: underpayTime,
  });
  underpayBatch.set(aliceDb.collection("partner_wallet_transactions").doc("paydebit_underpay_1"), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 150,
    sourceType: "PROVIDER",
    sourcePublicationId: "prov_underpay",
    sourceTitle: "Sous paiement",
    creditedByUid: ALICE_UID,
    createdAt: underpayTime,
  });
  underpayBatch.set(aliceDb.collection("providers").doc("prov_underpay"), {
    ownerUid: ALICE_UID,
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "AUTO_WALLET",
    walletDebitTxId: "paydebit_underpay_1",
    nom: "Alice Konan",
    ville: "Abidjan",
    domaine: "Divers",
    metier: "Peintre",
    experience: "3 ans",
    dispo: "Immédiate",
    zone: "Cocody",
    presentation: "Tentative de paiement 150 au lieu de 290.",
    opportunite: "Rapide",
    photoDataList: ["base64_photo_sample_123456"],
    isOnline: true,
    createdAt: underpayTime,
    updatedAt: underpayTime,
  });
  await assertFails(underpayBatch.commit());
});

test("App update config (/app_config/android_update) restricts writes to verified Admin with HTTPS URL and allows signed-in reads", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "filantmael225@gmail.com",
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const updatePayload = {
    latestVersionCode: 2,
    latestVersionName: "1.1.0",
    apkDownloadUrl: "https://cdn.relationmg.example/releases/relation_mg_v1_1_0.apk",
    releaseNotes: "Améliorations et corrections.",
    mandatory: false,
    updatedByUid: "admin_uid_1",
    updatedAt: pastDate(500),
  };

  // Unauthenticated cannot read or write
  await assertFails(unauthDb.collection("app_config").doc("android_update").get());
  await assertFails(unauthDb.collection("app_config").doc("android_update").set(updatePayload));

  // Regular user & spoofed unverified admin cannot write
  await assertFails(
    aliceDb.collection("app_config").doc("android_update").set({
      ...updatePayload,
      updatedByUid: ALICE_UID,
    })
  );
  await assertFails(
    spoofAdminDb.collection("app_config").doc("android_update").set({
      ...updatePayload,
      updatedByUid: CHARLIE_UID,
    })
  );

  // Admin cannot publish insecure HTTP URL, non-android_update doc, or invalid versionCode
  await assertFails(
    adminDb.collection("app_config").doc("android_update").set({
      ...updatePayload,
      apkDownloadUrl: "http://insecure.example/app.apk",
    })
  );
  await assertFails(
    adminDb.collection("app_config").doc("other_doc").set(updatePayload)
  );
  await assertFails(
    adminDb.collection("app_config").doc("android_update").set({
      ...updatePayload,
      latestVersionCode: 0,
    })
  );

  // Verified Admin succeeds with HTTPS URL
  await assertSucceeds(adminDb.collection("app_config").doc("android_update").set(updatePayload));

  // Signed-in user can read android_update, cannot list app_config or delete; Admin can delete android_update
  await assertSucceeds(aliceDb.collection("app_config").doc("android_update").get());
  await assertFails(aliceDb.collection("app_config").get());
  await assertFails(aliceDb.collection("app_config").doc("android_update").delete());
  await assertSucceeds(adminDb.collection("app_config").doc("android_update").delete());
});

test("Optional locationLink & socialLink fields are allowed (<=500 chars) and oversized values rejected across providers, boutique_listings, and partner_publications", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const partnerId = "partner_links_test";
  const createdTime = pastDate(500);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("partner_spaces").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Links Studio",
      spaceEnabled: true,
      activationFeeCfa: 1000,
      activationPaymentStatus: "CONFIRME",
      activationPaymentId: "pay_space_links",
      createdAt: createdTime,
      updatedAt: createdTime,
    });
  });

  // Provider create with optional links succeeds
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_with_links").set({
      ownerUid: ALICE_UID,
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      nom: "Alice Konan",
      ville: "Abidjan",
      domaine: "Services",
      metier: "Électricienne",
      experience: "5 ans",
      dispo: "Immédiate",
      zone: "Cocody",
      presentation: "Installation électrique complète.",
      opportunite: "Dépannage et chantiers",
      photoDataList: ["base64_photo_sample_123456"],
      locationLink: "https://maps.app.goo.gl/abc123",
      socialLink: "https://www.instagram.com/alice.elec",
      isOnline: true,
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // Oversized locationLink (> 500 chars) fails
  await assertFails(
    aliceDb.collection("providers").doc("prov_bad_link").set({
      ownerUid: ALICE_UID,
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      nom: "Alice Konan",
      ville: "Abidjan",
      domaine: "Services",
      metier: "Électricienne",
      experience: "5 ans",
      dispo: "Immédiate",
      zone: "Cocody",
      presentation: "Installation électrique complète.",
      opportunite: "Dépannage et chantiers",
      photoDataList: ["base64_photo_sample_123456"],
      locationLink: "https://maps.example.com/" + "a".repeat(500),
      isOnline: true,
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // Boutique listing create with optional links succeeds
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_with_links").set({
      ownerUid: ALICE_UID,
      ownerName: "Alice Konan",
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      category: "VENTE",
      title: "Groupe électrogène",
      description: "Neuf sous garantie.",
      priceText: "250000 CFA",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0701020304",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["base64_photo_sample_123456"],
      locationLink: "https://maps.google.com/?q=5.34,-4.01",
      socialLink: "https://www.tiktok.com/@linksstudio",
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // Partner publication create with optional links succeeds
  await assertSucceeds(
    aliceDb.collection("partner_publications").doc("pub_with_links").set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Links Studio",
      activityType: "ENTREPRISE",
      categoryTag: "Service",
      title: "Audit énergétique",
      description: "Bilan complet sur site.",
      hasPrice: false,
      priceText: "",
      city: "Abidjan",
      contactPhone: "0701020304",
      photoDataList: ["base64_photo_sample_123456"],
      locationLink: "https://maps.app.goo.gl/xyz789",
      socialLink: "https://www.facebook.com/linksstudio",
      extraDetails: {},
      visibility: "pending_payment",
      moderationStatus: "EN_ATTENTE_PAIEMENT",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: "pay_pub_links",
      paymentStatus: "EN_ATTENTE_WAVE",
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );
});

test("Professional studies (/professional_studies/{studyId}) enforce 290 F CFA fee, CV attachment, admin moderation, wallet auto-publish, and owner-only pending access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const partnerId = "partner_study_wallet";
  const t0 = pastDate(2000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc("admin_uid_1").set({ email: "filantmael225@gmail.com" });
    await db.collection("partner_wallets").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Campus Partner",
      balanceCfa: 500,
      totalEarnedCfa: 500,
      creditedPublicationsCount: 4,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  const studyPayload = {
    ownerUid: ALICE_UID,
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    fullName: "Kouadio Jean-Marc",
    city: "Abidjan",
    phoneWhatsapp: "0701020304",
    studyField: "Informatique",
    institution: "Université Félix Houphouët-Boigny",
    educationLevel: "Master 2",
    specialty: "Développement Web & Réseaux",
    skills: "Kotlin, React, Réseaux IP",
    experiences: "Stage 6 mois génie logiciel",
    description: "Disponible immédiatement pour mission.",
    photoBase64: "",
    cvFileName: "cv_jean_marc.pdf",
    cvMimeType: "application/pdf",
    cvDataBase64: "JVBERi0xLjQKMSAwIG9iago=",
    feeCfa: 290,
    createdAt: t0,
    updatedAt: t0,
  };

  // Missing CV or wrong fee fails
  await assertFails(
    aliceDb.collection("professional_studies").doc("study_bad_fee").set({
      ...studyPayload,
      feeCfa: 150,
    })
  );
  await assertFails(
    aliceDb.collection("professional_studies").doc("study_no_cv").set({
      ...studyPayload,
      cvDataBase64: "",
    })
  );
  await assertFails(
    aliceDb.collection("professional_studies").doc("study_bad_mime").set({
      ...studyPayload,
      cvMimeType: "application/zip",
    })
  );

  // Valid pending_validation study creation succeeds
  await assertSucceeds(aliceDb.collection("professional_studies").doc("study_1").set(studyPayload));

  // Another user cannot read pending study, owner and admin can
  await assertFails(bobDb.collection("professional_studies").doc("study_1").get());
  await assertSucceeds(aliceDb.collection("professional_studies").doc("study_1").get());
  await assertSucceeds(adminDb.collection("professional_studies").doc("study_1").get());

  // Non-admin cannot self-accept
  await assertFails(
    aliceDb.collection("professional_studies").doc("study_1").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      updatedAt: pastDate(1500),
    })
  );

  // Admin refuses first, then accepts
  await assertSucceeds(
    adminDb.collection("professional_studies").doc("study_1").update({
      visibility: "rejected",
      moderationStatus: "REFUSEE",
      rejectionReason: "Informations incomplètes ou imprécises",
      rejectionMessage: "Précisez votre année d'obtention du diplôme.",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(1400),
    })
  );

  // Owner resubmits rejected study
  await assertSucceeds(
    aliceDb.collection("professional_studies").doc("study_1").update({
      ...studyPayload,
      educationLevel: "Master 2 (2025)",
      updatedAt: pastDate(1300),
    })
  );

  // Admin accepts -> becomes public and readable by Bob
  await assertSucceeds(
    adminDb.collection("professional_studies").doc("study_1").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(1200),
    })
  );
  await assertSucceeds(bobDb.collection("professional_studies").doc("study_1").get());

  // Wallet auto-publish (290 F CFA) works atomically
  const tWallet = pastDate(1100);
  const walletStudyId = "study_wallet_1";
  const walletTxId = "paydebit_study_tx_1";
  const wBatch = aliceDb.batch();
  wBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 210,
    updatedAt: tWallet,
  });
  wBatch.set(aliceDb.collection("partner_wallet_transactions").doc(walletTxId), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 290,
    sourceType: "PROFESSIONAL_STUDY",
    sourcePublicationId: walletStudyId,
    sourceTitle: "Kouadio Jean-Marc",
    creditedByUid: ALICE_UID,
    createdAt: tWallet,
  });
  wBatch.set(aliceDb.collection("professional_studies").doc(walletStudyId), {
    ...studyPayload,
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    validatedBy: "AUTO_WALLET",
    walletDebitTxId: walletTxId,
    createdAt: tWallet,
    updatedAt: tWallet,
  });
  await assertSucceeds(wBatch.commit());
  await assertSucceeds(bobDb.collection("professional_studies").doc(walletStudyId).get());

  // Owner can delete own study
  await assertSucceeds(aliceDb.collection("professional_studies").doc("study_1").delete());
});

test("Refused partnership dossiers and refused publications can be permanently deleted by owner or admin without touching other users or active/non-zero records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const t0 = pastDate(3000);
  const aliceRefusedPartnerId = "partner_refused_alice";
  const alicePendingPartnerId = "partner_pending_alice";
  const bobRefusedPartnerId = "partner_refused_bob";
  const nonZeroWalletPartnerId = "partner_refused_nonzero_wallet";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admins").doc("admin_uid_1").set({ email: "filantmael225@gmail.com" });
    await db.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Alice Kouassi",
      ville: "Abidjan",
      createdAt: t0,
      updatedAt: t0,
    });

    const seedDossier = async (partnerId, ownerUid, status) => {
      await db.collection("partnership_requests").doc(partnerId).set({
        partnerId,
        ownerUid,
        activityType: "ENTREPRISE",
        companyName: `Entreprise ${partnerId}`,
        managerName: "Responsable Test",
        city: "Abidjan",
        phone: "0701020304",
        spaceRequested: true,
        activationFeeCfa: 1290,
        status,
        adminNote: status === "REFUSEE" ? "Dossier incomplet" : "",
        rejectionReason: status === "REFUSEE" ? "Informations incomplètes" : "",
        rejectionMessage: status === "REFUSEE" ? "Complétez vos pièces." : "",
        createdAt: t0,
        updatedAt: t0,
      });
      await db.collection("partner_private").doc(partnerId).set({
        partnerId,
        ownerUid,
        activityType: "ENTREPRISE",
        companyName: `Entreprise ${partnerId}`,
        managerName: "Responsable Test",
        address: "Cocody",
        city: "Abidjan",
        phone: "0701020304",
        gmail: "test@example.com",
        allowPublicGmail: false,
        privateExtraFields: {},
        createdAt: t0,
        updatedAt: t0,
      });
      await db.collection("partner_public").doc(partnerId).set({
        partnerId,
        ownerUid,
        activityType: "ENTREPRISE",
        companyName: `Entreprise ${partnerId}`,
        activityLabel: "Services",
        city: "Abidjan",
        publicDescription: "Description test",
        offeredServices: "Conseil",
        offeredProducts: "",
        publicPhone: "0701020304",
        publicGmail: "",
        allowPublicGmail: false,
        website: "",
        otherContacts: "",
        logoBase64: "",
        publicExtraFields: {},
        publicActive: false,
        spaceEnabled: false,
        createdAt: t0,
        updatedAt: t0,
      });
      await db.collection("partner_spaces").doc(partnerId).set({
        partnerId,
        ownerUid,
        activityType: "ENTREPRISE",
        companyName: `Entreprise ${partnerId}`,
        spaceEnabled: false,
        activationFeeCfa: 1290,
        activationPaymentStatus: "EN_ATTENTE_WAVE",
        activationPaymentId: `pay_${partnerId}`,
        createdAt: t0,
        updatedAt: t0,
      });
      await db.collection("partner_wallets").doc(partnerId).set({
        partnerId,
        ownerUid,
        companyName: `Entreprise ${partnerId}`,
        balanceCfa: partnerId === nonZeroWalletPartnerId ? 150 : 0,
        totalEarnedCfa: partnerId === nonZeroWalletPartnerId ? 150 : 0,
        creditedPublicationsCount: partnerId === nonZeroWalletPartnerId ? 1 : 0,
        createdAt: t0,
        updatedAt: t0,
      });
    };

    await seedDossier(aliceRefusedPartnerId, ALICE_UID, "REFUSEE");
    await seedDossier(alicePendingPartnerId, ALICE_UID, "EN_ATTENTE");
    await seedDossier(bobRefusedPartnerId, BOB_UID, "REFUSEE");
    await seedDossier(nonZeroWalletPartnerId, ALICE_UID, "REFUSEE");

    await db.collection("providers").doc("prov_rej_alice").set({
      ...makeProviderPayload(ALICE_UID, true, "rejected"),
      rejectionReason: "Photos floues",
      rejectionMessage: "Ajoutez des photos nettes.",
    });
    await db.collection("boutique_listings").doc("bout_rej_alice").set({
      ownerUid: ALICE_UID,
      ownerName: "Alice",
      visibility: "rejected",
      moderationStatus: "REFUSEE",
      rejectionReason: "Prix absent",
      rejectionMessage: "Indiquez un prix.",
      validatedBy: "admin_uid_1",
      category: "VENTE",
      title: "Article test refusé",
      description: "Description suffisante",
      priceText: "2000 F",
      propertyType: "",
      transactionType: "",
      location: "Abidjan",
      hasPassage: false,
      passagePrice: "",
      hasJournee: false,
      journeePrice: "",
      servicesInfo: "",
      contactPhone: "0701020304",
      showWhatsapp: true,
      totalFee: 150,
      photoDataList: ["base64_photo_sample_123456"],
      createdAt: t0,
      updatedAt: t0,
    });
  });

  // Non-owner cannot delete another user's dossier; non-admin owner cannot delete non-zero wallet; owner CAN delete own pending dossier
  await assertFails(aliceDb.collection("partnership_requests").doc(bobRefusedPartnerId).delete());
  await assertFails(bobDb.collection("partner_private").doc(alicePendingPartnerId).delete());
  await assertFails(aliceDb.collection("partner_wallets").doc(nonZeroWalletPartnerId).delete());
  await assertSucceeds(aliceDb.collection("partnership_requests").doc(alicePendingPartnerId).delete());
  await assertSucceeds(aliceDb.collection("partner_private").doc(alicePendingPartnerId).delete());
  await assertSucceeds(adminDb.collection("partner_wallets").doc(nonZeroWalletPartnerId).delete());

  // Alice CAN atomically delete her own refused partnership dossier (request + private + public + space + empty wallet)
  const aliceDeleteBatch = aliceDb.batch();
  aliceDeleteBatch.delete(aliceDb.collection("partnership_requests").doc(aliceRefusedPartnerId));
  aliceDeleteBatch.delete(aliceDb.collection("partner_private").doc(aliceRefusedPartnerId));
  aliceDeleteBatch.delete(aliceDb.collection("partner_public").doc(aliceRefusedPartnerId));
  aliceDeleteBatch.delete(aliceDb.collection("partner_spaces").doc(aliceRefusedPartnerId));
  aliceDeleteBatch.delete(aliceDb.collection("partner_wallets").doc(aliceRefusedPartnerId));
  await assertSucceeds(aliceDeleteBatch.commit());

  // Alice's user profile remains intact
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Admin CAN atomically delete Bob's refused partnership dossier
  const adminDeleteBatch = adminDb.batch();
  adminDeleteBatch.delete(adminDb.collection("partnership_requests").doc(bobRefusedPartnerId));
  adminDeleteBatch.delete(adminDb.collection("partner_private").doc(bobRefusedPartnerId));
  adminDeleteBatch.delete(adminDb.collection("partner_public").doc(bobRefusedPartnerId));
  adminDeleteBatch.delete(adminDb.collection("partner_spaces").doc(bobRefusedPartnerId));
  adminDeleteBatch.delete(adminDb.collection("partner_wallets").doc(bobRefusedPartnerId));
  await assertSucceeds(adminDeleteBatch.commit());

  // Bob's deleted refused request is gone from both Bob and Admin reads
  const bobReqAfter = await assertSucceeds(bobDb.collection("partnership_requests").doc(bobRefusedPartnerId).get());
  assert.equal(bobReqAfter.exists, false);

  // Admin CAN delete refused provider and Alice's refused boutique listing can be deleted by Alice
  await assertSucceeds(adminDb.collection("providers").doc("prov_rej_alice").delete());
  await assertSucceeds(aliceDb.collection("boutique_listings").doc("bout_rej_alice").delete());
});

test("Each partner is strictly limited to 2 created partnerships even across deletion, and can late-activate Mon Espace", async () => {
  const t0 = pastDate(3000);
  const t1 = pastDate(2500);
  const t2 = pastDate(2000);
  const t3 = pastDate(1500);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const p1 = "p_quota_1";
  const p2 = "p_quota_2";
  const p3 = "p_quota_3";

  const writeSimpleCreation = (batch, db, uid, pid, company, payId, ts, quotaExists, nextCount) => {
    batch.set(db.collection("partnership_requests").doc(pid), {
      partnerId: pid,
      ownerUid: uid,
      activityType: "ENTREPRISE",
      companyName: company,
      managerName: "Responsable Test",
      city: "Abidjan",
      phone: "0701020304",
      spaceRequested: false,
      activationFeeCfa: 290,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: ts,
      updatedAt: ts,
    });
    batch.set(db.collection("partner_private").doc(pid), {
      partnerId: pid,
      ownerUid: uid,
      activityType: "ENTREPRISE",
      companyName: company,
      managerName: "Responsable Test",
      address: "Cocody",
      city: "Abidjan",
      phone: "0701020304",
      gmail: "test@example.com",
      allowPublicGmail: false,
      privateExtraFields: {},
      createdAt: ts,
      updatedAt: ts,
    });
    batch.set(db.collection("partner_public").doc(pid), {
      partnerId: pid,
      ownerUid: uid,
      activityType: "ENTREPRISE",
      companyName: company,
      activityLabel: "Entreprise",
      city: "Abidjan",
      publicDescription: "Description publique valide.",
      offeredServices: "Services",
      offeredProducts: "",
      publicPhone: "0701020304",
      publicGmail: "",
      allowPublicGmail: false,
      website: "",
      otherContacts: "",
      logoBase64: "",
      publicExtraFields: {},
      publicActive: false,
      spaceEnabled: false,
      createdAt: ts,
      updatedAt: ts,
    });
    batch.set(db.collection("partner_spaces").doc(pid), {
      partnerId: pid,
      ownerUid: uid,
      activityType: "ENTREPRISE",
      companyName: company,
      spaceEnabled: false,
      activationFeeCfa: 290,
      activationPaymentStatus: "EN_ATTENTE_WAVE",
      activationPaymentId: payId,
      createdAt: ts,
      updatedAt: ts,
    });
    batch.set(db.collection("partnership_payments").doc(payId), {
      partnerId: pid,
      ownerUid: uid,
      companyName: company,
      type: "MISE_EN_LIGNE_PARTENAIRE",
      publicationId: "",
      amountCfa: 290,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: ts,
      updatedAt: ts,
    });
    const quotaRef = db.collection("partnership_quotas").doc(uid);
    if (quotaExists) {
      batch.update(quotaRef, { ownerUid: uid, createdCount: nextCount, updatedAt: ts });
    } else {
      batch.set(quotaRef, { ownerUid: uid, createdCount: nextCount, updatedAt: ts });
    }
  };

  // 1. Creation without quota doc MUST FAIL
  await assertFails(
    aliceDb.collection("partnership_requests").doc("no_quota_p").set({
      partnerId: "no_quota_p",
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Sans Quota SARL",
      managerName: "Alice",
      city: "Abidjan",
      phone: "0701020304",
      spaceRequested: false,
      activationFeeCfa: 290,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // 2. Alice's 1st partnership succeeds (createdCount = 1)
  const b1 = aliceDb.batch();
  writeSimpleCreation(b1, aliceDb, ALICE_UID, p1, "Partenaire Un", "pay_q_1", t0, false, 1);
  await assertSucceeds(b1.commit());

  // 3. Alice's 2nd partnership succeeds (createdCount = 2)
  const b2 = aliceDb.batch();
  writeSimpleCreation(b2, aliceDb, ALICE_UID, p2, "Partenaire Deux", "pay_q_2", t1, true, 2);
  await assertSucceeds(b2.commit());

  // 4. Alice's 3rd partnership MUST FAIL (createdCount 3, keeping 2, or decrementing/deleting quota)
  const b3Over = aliceDb.batch();
  writeSimpleCreation(b3Over, aliceDb, ALICE_UID, p3, "Partenaire Trois", "pay_q_3", t2, true, 3);
  await assertFails(b3Over.commit());

  const b3Reuse = aliceDb.batch();
  writeSimpleCreation(b3Reuse, aliceDb, ALICE_UID, p3, "Partenaire Trois", "pay_q_3b", t2, true, 2);
  await assertFails(b3Reuse.commit());

  await assertFails(
    aliceDb.collection("partnership_quotas").doc(ALICE_UID).update({
      ownerUid: ALICE_UID,
      createdCount: 1,
      updatedAt: t2,
    })
  );
  await assertFails(aliceDb.collection("partnership_quotas").doc(ALICE_UID).delete());

  // Even if p2 is refused by Admin and deleted by Alice, Alice STILL cannot create a 3rd partnership
  await assertSucceeds(
    adminDb.collection("partnership_requests").doc(p2).update({
      status: "REFUSEE",
      adminNote: "Doublon",
      rejectionReason: "Doublon",
      rejectionMessage: "Doublon",
      updatedAt: t2,
    })
  );
  await assertSucceeds(aliceDb.collection("partnership_requests").doc(p2).delete());

  const b3AfterDelete = aliceDb.batch();
  writeSimpleCreation(b3AfterDelete, aliceDb, ALICE_UID, p3, "Partenaire Trois", "pay_q_3c", t3, true, 3);
  await assertFails(b3AfterDelete.commit());

  // Bob's quota is independent — Bob can create his own 1st partnership
  const bBob = bobDb.batch();
  writeSimpleCreation(bBob, bobDb, BOB_UID, "p_bob_q1", "Bob Entreprise", "pay_bob_q1", t1, false, 1);
  await assertSucceeds(bBob.commit());

  // 5. Late Mon Espace activation on p1 (created simple without space):
  // Owner cannot forge ACCEPTEE or self-enable spaceEnabled while still EN_ATTENTE
  await assertFails(
    aliceDb.collection("partnership_requests").doc(p1).update({
      spaceRequested: true,
      activationFeeCfa: 1000,
      status: "ACCEPTEE",
      updatedAt: t2,
    })
  );

  // Admin accepts p1 as a simple public partner (publicActive = true, spaceEnabled = false)
  const adminAcceptSimple = adminDb.batch();
  adminAcceptSimple.update(adminDb.collection("partnership_requests").doc(p1), {
    status: "ACCEPTEE",
    adminNote: "Accepté simple",
    rejectionReason: "",
    rejectionMessage: "",
    updatedAt: t2,
  });
  adminAcceptSimple.update(adminDb.collection("partner_public").doc(p1), {
    publicActive: true,
    spaceEnabled: false,
    updatedAt: t2,
  });
  await assertSucceeds(adminAcceptSimple.commit());

  // Alice clicks ACTIVER MON ESPACE -> creates pending ACTIVATION_ESPACE payment (1000 F) + sets spaceRequested = true
  const upgradePayId = "pay_upgrade_space_p1";
  const upgradeBatch = aliceDb.batch();
  upgradeBatch.update(aliceDb.collection("partnership_requests").doc(p1), {
    spaceRequested: true,
    activationFeeCfa: 1000,
    updatedAt: t2,
  });
  upgradeBatch.update(aliceDb.collection("partner_spaces").doc(p1), {
    activationFeeCfa: 1000,
    activationPaymentStatus: "EN_ATTENTE_WAVE",
    activationPaymentId: upgradePayId,
    updatedAt: t2,
  });
  upgradeBatch.set(aliceDb.collection("partnership_payments").doc(upgradePayId), {
    partnerId: p1,
    ownerUid: ALICE_UID,
    companyName: "Partenaire Un",
    type: "ACTIVATION_ESPACE",
    publicationId: "",
    amountCfa: 1000,
    status: "EN_ATTENTE_WAVE",
    waveReference: "",
    confirmedBy: "",
    createdAt: t2,
    updatedAt: t2,
  });
  await assertSucceeds(upgradeBatch.commit());

  // Confirming Wave payment on an already-ACCEPTEE simple partnership unlocks Mon Espace
  const confirmUpgradeBatch = aliceDb.batch();
  confirmUpgradeBatch.update(aliceDb.collection("partnership_payments").doc(upgradePayId), {
    status: "CONFIRME",
    waveReference: "WV998877",
    confirmedBy: ALICE_UID,
    updatedAt: t3,
  });
  confirmUpgradeBatch.update(aliceDb.collection("partner_spaces").doc(p1), {
    activationPaymentStatus: "CONFIRME",
    spaceEnabled: true,
    updatedAt: t3,
  });
  confirmUpgradeBatch.update(aliceDb.collection("partner_public").doc(p1), {
    spaceEnabled: true,
    updatedAt: t3,
  });
  await assertSucceeds(confirmUpgradeBatch.commit());
});

test("Personal info SELF listing is strictly 1 per user across sessions while RELATIVE listings are unlimited", async () => {
  const adminUid = "admin_uid_self_test";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminBypassDb = ctx.firestore();
    await adminBypassDb.collection("admins").doc(adminUid).set({
      uid: adminUid,
      email: "admin@relationmg.com",
      createdAt: pastDate(10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(adminUid).firestore();

  const t0 = pastDate(5000);
  const t1 = pastDate(3000);
  const t2 = pastDate(2000);
  const t3 = pastDate(1000);

  // 1. SELF without worker_self_registrations/{uid} fails
  await assertFails(
    aliceDb.collection("providers").doc("prov_self_no_reg").set({
      ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
      targetType: "SELF",
      contactPhone: "0701020304",
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // 2. RELATIVE without contactPhone or <8 chars fails
  await assertFails(
    aliceDb.collection("providers").doc("prov_rel_bad_phone").set({
      ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
      targetType: "RELATIVE",
      contactPhone: "123",
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // 3. Alice's 1st SELF submission with atomic worker_self_registrations/{uid} succeeds
  const selfId = "prov_alice_self_1";
  const selfBatch = aliceDb.batch();
  selfBatch.set(aliceDb.collection("providers").doc(selfId), {
    ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
    nom: "Alice Koné",
    ville: "Abidjan",
    targetType: "SELF",
    contactPhone: "0701020304",
    createdAt: t0,
    updatedAt: t0,
  });
  selfBatch.set(aliceDb.collection("worker_self_registrations").doc(ALICE_UID), {
    ownerUid: ALICE_UID,
    providerId: selfId,
    status: "EN_ATTENTE_VALIDATION",
    isOnlineConfirmed: false,
    createdAt: t0,
    updatedAt: t0,
  });
  await assertSucceeds(selfBatch.commit());

  // 4. Attempting a 2nd SELF submission MUST FAIL
  const selfSecondBatch = aliceDb.batch();
  selfSecondBatch.set(aliceDb.collection("providers").doc("prov_alice_self_2"), {
    ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
    targetType: "SELF",
    contactPhone: "0701020304",
    createdAt: t1,
    updatedAt: t1,
  });
  selfSecondBatch.set(aliceDb.collection("worker_self_registrations").doc(ALICE_UID), {
    ownerUid: ALICE_UID,
    providerId: "prov_alice_self_2",
    status: "EN_ATTENTE_VALIDATION",
    isOnlineConfirmed: false,
    createdAt: t1,
    updatedAt: t1,
  });
  await assertFails(selfSecondBatch.commit());

  // 5. Alice cannot forge isOnlineConfirmed = true or delete pending registration
  await assertFails(
    aliceDb.collection("worker_self_registrations").doc(ALICE_UID).update({
      status: "ACCEPTEE",
      isOnlineConfirmed: true,
      updatedAt: t1,
    })
  );
  await assertFails(
    aliceDb.collection("worker_self_registrations").doc(ALICE_UID).delete()
  );

  // 6. Admin refuses Alice's SELF submission -> Alice can resubmit once OR delete & restart
  const refuseBatch = adminDb.batch();
  refuseBatch.update(adminDb.collection("providers").doc(selfId), {
    visibility: "rejected",
    moderationStatus: "REFUSEE",
    rejectionReason: "Photo floue",
    rejectionMessage: "Merci d'ajouter une photo plus nette.",
    validatedBy: adminUid,
    updatedAt: t1,
  });
  refuseBatch.update(adminDb.collection("worker_self_registrations").doc(ALICE_UID), {
    status: "REFUSEE",
    isOnlineConfirmed: false,
    updatedAt: t1,
  });
  await assertSucceeds(refuseBatch.commit());

  // Owner cannot mutate locked nom/ville/contactPhone on SELF even when rejected
  await assertFails(
    aliceDb.collection("providers").doc(selfId).update({
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      nom: "Autre Nom",
      updatedAt: t2,
    })
  );

  // Valid resubmit keeping account nom/ville/contactPhone succeeds atomically
  const resubmitBatch = aliceDb.batch();
  resubmitBatch.update(aliceDb.collection("providers").doc(selfId), {
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    metier: "Traiteur pro",
    updatedAt: t2,
  });
  resubmitBatch.update(aliceDb.collection("worker_self_registrations").doc(ALICE_UID), {
    status: "EN_ATTENTE_VALIDATION",
    isOnlineConfirmed: false,
    updatedAt: t2,
  });
  await assertSucceeds(resubmitBatch.commit());

  // 7. Admin accepts Alice's SELF submission -> isOnlineConfirmed = true permanently
  const acceptBatch = adminDb.batch();
  acceptBatch.update(adminDb.collection("providers").doc(selfId), {
    visibility: "public",
    moderationStatus: "ACCEPTEE",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: adminUid,
    updatedAt: t3,
  });
  acceptBatch.update(adminDb.collection("worker_self_registrations").doc(ALICE_UID), {
    status: "ACCEPTEE",
    isOnlineConfirmed: true,
    updatedAt: t3,
  });
  await assertSucceeds(acceptBatch.commit());

  // Cannot revert isOnlineConfirmed or delete lock even if Alice deletes provider card
  await assertFails(
    aliceDb.collection("worker_self_registrations").doc(ALICE_UID).delete()
  );
  await assertFails(
    adminDb.collection("worker_self_registrations").doc(ALICE_UID).delete()
  );
  await assertSucceeds(aliceDb.collection("providers").doc(selfId).delete());

  // Even after deleting her card, Alice CANNOT submit a 2nd SELF listing!
  const retrySelfAfterOnline = aliceDb.batch();
  retrySelfAfterOnline.set(aliceDb.collection("providers").doc("prov_alice_self_3"), {
    ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
    targetType: "SELF",
    contactPhone: "0701020304",
    createdAt: t3,
    updatedAt: t3,
  });
  retrySelfAfterOnline.set(aliceDb.collection("worker_self_registrations").doc(ALICE_UID), {
    ownerUid: ALICE_UID,
    providerId: "prov_alice_self_3",
    status: "EN_ATTENTE_VALIDATION",
    isOnlineConfirmed: false,
    createdAt: t3,
    updatedAt: t3,
  });
  await assertFails(retrySelfAfterOnline.commit());

  // 8. Alice CAN still submit multiple RELATIVE listings with distinct relative names/cities/phones
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_rel_1").set({
      ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
      nom: "Koffi Marc",
      ville: "Bouaké",
      targetType: "RELATIVE",
      contactPhone: "0501020304",
      createdAt: t3,
      updatedAt: t3,
    })
  );
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_rel_2").set({
      ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
      nom: "Bamba Fatou",
      ville: "Korhogo",
      targetType: "RELATIVE",
      contactPhone: "0102030405",
      createdAt: t3,
      updatedAt: t3,
    })
  );

  // 9. Bob cannot read Alice's self lock, but can submit his own SELF lock
  await assertFails(bobDb.collection("worker_self_registrations").doc(ALICE_UID).get());
  const bobSelfBatch = bobDb.batch();
  bobSelfBatch.set(bobDb.collection("providers").doc("prov_bob_self_1"), {
    ...makeProviderPayload(BOB_UID, true, "pending_validation"),
    nom: "Bob Kouadio",
    ville: "San-Pédro",
    targetType: "SELF",
    contactPhone: "0709080706",
    createdAt: t3,
    updatedAt: t3,
  });
  bobSelfBatch.set(bobDb.collection("worker_self_registrations").doc(BOB_UID), {
    ownerUid: BOB_UID,
    providerId: "prov_bob_self_1",
    status: "EN_ATTENTE_VALIDATION",
    isOnlineConfirmed: false,
    createdAt: t3,
    updatedAt: t3,
  });
  await assertSucceeds(bobSelfBatch.commit());
});

test("WhatsApp+Call (+190 F CFA) fee rules, hidden_conversations owner isolation, and conversations on professional_studies/partner_publications", async () => {
  const now = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  // 1. Provider with showWhatsapp=true & totalFee=480 succeeds; fee mismatch 290 fails
  await assertFails(
    aliceDb.collection("providers").doc("prov_wa_bad").set({
      ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
      ownerPhone: "0701020304",
      showWhatsapp: true,
      totalFee: 290,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_wa_ok").set({
      ...makeProviderPayload(ALICE_UID, true, "pending_validation"),
      ownerPhone: "0701020304",
      showWhatsapp: true,
      totalFee: 480,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. ProfessionalStudy with showWhatsapp=true & feeCfa=480 succeeds; 290 fails
  const baseStudy = {
    ownerUid: ALICE_UID,
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    fullName: "Alice Kouassi",
    city: "Abidjan",
    phoneWhatsapp: "0701020304",
    ownerPhone: "0701020304",
    studyField: "Informatique",
    institution: "INPHB",
    educationLevel: "Master · Master 2",
    specialty: "Android",
    skills: "Kotlin, Compose",
    experiences: "2 ans",
    description: "Développeuse mobile.",
    photoBase64: "",
    cvFileName: "cv.pdf",
    cvMimeType: "application/pdf",
    cvDataBase64: "JVBERi0xLjQKfake_pdf_base64_data",
    createdAt: now,
    updatedAt: now,
  };
  await assertFails(
    aliceDb.collection("professional_studies").doc("study_wa_bad").set({
      ...baseStudy,
      showWhatsapp: true,
      feeCfa: 290,
    })
  );
  await assertSucceeds(
    aliceDb.collection("professional_studies").doc("study_wa_ok").set({
      ...baseStudy,
      showWhatsapp: true,
      feeCfa: 480,
    })
  );

  // Admin publishes study_wa_ok -> Bob can initiate conversation anchored on study_wa_ok
  await assertSucceeds(
    adminDb.collection("professional_studies").doc("study_wa_ok").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      updatedAt: pastDate(500),
    })
  );

  const studyConvId = `study_study_wa_ok_${BOB_UID}`;
  const convBatch = bobDb.batch();
  convBatch.set(bobDb.collection("conversations").doc(studyConvId), {
    participantUids: [BOB_UID, ALICE_UID],
    visitorUid: BOB_UID,
    workerUid: ALICE_UID,
    visitorName: "Bob Yao",
    workerName: "Alice Kouassi",
    providerId: "study_wa_ok",
    providerService: "Android",
    lastMessageText: "Bonjour, votre profil nous intéresse.",
    lastSenderUid: BOB_UID,
    lastSenderName: "Bob Yao",
    unreadByUid: ALICE_UID,
    createdAt: now,
    updatedAt: now,
  });
  convBatch.set(bobDb.collection("conversations").doc(studyConvId).collection("messages").doc("msg_s1"), {
    participantUids: [BOB_UID, ALICE_UID],
    senderUid: BOB_UID,
    senderName: "Bob Yao",
    text: "Bonjour, votre profil nous intéresse.",
    createdAt: now,
  });
  await assertSucceeds(convBatch.commit());

  // 3. Hidden conversations strictly isolated to owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hidden_conversations").doc(studyConvId).set({
      conversationId: studyConvId,
      fingerprint: "123_0|bob|Bonjour",
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("hidden_conversations").doc(studyConvId).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("hidden_conversations").doc(studyConvId).set({
      conversationId: studyConvId,
      fingerprint: "hack",
      updatedAt: now,
    })
  );
});

test("Admin can create, update, and reset app_menu_images slots; non-admins and invalid slots/payloads are rejected", async () => {
  const now = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "filantmael225@gmail.com",
    email_verified: false,
  }).firestore();

  const validSlots = [
    "cover_1",
    "cover_2",
    "cover_3",
    "providers_banner",
    "special_offer",
    "professional_study",
  ];

  // Unauthenticated cannot read or query
  await assertFails(unauthDb.collection("app_menu_images").doc("cover_1").get());
  await assertFails(unauthDb.collection("app_menu_images").where("slotId", "in", validSlots).get());

  // Signed-in user can run the empty client query matching rules before admin adds any image
  await assertSucceeds(aliceDb.collection("app_menu_images").where("slotId", "in", validSlots).get());

  // Non-admin and spoofed-email admin cannot create, update, or delete
  const validPayload = (slotId, uid = "admin_uid_1") => ({
    slotId,
    imageBase64: "data_base64_jpeg_banner_1234567890",
    updatedByUid: uid,
    updatedAt: now,
  });

  await assertFails(aliceDb.collection("app_menu_images").doc("cover_1").set(validPayload("cover_1", ALICE_UID)));
  await assertFails(spoofAdminDb.collection("app_menu_images").doc("cover_1").set(validPayload("cover_1", "spoof_uid")));

  // Admin cannot use unknown slotId, mismatch slotId, ghost field, or oversized imageBase64
  await assertFails(adminDb.collection("app_menu_images").doc("unknown_slot").set(validPayload("unknown_slot")));
  await assertFails(adminDb.collection("app_menu_images").doc("cover_1").set(validPayload("cover_2")));
  await assertFails(
    adminDb.collection("app_menu_images").doc("cover_1").set({
      ...validPayload("cover_1"),
      extraField: "hack",
    })
  );
  await assertFails(
    adminDb.collection("app_menu_images").doc("cover_1").set({
      slotId: "cover_1",
      imageBase64: "a".repeat(350001),
      updatedByUid: "admin_uid_1",
      updatedAt: now,
    })
  );

  // Admin creates all 6 slots cleanly
  for (const slotId of validSlots) {
    await assertSucceeds(adminDb.collection("app_menu_images").doc(slotId).set(validPayload(slotId)));
  }

  // Signed-in regular user can read single doc and list via client query
  await assertSucceeds(aliceDb.collection("app_menu_images").doc("providers_banner").get());
  const listSnap = await assertSucceeds(
    aliceDb.collection("app_menu_images").where("slotId", "in", validSlots).get()
  );
  assert.equal(listSnap.size, 6);

  // Admin updates cover_2 individually
  await assertSucceeds(
    adminDb.collection("app_menu_images").doc("cover_2").set({
      slotId: "cover_2",
      imageBase64: "updated_cover_2_base64_payload_abcdefgh",
      updatedByUid: "admin_uid_1",
      updatedAt: pastDate(500),
    })
  );

  // Non-admin cannot delete; Admin can reset (delete) a slot back to default
  await assertFails(aliceDb.collection("app_menu_images").doc("cover_2").delete());
  await assertSucceeds(adminDb.collection("app_menu_images").doc("cover_2").delete());
});

test("UserDirectory sync is owner-writable, isolated from other users, and readable by Admin", async () => {
  const now = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const aliceEntry = {
    userId: ALICE_UID,
    nom: "Alice Kouassi",
    ville: "Abidjan",
    whatsapp: "0701020304",
    email: "alice@gmail.com",
    hasFcmToken: true,
    updatedAt: now,
  };

  // Unauth and mismatched UID writes are rejected
  await assertFails(unauthDb.collection("user_directory").doc(ALICE_UID).set(aliceEntry));
  await assertFails(bobDb.collection("user_directory").doc(ALICE_UID).set(aliceEntry));
  await assertFails(
    aliceDb.collection("user_directory").doc(ALICE_UID).set({
      ...aliceEntry,
      userId: BOB_UID,
    })
  );
  await assertFails(
    aliceDb.collection("user_directory").doc(ALICE_UID).set({
      ...aliceEntry,
      extraField: "disallowed",
    })
  );

  // Owner can create and update their own directory entry
  await assertSucceeds(aliceDb.collection("user_directory").doc(ALICE_UID).set(aliceEntry));
  await assertSucceeds(
    aliceDb.collection("user_directory").doc(ALICE_UID).set({
      ...aliceEntry,
      ville: "Yamoussoukro",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("user_directory").doc(BOB_UID).set({
      userId: BOB_UID,
      nom: "Bob Yao",
      ville: "Bouaké",
      whatsapp: "0501020304",
      email: "bob@gmail.com",
      hasFcmToken: false,
      updatedAt: now,
    })
  );

  // Other regular users cannot read/list other directory entries
  await assertFails(bobDb.collection("user_directory").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_directory").get());

  // Admin can read and list the full user_directory
  await assertSucceeds(adminDb.collection("user_directory").doc(ALICE_UID).get());
  const allUsersSnap = await assertSucceeds(adminDb.collection("user_directory").get());
  assert.equal(allUsersSnap.size, 2);
});

test("Admin Assistant FILANT225 messages support SINGLE, MULTI, and ALL targeting with strict isolation", async () => {
  const now = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "filantmael225@gmail.com",
    email_verified: false,
  }).firestore();

  const makeMsg = (messageId, overrides = {}) => ({
    messageId,
    senderUid: "admin_uid_1",
    senderName: "Administration RELATION MG",
    targetType: "SINGLE",
    recipientUids: [ALICE_UID],
    recipientLabels: ["Alice Kouassi"],
    messageKind: "MESSAGE",
    title: "Suivi dossier",
    body: "Votre dossier a bien été pris en compte.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  });

  // Non-admin and spoofed-email admin cannot create assistant messages
  await assertFails(
    aliceDb.collection("assistant_admin_messages").doc("msg_alice_denied").set(
      makeMsg("msg_alice_denied", { senderUid: ALICE_UID })
    )
  );
  await assertFails(
    spoofAdminDb.collection("assistant_admin_messages").doc("msg_spoof_denied").set(
      makeMsg("msg_spoof_denied", { senderUid: "spoof_uid" })
    )
  );

  // Invalid target payloads fail
  await assertFails(
    adminDb.collection("assistant_admin_messages").doc("msg_bad_all").set(
      makeMsg("msg_bad_all", { targetType: "ALL", recipientUids: [ALICE_UID] })
    )
  );
  await assertFails(
    adminDb.collection("assistant_admin_messages").doc("msg_bad_single").set(
      makeMsg("msg_bad_single", { targetType: "SINGLE", recipientUids: [ALICE_UID, BOB_UID] })
    )
  );

  // Admin creates SINGLE (Alice), MULTI (Alice + Bob), and ALL (Important announcement)
  await assertSucceeds(
    adminDb.collection("assistant_admin_messages").doc("msg_single_alice").set(
      makeMsg("msg_single_alice")
    )
  );
  await assertSucceeds(
    adminDb.collection("assistant_admin_messages").doc("msg_multi_ab").set(
      makeMsg("msg_multi_ab", {
        targetType: "MULTI",
        recipientUids: [ALICE_UID, BOB_UID],
        recipientLabels: ["Alice Kouassi", "Bob Yao"],
        title: "Information partenaires",
        body: "Nouvelle offre de mise en ligne disponible.",
      })
    )
  );
  await assertSucceeds(
    adminDb.collection("assistant_admin_messages").doc("msg_all_announce").set(
      makeMsg("msg_all_announce", {
        targetType: "ALL",
        recipientUids: [],
        recipientLabels: ["Tous les utilisateurs"],
        messageKind: "ANNONCE_IMPORTANTE",
        title: "Maintenance programmée",
        body: "Une mise à jour sera déployée ce soir à 22h.",
      })
    )
  );

  // Unfiltered list fails for regular users; Admin can list all
  await assertFails(aliceDb.collection("assistant_admin_messages").get());
  const adminAllSnap = await assertSucceeds(adminDb.collection("assistant_admin_messages").get());
  assert.equal(adminAllSnap.size, 3);

  // Alice and Charlie can run the exact client queries for ALL and recipientUids
  const aliceAllSnap = await assertSucceeds(
    aliceDb.collection("assistant_admin_messages").where("targetType", "==", "ALL").get()
  );
  assert.equal(aliceAllSnap.size, 1);

  const aliceDirectSnap = await assertSucceeds(
    aliceDb.collection("assistant_admin_messages").where("recipientUids", "array-contains", ALICE_UID).get()
  );
  assert.equal(aliceDirectSnap.size, 2);

  const bobDirectSnap = await assertSucceeds(
    bobDb.collection("assistant_admin_messages").where("recipientUids", "array-contains", BOB_UID).get()
  );
  assert.equal(bobDirectSnap.size, 1);

  const charlieDirectSnap = await assertSucceeds(
    charlieDb.collection("assistant_admin_messages").where("recipientUids", "array-contains", CHARLIE_UID).get()
  );
  assert.equal(charlieDirectSnap.size, 0);

  // Direct doc reads obey targeting: Bob & Charlie cannot read msg_single_alice, but can read msg_all_announce
  await assertSucceeds(aliceDb.collection("assistant_admin_messages").doc("msg_single_alice").get());
  await assertFails(bobDb.collection("assistant_admin_messages").doc("msg_single_alice").get());
  await assertFails(charlieDb.collection("assistant_admin_messages").doc("msg_multi_ab").get());
  await assertSucceeds(charlieDb.collection("assistant_admin_messages").doc("msg_all_announce").get());

  // Cross-user array-contains query fails
  await assertFails(
    charlieDb.collection("assistant_admin_messages").where("recipientUids", "array-contains", ALICE_UID).get()
  );
});

test("Bidirectional real-time Assistant FILANT225 threads enforce per-user privacy and allow user-to-admin and admin-to-user messaging", async () => {
  const t0 = pastDate(4000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const aliceThreadRef = aliceDb.collection("assistant_threads").doc(ALICE_UID);
  const bobViewAliceThreadRef = bobDb.collection("assistant_threads").doc(ALICE_UID);
  const adminViewAliceThreadRef = adminDb.collection("assistant_threads").doc(ALICE_UID);

  // 1. Alice starts her Assistant FILANT225 thread with a message to Admin
  const userStartBatch = aliceDb.batch();
  userStartBatch.set(aliceThreadRef, {
    userId: ALICE_UID,
    userName: "Alice Kouassi",
    userVille: "Abidjan",
    userWhatsapp: "0701020304",
    userEmail: "alice@gmail.com",
    lastMessageText: "Bonjour, comment publier mon offre ?",
    lastMessageKind: "MESSAGE",
    lastMessageTitle: "",
    lastSenderUid: ALICE_UID,
    lastSenderRole: "USER",
    lastSenderName: "Alice Kouassi",
    unreadCountForUser: 0,
    unreadCountForAdmin: 1,
    createdAt: t0,
    updatedAt: t0,
  });
  userStartBatch.set(aliceThreadRef.collection("messages").doc("msg_u1"), {
    messageId: "msg_u1",
    threadUserId: ALICE_UID,
    senderUid: ALICE_UID,
    senderRole: "USER",
    senderName: "Alice Kouassi",
    messageKind: "MESSAGE",
    title: "",
    body: "Bonjour, comment publier mon offre ?",
    createdAt: t0,
  });
  await assertSucceeds(userStartBatch.commit());

  // 2. Alice cannot impersonate ADMIN role or send into Bob's thread
  await assertFails(
    aliceThreadRef.collection("messages").doc("msg_forged_admin").set({
      messageId: "msg_forged_admin",
      threadUserId: ALICE_UID,
      senderUid: ALICE_UID,
      senderRole: "ADMIN",
      senderName: "Administration RELATION MG",
      messageKind: "MESSAGE",
      title: "",
      body: "Faux message admin",
      createdAt: pastDate(3500),
    })
  );
  await assertFails(bobViewAliceThreadRef.get());
  await assertFails(bobViewAliceThreadRef.collection("messages").get());
  await assertFails(bobDb.collection("assistant_threads").get());

  // 3. Admin reads all threads; Alice cannot clear unreadCountForAdmin herself
  const adminThreads = await assertSucceeds(adminDb.collection("assistant_threads").get());
  assert.equal(adminThreads.size, 1);
  await assertFails(aliceThreadRef.update({ unreadCountForAdmin: 0 }));
  await assertSucceeds(adminViewAliceThreadRef.update({ unreadCountForAdmin: 0 }));
  await assertFails(aliceThreadRef.update({ unreadCountForAdmin: 0 }));

  // 4. Admin replies directly to Alice inside her thread
  const t1 = pastDate(2000);
  const adminReplyBatch = adminDb.batch();
  adminReplyBatch.set(adminViewAliceThreadRef, {
    userId: ALICE_UID,
    userName: "Alice Kouassi",
    userVille: "Abidjan",
    userWhatsapp: "0701020304",
    userEmail: "alice@gmail.com",
    lastMessageText: "Vous pouvez utiliser le formulaire Boutique de publication.",
    lastMessageKind: "MESSAGE",
    lastMessageTitle: "",
    lastSenderUid: "admin_uid_1",
    lastSenderRole: "ADMIN",
    lastSenderName: "Administration RELATION MG",
    unreadCountForUser: 1,
    unreadCountForAdmin: 0,
    createdAt: t0,
    updatedAt: t1,
  });
  adminReplyBatch.set(adminViewAliceThreadRef.collection("messages").doc("msg_a1"), {
    messageId: "msg_a1",
    threadUserId: ALICE_UID,
    senderUid: "admin_uid_1",
    senderRole: "ADMIN",
    senderName: "Administration RELATION MG",
    messageKind: "MESSAGE",
    title: "",
    body: "Vous pouvez utiliser le formulaire Boutique de publication.",
    createdAt: t1,
  });
  await assertSucceeds(adminReplyBatch.commit());

  // 5. Alice reads her messages and marks her unread count as 0
  const aliceMsgs = await assertSucceeds(aliceThreadRef.collection("messages").get());
  assert.equal(aliceMsgs.size, 2);
  await assertSucceeds(aliceThreadRef.update({ unreadCountForUser: 0 }));
});

test("Expired 1-month publications block new visitor conversations, allow owner reactivation, and allow SELF lock removal on delete", async () => {
  const oldPublishedAt = new Date(Date.now() - 40 * 24 * 60 * 60 * 1000);
  const expiredAt = new Date(Date.now() - 5 * 24 * 60 * 60 * 1000);
  const futureExpiresAt = new Date(Date.now() + 30 * 24 * 60 * 60 * 1000);
  const now = pastDate(500);

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("providers").doc("prov_expired_self").set({
      ...makeProviderPayload(ALICE_UID, true, "public"),
      targetType: "SELF",
      publishedAt: oldPublishedAt,
      expiresAt: expiredAt,
    });
    await db.collection("worker_self_registrations").doc(ALICE_UID).set({
      userId: ALICE_UID,
      providerId: "prov_expired_self",
      status: "ACCEPTEE",
      isOnlineConfirmed: true,
      createdAt: oldPublishedAt,
      updatedAt: oldPublishedAt,
    });
    await db.collection("boutique_listings").doc("boutique_expired_1").set({
      ownerUid: ALICE_UID,
      ownerName: "Alice Koné",
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      category: "LOCATION",
      title: "Location véhicule",
      description: "Véhicule disponible à la journée.",
      priceText: "80 000 FCFA",
      propertyType: "",
      transactionType: "",
      location: "",
      contactPhone: "0701020304",
      showWhatsapp: false,
      totalFee: 150,
      photoDataList: ["img_sample_123"],
      publishedAt: oldPublishedAt,
      expiresAt: expiredAt,
      createdAt: oldPublishedAt,
      updatedAt: oldPublishedAt,
    });
  });

  // 1. Visitor cannot initiate a new conversation on an expired provider or boutique listing
  await assertFails(
    bobDb.collection("conversations").doc("conv_expired_prov").set({
      participantUids: [BOB_UID, ALICE_UID],
      visitorUid: BOB_UID,
      workerUid: ALICE_UID,
      visitorName: "Bob Yao",
      workerName: "Mimi Traoré",
      providerId: "prov_expired_self",
      providerService: "Cuisine",
      lastMessageText: "Bonjour",
      lastSenderUid: BOB_UID,
      lastSenderName: "Bob Yao",
      unreadByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("conversations").doc("conv_expired_boutique").set({
      participantUids: [BOB_UID, ALICE_UID],
      visitorUid: BOB_UID,
      workerUid: ALICE_UID,
      visitorName: "Bob Yao",
      workerName: "Alice Koné",
      providerId: "boutique_expired_1",
      providerService: "Location véhicule",
      lastMessageText: "Intéressé",
      lastSenderUid: BOB_UID,
      lastSenderName: "Bob Yao",
      unreadByUid: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  // 2. Owner can reactivate expired boutique listing into pending_validation, then Admin approves with fresh +1 month expiresAt
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("boutique_expired_1").update({
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      publishedAt: null,
      expiresAt: null,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    adminDb.collection("boutique_listings").doc("boutique_expired_1").update({
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      publishedAt: now,
      expiresAt: futureExpiresAt,
      updatedAt: pastDate(100),
    })
  );

  // 3. Owner can permanently retire an expired SELF provider + its worker_self_registrations lock
  await assertSucceeds(aliceDb.collection("providers").doc("prov_expired_self").delete());
  await assertSucceeds(aliceDb.collection("worker_self_registrations").doc(ALICE_UID).delete());
});

test("Scoped delete rules: participants delete conversations, users/Admin delete Assistant USER+ADMIN messages & threads, and owners delete payments/tx logs without touching accounts or wallet balance", async () => {
  const t0 = pastDate(3000);
  const t1 = pastDate(2000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID, { email: "charlie@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const convId = "conv_del_test";
  const partnerId = "partner_del_owner";
  const payId = "pay_del_owner";
  const txId = "tx_del_owner";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set({
      uid: ALICE_UID,
      nom: "Alice Koné",
      ville: "Abidjan",
      whatsapp: "0701020304",
      email: "alice@example.com",
      createdAt: t0,
      updatedAt: t0,
    });
    await db.collection("conversations").doc(convId).set({
      participantUids: [ALICE_UID, BOB_UID],
      visitorUid: BOB_UID,
      workerUid: ALICE_UID,
      visitorName: "Bob Yao",
      workerName: "Alice Koné",
      providerId: "prov_1",
      providerService: "Plomberie",
      lastMessageText: "Bonjour",
      lastSenderUid: BOB_UID,
      lastSenderName: "Bob Yao",
      unreadByUid: ALICE_UID,
      hiddenByUids: [],
      createdAt: t0,
      updatedAt: t1,
    });
    await db.collection("conversations").doc(convId).collection("messages").doc("cmsg_1").set({
      senderUid: BOB_UID,
      senderName: "Bob Yao",
      text: "Bonjour",
      createdAt: t0,
    });
    await db.collection("assistant_threads").doc(ALICE_UID).set({
      userId: ALICE_UID,
      userName: "Alice Koné",
      userVille: "Abidjan",
      userWhatsapp: "0701020304",
      userEmail: "alice@example.com",
      lastMessageText: "Réponse admin",
      lastMessageKind: "MESSAGE",
      lastMessageTitle: "",
      lastSenderUid: "admin_uid_1",
      lastSenderRole: "ADMIN",
      lastSenderName: "Administration RELATION MG",
      unreadCountForUser: 1,
      unreadCountForAdmin: 0,
      createdAt: t0,
      updatedAt: t1,
    });
    await db.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("amsg_u1").set({
      messageId: "amsg_u1",
      threadUserId: ALICE_UID,
      senderUid: ALICE_UID,
      senderRole: "USER",
      senderName: "Alice Koné",
      messageKind: "MESSAGE",
      title: "",
      body: "Question de Alice",
      createdAt: t0,
    });
    await db.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("amsg_a1").set({
      messageId: "amsg_a1",
      threadUserId: ALICE_UID,
      senderUid: "admin_uid_1",
      senderRole: "ADMIN",
      senderName: "Administration RELATION MG",
      messageKind: "MESSAGE",
      title: "",
      body: "Réponse admin",
      createdAt: t1,
    });
    await db.collection("partner_wallets").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Alice Services",
      balanceCfa: 300,
      totalEarnedCfa: 300,
      creditedPublicationsCount: 2,
      createdAt: t0,
      updatedAt: t1,
    });
    await db.collection("partnership_payments").doc(payId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Alice Services",
      type: "PUBLICATION_ESPACE",
      publicationId: "pub_1",
      amountCfa: 150,
      status: "CONFIRME",
      waveReference: "WV999",
      confirmedBy: "admin_uid_1",
      createdAt: t0,
      updatedAt: t1,
    });
    await db.collection("partner_wallet_transactions").doc(txId).set({
      partnerId,
      partnerOwnerUid: ALICE_UID,
      amountCfa: 150,
      sourceType: "BOUTIQUE",
      sourcePublicationId: "bout_1",
      sourceTitle: "Offre 1",
      creditedByUid: "admin_uid_1",
      createdAt: t0,
    });
  });

  // 1. Conversation: outsider Charlie fails; participant Bob can delete message + conversation
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("cmsg_1").delete());
  await assertFails(charlieDb.collection("conversations").doc(convId).delete());
  await assertSucceeds(bobDb.collection("conversations").doc(convId).collection("messages").doc("cmsg_1").delete());
  await assertSucceeds(bobDb.collection("conversations").doc(convId).delete());

  // 2. Assistant FILANT225: outsider Bob fails; Alice deletes ADMIN message + resyncs thread to remaining USER message, then deletes entire thread
  const aliceThreadRef = aliceDb.collection("assistant_threads").doc(ALICE_UID);
  const bobViewAliceThreadRef = bobDb.collection("assistant_threads").doc(ALICE_UID);
  await assertFails(bobViewAliceThreadRef.collection("messages").doc("amsg_a1").delete());
  await assertFails(bobViewAliceThreadRef.delete());

  await assertSucceeds(aliceThreadRef.collection("messages").doc("amsg_a1").delete());
  await assertSucceeds(
    aliceThreadRef.update({
      lastMessageText: "Question de Alice",
      lastMessageKind: "MESSAGE",
      lastMessageTitle: "",
      lastSenderUid: ALICE_UID,
      lastSenderRole: "USER",
      lastSenderName: "Alice Koné",
      unreadCountForUser: 0,
      unreadCountForAdmin: 0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(aliceThreadRef.collection("messages").doc("amsg_u1").delete());
  await assertSucceeds(aliceThreadRef.delete());

  // Admin can also delete a user's assistant messages/thread cleanly without deleting the user account
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    adminDb.collection("assistant_threads").doc(BOB_UID).collection("messages").doc("nonexistent").delete()
  );

  // 3. Payments & wallet transactions: outsider Bob fails; owner Alice deletes own payment & tx log while wallet balance stays 300
  await assertFails(bobDb.collection("partnership_payments").doc(payId).delete());
  await assertFails(bobDb.collection("partner_wallet_transactions").doc(txId).delete());
  await assertSucceeds(aliceDb.collection("partnership_payments").doc(payId).delete());
  await assertSucceeds(aliceDb.collection("partner_wallet_transactions").doc(txId).delete());
  const walletAfter = await assertSucceeds(aliceDb.collection("partner_wallets").doc(partnerId).get());
  assert.equal(walletAfter.data().balanceCfa, 300);
});

test("User profile validates cguVersion and cguAcceptedAt persistence on create and update", async () => {
  const createdTime = pastDate(2000);
  const cguTime = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com" }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Negative cguVersion rejected on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Alice Koné",
      ville: "Abidjan",
      whatsapp: "0701020304",
      cguVersion: -1,
      cguAcceptedAt: cguTime,
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // Invalid cguAcceptedAt type rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Alice Koné",
      ville: "Abidjan",
      whatsapp: "0701020304",
      cguVersion: 1,
      cguAcceptedAt: "invalid-date-string",
      createdAt: createdTime,
      updatedAt: createdTime,
    })
  );

  // Valid create with bound email + CGU version 1 succeeds
  const crypto = require("node:crypto");
  const aliceEmail = "alice@example.com";
  const aliceEmailHash = crypto.createHash("sha256").update(aliceEmail).digest("hex");
  const phoneNorm = "0701020304";
  const bindBatch = aliceDb.batch();
  bindBatch.set(aliceDb.collection("phone_bindings").doc(phoneNorm), {
    phoneNormalized: phoneNorm,
    ownerUid: ALICE_UID,
    emailHash: aliceEmailHash,
    createdAt: createdTime,
  });
  bindBatch.set(aliceDb.collection("email_bindings").doc(aliceEmailHash), {
    emailHash: aliceEmailHash,
    ownerUid: ALICE_UID,
    createdAt: createdTime,
  });
  bindBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    nom: "Alice Koné",
    ville: "Abidjan",
    whatsapp: phoneNorm,
    email: aliceEmail,
    phoneNormalized: phoneNorm,
    isAccountBound: true,
    cguVersion: 1,
    cguAcceptedAt: cguTime,
    createdAt: createdTime,
    updatedAt: createdTime,
  });
  await assertSucceeds(bindBatch.commit());

  // Owner can update CGU version when policy bumps (even while account is bound)
  const updateTime = pastDate(300);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cguVersion: 2,
      cguAcceptedAt: updateTime,
      updatedAt: updateTime,
    })
  );

  // Negative update rejected & cross-user update rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      cguVersion: -5,
      updatedAt: updateTime,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      cguVersion: 3,
      cguAcceptedAt: updateTime,
      updatedAt: updateTime,
    })
  );
});

test("Permanent conversation delete: participant lists and deletes all sent & received messages without resurrection, non-participant blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastDate(500);
  const convId = "prov_del_test__" + BOB_UID;

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("providers").doc("prov_del_test").set(makeProviderPayload(ALICE_UID, true, "public"));
    await db.collection("conversations").doc(convId).set({
      providerId: "prov_del_test",
      providerService: "Plomberie",
      participantUids: [BOB_UID, ALICE_UID],
      visitorUid: BOB_UID,
      workerUid: ALICE_UID,
      visitorName: "Bob",
      workerName: "Alice",
      lastMessageText: "Message final",
      lastSenderUid: ALICE_UID,
      lastSenderName: "Alice",
      unreadByUid: BOB_UID,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("conversations").doc(convId).collection("messages").doc("msg_bob_1").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      text: "Bonjour Alice",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: now,
    });
    await db.collection("conversations").doc(convId).collection("messages").doc("msg_alice_2").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      text: "Bonjour Bob",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: pastDate(450),
    });
  });

  // Charlie cannot list or delete messages in Bob/Alice conversation
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").get());
  await assertFails(charlieDb.collection("conversations").doc(convId).collection("messages").doc("msg_bob_1").delete());

  // Bob can query subcollection messages directly (even without whereArrayContains), delete all messages, then delete parent doc
  const bobMsgSnap = await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").get()
  );
  assert.equal(bobMsgSnap.size, 2);
  const delBatch = bobDb.batch();
  for (const d of bobMsgSnap.docs) {
    delBatch.delete(d.ref);
  }
  await assertSucceeds(delBatch.commit());
  await assertSucceeds(bobDb.collection("conversations").doc(convId).delete());

  // Verify messages & parent are completely gone so new conversation with same ID has zero old messages
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const convAfter = await db.collection("conversations").doc(convId).get();
    const msgsAfter = await db.collection("conversations").doc(convId).collection("messages").get();
    assert.equal(convAfter.exists, false);
    assert.equal(msgsAfter.size, 0);
  });

  // Recreate conversation and verify only new message exists (zero resurrected old messages)
  const later = pastDate(200);
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).set({
      providerId: "prov_del_test",
      providerService: "Plomberie",
      participantUids: [BOB_UID, ALICE_UID],
      visitorUid: BOB_UID,
      workerUid: ALICE_UID,
      visitorName: "Bob",
      workerName: "Alice",
      lastMessageText: "Nouveau depart",
      lastSenderUid: BOB_UID,
      lastSenderName: "Bob",
      unreadByUid: ALICE_UID,
      createdAt: later,
      updatedAt: later,
    })
  );
  await assertSucceeds(
    bobDb.collection("conversations").doc(convId).collection("messages").doc("msg_fresh").set({
      senderUid: BOB_UID,
      senderName: "Bob",
      text: "Nouveau depart",
      participantUids: [BOB_UID, ALICE_UID],
      createdAt: later,
    })
  );
  const freshSnap = await assertSucceeds(
    aliceDb.collection("conversations").doc(convId).collection("messages").get()
  );
  assert.equal(freshSnap.size, 1);
  assert.equal(freshSnap.docs[0].id, "msg_fresh");
});

test("Admin identity verification workflow: user submits pending, Admin refuses with motif, user resubmits, Admin validates to VALIDÉ", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_id_reviewer", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();
  const t0 = pastDate(600);
  const t1 = pastDate(500);
  const t2 = pastDate(400);
  const t3 = pastDate(300);
  const t4 = pastDate(200);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nom: "Alice Kouassi",
      ville: "Abidjan",
      whatsapp: "0701020304",
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // User cannot self-verify
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      idDocTypes: ["CNI"],
      idRectoBase64: "recto_1",
      idVersoBase64: "verso_1",
      idTermsAccepted: true,
      idVerified: true,
      idStatus: "VALIDÉ",
      updatedAt: t1,
    })
  );

  // User submits pending verification
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      idDocTypes: ["CNI"],
      idRectoBase64: "recto_1",
      idVersoBase64: "verso_1",
      idTermsAccepted: true,
      idVerified: false,
      idStatus: "EN ATTENTE DE VALIDATION",
      idRejectionReason: "",
      idReviewedBy: "",
      idReviewedAt: null,
      updatedAt: t1,
    })
  );

  // Non-admin cannot list users submissions
  await assertFails(bobDb.collection("users").where("idTermsAccepted", "==", true).get());

  // Admin can query ID submissions
  const adminListSnap = await assertSucceeds(
    adminDb.collection("users").where("idTermsAccepted", "==", true).get()
  );
  assert.equal(adminListSnap.size, 1);

  // Admin refusal requires motif >= 2 chars
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      idVerified: false,
      idStatus: "REFUSÉ",
      idRejectionReason: "",
      idReviewedBy: "admin_id_reviewer",
      idReviewedAt: t2,
      updatedAt: t2,
    })
  );

  // Admin refuses with motif
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      idVerified: false,
      idStatus: "REFUSÉ",
      idRejectionReason: "Photo verso floue",
      idReviewedBy: "admin_id_reviewer",
      idReviewedAt: t2,
      updatedAt: t2,
    })
  );

  // Alice sees refusal and resubmits new photos -> status goes back to EN ATTENTE DE VALIDATION
  const aliceAfterRefusal = await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  assert.equal(aliceAfterRefusal.data().idStatus, "REFUSÉ");
  assert.equal(aliceAfterRefusal.data().idRejectionReason, "Photo verso floue");

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      idDocTypes: ["Permis"],
      idRectoBase64: "recto_2_clear",
      idVersoBase64: "verso_2_clear",
      idTermsAccepted: true,
      idVerified: false,
      idStatus: "EN ATTENTE DE VALIDATION",
      idRejectionReason: "",
      idReviewedBy: "",
      idReviewedAt: null,
      updatedAt: t3,
    })
  );

  // Admin validates -> status becomes VALIDÉ and idVerified becomes true
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      idVerified: true,
      idStatus: "VALIDÉ",
      idRejectionReason: "",
      idReviewedBy: "admin_id_reviewer",
      idReviewedAt: t4,
      updatedAt: t4,
    })
  );

  const aliceAfterValidate = await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  assert.equal(aliceAfterValidate.data().idVerified, true);
  assert.equal(aliceAfterValidate.data().idStatus, "VALIDÉ");

  // Once VALIDÉ, owner cannot overwrite/tamper with identity fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      idDocTypes: ["CNI"],
      idRectoBase64: "tamper",
      idVersoBase64: "tamper",
      idTermsAccepted: true,
      idVerified: false,
      idStatus: "EN ATTENTE DE VALIDATION",
      idRejectionReason: "",
      idReviewedBy: "",
      idReviewedAt: null,
      updatedAt: pastDate(100),
    })
  );
});

test("Publication owners can update only allowed descriptions on active public documents while main fields remain protected", async () => {
  const t1 = pastDate(10000);
  const t2 = pastDate(1000);
  const futureExp = new Date(Date.now() + 20 * 24 * 60 * 60 * 1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminSeedDb = ctx.firestore();
    await adminSeedDb.collection("providers").doc("prov_desc_1").set({
      ...makeProviderPayload(ALICE_UID, true, "public"),
      targetType: "RELATIVE",
      contactPhone: "0701020304",
      showWhatsapp: true,
      totalFee: 480,
      publishedAt: t1,
      expiresAt: futureExp,
    });
    await adminSeedDb.collection("boutique_listings").doc("bout_desc_1").set({
      ownerUid: ALICE_UID,
      ownerName: "Alice Koné",
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      category: "HOTEL",
      title: "Hôtel Étoile",
      description: "Ancienne description hôtel.",
      priceText: "35000 F CFA",
      propertyType: "",
      transactionType: "",
      location: "Abidjan Cocody",
      hasPassage: false,
      passagePrice: "",
      hasJournee: false,
      journeePrice: "",
      servicesInfo: "Wi-Fi et petit-déjeuner",
      contactPhone: "0701020304",
      showWhatsapp: true,
      totalFee: 340,
      photoDataList: ["base64_photo_sample_123456"],
      publishedAt: t1,
      expiresAt: futureExp,
      createdAt: t1,
      updatedAt: t1,
    });
    await adminSeedDb.collection("professional_studies").doc("study_desc_1").set({
      ownerUid: ALICE_UID,
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      fullName: "Alice Koné",
      city: "Abidjan",
      phoneWhatsapp: "0701020304",
      showWhatsapp: false,
      studyField: "Génie Logiciel",
      institution: "INP-HB",
      educationLevel: "Master 2",
      specialty: "Android Kotlin",
      skills: "Kotlin, Compose",
      experiences: "2 ans dev mobile",
      description: "Profil initial",
      photoBase64: "base64_portrait_sample_123456",
      cvFileName: "cv.pdf",
      cvMimeType: "application/pdf",
      cvDataBase64: "JVBERi0xLjQK_sample_pdf_bytes",
      feeCfa: 290,
      publishedAt: t1,
      expiresAt: futureExp,
      createdAt: t1,
      updatedAt: t1,
    });
    await adminSeedDb.collection("partner_publications").doc("ppub_desc_1").set({
      partnerId: "part_desc_1",
      ownerUid: ALICE_UID,
      companyName: "Maison Horizon",
      activityType: "ENTREPRISE",
      categoryTag: "Offre",
      title: "Collection Été",
      description: "Description initiale partenaire",
      hasPrice: true,
      priceText: "15000 F CFA",
      city: "Abidjan",
      contactPhone: "0701020304",
      showWhatsapp: false,
      photoDataList: ["base64_partner_photo_123456"],
      extraDetails: {},
      visibility: "public",
      moderationStatus: "ACCEPTEE",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "admin_uid_1",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: "pay_desc_1",
      paymentStatus: "CONFIRME",
      publishedAt: t1,
      expiresAt: futureExp,
      createdAt: t1,
      updatedAt: t1,
    });
    await adminSeedDb.collection("partner_public").doc("part_desc_1").set({
      partnerId: "part_desc_1",
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      activityLabel: "Boutique",
      companyName: "Maison Horizon",
      city: "Abidjan",
      publicDescription: "Présentation initiale",
      offeredServices: "Livraison Abidjan",
      offeredProducts: "Accessoires",
      publicPhone: "0701020304",
      publicGmail: "",
      allowPublicGmail: false,
      website: "",
      otherContacts: "",
      logoBase64: "base64_logo_sample_123456",
      publicExtraFields: {},
      publicActive: true,
      spaceEnabled: true,
      createdAt: t1,
      updatedAt: t1,
    });
  });

  // Owner updates allowed description fields across all collections
  await assertSucceeds(
    aliceDb.collection("providers").doc("prov_desc_1").update({
      presentation: "Nouvelle présentation détaillée.",
      opportunite: "Disponible 7j/7 pour devis.",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    aliceDb.collection("boutique_listings").doc("bout_desc_1").update({
      description: "Nouvelle description de l'hôtel.",
      servicesInfo: "Wi-Fi fibre, piscine et navette.",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    aliceDb.collection("professional_studies").doc("study_desc_1").update({
      description: "Présentation professionnelle mise à jour.",
      experiences: "3 ans de développement mobile.",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    aliceDb.collection("partner_publications").doc("ppub_desc_1").update({
      description: "Description offre partenaire mise à jour.",
      updatedAt: t2,
    })
  );
  await assertSucceeds(
    aliceDb.collection("partner_public").doc("part_desc_1").update({
      publicDescription: "Présentation partenaire enrichie.",
      offeredServices: "Livraison express et conseil.",
      offeredProducts: "Prêt-à-porter et accessoires.",
      updatedAt: t2,
    })
  );

  // Main protected fields cannot be altered via owner description update on active public items
  await assertFails(
    aliceDb.collection("boutique_listings").doc("bout_desc_1").update({
      title: "Titre piraté",
      description: "Desc ok",
      servicesInfo: "Wi-Fi",
      updatedAt: t2,
    })
  );
  await assertFails(
    aliceDb.collection("boutique_listings").doc("bout_desc_1").update({
      priceText: "1 F CFA",
      description: "Desc ok",
      servicesInfo: "Wi-Fi",
      updatedAt: t2,
    })
  );
  await assertFails(
    aliceDb.collection("professional_studies").doc("study_desc_1").update({
      fullName: "Autre Nom",
      description: "Desc ok",
      experiences: "Exp ok",
      updatedAt: t2,
    })
  );
  await assertFails(
    aliceDb.collection("providers").doc("prov_desc_1").update({
      showWhatsapp: false,
      presentation: "Desc ok",
      opportunite: "Opp",
      updatedAt: t2,
    })
  );
  await assertFails(
    aliceDb.collection("partner_publications").doc("ppub_desc_1").update({
      title: "Titre modifié non autorisé",
      description: "Desc ok",
      updatedAt: t2,
    })
  );

  // Non-owner cannot update descriptions
  await assertFails(
    bobDb.collection("boutique_listings").doc("bout_desc_1").update({
      description: "Modification non autorisée",
      servicesInfo: "Wi-Fi",
      updatedAt: t2,
    })
  );
  await assertFails(
    bobDb.collection("professional_studies").doc("study_desc_1").update({
      description: "Modification non autorisée",
      experiences: "Exp",
      updatedAt: t2,
    })
  );
  await assertFails(
    bobDb.collection("partner_publications").doc("ppub_desc_1").update({
      description: "Modification non autorisée",
      updatedAt: t2,
    })
  );
});

test("Boost requests & videos: Wave/Wallet atomic submission, duration tariff checks, admin EN_COURS/TERMINE + Assistant tracking, and scoped isolation/delete", async () => {
  const t0 = pastDate(5000);
  const t1 = pastDate(3000);
  const t2 = pastDate(2000);
  const t3 = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const partnerId = "partner_boost_wallet";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("partner_wallets").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Alice Pro",
      balanceCfa: 2000,
      totalEarnedCfa: 2000,
      creditedPublicationsCount: 5,
      createdAt: t0,
      updatedAt: t0,
    });
  });

  function makeWaveBoostPayload(boostId, overrides = {}) {
    return {
      boostId,
      userId: ALICE_UID,
      userName: "Alice Koné",
      userAccountPhone: "0701020304",
      publicationId: "bout_1",
      publicationType: "BOUTIQUE",
      publicationTitle: "Hôtel Lagune",
      publicationCategory: "Hôtel",
      publicationDescription: "Chambres climatisées à Marcory.",
      publicationPriceText: "40 000 F CFA",
      publicationLocation: "Abidjan Marcory",
      publicationDetails: ["Type : Hôtel"],
      mainImageBase64: "img_base64_sample_1234",
      platform: "FACEBOOK",
      durationKey: "1_SEMAINE",
      durationLabel: "1 semaine",
      priceCfa: 450,
      contactPhone: "0701020304",
      contactSource: "MY_NUMBER",
      websiteUrl: "https://hotellagune.ci",
      hasVideo: true,
      videoFileName: "promo.mp4",
      videoMimeType: "video/mp4",
      videoSizeBytes: 12000,
      paymentMethod: "WAVE",
      paymentStatus: "EN_ATTENTE_WAVE",
      waveReference: "",
      status: "EN_ATTENTE_ADMIN",
      boostedPublicationUrl: "",
      adminNote: "",
      createdAt: t1,
      updatedAt: t1,
      ...overrides,
    };
  }

  // 1. Alice atomically submits a Wave boost + video + Assistant recap message
  const boostWaveId = "boost_wave_1";
  const waveBatch = aliceDb.batch();
  waveBatch.set(aliceDb.collection("boost_requests").doc(boostWaveId), makeWaveBoostPayload(boostWaveId));
  waveBatch.set(aliceDb.collection("boost_videos").doc(boostWaveId), {
    boostId: boostWaveId,
    ownerUid: ALICE_UID,
    fileName: "promo.mp4",
    mimeType: "video/mp4",
    sizeBytes: 12000,
    videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
    createdAt: t1,
  });
  waveBatch.set(aliceDb.collection("assistant_threads").doc(ALICE_UID), {
    userId: ALICE_UID,
    userName: "Alice Koné",
    userVille: "Abidjan",
    userWhatsapp: "0701020304",
    userEmail: "alice@example.com",
    lastMessageText: "Demande de boostage envoyée (Facebook)",
    lastMessageKind: "MESSAGE",
    lastMessageTitle: "Demande de boostage · Facebook",
    lastSenderUid: ALICE_UID,
    lastSenderRole: "USER",
    lastSenderName: "Alice Koné",
    unreadCountForUser: 0,
    unreadCountForAdmin: 1,
    createdAt: t1,
    updatedAt: t1,
  });
  waveBatch.set(aliceDb.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("msg_boost_init"), {
    messageId: "msg_boost_init",
    threadUserId: ALICE_UID,
    senderUid: ALICE_UID,
    senderRole: "USER",
    senderName: "Alice Koné",
    messageKind: "MESSAGE",
    title: "Demande de boostage · Facebook",
    body: "Demande de boostage envoyée (Facebook)",
    boostRequestId: boostWaveId,
    boostStatus: "EN_ATTENTE_ADMIN",
    boostPlatform: "FACEBOOK",
    boostedPublicationUrl: "",
    createdAt: t1,
  });
  await assertSucceeds(waveBatch.commit());

  // 2. Reject invalid duration/price tariff tampering, bad website URL, or orphaned video
  await assertFails(
    aliceDb.collection("boost_requests").doc("boost_bad_price").set(
      makeWaveBoostPayload("boost_bad_price", {
        hasVideo: false,
        videoFileName: "",
        videoMimeType: "",
        videoSizeBytes: 0,
        durationKey: "1_AN",
        durationLabel: "1 an",
        priceCfa: 1600,
      })
    )
  );
  await assertFails(
    aliceDb.collection("boost_requests").doc("boost_bad_url").set(
      makeWaveBoostPayload("boost_bad_url", {
        hasVideo: false,
        videoFileName: "",
        videoMimeType: "",
        videoSizeBytes: 0,
        websiteUrl: "javascript:alert(1)",
      })
    )
  );
  await assertFails(
    aliceDb.collection("boost_videos").doc("orphan_vid").set({
      boostId: "orphan_vid",
      ownerUid: ALICE_UID,
      fileName: "promo.mp4",
      mimeType: "video/mp4",
      sizeBytes: 12000,
      videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      createdAt: t1,
    })
  );

  // 3. Alice atomically submits a Wallet-paid boost (WHATSAPP, 1_MOIS = 1500 F CFA max)
  const boostWalletId = "boost_wallet_1";
  const txId = "paydebit_tx_boost_1";
  const walletBatch = aliceDb.batch();
  walletBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 500,
    updatedAt: t2,
  });
  walletBatch.set(aliceDb.collection("partner_wallet_transactions").doc(txId), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 1500,
    sourceType: "PUBLICATION_BOOST",
    sourcePublicationId: boostWalletId,
    sourceTitle: "Hôtel Lagune",
    creditedByUid: ALICE_UID,
    createdAt: t2,
  });
  walletBatch.set(
    aliceDb.collection("boost_requests").doc(boostWalletId),
    makeWaveBoostPayload(boostWalletId, {
      platform: "WHATSAPP",
      durationKey: "1_MOIS",
      durationLabel: "1 mois",
      priceCfa: 1500,
      contactPhone: "+2250102030405",
      contactSource: "OTHER_NUMBER",
      websiteUrl: "",
      hasVideo: false,
      videoFileName: "",
      videoMimeType: "",
      videoSizeBytes: 0,
      paymentMethod: "WALLET",
      paymentStatus: "CONFIRME",
      waveReference: txId,
      createdAt: t2,
      updatedAt: t2,
    })
  );
  await assertSucceeds(walletBatch.commit());

  // 4. Scoped read isolation: Alice can query own boost requests & fetch own video; Bob cannot
  const aliceBoosts = await assertSucceeds(
    aliceDb.collection("boost_requests").where("userId", "==", ALICE_UID).get()
  );
  assert.equal(aliceBoosts.size, 2);
  await assertSucceeds(aliceDb.collection("boost_videos").doc(boostWaveId).get());

  await assertFails(bobDb.collection("boost_requests").doc(boostWaveId).get());
  await assertFails(bobDb.collection("boost_requests").get());
  await assertFails(bobDb.collection("boost_videos").doc(boostWaveId).get());
  await assertFails(bobDb.collection("boost_videos").get());

  // 5. Non-admin cannot mark EN_COURS or TERMINE; Admin can mark EN_COURS & TERMINE with valid URL + Assistant updates
  await assertFails(
    aliceDb.collection("boost_requests").doc(boostWaveId).update({
      status: "EN_COURS",
      paymentStatus: "CONFIRME",
      inProgressAt: t2,
      updatedAt: t2,
    })
  );

  const inProgressBatch = adminDb.batch();
  inProgressBatch.update(adminDb.collection("boost_requests").doc(boostWaveId), {
    status: "EN_COURS",
    paymentStatus: "CONFIRME",
    inProgressAt: t2,
    updatedAt: t2,
  });
  inProgressBatch.set(adminDb.collection("assistant_threads").doc(ALICE_UID), {
    userId: ALICE_UID,
    userName: "Alice Koné",
    userVille: "Abidjan",
    userWhatsapp: "0701020304",
    userEmail: "alice@example.com",
    lastMessageText: "Votre boostage est maintenant en cours.",
    lastMessageKind: "ANNONCE_IMPORTANTE",
    lastMessageTitle: "BOOSTAGE EN COURS",
    lastSenderUid: "admin_uid_1",
    lastSenderRole: "ADMIN",
    lastSenderName: "Administration RELATION MG",
    unreadCountForUser: 1,
    unreadCountForAdmin: 0,
    createdAt: t1,
    updatedAt: t2,
  });
  inProgressBatch.set(adminDb.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("msg_boost_progress"), {
    messageId: "msg_boost_progress",
    threadUserId: ALICE_UID,
    senderUid: "admin_uid_1",
    senderRole: "ADMIN",
    senderName: "Administration RELATION MG",
    messageKind: "ANNONCE_IMPORTANTE",
    title: "BOOSTAGE EN COURS",
    body: "Votre boostage est maintenant en cours.",
    boostRequestId: boostWaveId,
    boostStatus: "EN_COURS",
    boostPlatform: "FACEBOOK",
    boostedPublicationUrl: "",
    createdAt: t2,
  });
  await assertSucceeds(inProgressBatch.commit());

  // Admin completion requires valid http(s) URL
  await assertFails(
    adminDb.collection("boost_requests").doc(boostWaveId).update({
      status: "TERMINE",
      paymentStatus: "CONFIRME",
      boostedPublicationUrl: "not-a-url",
      completedAt: t3,
      updatedAt: t3,
    })
  );

  const completeBatch = adminDb.batch();
  completeBatch.update(adminDb.collection("boost_requests").doc(boostWaveId), {
    status: "TERMINE",
    paymentStatus: "CONFIRME",
    boostedPublicationUrl: "https://facebook.com/ads/boost_wave_1",
    completedAt: t3,
    updatedAt: t3,
  });
  completeBatch.set(adminDb.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("msg_boost_done"), {
    messageId: "msg_boost_done",
    threadUserId: ALICE_UID,
    senderUid: "admin_uid_1",
    senderRole: "ADMIN",
    senderName: "Administration RELATION MG",
    messageKind: "ANNONCE_IMPORTANTE",
    title: "BOOSTAGE TERMINÉ",
    body: "Votre publication a été boostée sur Facebook.",
    boostRequestId: boostWaveId,
    boostStatus: "TERMINE",
    boostPlatform: "FACEBOOK",
    boostedPublicationUrl: "https://facebook.com/ads/boost_wave_1",
    createdAt: t3,
  });
  await assertSucceeds(completeBatch.commit());

  // 6. Admin can read attached video and delete request/video; Bob cannot delete Alice's request
  await assertSucceeds(adminDb.collection("boost_videos").doc(boostWaveId).get());
  await assertFails(bobDb.collection("boost_requests").doc(boostWaveId).delete());
  await assertSucceeds(adminDb.collection("boost_requests").doc(boostWaveId).delete());
  await assertSucceeds(adminDb.collection("boost_videos").doc(boostWaveId).delete());
  await assertSucceeds(aliceDb.collection("boost_requests").doc(boostWalletId).delete());
});

test("Refused payment management: Admin rejects partnership/boost payment with reason + Assistant dossier, owner retries or edits & resubmits", async () => {
  const t0 = pastDate(5000);
  const t1 = pastDate(4000);
  const t2 = pastDate(3000);
  const t3 = pastDate(2000);
  const t4 = pastDate(1000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_2", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const partnerId = "partner_refused_pay_1";
  const paymentId = "pay_refused_onboard_1";
  const pubId = "ppub_refused_pay_1";
  const pubPayId = "ppay_refused_pub_1";
  const boostId = "boost_refused_1";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const raw = ctx.firestore();
    await raw.collection("partnership_requests").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Maison Akre",
      managerName: "Alice Koné",
      city: "Abidjan",
      phone: "+2250701020304",
      spaceRequested: true,
      activationFeeCfa: 1290,
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("partner_spaces").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      activityType: "ENTREPRISE",
      companyName: "Maison Akre",
      spaceEnabled: false,
      activationFeeCfa: 1290,
      activationPaymentStatus: "EN_ATTENTE_WAVE",
      activationPaymentId: paymentId,
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("partnership_payments").doc(paymentId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Maison Akre",
      type: "ACTIVATION_ESPACE",
      publicationId: "",
      amountCfa: 1290,
      status: "EN_ATTENTE_WAVE",
      waveReference: "",
      confirmedBy: "",
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("partner_wallets").doc(partnerId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Maison Akre",
      balanceCfa: 3000,
      totalEarnedCfa: 3000,
      creditedPublicationsCount: 10,
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("partner_publications").doc(pubId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Maison Akre",
      activityType: "ENTREPRISE",
      categoryTag: "Services",
      title: "Offre Speciale",
      description: "Service de qualité à Abidjan",
      hasPrice: true,
      priceText: "5 000 F CFA",
      city: "Abidjan",
      contactPhone: "+2250701020304",
      photoDataList: ["img_base64_stub"],
      extraDetails: {},
      visibility: "pending_validation",
      moderationStatus: "EN_ATTENTE_VALIDATION",
      rejectionReason: "",
      rejectionMessage: "",
      validatedBy: "",
      hiddenByAdmin: false,
      feeCfa: 150,
      paymentId: pubPayId,
      paymentStatus: "CONFIRME",
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("partnership_payments").doc(pubPayId).set({
      partnerId,
      ownerUid: ALICE_UID,
      companyName: "Maison Akre",
      type: "PUBLICATION_PARTENAIRE",
      publicationId: pubId,
      amountCfa: 150,
      status: "CONFIRME",
      waveReference: "WV998877",
      confirmedBy: ALICE_UID,
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("boost_requests").doc(boostId).set({
      boostId,
      userId: ALICE_UID,
      userName: "Alice Koné",
      userAccountPhone: "0701020304",
      publicationId: "bout_1",
      publicationType: "BOUTIQUE",
      publicationTitle: "Appartement Cocody",
      publicationCategory: "Immobilier",
      publicationDescription: "Bel appartement meublé",
      publicationPriceText: "50 000 F CFA",
      publicationLocation: "Cocody",
      publicationDetails: ["Type : Appartement"],
      mainImageBase64: "img_base64_stub",
      platform: "INSTAGRAM",
      durationKey: "3_JOURS",
      durationLabel: "3 jours",
      priceCfa: 200,
      contactPhone: "0701020304",
      contactSource: "MY_NUMBER",
      websiteUrl: "https://maisonakre.ci",
      hasVideo: true,
      videoFileName: "clip.mp4",
      videoMimeType: "video/mp4",
      videoSizeBytes: 15000,
      paymentMethod: "WAVE",
      paymentStatus: "EN_ATTENTE_WAVE",
      waveReference: "",
      status: "EN_ATTENTE_ADMIN",
      boostedPublicationUrl: "",
      adminNote: "",
      createdAt: t0,
      updatedAt: t0,
    });
    await raw.collection("boost_videos").doc(boostId).set({
      boostId,
      ownerUid: ALICE_UID,
      fileName: "clip.mp4",
      mimeType: "video/mp4",
      sizeBytes: 15000,
      videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
      createdAt: t0,
    });
  });

  // 1. Rejecting a payment requires a >= 2 char reason and Admin privileges
  await assertFails(
    adminDb.collection("partnership_payments").doc(paymentId).update({
      status: "REJETE",
      waveReference: "",
      confirmedBy: "admin_uid_2",
      rejectionReason: "",
      updatedAt: t1,
    })
  );
  await assertFails(
    bobDb.collection("partnership_payments").doc(paymentId).update({
      status: "REJETE",
      waveReference: "",
      confirmedBy: BOB_UID,
      rejectionReason: "Paiement non reçu sur Wave",
      updatedAt: t1,
    })
  );

  // Admin refuses partnership payment with reason + sends Assistant dossier message
  const rejectPartnerPayBatch = adminDb.batch();
  rejectPartnerPayBatch.update(adminDb.collection("partnership_payments").doc(paymentId), {
    status: "REJETE",
    waveReference: "",
    confirmedBy: "admin_uid_2",
    rejectionReason: "Paiement non reçu sur Wave",
    updatedAt: t1,
  });
  rejectPartnerPayBatch.update(adminDb.collection("partner_spaces").doc(partnerId), {
    activationPaymentStatus: "REJETE",
    spaceEnabled: false,
    updatedAt: t1,
  });
  rejectPartnerPayBatch.set(adminDb.collection("assistant_threads").doc(ALICE_UID), {
    userId: ALICE_UID,
    userName: "Alice Koné",
    userVille: "Abidjan",
    userWhatsapp: "0701020304",
    userEmail: "alice@example.com",
    lastMessageText: "Votre paiement a été refusé.",
    lastMessageKind: "ANNONCE_IMPORTANTE",
    lastMessageTitle: "PAIEMENT INVALIDE – VEUILLEZ RÉESSAYER",
    lastSenderUid: "admin_uid_2",
    lastSenderRole: "ADMIN",
    lastSenderName: "Administration RELATION MG",
    unreadCountForUser: 1,
    unreadCountForAdmin: 0,
    createdAt: t1,
    updatedAt: t1,
  });
  rejectPartnerPayBatch.set(
    adminDb.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("msg_refused_partner"),
    {
      messageId: "msg_refused_partner",
      threadUserId: ALICE_UID,
      senderUid: "admin_uid_2",
      senderRole: "ADMIN",
      senderName: "Administration RELATION MG",
      messageKind: "ANNONCE_IMPORTANTE",
      title: "PAIEMENT INVALIDE – VEUILLEZ RÉESSAYER",
      body: "Votre paiement de 1290 F CFA a été refusé.",
      paymentId,
      paymentDossierType: "ACTIVATION_ESPACE",
      paymentPartnerId: partnerId,
      paymentTargetId: partnerId,
      paymentAmountCfa: 1290,
      paymentStatus: "REJETE",
      paymentRejectionReason: "Paiement non reçu sur Wave",
      createdAt: t1,
    }
  );
  await assertSucceeds(rejectPartnerPayBatch.commit());

  // 2. Owner can edit partnership request even while request status is EN_ATTENTE because space activationPaymentStatus is REJETE, and can retry payment REJETE -> CONFIRME
  await assertSucceeds(
    aliceDb.collection("partnership_requests").doc(partnerId).update({
      city: "Yamoussoukro",
      status: "EN_ATTENTE",
      adminNote: "",
      rejectionReason: "",
      rejectionMessage: "",
      updatedAt: t2,
    })
  );
  // Owner retries Wave payment on rejected payment doc
  const retryPartnerWaveBatch = aliceDb.batch();
  retryPartnerWaveBatch.update(aliceDb.collection("partnership_payments").doc(paymentId), {
    status: "CONFIRME",
    waveReference: "WV123456",
    confirmedBy: ALICE_UID,
    rejectionReason: "",
    updatedAt: t2,
  });
  retryPartnerWaveBatch.update(aliceDb.collection("partner_spaces").doc(partnerId), {
    activationPaymentStatus: "CONFIRME",
    activationPaymentId: paymentId,
    updatedAt: t2,
  });
  await assertSucceeds(retryPartnerWaveBatch.commit());

  // Admin activates the partner space once onboarding payment is retried
  await assertSucceeds(
    adminDb.collection("partner_spaces").doc(partnerId).update({
      spaceEnabled: true,
      updatedAt: t2,
    })
  );

  // 3. Admin rejects partner publication payment, owner can edit rejected publication (MODIFIER) & retry payment -> pending_validation
  const rejectPubPayBatch = adminDb.batch();
  rejectPubPayBatch.update(adminDb.collection("partnership_payments").doc(pubPayId), {
    status: "REJETE",
    waveReference: "WV998877",
    confirmedBy: "admin_uid_2",
    rejectionReason: "Référence Wave invalide ou introuvable",
    updatedAt: t2,
  });
  rejectPubPayBatch.update(adminDb.collection("partner_publications").doc(pubId), {
    visibility: "pending_payment",
    moderationStatus: "EN_ATTENTE_PAIEMENT",
    rejectionReason: "Référence Wave invalide ou introuvable",
    rejectionMessage: "Paiement invalide : Référence Wave invalide ou introuvable",
    validatedBy: "",
    paymentStatus: "REJETE",
    updatedAt: t2,
  });
  await assertSucceeds(rejectPubPayBatch.commit());

  // Owner edits publication info (MODIFIER) while payment is REJETE -> resets to EN_ATTENTE_WAVE before new payment
  const editRejectedPubBatch = aliceDb.batch();
  editRejectedPubBatch.update(aliceDb.collection("partnership_payments").doc(pubPayId), {
    status: "EN_ATTENTE_WAVE",
    waveReference: "",
    confirmedBy: "",
    rejectionReason: "",
    updatedAt: t3,
  });
  editRejectedPubBatch.update(aliceDb.collection("partner_publications").doc(pubId), {
    title: "Offre Speciale Corrigee",
    visibility: "pending_payment",
    moderationStatus: "EN_ATTENTE_PAIEMENT",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    paymentStatus: "EN_ATTENTE_WAVE",
    updatedAt: t3,
  });
  await assertSucceeds(editRejectedPubBatch.commit());

  const retryPubWaveBatch = aliceDb.batch();
  retryPubWaveBatch.update(aliceDb.collection("partnership_payments").doc(pubPayId), {
    status: "CONFIRME",
    waveReference: "WV556677",
    confirmedBy: ALICE_UID,
    rejectionReason: "",
    updatedAt: t3,
  });
  retryPubWaveBatch.update(aliceDb.collection("partner_publications").doc(pubId), {
    visibility: "pending_validation",
    moderationStatus: "EN_ATTENTE_VALIDATION",
    rejectionReason: "",
    rejectionMessage: "",
    validatedBy: "",
    paymentStatus: "CONFIRME",
    updatedAt: t3,
  });
  await assertSucceeds(retryPubWaveBatch.commit());

  // 4. Admin rejects boost payment (empty reason fails, valid reason + Assistant dossier succeeds)
  await assertFails(
    adminDb.collection("boost_requests").doc(boostId).update({
      status: "PAIEMENT_REJETE",
      paymentStatus: "REJETE",
      rejectionReason: "",
      updatedAt: t2,
    })
  );
  await assertFails(
    bobDb.collection("boost_requests").doc(boostId).update({
      status: "PAIEMENT_REJETE",
      paymentStatus: "REJETE",
      rejectionReason: "Tentative non admin",
      updatedAt: t2,
    })
  );

  const rejectBoostBatch = adminDb.batch();
  rejectBoostBatch.update(adminDb.collection("boost_requests").doc(boostId), {
    status: "PAIEMENT_REJETE",
    paymentStatus: "REJETE",
    rejectionReason: "Montant envoyé insuffisant ou incorrect",
    updatedAt: t2,
  });
  rejectBoostBatch.set(
    adminDb.collection("assistant_threads").doc(ALICE_UID).collection("messages").doc("msg_refused_boost"),
    {
      messageId: "msg_refused_boost",
      threadUserId: ALICE_UID,
      senderUid: "admin_uid_2",
      senderRole: "ADMIN",
      senderName: "Administration RELATION MG",
      messageKind: "ANNONCE_IMPORTANTE",
      title: "PAIEMENT INVALIDE – VEUILLEZ RÉESSAYER",
      body: "Votre paiement boostage de 200 F CFA a été refusé.",
      boostRequestId: boostId,
      boostStatus: "PAIEMENT_REJETE",
      boostPlatform: "INSTAGRAM",
      boostedPublicationUrl: "",
      paymentId: boostId,
      paymentDossierType: "PUBLICATION_BOOST",
      paymentPartnerId: "",
      paymentTargetId: boostId,
      paymentAmountCfa: 200,
      paymentStatus: "REJETE",
      paymentRejectionReason: "Montant envoyé insuffisant ou incorrect",
      createdAt: t2,
    }
  );
  await assertSucceeds(rejectBoostBatch.commit());

  // 5. Owner cannot tamper immutable boost fields when resubmitting, and Bob cannot resubmit Alice's boost
  await assertFails(
    aliceDb.collection("boost_requests").doc(boostId).update({
      platform: "FACEBOOK",
      durationKey: "1_SEMAINE",
      durationLabel: "1 semaine",
      priceCfa: 450,
      contactPhone: "0701020399",
      contactSource: "MY_NUMBER",
      websiteUrl: "https://maisonakre.ci",
      hasVideo: true,
      videoFileName: "clip2.mp4",
      videoMimeType: "video/mp4",
      videoSizeBytes: 18000,
      paymentMethod: "WAVE",
      paymentStatus: "EN_ATTENTE_WAVE",
      waveReference: "",
      status: "EN_ATTENTE_ADMIN",
      boostedPublicationUrl: "",
      adminNote: "",
      rejectionReason: "",
      updatedAt: t3,
    })
  );
  await assertFails(
    bobDb.collection("boost_requests").doc(boostId).update({
      durationKey: "1_SEMAINE",
      durationLabel: "1 semaine",
      priceCfa: 450,
      contactPhone: "0701020399",
      contactSource: "MY_NUMBER",
      websiteUrl: "https://maisonakre.ci",
      hasVideo: true,
      videoFileName: "clip.mp4",
      videoMimeType: "video/mp4",
      videoSizeBytes: 15000,
      paymentMethod: "WAVE",
      paymentStatus: "EN_ATTENTE_WAVE",
      waveReference: "",
      status: "EN_ATTENTE_ADMIN",
      boostedPublicationUrl: "",
      adminNote: "",
      rejectionReason: "",
      updatedAt: t3,
    })
  );

  // Alice resubmits rejected boost with Wallet + updated video atomically -> status becomes EN_ATTENTE_ADMIN
  const walletTxId = "paydebit_retry_boost_1";
  const resubmitBoostWalletBatch = aliceDb.batch();
  resubmitBoostWalletBatch.update(aliceDb.collection("partner_wallets").doc(partnerId), {
    balanceCfa: 2550,
    updatedAt: t3,
  });
  resubmitBoostWalletBatch.set(aliceDb.collection("partner_wallet_transactions").doc(walletTxId), {
    partnerId,
    partnerOwnerUid: ALICE_UID,
    transactionType: "DEBIT",
    amountCfa: 450,
    sourceType: "PUBLICATION_BOOST",
    sourcePublicationId: boostId,
    sourceTitle: "Appartement Cocody",
    creditedByUid: ALICE_UID,
    createdAt: t3,
  });
  resubmitBoostWalletBatch.update(aliceDb.collection("boost_requests").doc(boostId), {
    durationKey: "1_SEMAINE",
    durationLabel: "1 semaine",
    priceCfa: 450,
    contactPhone: "+2250701020399",
    contactSource: "OTHER_NUMBER",
    websiteUrl: "https://maisonakre.ci/new",
    hasVideo: true,
    videoFileName: "clip_v2.mp4",
    videoMimeType: "video/mp4",
    videoSizeBytes: 18000,
    paymentMethod: "WALLET",
    paymentStatus: "CONFIRME",
    waveReference: walletTxId,
    status: "EN_ATTENTE_ADMIN",
    boostedPublicationUrl: "",
    adminNote: "",
    rejectionReason: "",
    updatedAt: t3,
  });
  resubmitBoostWalletBatch.set(aliceDb.collection("boost_videos").doc(boostId), {
    boostId,
    ownerUid: ALICE_UID,
    fileName: "clip_v2.mp4",
    mimeType: "video/mp4",
    sizeBytes: 18000,
    videoBase64: "AAAAIGZ0eXBpc29tAAACAGlzb21pc28y",
    createdAt: t0,
  });
  await assertSucceeds(resubmitBoostWalletBatch.commit());

  // Admin can then progress the resubmitted boost to EN_COURS
  await assertSucceeds(
    adminDb.collection("boost_requests").doc(boostId).update({
      status: "EN_COURS",
      paymentStatus: "CONFIRME",
      rejectionReason: "",
      inProgressAt: t4,
      updatedAt: t4,
    })
  );
});

test("App update config (/app_config/android_update) stores permanent Cloud Storage metadata (>55 Mo) and blocks Firestore APK chunks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "filantmael225@gmail.com",
    email_verified: true,
  }).firestore();

  const t0 = pastDate(500);
  const releaseId = "apk_5_1700000000000";
  const storagePath = `app_releases/${releaseId}/relation_mg_v1.5.apk`;
  const downloadUrl = `https://firebasestorage.googleapis.com/v0/b/gen-lang-client-0547617253.firebasestorage.app/o/app_releases%2F${releaseId}%2Frelation_mg_v1.5.apk?alt=media&token=test-token`;
  const validSha256 = "a".repeat(64);
  const fiftyEightMbBytes = 58 * 1024 * 1024;

  // Legacy app_update_apk_chunks collection is completely disabled
  await assertFails(
    adminDb.collection("app_update_apk_chunks").doc(`${releaseId}_0`).set({
      chunkId: `${releaseId}_0`,
      releaseId,
      chunkIndex: 0,
      dataBase64: "UEsDBBQAAAAIA",
      uploadedByUid: "admin_uid_1",
      createdAt: t0,
    })
  );
  await assertFails(aliceDb.collection("app_update_apk_chunks").doc(`${releaseId}_0`).get());

  // Non-admin & unauthenticated cannot write app_config
  await assertFails(
    unauthDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 5,
      latestVersionName: "1.5.0",
      apkDownloadUrl: downloadUrl,
      apkStorageMode: "FIREBASE_STORAGE",
      apkStoragePath: storagePath,
      apkReleaseId: releaseId,
      apkFileName: "relation_mg_v1.5.apk",
      apkFileSizeBytes: fiftyEightMbBytes,
      apkSha256: validSha256,
      updatedByUid: "admin_uid_1",
      updatedAt: t0,
    })
  );
  await assertFails(
    aliceDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 5,
      latestVersionName: "1.5.0",
      apkDownloadUrl: downloadUrl,
      apkStorageMode: "FIREBASE_STORAGE",
      apkStoragePath: storagePath,
      apkReleaseId: releaseId,
      apkFileName: "relation_mg_v1.5.apk",
      apkFileSizeBytes: fiftyEightMbBytes,
      apkSha256: validSha256,
      updatedByUid: ALICE_UID,
      updatedAt: t0,
    })
  );

  // FIREBASE_STORAGE rejects non-.apk filename or bad path
  await assertFails(
    adminDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 5,
      latestVersionName: "1.5.0",
      apkDownloadUrl: downloadUrl,
      releaseNotes: "APK simple",
      mandatory: false,
      apkStorageMode: "FIREBASE_STORAGE",
      apkStoragePath: `app_releases/${releaseId}/app-release.aab`,
      apkReleaseId: releaseId,
      apkFileName: "app-release.aab",
      apkFileSizeBytes: fiftyEightMbBytes,
      apkSha256: validSha256,
      updatedByUid: "admin_uid_1",
      updatedAt: t0,
    })
  );

  // Admin publishes valid standalone >55 Mo .apk metadata pointing to permanent Cloud Storage link
  await assertSucceeds(
    adminDb.collection("app_config").doc("android_update").set({
      latestVersionCode: 5,
      latestVersionName: "1.5.0",
      apkDownloadUrl: downloadUrl,
      releaseNotes: "APK simple 58 Mo",
      mandatory: false,
      apkStorageMode: "FIREBASE_STORAGE",
      apkStoragePath: storagePath,
      apkReleaseId: releaseId,
      apkFileName: "relation_mg_v1.5.apk",
      apkFileSizeBytes: fiftyEightMbBytes,
      apkSha256: validSha256,
      updatedByUid: "admin_uid_1",
      updatedAt: t0,
    })
  );

  // Signed-in user can read config, cannot delete it; admin can delete
  await assertSucceeds(aliceDb.collection("app_config").doc("android_update").get());
  await assertFails(aliceDb.collection("app_config").doc("android_update").delete());
  await assertSucceeds(adminDb.collection("app_config").doc("android_update").delete());
});
