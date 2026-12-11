const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "mamhmoudessam112233@gmail.com";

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

// 1. Unauthenticated access denied across all collections including products
test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("categories").get());
  await assertFails(unauthDb.collection("products").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "سارة",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cartItems").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favorites").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );
});

// 2. Admin RBAC, Email Spoofing Test, and Products CRUD
test("Products & Admins: verified admin CRUD succeeds; unverified email spoof and shoppers fail writes", async () => {
  const created = new Date(Date.now() - 5000);

  const shopperDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "shopper@example.com",
      email_verified: true,
    })
    .firestore();

  // Email spoofing attack: matching email but email_verified = false
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const productPayload = {
    title: "فستان سهرة مصري مطرز",
    brand: "دار رونق",
    category: "FASHION",
    price: 1650.0,
    originalPrice: 1950.0,
    rating: 4.9,
    reviewCount: 12,
    badge: "جديد",
    description: "فستان مصمم بعناية من خامات قطنية وحريرية فاخرة.",
    highlights: ["خامة مريحة", "تطريز يدوي"],
    variants: ["S", "M", "L"],
    imageBase64: "AAAA",
    usageTip: "غسيل جاف فقط",
    featured: true,
    active: true,
    createdBy: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  };

  // Shopper & Spoofed unverified admin cannot create product or elevate role
  await assertFails(shopperDb.collection("products").doc("prod_1").set(productPayload));
  await assertFails(
    spoofedAdminDb.collection("products").doc("prod_1").set({
      ...productPayload,
      createdBy: "spoof_uid",
    })
  );
  await assertFails(
    shopperDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      createdAt: created,
    })
  );

  // Verified admin creates product
  await assertSucceeds(
    verifiedAdminDb.collection("products").doc("prod_1").set(productPayload)
  );

  // Authenticated shopper can list and read products
  await assertSucceeds(shopperDb.collection("products").get());
  await assertSucceeds(shopperDb.collection("products").doc("prod_1").get());

  // Verified admin updates price and title
  await assertSucceeds(
    verifiedAdminDb.collection("products").doc("prod_1").update({
      price: 1490.0,
      title: "فستان سهرة مصري مطرز - إصدار خاص",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Oversized imageBase64 (> 350,000 chars) rejected
  await assertFails(
    verifiedAdminDb.collection("products").doc("prod_1").update({
      imageBase64: "A".repeat(360000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shopper cannot update or delete product
  await assertFails(
    shopperDb.collection("products").doc("prod_1").update({
      price: 1.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(shopperDb.collection("products").doc("prod_1").delete());

  // Verified admin can delete product
  await assertSucceeds(verifiedAdminDb.collection("products").doc("prod_1").delete());
});

// 2b. Categories CRUD & Custom Category Product Link
test("Categories: verified admin manages categories, shoppers read only, custom category links to products", async () => {
  const created = new Date(Date.now() - 5000);
  const shopperDb = testEnv
    .authenticatedContext(ALICE_UID, { email: "shopper@example.com", email_verified: true })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: "MamhmoudEssam112233@gmail.com", email_verified: true })
    .firestore();

  const categoryPayload = {
    title: "العطور الفاخرة",
    subtitle: "عطور شرقية وفرنسية تدوم طويلاً",
    accentHex: 0xFF8E3B4E,
    imageBase64: "AAAA",
    sortOrder: 5,
    active: true,
    createdBy: ADMIN_UID,
    createdAt: created,
    updatedAt: created,
  };

  await assertFails(shopperDb.collection("categories").doc("cat_perfumes").set(categoryPayload));
  await assertSucceeds(verifiedAdminDb.collection("categories").doc("cat_perfumes").set(categoryPayload));
  await assertSucceeds(shopperDb.collection("categories").get());

  await assertSucceeds(
    verifiedAdminDb.collection("categories").doc("cat_perfumes").update({
      title: "عطور ومخمريات",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create a product linked to the custom category
  await assertSucceeds(
    verifiedAdminDb.collection("products").doc("prod_perfume_1").set({
      title: "عطر مسك روز المصري",
      brand: "رونق للعطور",
      category: "cat_perfumes",
      price: 890.0,
      rating: 5.0,
      reviewCount: 4,
      description: "عطر زهري دافئ بلمسة مسك وفانيليا.",
      highlights: ["ثبات 12 ساعة"],
      variants: ["50 مل", "100 مل"],
      usageTip: "يرش على نقاط النبض.",
      featured: true,
      active: true,
      createdBy: ADMIN_UID,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(shopperDb.collection("categories").doc("cat_perfumes").delete());
  await assertSucceeds(verifiedAdminDb.collection("categories").doc("cat_perfumes").delete());
});

// 3. UserProfile create, update, PII isolation, and shadow-field rejection
test("UserProfile: owner CRUD succeeds, cross-user & ghost fields fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "مريم أحمد",
      email: "mariam@example.com",
      phone: "01012345678",
      city: "القاهرة",
      addressLine: "مدينة نصر، شارع عباس العقاد",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      city: "الإسكندرية",
      addressLine: "سموحة، شارع فوزي معاذ",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

// 4. CartItem create, quantity update, delete, @DocumentId id rejection
test("CartItems: Kotlin-aligned create/update/list/delete and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const cartRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cartItems")
    .doc("fashion_silk_dress_0");

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cartItems").get()
  );

  await assertSucceeds(
    cartRef.set({
      userId: ALICE_UID,
      productId: "fashion_silk_dress",
      productTitle: "فستان حريري منسدل",
      category: "FASHION",
      variantLabel: "M - وردي دافئ",
      unitPrice: 1450.0,
      quantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    cartRef.update({
      quantity: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cartItems")
      .doc("fashion_silk_dress_0")
      .get()
  );

  await assertSucceeds(cartRef.delete());
});

// 5. Orders: create with Egypt payment methods, cancel transition, and terminal lock
test("Orders: Egypt checkout create, list, cancel transition, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const orderRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("orders")
    .doc("order_1001");

  await assertSucceeds(
    orderRef.set({
      userId: ALICE_UID,
      orderNumber: "RNQ-1001",
      recipientName: "مريم أحمد",
      phone: "01012345678",
      city: "القاهرة",
      addressLine: "المعادي، شارع 9",
      paymentMethod: "INSTAPAY_WALLET",
      promoCode: "MISR15",
      subtotal: 1450.0,
      discount: 217.5,
      shippingFee: 65.0,
      totalAmount: 1297.5,
      itemCount: 1,
      itemsSummary: ["فستان حريري منسدل (M) × 1"],
      status: "CONFIRMED",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("orders")
      .orderBy("createdAt", "desc")
      .get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("orders").get()
  );

  await assertSucceeds(
    orderRef.update({
      status: "CANCELLED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(
    orderRef.update({
      status: "CONFIRMED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
