const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "prem7029109634@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProduct(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    nameBn: "ভাগীরথীর তাজা ইলিশ",
    categoryId: "fish",
    unitBn: "৫০০ গ্রাম",
    price: 790,
    originalPrice: 890,
    descriptionBn: "সকালে ধরা তাজা রুপালি ইলিশ।",
    sourceBn: "ভাগীরথী, বহরমপুর",
    freshnessNoteBn: "আজ সকাল ৬টায় সংগৃহীত",
    rating: 4.9,
    inStock: true,
    popular: true,
    todayDeal: true,
    cutOptionsBn: ["আস্ত মাছ", "মাঝারি টুকরো"],
    imageKey: "fish_hilsa",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validOrder(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    orderCodeBn: "MB-১২৩৪",
    customerNameBn: "অনির্বাণ রায়",
    customerPhone: "9830012345",
    itemsSummaryBn: "ভাগীরথীর তাজা ইলিশ (১টি)",
    itemIdsSerialized: "fish_hilsa:1",
    totalItemCount: 1,
    subtotal: 790,
    deliveryFee: 0,
    discount: 0,
    totalAmount: 790,
    areaNameBn: "বহরমপুর",
    addressNote: "স্কোয়ার ফিল্ড রোড",
    deliverySlotBn: "দ্রুত ডেলিভারি (৩০–৪৫ মিনিট)",
    paymentMethodBn: "ক্যাশ অন ডেলিভারি",
    statusKey: "NEW",
    statusBn: "নতুন অর্ডার",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validNotification(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    titleBn: "সকালের তাজা ইলিশ এসেছে!",
    messageBn: "ভাগীরথীর রুপালি ইলিশ এখন পাওয়া যাচ্ছে।",
    type: "FRESH",
    read: false,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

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

// === Default Deny & Unauthenticated Access ===
test("Unauthenticated users are denied all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .get()
  );
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(unauthDb.collection("random_unknown").doc("doc1").get());
});

// === Products (Catalog) ===
test("Products: signed-in customer can read; only verified admin can write", async () => {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Admin creates product (no `id` field)
  await assertSucceeds(
    adminDb.collection("products").doc("fish_hilsa").set(validProduct())
  );

  // Spoofed unverified email cannot create or delete product
  await assertFails(
    spoofedAdminDb.collection("products").doc("fish_rohu").set(validProduct())
  );
  await assertFails(
    spoofedAdminDb.collection("products").doc("fish_hilsa").delete()
  );

  // Regular customer can read & list products, cannot create/update/delete
  await assertSucceeds(aliceDb.collection("products").doc("fish_hilsa").get());
  await assertSucceeds(aliceDb.collection("products").get());
  await assertFails(
    aliceDb.collection("products").doc("fish_rohu").set(validProduct())
  );
  await assertFails(
    aliceDb.collection("products").doc("fish_hilsa").update({
      inStock: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("products").doc("fish_hilsa").delete());

  // Admin partial stock toggle succeeds; shadow field & future timestamp fail
  await assertSucceeds(
    adminDb.collection("products").doc("fish_hilsa").update({
      inStock: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("products").doc("fish_hilsa").update({
      inStock: true,
      ghostField: "hack",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    adminDb.collection("products").doc("fish_katla").set(
      validProduct({
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
    )
  );
});

// === Cart Items ===
test("Cart: owner-isolated read/write with strict schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("fish_hilsa")
      .set({
        productId: "fish_hilsa",
        quantity: 2,
        selectedOptionBn: "মাঝারি টুকরো",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Empty/non-empty list works for owner without existing() error
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );

  // Owner partial update works; immutable createdAt change fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("fish_hilsa")
      .update({
        quantity: 3,
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("fish_hilsa")
      .update({
        quantity: 25, // exceeds max 20
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("fish_hilsa")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Cross-user cart access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("cart").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cart")
      .doc("fish_hilsa")
      .delete()
  );
});

// === Orders (PII Isolated) ===
test("Orders: owner creates NEW & lists own only; admin lists all & updates status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  // Alice creates a valid order with status NEW
  await assertSucceeds(
    aliceDb
      .collection("orders")
      .doc("order_alice_1")
      .set(validOrder(ALICE_UID))
  );

  // Alice cannot spoof userId or start order as COMPLETED or attach `id`
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("order_spoof")
      .set(validOrder(BOB_UID))
  );
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("order_skip_state")
      .set(validOrder(ALICE_UID, { statusKey: "COMPLETED" }))
  );
  await assertFails(
    aliceDb
      .collection("orders")
      .doc("order_with_id")
      .set(validOrder(ALICE_UID, { id: "order_with_id" }))
  );

  // Filtered owner query succeeds; unfiltered query fails for customer
  await assertSucceeds(
    aliceDb.collection("orders").where("userId", "==", ALICE_UID).get()
  );
  await assertFails(aliceDb.collection("orders").get());

  // Cross-user PII read & status update denied
  await assertFails(bobDb.collection("orders").doc("order_alice_1").get());
  await assertFails(
    aliceDb.collection("orders").doc("order_alice_1").update({
      statusKey: "COMPLETED",
      statusBn: "সম্পন্ন",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can list all orders and update status only
  await assertSucceeds(adminDb.collection("orders").get());
  await assertSucceeds(
    adminDb.collection("orders").doc("order_alice_1").update({
      statusKey: "PACKING",
      statusBn: "প্যাকিং চলছে",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin cannot alter immutable userId or inject ghost fields on order update
  await assertFails(
    adminDb.collection("orders").doc("order_alice_1").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// === Notifications ===
test("Notifications: owner reads/marks read; admin can notify owner; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .set(validNotification())
  );

  // Admin can create an order status notification for Alice
  await assertSucceeds(
    adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_admin_1")
      .set(validNotification({ type: "ORDER", titleBn: "অর্ডার আপডেট" }))
  );

  // Alice marks read (partial update)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        read: true,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Alice cannot edit notification message text
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_1")
      .update({
        messageBn: "tampered",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Bob cannot read or write Alice's notifications
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("notifications")
      .doc("notif_bob_inject")
      .set(validNotification())
  );
});

// === Admins table ===
test("Admins collection is strictly read-own and client-immutable", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({ active: true })
  );
  await assertFails(aliceDb.collection("admins").get());
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("admins").doc(ADMIN_UID).get());
});
