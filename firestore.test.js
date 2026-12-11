const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sub0_uid";
const BOB_UID = "bob_sub0_uid";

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

function validSubscriptionPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    name: "Netflix",
    category: "STREAMING",
    price: 649.0,
    currency: "INR",
    billingCycle: "MONTHLY",
    startDateMillis: 1730000000000,
    nextRenewalDateMillis: 1732600000000,
    isTrial: false,
    upiId: "netflix@icici",
    cancelUrl: "https://www.netflix.com/cancelplan",
    paymentUrl: "https://www.netflix.com/youraccount",
    domain: "netflix.com",
    logoUrl: "https://cdn.simpleicons.org/netflix/E50914",
    logoKey: "netflix",
    planName: "Premium 4K",
    paymentMethod: "UPI",
    isUnused: false,
    notes: "Standard HD plan",
    status: "ACTIVE",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validPaymentPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    subscriptionId: "sub_netflix_1",
    subscriptionName: "Netflix",
    amount: 649.0,
    currency: "INR",
    paidOnMillis: Date.now() - 2000,
    paymentAppName: "Google Pay",
    createdAt: past,
    ...overrides,
  };
}

function validSettingsPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Aarav",
    monthlyBudget: 5000.0,
    currency: "INR",
    preferredPayAppPackage: "com.google.android.apps.nbu.paisa.user",
    preferredPayAppName: "Google Pay",
    reminderDays: 2,
    trialAlertsEnabled: true,
    quietHoursEnabled: true,
    quietStartHour: 22,
    quietEndHour: 8,
    themeMode: "DARK",
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any SUB0 collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
  await assertFails(
    unauth
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_1")
      .set(validSubscriptionPayload(ALICE_UID))
  );
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("payments").get()
  );
  await assertFails(
    unauth
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .get()
  );
});

test("Owner can create, list, partially update, and delete subscriptions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const subsCol = alice.collection("users").doc(ALICE_UID).collection("subscriptions");

  // List empty subcollection must succeed (no resource.data reference in allow list)
  await assertSucceeds(subsCol.get());

  // Create without @DocumentId `id` field
  await assertSucceeds(subsCol.doc("sub_1").set(validSubscriptionPayload(ALICE_UID)));

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    subsCol.doc("sub_1").update({
      price: 499.0,
      nextRenewalDateMillis: 1735200000000,
      isTrial: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject extra `id` field (DocumentId parity)
  await assertFails(
    subsCol
      .doc("sub_2")
      .set(validSubscriptionPayload(ALICE_UID, { id: "sub_2" }))
  );

  // Reject negative price or invalid enum
  await assertFails(
    subsCol
      .doc("sub_3")
      .set(validSubscriptionPayload(ALICE_UID, { price: -10 }))
  );
  await assertFails(
    subsCol
      .doc("sub_4")
      .set(validSubscriptionPayload(ALICE_UID, { billingCycle: "DAILY" }))
  );

  // Reject immutable createdAt modification on update
  await assertFails(
    subsCol.doc("sub_1").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    subsCol.doc("sub_1").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    subsCol
      .doc("sub_5")
      .set(
        validSubscriptionPayload(ALICE_UID, {
          createdAt: new Date(Date.now() + 60000),
        })
      )
  );

  await assertSucceeds(subsCol.doc("sub_1").delete());
});

test("Cross-user isolation blocks Bob from Alice subscriptions, payments, and settings", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const admin = ctx.firestore();
    await admin
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_alice")
      .set(validSubscriptionPayload(ALICE_UID));
    await admin
      .collection("users")
      .doc(ALICE_UID)
      .collection("payments")
      .doc("pay_alice")
      .set(validPaymentPayload(ALICE_UID));
    await admin
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set(validSettingsPayload(ALICE_UID));
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("subscriptions").get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("sub_alice")
      .update({ price: 0 })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("payments").get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc(ALICE_UID)
      .collection("subscriptions")
      .doc("spoof")
      .set(validSubscriptionPayload(BOB_UID))
  );
});

test("Owner can log immutable payments and manage preferences", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const paymentsCol = alice.collection("users").doc(ALICE_UID).collection("payments");
  const settingsRef = alice
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("preferences");

  await assertSucceeds(paymentsCol.doc("pay_1").set(validPaymentPayload(ALICE_UID)));
  // Payments are immutable once logged
  await assertFails(paymentsCol.doc("pay_1").update({ amount: 1.0 }));
  await assertSucceeds(paymentsCol.doc("pay_1").delete());

  // Settings document must use 'preferences' ID
  await assertSucceeds(settingsRef.set(validSettingsPayload(ALICE_UID)));
  await assertSucceeds(
    settingsRef.update({
      monthlyBudget: 7500.0,
      themeMode: "LIGHT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("other_doc")
      .set(validSettingsPayload(ALICE_UID))
  );
  await assertFails(
    settingsRef.update({
      reminderDays: 10,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Shared services catalog allows authenticated reads and denies client writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("services").doc("netflix").set({
      name: "Netflix",
      category: "STREAMING",
      domain: "netflix.com",
      logoUrl: "https://cdn.simpleicons.org/netflix/E50914",
      brandColorHex: "#E50914",
      defaultPriceInr: 649.0,
      defaultCycle: "MONTHLY",
    });
  });

  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("services").get());

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(alice.collection("services").get());
  await assertSucceeds(alice.collection("services").doc("netflix").get());
  await assertFails(
    alice.collection("services").doc("netflix").set({ name: "Tampered" })
  );
});
