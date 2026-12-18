const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "super_admin_uid";
const SUPER_ADMIN_EMAIL = "zowox38@gmail.com";
const HELPER_ADMIN_UID = "helper_admin_uid";
const HELPER_ADMIN_EMAIL = "helper@gmail.com";
const ALICE_UID = "alice_123";
const ALICE_EMAIL = "alice@gmail.com";
const BOB_UID = "bob_456";
const BOB_EMAIL = "bob@gmail.com";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("products").where("category", "in", ["PROFILE", "ACCESSORY"]).get()
  );
  await assertFails(unauthDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        displayName: "Alice",
        email: ALICE_EMAIL,
        createdAt: new Date(Date.now() - 1000),
        updatedAt: new Date(Date.now() - 1000),
      })
  );
});

test("Customer profile isolation and email spoofing guard", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true })
    .firestore();
  const spoofAdminDb = testEnv
    .authenticatedContext("spoof_uid", { email: SUPER_ADMIN_EMAIL, email_verified: false })
    .firestore();

  const ts = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: ALICE_EMAIL,
      phone: "+998901234567",
      defaultRegionId: "samarqand",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or write Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      phone: "+998900000000",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Unverified email spoofing zowox38@gmail.com cannot access admin collections
  await assertFails(spoofAdminDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    spoofAdminDb.collection("products").doc("prod_1").set({
      name: "Spoof Product",
      category: "PROFILE",
      subCategory: "70mm",
      sku: "SP-01",
      unit: "metr",
      priceUzs: 45000,
      specs: "70mm",
      description: "Test",
      imageKey: "img_profiles_category",
      inStock: true,
      sortOrder: 1,
      createdBy: "spoof_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Super admin zowox38@gmail.com can manage products, appoint admins, and read receipts", async () => {
  const superDb = testEnv
    .authenticatedContext(SUPER_ADMIN_UID, { email: SUPER_ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();
  const helperDb = testEnv
    .authenticatedContext(HELPER_ADMIN_UID, { email: HELPER_ADMIN_EMAIL, email_verified: true })
    .firestore();

  const ts = new Date(Date.now() - 2000);

  // Customer cannot create products or appoint admins
  await assertFails(
    aliceDb.collection("products").doc("prod_1").set({
      name: "70mm Profil",
      category: "PROFILE",
      subCategory: "5-kamera",
      sku: "CP-70",
      unit: "xoda (6m)",
      priceUzs: 185000,
      specs: "70mm, 5 kamera",
      description: "Oq PVC profil",
      imageKey: "img_profiles_category",
      inStock: true,
      sortOrder: 1,
      createdBy: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    aliceDb.collection("admin_emails").doc(ALICE_EMAIL).set({
      email: ALICE_EMAIL,
      addedBy: ALICE_UID,
      roleLabel: "Admin",
      createdAt: ts,
    })
  );

  // Super admin creates product & appoints helper admin
  await assertSucceeds(
    superDb.collection("products").doc("prod_1").set({
      name: "70mm Profil Oq",
      category: "PROFILE",
      subCategory: "5-kamera",
      sku: "CP-70",
      unit: "xoda (6m)",
      priceUzs: 185000,
      specs: "70mm, 5 kamera",
      description: "Oq PVC profil",
      imageKey: "img_profiles_category",
      inStock: true,
      sortOrder: 1,
      createdBy: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    superDb.collection("admin_emails").doc(HELPER_ADMIN_EMAIL).set({
      email: HELPER_ADMIN_EMAIL,
      addedBy: SUPER_ADMIN_UID,
      displayName: "Yordamchi Admin",
      roleLabel: "Menejer",
      createdAt: ts,
    })
  );

  // Appointed admin can update product, but cannot appoint other admins
  await assertSucceeds(
    helperDb.collection("products").doc("prod_1").update({
      priceUzs: 190000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    helperDb.collection("admin_emails").doc(ALICE_EMAIL).set({
      email: ALICE_EMAIL,
      addedBy: HELPER_ADMIN_UID,
      roleLabel: "Admin",
      createdAt: ts,
    })
  );

  // Filtered product query succeeds; unfiltered query fails
  await assertSucceeds(
    aliceDb.collection("products").where("category", "in", ["PROFILE", "ACCESSORY"]).get()
  );
  await assertFails(aliceDb.collection("products").get());
});

test("Orders, regional chats, admin receipts, and trips parity & isolation", async () => {
  const superDb = testEnv
    .authenticatedContext(SUPER_ADMIN_UID, { email: SUPER_ADMIN_EMAIL, email_verified: true })
    .firestore();
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, { email: ALICE_EMAIL, email_verified: true })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, { email: BOB_EMAIL, email_verified: true })
    .firestore();

  const ts = new Date(Date.now() - 2000);

  // Alice creates order, receipt, and regional chat message
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_1").set({
      userId: ALICE_UID,
      receiptNumber: "CHK-2026-001",
      customerName: "Alisher",
      customerPhone: "+998901112233",
      customerEmail: ALICE_EMAIL,
      regionId: "samarqand",
      regionName: "Samarqand viloyati",
      district: "Urgut tumani",
      customLocation: "Markaziy bozor yonida",
      itemsSummary: "70mm Profil Oq x10",
      items: [{ productId: "prod_1", productName: "70mm Profil Oq", quantity: 10, unitPrice: 185000, lineTotal: 1850000 }],
      totalAmount: 1850000,
      totalQuantity: 10,
      status: "PENDING",
      serverSynced: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("admin_receipts").doc("rcp_1").set({
      orderId: "ord_1",
      receiptNumber: "CHK-2026-001",
      userId: ALICE_UID,
      customerName: "Alisher",
      customerPhone: "+998901112233",
      customerEmail: ALICE_EMAIL,
      regionId: "samarqand",
      regionName: "Samarqand viloyati",
      district: "Urgut tumani",
      itemsSummary: "70mm Profil Oq x10",
      totalAmount: 1850000,
      totalQuantity: 10,
      status: "PENDING",
      viewedByAdmin: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("region_chats").doc("samarqand").collection("messages").doc("msg_1").set({
      regionId: "samarqand",
      regionName: "Samarqand viloyati",
      userId: ALICE_UID,
      senderName: "Alisher",
      senderRole: "CUSTOMER",
      messageType: "ORDER_RECEIPT",
      district: "Urgut tumani",
      text: "Yangi buyurtma #CHK-2026-001",
      orderId: "ord_1",
      receiptNumber: "CHK-2026-001",
      totalAmount: 1850000,
      createdAt: ts,
    })
  );

  // Bob cannot read Alice's order or admin receipt, nor create fake TRIP_NOTICE
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
  await assertFails(bobDb.collection("admin_receipts").doc("rcp_1").get());
  await assertFails(bobDb.collection("orders").get());
  await assertFails(
    bobDb.collection("region_chats").doc("samarqand").collection("messages").doc("msg_fake").set({
      regionId: "samarqand",
      regionName: "Samarqand viloyati",
      userId: BOB_UID,
      senderName: "Bob",
      senderRole: "CUSTOMER",
      messageType: "TRIP_NOTICE",
      district: "Samarqand sh.",
      text: "Fake trip",
      createdAt: ts,
    })
  );

  // Alice's scoped order query succeeds; Bob's regional chat scoped query succeeds
  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertSucceeds(
    bobDb.collection("region_chats").doc("samarqand").collection("messages").where("regionId", "==", "samarqand").get()
  );

  // Super admin can read receipts, create trips, and dispatch orders
  await assertSucceeds(superDb.collection("admin_receipts").get());
  await assertSucceeds(
    superDb.collection("trips").doc("trip_1").set({
      regionId: "samarqand",
      regionName: "Samarqand viloyati",
      dispatchDate: "2026-12-20",
      driverName: "Rustam",
      vehicleInfo: "Isuzu 01 A 777 AA",
      orderIds: ["ord_1"],
      orderCount: 1,
      totalAmount: 1850000,
      manifestSummary: "Samarqand reysi: 1 ta buyurtma",
      status: "PLANNED",
      serverSynced: true,
      createdBy: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    superDb.collection("orders").doc("ord_1").update({
      status: "DISPATCHED",
      tripId: "trip_1",
      tripDate: "2026-12-20",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
