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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Creator " + uid,
    photoUrl: "https://example.com/avatar.png",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validCloudProject(uid, ts, overrides = {}) {
  return {
    userId: uid,
    title: "Cyberpunk Neon Edit",
    aspectRatioName: "PORTRAIT_9_16",
    aspectRatioRatioText: "9:16",
    frameRateFps: 60,
    resolutionLabel: "1080p Full HD",
    durationMs: 12000,
    thumbnailColorHex: 0xff141424,
    clipCount: 3,
    trackCount: 2,
    createdAt: ts,
    updatedAt: ts,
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

// --- SECURITY BOUNDS: UNAUTHENTICATED ACCESS ---

test("Unauthenticated user: cannot read or write user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .set({ userId: ALICE_UID, displayName: "Anon" })
  );
});

test("Unauthenticated user: cannot list or read cloud projects", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .set(validCloudProject(ALICE_UID, new Date(Date.now() - 1000)));
  });

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("projects")
      .doc("proj_1")
      .get()
  );
});

// --- SECURITY BOUNDS: CROSS-USER ISOLATION ---

test("Authenticated user: cannot read, create, update, or delete another user's profile or projects", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .set(validUserProfile(BOB_UID, new Date(Date.now() - 1000)));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj_1")
      .set(validCloudProject(BOB_UID, new Date(Date.now() - 1000)));
  });

  const aliceCtx = testEnv.authenticatedContext(ALICE_UID);
  const aliceDb = aliceCtx.firestore();

  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("projects").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj_1")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj_1")
      .update({ title: "Hacked" })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj_1")
      .delete()
  );
});

test("Authenticated user: cannot list top-level users collection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").get());
});

// --- SCHEMA & ANTI-SPOOFING VALIDATION ---

test("Authenticated owner: can create and update their own UserProfile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, ts))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Director",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Authenticated owner: rejects UserProfile with mismatched userId or unknown fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProfile(ALICE_UID, ts),
      userId: BOB_UID,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validUserProfile(ALICE_UID, ts),
      isAdmin: true,
    })
  );
});

test("Authenticated owner: can create, list, rename, update, and delete CloudProject", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects")
    .doc("proj_cyber_01");

  const ts = new Date(Date.now() - 2000);
  await assertSucceeds(projRef.set(validCloudProject(ALICE_UID, ts)));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );

  // Rename action
  await assertSucceeds(
    projRef.update({
      title: "Neo-Tokyo Director Cut",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Full metadata + serialized timeline sync update
  await assertSucceeds(
    projRef.update({
      durationMs: 18500,
      clipCount: 6,
      trackCount: 3,
      projectJson: "{\"id\":\"proj_cyber_01\",\"tracks\":[]}",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(projRef.delete());
});

test("Authenticated owner: rejects CloudProject with immutable field mutation, ghost fields, invalid ID, or invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const projCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");
  const ts = new Date(Date.now() - 2000);

  // Invalid document ID containing disallowed characters
  await assertFails(
    projCol.doc("invalid.id$!").set(validCloudProject(ALICE_UID, ts))
  );

  // Missing required field
  const incomplete = validCloudProject(ALICE_UID, ts);
  delete incomplete.title;
  await assertFails(projCol.doc("proj_bad_1").set(incomplete));

  // Ghost field ("id" or extra field)
  await assertFails(
    projCol
      .doc("proj_bad_2")
      .set(validCloudProject(ALICE_UID, ts, { id: "proj_bad_2" }))
  );

  // Out-of-bounds frameRateFps
  await assertFails(
    projCol
      .doc("proj_bad_3")
      .set(validCloudProject(ALICE_UID, ts, { frameRateFps: 999 }))
  );

  // Future timestamp
  await assertFails(
    projCol.doc("proj_bad_4").set(
      validCloudProject(ALICE_UID, ts, {
        createdAt: new Date(Date.now() + 600000),
      })
    )
  );

  // Seed valid project, then attempt mutating createdAt and userId
  const validRef = projCol.doc("proj_valid_1");
  await assertSucceeds(validRef.set(validCloudProject(ALICE_UID, ts)));

  await assertFails(
    validRef.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    validRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

// --- VIDEO LIBRARY & ADMIN RULES TESTS ---

const ADMIN_KEY_PLAIN = "84yo9&j@e+n(s0d7u6mfrQ2lzh)ai3bct-gwkx5pb$#_1";

function validClipData(uid, ts, overrides = {}) {
  return {
    title: "Cinematic Drone Intro",
    description: "4K cinematic landscape aerial",
    category: "Cinematic",
    videoUrl: "https://example.com/videos/drone.mp4",
    sourceKind: "url",
    chunkCount: 0,
    fileSizeBytes: 12500000,
    durationMs: 8500,
    mimeType: "video/mp4",
    uploadedByUid: uid,
    visibility: "public",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Admin grant: invalid key rejected, valid key accepted", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date();

  // Wrong key
  await assertFails(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      keyProof: "wrong_password_123",
      createdAt: ts,
    })
  );

  // Impersonating someone else
  await assertFails(
    aliceDb.collection("admins").doc(BOB_UID).set({
      userId: BOB_UID,
      keyProof: ADMIN_KEY_PLAIN,
      createdAt: ts,
    })
  );

  // Correct key for own UID
  await assertSucceeds(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      keyProof: ADMIN_KEY_PLAIN,
      createdAt: ts,
    })
  );

  // Idempotent re-unlock for own UID (exercises allow update)
  await assertSucceeds(
    aliceDb.collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      keyProof: ADMIN_KEY_PLAIN,
      createdAt: new Date(Date.now() - 100),
    })
  );
});

