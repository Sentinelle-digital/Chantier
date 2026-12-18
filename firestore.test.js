const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_b2b_01";
const BOB_UID = "bob_b2b_02";
const ADMIN_EMAIL = "Bouklil.Nordine1@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validCompany(uid) {
  const now = pastDate();
  return {
    userId: uid,
    tradeName: "Batipro SPRL",
    legalName: "Batipro Construction SPRL",
    bceNumber: "BE0842123456",
    vatNumber: "BE0842123456",
    address: "Rue de la Loi 12",
    country: "Belgique",
    region: "Bruxelles-Capitale",
    profileRole: "SUBCONTRACTOR",
    specialties: ["Électricité", "HVAC"],
    serviceRegions: ["Bruxelles-Capitale", "Brabant wallon"],
    verificationStatus: "UNVERIFIED",
    badges: [],
    documentsCount: 2,
    createdAt: now,
    updatedAt: now,
  };
}

function validOpportunity(ownerId, visibility = "PUBLIC", verificationStatus = "UNVERIFIED") {
  const now = pastDate();
  return {
    ownerId,
    referenceCode: "CRP-2026-001",
    title: "Rénovation électrique Campus Tour & Taxis",
    description: "Lot techniques spéciales courant fort/faible.",
    clientName: "Promoteur Test SA",
    country: "Belgique",
    region: "Bruxelles-Capitale",
    city: "Bruxelles",
    postalCode: "1000",
    buildingType: "Bureaux",
    projectNature: "RENOVATION",
    contractType: "PRIVATE",
    categoryGroup: "Techniques spéciales",
    lots: ["Électricité", "Domotique"],
    totalBudgetEur: 2500000,
    lotBudgetEur: 420000,
    currency: "EUR",
    budgetStatus: "ESTIMATED",
    startDateIso: "2027-02-01",
    durationMonths: 8,
    deadlineIso: "2027-01-15",
    urgency: "HIGH",
    status: "OPEN",
    visibility,
    hasTechnicalDossier: true,
    hasPlans: true,
    hasSpecifications: false,
    showContactPublicly: false,
    sourceName: "Publication directe",
    sourceConfidence: "VERIFIED_DIRECT",
    verificationStatus,
    demoRecord: false,
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated users are denied everywhere", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("opportunities").where("visibility", "==", "PUBLIC").get());
  await assertFails(db.collection("companies").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("crmEntries").get());
  await assertFails(db.collection("categories").get());
});

test("User account creation enforces FREE plan & non-admin role", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Martin",
      email: "alice@batipro.be",
      role: "COMPANY_OWNER",
      preferredLanguage: "FR",
      plan: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-assigned PLATFORM_ADMIN
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bad Bob",
      role: "PLATFORM_ADMIN",
      preferredLanguage: "FR",
      plan: "FREE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-upgrade to ENTERPRISE
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      plan: "ENTERPRISE",
      updatedAt: pastDate(500),
    })
  );
});

test("Company profile: strict owner isolation and no self-verification", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("companies").doc(ALICE_UID).set(validCompany(ALICE_UID)));

  // Owner cannot self-verify or add badges
  await assertFails(
    aliceDb.collection("companies").doc(ALICE_UID).update({
      verificationStatus: "VERIFIED",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("companies").doc(ALICE_UID).update({
      badges: ["Entreprise vérifiée"],
      updatedAt: pastDate(500),
    })
  );

  // Owner can request PENDING verification & update specialties
  await assertSucceeds(
    aliceDb.collection("companies").doc(ALICE_UID).update({
      verificationStatus: "PENDING",
      specialties: ["Électricité", "HVAC", "Domotique"],
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot read or edit Alice's company PII
  await assertFails(bobDb.collection("companies").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("companies").doc(ALICE_UID).update({ tradeName: "Hacked" }));

  // Verified Admin can approve verification and assign badges
  const adminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    adminDb.collection("companies").doc(ALICE_UID).update({
      verificationStatus: "VERIFIED",
      badges: ["Entreprise vérifiée"],
      updatedAt: pastDate(200),
    })
  );
});

test("Email spoofing test: unverified admin email is rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("companies").doc(ALICE_UID).set(validCompany(ALICE_UID));
  });

  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(spoofDb.collection("companies").doc(ALICE_UID).get());
  await assertFails(
    spoofDb.collection("categories").doc("cat_new").set({
      group: "Gros œuvre",
      nameFr: "Spoof",
      active: true,
      createdAt: pastDate(),
    })
  );
});

