const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function pastDate(msOffset = 2000) {
  return new Date(Date.now() - msOffset);
}

test("Unauthenticated user: cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertFails(unauthDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "Alice",
      authorHandle: "@alice",
      content: "Hello",
      category: "विचार",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Private PII account isolation: owner only, no cross-user reads or writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob cannot read or overwrite Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      email: "hacked@example.com",
      updatedAt: pastDate(1000),
    })
  );
  // List on /users is blocked
  await assertFails(aliceDb.collection("users").get());
});

test("Public profiles: Kotlin create, owner edit, ghost-field rejection, and unfiltered list rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "अलिसा वर्मा",
      handle: "@alisa_v",
      bio: "कहानीकार एवं फ़ोटोग्राफ़र",
      visibility: "public",
      postsCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ghost field / shadow update must fail
  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "अलिसा",
      isVerified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "अलिसा शर्मा",
      handle: "@alisa_sharma",
      bio: "जयपुर से कहानियाँ",
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot edit Alice's profile
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: pastDate(500),
    })
  );

  // Filtered list query succeeds; unfiltered list fails
  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("public_profiles").get());
});

test("Posts: create, edit, delete, invalid category/future timestamp rejection, and filtered query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(5000);

  // Reject post with @DocumentId `id` field inside body
  await assertFails(
    aliceDb.collection("posts").doc("post_bad_id").set({
      id: "post_bad_id",
      authorId: ALICE_UID,
      authorName: "अलिसा",
      authorHandle: "@alisa",
      content: "नमस्ते विजय मीडिया!",
      category: "विचार",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject post with tampered future timestamp
  await assertFails(
    aliceDb.collection("posts").doc("post_future").set({
      authorId: ALICE_UID,
      authorName: "अलिसा",
      authorHandle: "@alisa",
      content: "भविष्य की पोस्ट",
      category: "विचार",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: ts,
    })
  );

  // Valid Kotlin post creation
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").set({
      authorId: ALICE_UID,
      authorName: "अलिसा",
      authorHandle: "@alisa",
      content: "जयपुर की सुनहरी शाम और गर्म चाय!",
      category: "यात्रा",
      visibility: "public",
      presetImageKey: "jaipur",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can query public posts with matching filter, cannot run unfiltered query
  await assertSucceeds(bobDb.collection("posts").where("visibility", "==", "public").get());
  await assertFails(bobDb.collection("posts").get());

  // Bob cannot edit or delete Alice's post
  await assertFails(
    bobDb.collection("posts").doc("post_1").update({
      content: "Hijacked content",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(bobDb.collection("posts").doc("post_1").delete());

  // Alice can edit her own post (preserving createdAt & authorId)
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_1").update({
      content: "जयपुर की सुनहरी शाम!",
      category: "फ़ोटोग्राफ़ी",
      visibility: "public",
      updatedAt: pastDate(500),
    })
  );

  // Immutable createdAt mutation fails
  await assertFails(
    aliceDb.collection("posts").doc("post_1").update({
      createdAt: pastDate(100),
      updatedAt: pastDate(100),
    })
  );

  // Alice can delete her own post
  await assertSucceeds(aliceDb.collection("posts").doc("post_1").delete());
});

test("Atomic Like/Unlike, Comments, Bookmarks, and Follow batches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  // Seed both public profiles and a post by Alice
  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "अलिसा",
      handle: "@alisa",
      bio: "",
      visibility: "public",
      postsCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    bobDb.collection("public_profiles").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "बॉब",
      handle: "@bob_dev",
      bio: "",
      visibility: "public",
      postsCount: 0,
      followersCount: 0,
      followingCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    aliceDb.collection("posts").doc("post_abc").set({
      authorId: ALICE_UID,
      authorName: "अलिसा",
      authorHandle: "@alisa",
      content: "विजय मीडिया पर स्वागत है!",
      category: "विचार",
      visibility: "public",
      likesCount: 0,
      commentsCount: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Standalone likesCount inflation without atomic like doc must FAIL
  await assertFails(
    bobDb.collection("posts").doc("post_abc").update({
      likesCount: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Atomic Like batch by Bob succeeds
  const likeBatch = bobDb.batch();
  likeBatch.set(bobDb.collection("posts").doc("post_abc").collection("likes").doc(BOB_UID), {
    userId: BOB_UID,
    postId: "post_abc",
    postVisibility: "public",
    createdAt: pastDate(1000),
  });
  likeBatch.set(bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_abc"), {
    postId: "post_abc",
    createdAt: pastDate(1000),
  });
  likeBatch.update(bobDb.collection("posts").doc("post_abc"), {
    likesCount: 1,
    updatedAt: pastDate(1000),
  });
  await assertSucceeds(likeBatch.commit());

  // Atomic Unlike batch by Bob succeeds
  const unlikeBatch = bobDb.batch();
  unlikeBatch.delete(bobDb.collection("posts").doc("post_abc").collection("likes").doc(BOB_UID));
  unlikeBatch.delete(bobDb.collection("users").doc(BOB_UID).collection("liked_posts").doc("post_abc"));
  unlikeBatch.update(bobDb.collection("posts").doc("post_abc"), {
    likesCount: 0,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(unlikeBatch.commit());

  // Comment creation + counter batch succeeds
  const commentBatch = bobDb.batch();
  commentBatch.set(bobDb.collection("posts").doc("post_abc").collection("comments").doc("c_1"), {
    postId: "post_abc",
    authorId: BOB_UID,
    authorName: "बॉब",
    authorHandle: "@bob_dev",
    text: "बहुत बढ़िया पोस्ट!",
    postVisibility: "public",
    createdAt: pastDate(500),
    updatedAt: pastDate(500),
  });
  commentBatch.update(bobDb.collection("posts").doc("post_abc"), {
    commentsCount: 1,
    updatedAt: pastDate(500),
  });
  await assertSucceeds(commentBatch.commit());

  // Comment query matching Kotlin
  await assertSucceeds(
    aliceDb
      .collection("posts")
      .doc("post_abc")
      .collection("comments")
      .where("postVisibility", "==", "public")
      .get()
  );

  // User-scoped bookmark & liked_posts reads succeed for owner, fail for other user
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("bookmarks").doc("post_abc").set({
      postId: "post_abc",
      createdAt: pastDate(500),
    })
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("bookmarks").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("bookmarks").get());

  // Atomic Follow batch (Bob follows Alice)
  const followBatch = bobDb.batch();
  followBatch.set(bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID), {
    targetUserId: ALICE_UID,
    createdAt: pastDate(400),
  });
  followBatch.update(bobDb.collection("public_profiles").doc(BOB_UID), {
    followingCount: 1,
    updatedAt: pastDate(400),
  });
  followBatch.update(bobDb.collection("public_profiles").doc(ALICE_UID), {
    followersCount: 1,
    updatedAt: pastDate(400),
  });
  await assertSucceeds(followBatch.commit());

  // Standalone followersCount tampering without following doc fails
  await assertFails(
    bobDb.collection("public_profiles").doc(ALICE_UID).update({
      followersCount: 99,
      updatedAt: pastDate(200),
    })
  );
});
