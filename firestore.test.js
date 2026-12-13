const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const DATABASE_ID = "ai-studio-android-cast5stu-c07de8bd-9208-4eca-9bc4-8008ca882698";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      databaseId: DATABASE_ID,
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

test("Unauthenticated user cannot read or write any user profile, ticket, or AI report", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("support_tickets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("ai_reports").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner can create, update, and delete own UserProfile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice Creator",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update of mutable fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Studio",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field / immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Bob cannot read, list, update, or delete Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked", updatedAt: new Date(Date.now() - 500) }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());

  // Alice can delete her own profile
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Support tickets: owner can create, list, delete own tickets; invalid/future/cross-user rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("ticket_1").set({
      userId: ALICE_UID,
      category: "upload_issue",
      subject: "Upload stalled on channel 2",
      message: "Video upload gets stuck at 45 percent on slow mobile data.",
      contactEmail: "alice@example.com",
      status: "open",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner list query succeeds (even before or after items exist)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("support_tickets").orderBy("createdAt", "desc").get()
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("ticket_future").set({
      userId: ALICE_UID,
      category: "general",
      subject: "Future timestamp attack",
      message: "Attempting to spoof server timestamp into the future.",
      contactEmail: "alice@example.com",
      status: "open",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user read/list/create/delete rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("support_tickets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("ticket_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("ticket_1").delete());

  // Owner delete (during account deletion) succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("support_tickets").doc("ticket_1").delete()
  );
});

test("AI reports: owner can create, list, delete own reports; cross-user and invalid reason rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("rep_1").set({
      userId: ALICE_UID,
      source: "ai_coach",
      reason: "inappropriate",
      contentExcerpt: "Sample flagged response excerpt",
      details: "Contains misleading YouTube policy advice.",
      status: "submitted",
      createdAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").get()
  );

  // Invalid reason rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("rep_bad").set({
      userId: ALICE_UID,
      source: "ai_coach",
      reason: "invalid_enum",
      contentExcerpt: "Sample",
      details: "",
      status: "submitted",
      createdAt: ts,
    })
  );

  // Cross-user access rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_reports").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("rep_1").delete());

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("ai_reports").doc("rep_1").delete()
  );
});

