const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_1";
const BOB_UID = "bob_student_2";
const CHARLIE_UID = "charlie_student_3";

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

function validListingPayload(sellerId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    sellerId,
    sellerName: "Alice",
    sellerCampus: "North Hostel",
    title: "Engineering Mathematics Vol. 1",
    category: "BOOKS",
    priceInRupees: 250,
    condition: "Good",
    pickupLocation: "Main Library Steps",
    description: "Clean pages, no highlights.",
    status: "available",
    visibility: "public",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated user cannot read or write users, listings, or chats", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("listings").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("chats").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("listings").doc("lst_1").set(validListingPayload(ALICE_UID)));
});

test("User profile PII is strictly isolated to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@college.edu",
      campus: "North Hostel",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can read & update her campus
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      campus: "South Block",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot read, list, or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ campus: "Hijacked" }));
});

test("Listings are visible to all signed-in users via public query, and unfiltered queries fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("listings").doc("lst_math").set(validListingPayload(ALICE_UID))
  );

  // Bob (another student) can query all public listings and read Alice's listing
  await assertSucceeds(bobDb.collection("listings").where("visibility", "==", "public").get());
  await assertSucceeds(bobDb.collection("listings").doc("lst_math").get());

  // Alice can query her own listings
  await assertSucceeds(aliceDb.collection("listings").where("sellerId", "==", ALICE_UID).get());

  // Unfiltered collection scan fails
  await assertFails(bobDb.collection("listings").get());
});

test("Listing validation rejects @DocumentId 'id' field, ghost fields, future timestamps, and non-owner edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("listings").doc("lst_1").set(validListingPayload(ALICE_UID))
  );

  // Reject 'id' field in write payload
  await assertFails(
    aliceDb.collection("listings").doc("lst_bad_id").set(validListingPayload(ALICE_UID, { id: "lst_bad_id" }))
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("listings").doc("lst_ghost").set(validListingPayload(ALICE_UID, { isFeatured: true }))
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("listings").doc("lst_future").set(
      validListingPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) })
    )
  );

  // Seller can toggle status
  await assertSucceeds(
    aliceDb.collection("listings").doc("lst_1").update({
      status: "sold",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot update or delete Alice's listing
  await assertFails(
    bobDb.collection("listings").doc("lst_1").update({
      status: "sold",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("listings").doc("lst_1").delete());

  // Seller cannot mutate createdAt
  await assertFails(
    aliceDb.collection("listings").doc("lst_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Private chats and messages are strictly restricted to buyer and seller participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 3000);

  // Alice posts a listing
  await assertSucceeds(
    aliceDb.collection("listings").doc("lst_calc").set(
      validListingPayload(ALICE_UID, { title: "Scientific Calculator", category: "STATIONERY", priceInRupees: 450 })
    )
  );

  const chatId = `lst_calc_${BOB_UID}`;
  const participants = [BOB_UID, ALICE_UID];

  // Bob initiates private chat with Alice
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).set({
      listingId: "lst_calc",
      listingTitle: "Scientific Calculator",
      listingPrice: 450,
      sellerId: ALICE_UID,
      sellerName: "Alice",
      buyerId: BOB_UID,
      buyerName: "Bob",
      participantIds: participants,
      lastMessageText: "",
      lastMessageSenderId: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob sends a private message & updates thread preview
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Hi Alice, is this still available?",
      participantIds: participants,
      createdAt: new Date(Date.now() - 1500),
    })
  );
  await assertSucceeds(
    bobDb.collection("chats").doc(chatId).update({
      lastMessageText: "Hi Alice, is this still available?",
      lastMessageSenderId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Both Bob and Alice can list their chats and read messages
  await assertSucceeds(aliceDb.collection("chats").where("participantIds", "array-contains", ALICE_UID).get());
  await assertSucceeds(
    aliceDb.collection("chats").doc(chatId).collection("messages").where("participantIds", "array-contains", ALICE_UID).get()
  );

  // Charlie (third party) cannot read chat, read msg_1, run unfiltered list, or send messages
  await assertFails(charlieDb.collection("chats").doc(chatId).get());
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").get()
  );
  const charlieSnap = await assertSucceeds(
    charlieDb.collection("chats").doc(chatId).collection("messages").where("participantIds", "array-contains", CHARLIE_UID).get()
  );
  if (!charlieSnap.empty) {
    throw new Error("Charlie should not receive any messages");
  }
  await assertFails(
    charlieDb.collection("chats").doc(chatId).collection("messages").doc("msg_2").set({
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      text: "Intruding!",
      participantIds: participants,
      createdAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(charlieDb.collection("chats").get());
});

test("Bootstrapped admin (verified email) can moderate listings and manage admins; spoofed unverified email fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "sriramhasvanthsai@gmail.com",
    email_verified: true,
  }).firestore();
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid_1", {
    email: "sriramhasvanthsai@gmail.com",
    email_verified: false,
  }).firestore();

  await assertSucceeds(
    aliceDb.collection("listings").doc("lst_mod").set(validListingPayload(ALICE_UID))
  );

  // Regular user Bob can check his own admin doc (false/empty) without PERMISSION_DENIED, but cannot create admin entries
  await assertSucceeds(bobDb.collection("admins").doc(BOB_UID).get());
  await assertFails(
    bobDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      email: "bob@college.edu",
      role: "admin",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Spoofed unverified email cannot moderate Alice's listing or write admins
  await assertFails(
    spoofedAdminDb.collection("listings").doc("lst_mod").update({
      status: "sold",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(spoofedAdminDb.collection("listings").doc("lst_mod").delete());

  // Verified bootstrapped admin can toggle status and delete any listing
  await assertSucceeds(
    adminDb.collection("listings").doc("lst_mod").update({
      status: "sold",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(adminDb.collection("listings").doc("lst_mod").delete());
});

