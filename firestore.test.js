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
const ADMIN_EMAIL = "darkshinra154@gmail.com";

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

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users_public").where("banned", "==", false).get());
  await assertFails(unauthDb.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());
  await assertFails(unauthDb.collection("statuses").where("active", "==", true).get());
  await assertFails(unauthDb.collection("broadcasts").where("published", "==", true).get());
  await assertFails(
    unauthDb.collection("users_public").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Hey",
      online: true,
      verified: false,
      banned: false,
      lastSeen: pastDate(),
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("Public user profile: create, update, shadow update rejection, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  // Valid create
  await assertSucceeds(
    aliceDb.collection("users_public").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Available",
      online: true,
      verified: false,
      banned: false,
      lastSeen: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-verification privilege escalation
  await assertFails(
    bobDb.collection("users_public").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      about: "Hacker",
      online: true,
      verified: true,
      banned: false,
      lastSeen: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject shadow update with ghost field or verified escalation
  await assertFails(
    aliceDb.collection("users_public").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users_public").doc(ALICE_UID).update({
      ghostField: "hack",
      updatedAt: pastDate(1000),
    })
  );

  // Valid owner update
  await assertSucceeds(
    aliceDb.collection("users_public").doc(ALICE_UID).update({
      about: "Busy",
      updatedAt: pastDate(1000),
    })
  );

  // Bob cannot modify Alice's profile
  await assertFails(
    bobDb.collection("users_public").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: pastDate(1000),
    })
  );

  // Filtered list query succeeds; unfiltered fails
  await assertSucceeds(
    bobDb.collection("users_public").where("banned", "==", false).get()
  );
  await assertFails(bobDb.collection("users_public").get());
});

test("Private user PII and ServerNodeConfig isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastDate();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "ar",
      aiAssistantEnabled: true,
      smartRepliesEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's private PII doc
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Server config under user's own subtree
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("server_config").doc("primary").set({
      userId: ALICE_UID,
      nodeName: "Wasil Node 01",
      aiPersona: "Helpful Arabic assistant",
      smartRepliesEnabled: true,
      autoTranslateEnabled: false,
      targetLanguage: "ar",
      moderationKeywords: "spam,scam",
      maintenanceMode: false,
      webhookEndpoint: "https://api.example.com/hook",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("server_config").doc("primary").get()
  );
});

test("Chats and messages: member-scoped queries, parent existence check, and timestamp bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = pastDate(10000);

  // Create chat between Alice and Bob
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      title: "Alice & Bob",
      chatType: "DIRECT",
      memberUids: [ALICE_UID, BOB_UID],
      peerName: "Bob",
      createdBy: ALICE_UID,
      lastMessageText: "",
      lastMessageSenderId: "",
      pinned: false,
      muted: false,
      unreadCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Client query alignment
  await assertSucceeds(
    bobDb.collection("chats").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("chats").get());
  await assertFails(charlieDb.collection("chats").doc("chat_ab").get());

  // Send message inside existing chat
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").set({
      chatId: "chat_ab",
      authorUid: ALICE_UID,
      senderName: "Alice",
      senderRole: "USER",
      text: "Marhaba Bob!",
      messageType: "TEXT",
      voiceDurationSec: 0,
      status: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Send interactive POLL message inside existing chat
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_poll").set({
      chatId: "chat_ab",
      authorUid: ALICE_UID,
      senderName: "Alice",
      senderRole: "USER",
      text: "[POLL]|Best time?|Morning|Evening",
      messageType: "POLL",
      voiceDurationSec: 0,
      status: "DELIVERED",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_future").set({
      chatId: "chat_ab",
      authorUid: ALICE_UID,
      senderName: "Alice",
      senderRole: "USER",
      text: "Future",
      messageType: "TEXT",
      voiceDurationSec: 0,
      status: "SENT",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Bob can query messages where memberUids contains BOB_UID; Charlie cannot read msg_1, unfiltered, or Alice's messages
  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages")
      .where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages").get()
  );
  await assertFails(
    charlieDb.collection("chats").doc("chat_ab").collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Reject orphan message write on nonexistent chat
  await assertFails(
    aliceDb.collection("chats").doc("missing_chat").collection("messages").doc("msg_orphan").set({
      chatId: "missing_chat",
      authorUid: ALICE_UID,
      senderName: "Alice",
      senderRole: "USER",
      text: "Orphan",
      messageType: "TEXT",
      voiceDurationSec: 0,
      status: "SENT",
      memberUids: [ALICE_UID],
      createdAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
});

test("Admin email spoofing blocked; verified admin email has moderation powers", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  const realAdminDb = testEnv.authenticatedContext("admin_uid", {
    email: ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users_public").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      about: "Hey",
      online: true,
      verified: false,
      banned: false,
      lastSeen: now,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Spoofed unverified email cannot verify/ban or list all
  await assertFails(
    spoofedAdminDb.collection("users_public").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Real verified admin can verify user
  await assertSucceeds(
    realAdminDb.collection("users_public").doc(ALICE_UID).update({
      verified: true,
      updatedAt: pastDate(1000),
    })
  );

  // Report terminal state locking
  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterUid: ALICE_UID,
      targetChatId: "chat_ab",
      reason: "Spam links",
      severity: "MEDIUM",
      status: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    realAdminDb.collection("reports").doc("rep_1").update({
      status: "RESOLVED",
      updatedAt: pastDate(1000),
    })
  );

  // Alice cannot reopen a RESOLVED report
  await assertFails(
    aliceDb.collection("reports").doc("rep_1").update({
      status: "OPEN",
      updatedAt: pastDate(500),
    })
  );
});
