const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_123";
const BOB = "bob_456";

const [host, portStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const port = parseInt(portStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host, port },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user is denied on private collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("notes").get());
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("usernames").doc("alice_dev").get());
});

test("Owner can create, read, and update private profile and username", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      email: "alice@example.com",
      displayName: "Alice",
      username: "alice_dev",
      bio: "Designer",
      photoUrl: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user PII read denied
  await assertFails(bobDb.collection("users").doc(ALICE).get());

  // Public username lookup works via get only (no list)
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_dev").set({
      userId: ALICE,
      displayName: "Alice",
      username: "alice_dev",
      photoUrl: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("usernames").doc("alice_dev").get());
  // Bounded prefix search succeeds; unbounded list denied
  await assertSucceeds(
    bobDb
      .collection("usernames")
      .orderBy("username")
      .startAt("ali")
      .endAt("ali\uf8ff")
      .limit(12)
      .get()
  );
  await assertFails(bobDb.collection("usernames").get());
});

test("Owner creates note, queries via memberUids, and shares with editor", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("notes").doc("note_1").set({
      ownerId: ALICE,
      memberUids: [ALICE],
      editorUids: [ALICE],
      viewerUids: [],
      collaboratorProfiles: [],
      title: "Design Sprint Lecture",
      noteType: "text",
      colorTheme: "#F5EED8",
      favorite: true,
      important: true,
      pinned: true,
      slidePagesEnabled: true,
      pageCount: 2,
      blocks: [],
      checklistItems: [],
      strokes: [],
      shapes: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Filtered query matching Kotlin repository succeeds; unfiltered fails
  await assertSucceeds(aliceDb.collection("notes").where("memberUids", "array-contains", ALICE).get());
  await assertFails(aliceDb.collection("notes").get());

  // Bob cannot read private note before invite
  await assertFails(bobDb.collection("notes").doc("note_1").get());

  // Owner invites Bob as editor
  await assertSucceeds(
    aliceDb.collection("notes").doc("note_1").update({
      memberUids: [ALICE, BOB],
      editorUids: [ALICE, BOB],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can now read & edit title, but CANNOT hijack ownerId or delete
  await assertSucceeds(bobDb.collection("notes").doc("note_1").get());
  await assertSucceeds(
    bobDb.collection("notes").doc("note_1").update({
      title: "Design Sprint Updated by Bob",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("notes").doc("note_1").delete());
  await assertFails(
    bobDb.collection("notes").doc("note_1").update({
      ownerId: BOB,
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Rejects ghost fields and future timestamps on notes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const future = new Date(Date.now() + 120000);
  const now = new Date(Date.now() - 1000);

  await assertFails(
    aliceDb.collection("notes").doc("note_bad").set({
      ownerId: ALICE,
      memberUids: [ALICE],
      editorUids: [ALICE],
      title: "Bad",
      noteType: "text",
      colorTheme: "#F5EED8",
      favorite: false,
      important: false,
      pinned: false,
      slidePagesEnabled: false,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("notes").doc("note_future").set({
      ownerId: ALICE,
      memberUids: [ALICE],
      editorUids: [ALICE],
      title: "Future",
      noteType: "text",
      colorTheme: "#F5EED8",
      favorite: false,
      important: false,
      pinned: false,
      slidePagesEnabled: false,
      createdAt: future,
      updatedAt: future,
    })
  );
});

test("Verified admin can list and edit any user account while regular user cannot", async () => {
  const now = new Date(Date.now() - 2000);
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ownerDb = testEnv
    .authenticatedContext("owner_1", {
      email: "spectralfoodsaversidp@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).set({
      userId: ALICE,
      email: "alice@example.com",
      displayName: "Alice",
      username: "alice_dev",
      bio: "Designer",
      photoUrl: "",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("usernames").doc("alice_dev").set({
      userId: ALICE,
      displayName: "Alice",
      username: "alice_dev",
      photoUrl: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Regular user cannot list or edit Alice's account
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner grants Bob admin role
  await assertSucceeds(
    ownerDb.collection("admins").doc(BOB).set({
      userId: BOB,
      displayName: "Bob Admin",
      username: "bob_admin",
      role: "admin",
      grantedBy: "owner",
      createdAt: now,
    })
  );

  // Admin Bob can list all users and edit Alice's account & username
  await assertSucceeds(bobDb.collection("users").get());
  await assertSucceeds(
    bobDb.collection("users").doc(ALICE).update({
      displayName: "Alice Verified",
      accountStatus: "verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("usernames").doc("alice_dev").update({
      displayName: "Alice Verified",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
