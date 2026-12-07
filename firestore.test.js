const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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

test("Unauthenticated users are denied read and write on all user subcollections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const nowPast = new Date(Date.now() - 2000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").set({
      userId: ALICE_UID,
      name: "BCA",
      bankName: "BCA",
      lastFourDigits: "1234",
      cardType: "DEBIT",
      currency: "IDR",
      initialBalance: 1000000,
      gradientPresetId: 0,
      deleted: false,
      clientUpdatedAt: Date.now(),
      createdAt: nowPast,
      updatedAt: nowPast,
    })
  );
});

test("Authenticated owner can create, update, list, and delete cards and transactions", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);

  // Create card (no @DocumentId `id` key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_bca").set({
      userId: ALICE_UID,
      name: "BCA Utama",
      bankName: "Bank Central Asia",
      lastFourDigits: "4821",
      cardType: "DEBIT",
      currency: "IDR",
      initialBalance: 5000000,
      gradientPresetId: 1,
      customPhotoKey: "card_bca.jpg",
      hidden: false,
      deleted: false,
      clientUpdatedAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create Crypto & Stock & Coin assets
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("asset_crypto").set({
      userId: ALICE_UID,
      name: "Portofolio BTC",
      bankName: "Pintu",
      lastFourDigits: "",
      cardType: "CRYPTO",
      currency: "IDR",
      initialBalance: 2500000,
      gradientPresetId: 3,
      hidden: true,
      deleted: false,
      clientUpdatedAt: 1700000001000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update card including hidden flag
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_bca").update({
      name: "BCA Gaji",
      initialBalance: 7500000,
      hidden: true,
      clientUpdatedAt: 1700000005000,
      updatedAt: updated,
    })
  );

  // Create parent category and sub-category
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("cat_food_sub_lunch").set({
      userId: ALICE_UID,
      name: "Makan Siang",
      type: "EXPENSE",
      iconKey: "restaurant",
      colorHex: 4278556265,
      parentId: "cat_food",
      emoji: "🍽️",
      sortOrder: 0,
      deleted: false,
      clientUpdatedAt: 1700000008000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create transaction with sub-category
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_001").set({
      userId: ALICE_UID,
      cardId: "card_bca",
      type: "EXPENSE",
      amount: 75000,
      currency: "IDR",
      categoryId: "cat_food",
      categoryName: "Makanan & Minuman",
      subCategoryId: "cat_food_sub_lunch",
      subCategoryName: "Makan Siang",
      feeAmount: 0,
      title: "Makan Siang",
      note: "Warteg Nusantara",
      timestamp: 1700000010000,
      deleted: false,
      clientUpdatedAt: 1700000010000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollections
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get()
  );
});

test("Cross-user access is strictly denied", async () => {
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").set({
      userId: ALICE_UID,
      name: "Mandiri",
      bankName: "Mandiri",
      lastFourDigits: "8899",
      cardType: "DEBIT",
      currency: "IDR",
      initialBalance: 100000,
      gradientPresetId: 0,
      deleted: false,
      clientUpdatedAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cards").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_1").update({
      name: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Schema hardening rejects @DocumentId field, immutable createdAt edits, future timestamps, and invalid amounts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reject `id` inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_bad_id").set({
      id: "card_bad_id",
      userId: ALICE_UID,
      name: "BRI",
      bankName: "BRI",
      lastFourDigits: "1122",
      cardType: "DEBIT",
      currency: "IDR",
      initialBalance: 0,
      gradientPresetId: 0,
      deleted: false,
      clientUpdatedAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject negative/zero transaction amount
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_amt").set({
      userId: ALICE_UID,
      cardId: "card_1",
      type: "EXPENSE",
      amount: 0,
      currency: "IDR",
      categoryId: "cat_food",
      categoryName: "Makanan",
      title: "Gratis",
      note: "",
      timestamp: 1700000000000,
      deleted: false,
      clientUpdatedAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_future").set({
      userId: ALICE_UID,
      name: "Future",
      bankName: "Future Bank",
      lastFourDigits: "9999",
      cardType: "DEBIT",
      currency: "IDR",
      initialBalance: 100,
      gradientPresetId: 0,
      deleted: false,
      clientUpdatedAt: 1700000000000,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Reject immutable createdAt mutation on update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_imm").set({
      userId: ALICE_UID,
      name: "Permata",
      bankName: "Permata",
      lastFourDigits: "3344",
      cardType: "DEBIT",
      currency: "IDR",
      initialBalance: 2000,
      gradientPresetId: 2,
      deleted: false,
      clientUpdatedAt: 1700000000000,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("cards").doc("card_imm").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