test("Kaizen reviews: owner can submit, list, mark implemented once, and delete; invalid/terminal/cross-user rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("kz_1").set({
      userId: ALICE_UID,
      reviewerName: "Rahul Kumar",
      pillar: "ui_ux",
      currentIssue: "Title box clipped long text horizontally",
      proposedImprovement: "Auto-expand title box vertically like YouTube Studio",
      expectedBenefit: "Easier cursor placement and faster editing",
      status: "submitted",
      updateVersion: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // List query mirrors repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").orderBy("createdAt", "desc").get()
  );

  // Unauthenticated or cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("kz_1").update({
      status: "implemented",
      updateVersion: "v1.5",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot create directly as implemented or modify immutable fields
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("kz_bad").set({
      userId: ALICE_UID,
      reviewerName: "Rahul",
      pillar: "ui_ux",
      currentIssue: "Issue description",
      proposedImprovement: "Direct implemented attempt",
      expectedBenefit: "",
      status: "implemented",
      updateVersion: "v1.0",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Owner can mark submitted review as implemented
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("kz_1").update({
      status: "implemented",
      updateVersion: "v2.0",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state lock: once implemented, further updates are rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("kz_1").update({
      status: "implemented",
      updateVersion: "v2.1",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner delete succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("kz_1").delete()
  );
});

test("App reviews with attached image: valid bounded imageBase64 succeeds; oversized or non-string rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("rev_img_1").set({
      userId: ALICE_UID,
      reviewerName: "Aman Verma",
      pillar: "ui_ux",
      currentIssue: "Share button slightly small",
      proposedImprovement: "Make share and review buttons clearer with screenshot preview",
      expectedBenefit: "Faster bug reporting",
      imageBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg==",
      status: "submitted",
      updateVersion: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Oversized imageBase64 (> 280000 chars) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("rev_img_too_big").set({
      userId: ALICE_UID,
      reviewerName: "Aman Verma",
      pillar: "ui_ux",
      currentIssue: "Too big image test",
      proposedImprovement: "Testing size guard on review screenshot attachment",
      expectedBenefit: "",
      imageBase64: "A".repeat(280001),
      status: "submitted",
      updateVersion: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Non-string imageBase64 rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("kaizen_reviews").doc("rev_img_bad_type").set({
      userId: ALICE_UID,
      reviewerName: "Aman Verma",
      pillar: "ui_ux",
      currentIssue: "Bad type image test",
      proposedImprovement: "Testing type guard on review screenshot attachment",
      expectedBenefit: "",
      imageBase64: 12345,
      status: "submitted",
      updateVersion: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Community reviews: any signed-in user can view and atomically upvote/unvote; spoofing and non-author edit/delete fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  // Unauthenticated read fails
  await assertFails(unauthDb.collection("community_reviews").get());

  // Alice creates a shared community review
  const reviewRefAlice = aliceDb.collection("community_reviews").doc("comm_1");
  await assertSucceeds(
    reviewRefAlice.set({
      userId: ALICE_UID,
      reviewerName: "Alice Creator",
      pillar: "upload_speed",
      currentIssue: "Need faster thumbnail check",
      proposedImprovement: "Show thumbnail size warning before upload starts",
      expectedBenefit: "Saves failed uploads",
      status: "submitted",
      updateVersion: "",
      upvoteCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can list & read community reviews
  await assertSucceeds(bobDb.collection("community_reviews").orderBy("createdAt", "desc").get());
  await assertSucceeds(bobDb.collection("community_reviews").doc("comm_1").get());

  // Bob cannot modify Alice's text, mark shipped, or delete Alice's review
  await assertFails(
    bobDb.collection("community_reviews").doc("comm_1").update({
      status: "implemented",
      updateVersion: "v9.9",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("community_reviews").doc("comm_1").delete());

  // Bob CANNOT spoof upvoteCount directly without creating upvotes/bob in the same batch
  await assertFails(
    bobDb.collection("community_reviews").doc("comm_1").update({
      upvoteCount: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob atomically upvotes via batch (review +1 + upvotes/bob + users/bob/review_upvotes/comm_1)
  const upvoteTime = new Date(Date.now() - 1000);
  const upBatch = bobDb.batch();
  upBatch.update(bobDb.collection("community_reviews").doc("comm_1"), {
    upvoteCount: 1,
    updatedAt: upvoteTime,
  });
  upBatch.set(bobDb.collection("community_reviews").doc("comm_1").collection("upvotes").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: upvoteTime,
  });
  upBatch.set(bobDb.collection("users").doc(BOB_UID).collection("review_upvotes").doc("comm_1"), {
    userId: BOB_UID,
    reviewId: "comm_1",
    createdAt: upvoteTime,
  });
  await assertSucceeds(upBatch.commit());

  // Bob cannot upvote twice (+1 again fails because upvotes/bob already exists)
  const dupBatch = bobDb.batch();
  dupBatch.update(bobDb.collection("community_reviews").doc("comm_1"), {
    upvoteCount: 2,
    updatedAt: new Date(Date.now() - 500),
  });
  dupBatch.set(bobDb.collection("community_reviews").doc("comm_1").collection("upvotes").doc(BOB_UID), {
    userId: BOB_UID,
    createdAt: new Date(Date.now() - 500),
  });
  await assertFails(dupBatch.commit());

  // Bob atomically removes his upvote
  const downTime = new Date(Date.now() - 400);
  const downBatch = bobDb.batch();
  downBatch.update(bobDb.collection("community_reviews").doc("comm_1"), {
    upvoteCount: 0,
    updatedAt: downTime,
  });
  downBatch.delete(bobDb.collection("community_reviews").doc("comm_1").collection("upvotes").doc(BOB_UID));
  downBatch.delete(bobDb.collection("users").doc(BOB_UID).collection("review_upvotes").doc("comm_1"));
  await assertSucceeds(downBatch.commit());

  // Alice marks her own review shipped once, then deletes it
  await assertSucceeds(
    reviewRefAlice.update({
      status: "implemented",
      updateVersion: "v2.2",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(reviewRefAlice.delete());
});