test("Opportunities: public queries succeed, drafts private, self-verify denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("opportunities").doc("opp_pub").set(validOpportunity(ALICE_UID, "PUBLIC")));
  await assertSucceeds(aliceDb.collection("opportunities").doc("opp_draft").set(validOpportunity(ALICE_UID, "DRAFT")));

  // Cannot self-verify on create
  await assertFails(
    aliceDb.collection("opportunities").doc("opp_fake_ver").set(validOpportunity(ALICE_UID, "PUBLIC", "VERIFIED"))
  );

  // Unknown budget stays valid when lotBudgetEur/totalBudgetEur omitted
  const unknownOpp = validOpportunity(ALICE_UID, "PUBLIC");
  delete unknownOpp.totalBudgetEur;
  delete unknownOpp.lotBudgetEur;
  unknownOpp.budgetStatus = "UNKNOWN";
  await assertSucceeds(aliceDb.collection("opportunities").doc("opp_unknown").set(unknownOpp));

  // Bob can query PUBLIC opportunities, CANNOT query unfiltered or read Alice's DRAFT
  await assertSucceeds(bobDb.collection("opportunities").where("visibility", "==", "PUBLIC").get());
  await assertFails(bobDb.collection("opportunities").get());
  await assertFails(bobDb.collection("opportunities").doc("opp_draft").get());

  // Owner can query own publications and update allowed fields
  await assertSucceeds(aliceDb.collection("opportunities").where("ownerId", "==", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("opportunities").doc("opp_pub").update({
      title: "Rénovation électrique Campus Tour & Taxis — Phase 2",
      updatedAt: pastDate(500),
    })
  );

  // Bob cannot modify Alice's opportunity
  await assertFails(
    bobDb.collection("opportunities").doc("opp_pub").update({
      title: "Tampered",
      updatedAt: pastDate(500),
    })
  );
});

test("CRM, Saved Searches, Alerts, and Applications enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("crmEntries").doc("crm_1").set({
      userId: ALICE_UID,
      opportunityId: "opp_pub",
      title: "Campus Tour & Taxis",
      stage: "QUOTE_IN_PROGRESS",
      probabilityPct: 60,
      notes: "Visite de chantier prévue mardi.",
      activityLog: ["2026-12-18: Dossier ouvert"],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("crmEntries").doc("crm_1").update({
      stage: "QUOTE_SENT",
      probabilityPct: 75,
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").set({
      userId: ALICE_UID,
      dedupKey: "search_1:opp_pub:NEW",
      title: "Nouveau chantier",
      message: "Correspond à votre métier Électricité.",
      alertType: "NEW_MATCH",
      read: false,
      createdAt: now,
    })
  );

  // Alert update only allows toggling read
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").update({
      read: true,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("alerts").doc("alert_1").update({
      title: "Forged",
    })
  );

  // Bob blocked from Alice's CRM and Alerts
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("crmEntries").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("alerts").get());

  // Applications
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").set({
      userId: ALICE_UID,
      opportunityId: "opp_pub",
      opportunityTitle: "Campus Tour & Taxis",
      applicationType: "RFI",
      message: "Nous souhaitons recevoir le cahier spécial des charges.",
      status: "SENT",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("applications").doc("app_1").get());
});

test("Conversations & messages restrict access strictly to participantUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext("eve_03").firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").set({
      opportunityId: "opp_pub",
      opportunityTitle: "Campus Tour & Taxis",
      participantUids: [ALICE_UID, BOB_UID],
      lastMessage: "Bonjour, plans disponibles ?",
      flagged: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").set({
      senderUid: ALICE_UID,
      senderName: "Alice Martin",
      participantUids: [ALICE_UID, BOB_UID],
      body: "Bonjour, les plans électriques sont-ils disponibles ?",
      createdAt: now,
    })
  );

  // Bob (participant) can read
  await assertSucceeds(bobDb.collection("conversations").where("participantUids", "array-contains", BOB_UID).get());
  await assertSucceeds(
    bobDb.collection("conversations").doc("conv_1").collection("messages").where("participantUids", "array-contains", BOB_UID).get()
  );

  // Eve (non-participant) cannot read conversation, message, or list unfiltered
  await assertFails(eveDb.collection("conversations").doc("conv_1").get());
  await assertFails(
    eveDb.collection("conversations").doc("conv_1").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    eveDb.collection("conversations").doc("conv_1").collection("messages").get()
  );
});

test("Future timestamp rejected on create", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedOpportunities").doc("opp_pub").set({
      userId: ALICE_UID,
      opportunityId: "opp_pub",
      title: "Future Test",
      createdAt: future,
    })
  );
});
