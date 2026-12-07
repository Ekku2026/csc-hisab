const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "vle_alice_01";
const BOB_UID = "vle_bob_02";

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

function pastDate(msAgo = 2000) {
  return new Date(Date.now() - msAgo);
}

// --- UNAUTHENTICATED ACCESS DENIAL ---

test("Unauthenticated user cannot read or write profiles, entries, or dailyClosings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = pastDate();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("entries").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("dailyClosings").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("e1")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "SERVICE_INCOME",
        serviceCategory: "PAN Card",
        amount: 200,
        portalCost: 107,
        receivedAmount: 200,
        paymentMode: "CASH",
        settled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );
});

// --- CENTER PROFILE RULES ---

test("Owner can create and update CenterProfile; cross-user and ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(5000);

  // Valid create matching HisabRepository.saveProfile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      centerName: "Patel CSC & Jan Seva Kendra",
      operatorName: "Ekant Patel",
      cscId: "CSC-441022",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner read succeeds; listing /users is forbidden
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Cross-user read/update fails
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      centerName: "Hijacked Center",
      updatedAt: pastDate(1000),
    })
  );

  // Valid partial update matching HisabRepository.saveProfile
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      centerName: "Patel Digital Seva",
      operatorName: "Ekant Patel",
      cscId: null,
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Shadow update with ghost field fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      centerName: "Patel Digital Seva",
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

// --- HISAB ENTRIES SUBCOLLECTION RULES ---

test("Owner can create, list, edit, settle Baki, and delete HisabEntry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = pastDate(10000);

  // Valid create matching HisabRepository.addEntry (partial payment with Baki)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("entry_pan_01")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "SERVICE_INCOME",
        serviceCategory: "PAN Card",
        amount: 250,
        portalCost: 107,
        receivedAmount: 100,
        paymentMode: "CASH",
        settled: false,
        customerName: "Ramesh Kumar",
        customerPhone: "9876543210",
        referenceNo: "ACK-9921",
        notes: "150 baki kal denge",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Matches HisabRepository.observeAllEntries query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entries").get()
  );

  // Action: Settle pending Baki matching HisabRepository.settleEntryBaki
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("entry_pan_01")
      .update({
        receivedAmount: 250,
        paymentMode: "UPI",
        settled: true,
        notes: "150 baki kal denge | Paid via PhonePe",
        updatedAt: pastDate(1000),
      })
  );

  // Action: Full edit matching HisabRepository.updateEntry (including nullable optional fields)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("entry_pan_01")
      .update({
        dateKey: "2026-12-06",
        entryType: "SERVICE_INCOME",
        serviceCategory: "PAN Card",
        amount: 260,
        portalCost: 107,
        receivedAmount: 260,
        paymentMode: "UPI",
        settled: true,
        customerName: "Ramesh Kumar",
        customerPhone: null,
        referenceNo: null,
        notes: null,
        updatedAt: pastDate(500),
      })
  );

  // Delete succeeds for owner
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("entry_pan_01")
      .delete()
  );
});

test("HisabEntry rejects invalid payloads, @DocumentId 'id', future timestamps, and cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Reject 'id' field in create payload (@DocumentId safety)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("bad_id_field")
      .set({
        id: "bad_id_field",
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "EXPENSE",
        serviceCategory: "Paper & Toner",
        amount: 500,
        portalCost: 0,
        receivedAmount: 500,
        paymentMode: "CASH",
        settled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject receivedAmount > amount
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("bad_received")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "SERVICE_INCOME",
        serviceCategory: "PAN Card",
        amount: 100,
        portalCost: 50,
        receivedAmount: 150,
        paymentMode: "CASH",
        settled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject negative amount
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("bad_negative")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "EXPENSE",
        serviceCategory: "Shop Rent",
        amount: -50,
        portalCost: 0,
        receivedAmount: 0,
        paymentMode: "CASH",
        settled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("bad_future")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "EXPENSE",
        serviceCategory: "Shop Rent",
        amount: 500,
        portalCost: 0,
        receivedAmount: 500,
        paymentMode: "CASH",
        settled: true,
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );

  // Reject invalid entryType enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("bad_enum")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "UNKNOWN_TYPE",
        serviceCategory: "Other",
        amount: 50,
        portalCost: 0,
        receivedAmount: 50,
        paymentMode: "CASH",
        settled: true,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Seed a valid Alice entry, then verify Bob cannot read, list, update, or delete it
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("alice_entry")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        entryType: "SERVICE_INCOME",
        serviceCategory: "Aadhaar Print",
        amount: 50,
        portalCost: 0,
        receivedAmount: 50,
        paymentMode: "CASH",
        settled: true,
        createdAt: ts,
        updatedAt: ts,
      });
  });

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("entries").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("alice_entry")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("alice_entry")
      .update({ amount: 1, updatedAt: pastDate(500) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("entries")
      .doc("alice_entry")
      .delete()
  );
});

// --- DAILY CLOSINGS SUBCOLLECTION RULES ---

test("Owner can create, update, and list dailyClosings; mismatched dateKey and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Valid create matching HisabRepository.saveDailyClosing
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyClosings")
      .doc("2026-12-06")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        openingCash: 2500,
        openingWallet: 8400.5,
        closed: false,
        closingNote: "Morning galla counted",
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Matches HisabRepository.observeDailyClosings query
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("dailyClosings").get()
  );

  // Valid update matching HisabRepository.saveDailyClosing
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyClosings")
      .doc("2026-12-06")
      .update({
        openingCash: 2500,
        openingWallet: 8400.5,
        closed: true,
        closingNote: "Night tally matched 100%",
        updatedAt: pastDate(500),
      })
  );

  // Reject mismatched dateKey vs doc ID
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyClosings")
      .doc("2026-12-07")
      .set({
        userId: ALICE_UID,
        dateKey: "2026-12-06",
        openingCash: 1000,
        openingWallet: 2000,
        closed: false,
        createdAt: ts,
        updatedAt: ts,
      })
  );

  // Reject cross-user access
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("dailyClosings")
      .doc("2026-12-06")
      .get()
  );
});