test("Video Library: non-admin cannot add clips, admin can add, list, chunk-upload, edit, and delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 1000);

  // Make Alice an admin
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(ALICE_UID).set({
      userId: ALICE_UID,
      keyProof: ADMIN_KEY_PLAIN,
      createdAt: ts,
    });
  });

  // Non-admin Bob tries to create clip -> rejected
  await assertFails(
    bobDb.collection("video_library").doc("clip_1").set(validClipData(BOB_UID, ts))
  );

  // Admin Alice creates URL clip -> succeeds
  await assertSucceeds(
    aliceDb.collection("video_library").doc("clip_1").set(validClipData(ALICE_UID, ts))
  );

  // Filtered public list query succeeds; unfiltered collection list fails
  await assertSucceeds(
    bobDb.collection("video_library").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("video_library").get());

  // Both Alice and Bob can read public clip
  await assertSucceeds(bobDb.collection("video_library").doc("clip_1").get());
  await assertSucceeds(aliceDb.collection("video_library").doc("clip_1").get());

  // Non-admin Bob tries to edit clip -> rejected
  await assertFails(
    bobDb.collection("video_library").doc("clip_1").update({
      title: "Hacked Title",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin Alice edits title and category -> succeeds
  await assertSucceeds(
    aliceDb.collection("video_library").doc("clip_1").update({
      title: "Updated Aerial Drone Cut",
      category: "Action",
      description: "Updated description",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Empty chunks query with visibility filter succeeds before deleting URL clip
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_1")
      .collection("chunks")
      .where("visibility", "==", "public")
      .get()
  );

  // Admin Alice uploads a chunked clip (no videoUrl field) + chunk document
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_2")
      .collection("chunks")
      .doc("chunk_000")
      .set({
        index: 0,
        dataBase64: "AAAA",
        uploadedByUid: ALICE_UID,
        visibility: "public",
        createdAt: ts,
      })
  );
  const chunkClip = validClipData(ALICE_UID, ts, {
    sourceKind: "firestore_chunks",
    chunkCount: 1,
    fileSizeBytes: 3,
  });
  delete chunkClip.videoUrl;
  await assertSucceeds(
    aliceDb.collection("video_library").doc("clip_2").set(chunkClip)
  );

  // Signed-in Bob can list chunks using visibility filter; unfiltered fails
  await assertSucceeds(
    bobDb
      .collection("video_library")
      .doc("clip_2")
      .collection("chunks")
      .where("visibility", "==", "public")
      .get()
  );
  await assertFails(
    bobDb.collection("video_library").doc("clip_2").collection("chunks").get()
  );

  // Admin Alice uploads photo and audio metadata + 50 MB scale chunk bounds (index 105, 670k base64 chars)
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_photo")
      .set(
        validClipData(ALICE_UID, ts, {
          title: "Neon Sky Backdrop",
          category: "Photos",
          mimeType: "image/png",
          durationMs: 5000,
        })
      )
  );
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_audio")
      .set(
        validClipData(ALICE_UID, ts, {
          title: "Synthwave Bassline",
          category: "Audio",
          mimeType: "audio/mpeg",
          durationMs: 42000,
          sourceKind: "firestore_chunks",
          chunkCount: 105,
          fileSizeBytes: 52428800,
        })
      )
  );
  const largeBase64 = "A".repeat(670000);
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_audio")
      .collection("chunks")
      .doc("chunk_105")
      .set({
        index: 105,
        dataBase64: largeBase64,
        uploadedByUid: ALICE_UID,
        visibility: "public",
        createdAt: ts,
      })
  );
  // Chunk index > 120 must be rejected
  await assertFails(
    aliceDb
      .collection("video_library")
      .doc("clip_audio")
      .collection("chunks")
      .doc("chunk_121")
      .set({
        index: 121,
        dataBase64: "AAAA",
        uploadedByUid: ALICE_UID,
        visibility: "public",
        createdAt: ts,
      })
  );

  // Admin Alice deletes chunks & clips -> succeeds
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_audio")
      .collection("chunks")
      .doc("chunk_105")
      .delete()
  );
  await assertSucceeds(aliceDb.collection("video_library").doc("clip_audio").delete());
  await assertSucceeds(aliceDb.collection("video_library").doc("clip_photo").delete());
  await assertSucceeds(
    aliceDb
      .collection("video_library")
      .doc("clip_2")
      .collection("chunks")
      .doc("chunk_000")
      .delete()
  );
  await assertSucceeds(aliceDb.collection("video_library").doc("clip_2").delete());
  await assertSucceeds(aliceDb.collection("video_library").doc("clip_1").delete());
});

