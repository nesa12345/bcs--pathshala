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

test("Unauthenticated user cannot read or write any study document", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("subjects").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_1").set({
      title: "Bangla",
      code: "BAN",
      colorKey: "EMERALD",
      iconKey: "BOOK",
      orderIndex: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, update, list, and delete profile and subjects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Tasfia",
      starterSeeded: true,
      fontScale: 1.0,
      preferSerifBengali: false,
      streakCount: 3,
      dailyGoal: 20,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject listing users collection
  await assertFails(aliceDb.collection("users").get());

  // Valid subject create (no `id` key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_bangla").set({
      title: "বাংলা সাহিত্য",
      subtitle: "Bangla Literature",
      code: "BAN",
      colorKey: "CORAL",
      iconKey: "BOOK",
      orderIndex: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Empty or populated subcollection list allowed for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").get()
  );

  // Partial update preserves createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_bangla").update({
      title: "বাংলা ভাষা ও সাহিত্য",
      updatedAt: now,
    })
  );

  // Reject changing createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_bangla").update({
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject ghost field / @DocumentId `id` field on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("subjects").doc("sub_bad").set({
      id: "sub_bad",
      title: "Extra ID",
      code: "BAD",
      colorKey: "INDIGO",
      iconKey: "BOOK",
      orderIndex: 1,
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_1").set({
      subjectId: "sub_1",
      topicId: "top_1",
      front: "গীতাঞ্জলি কত সালে প্রকাশিত হয়?",
      back: "১৯১০ সালে",
      badge: "বাংলা সাহিত্য",
      colorKey: "CORAL",
      mastery: "NEW",
      reviewCount: 0,
      correctCount: 0,
      streakCount: 0,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("flashcards").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_1").update({
      mastery: "MASTERED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Study tables, slides, sources, and flashcards validate schemas and timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 120000);

  // Table with native columns and row maps
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tables").doc("tbl_1").set({
      subjectId: "sub_bangla",
      topicId: "top_rabindra",
      title: "রবীন্দ্রনাথের সাহিত্যকর্ম",
      description: "গুরুত্বপূর্ণ কাব্যগ্রন্থ ও উপন্যাস",
      columns: ["রচনার নাম", "ধরন", "প্রকাশকাল"],
      rows: [
        { cells: ["গীতাঞ্জলি", "কাব্যগ্রন্থ", "১৯১০"] },
        { cells: ["শেষের কবিতা", "উপন্যাস", "১৯২৯"] },
      ],
      orderIndex: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Slide
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("slides").doc("sld_1").set({
      subjectId: "sub_bangla",
      topicId: "top_rabindra",
      badge: "SLIDE 01",
      orderIndex: 0,
      title: "জীবনী ও নোবেল পুরস্কার",
      body: "১৮৬১ সালে জন্ম, ১৯১৩ সালে গীতাঞ্জলির জন্য নোবেল পুরস্কার।",
      highlight: "বিসিএস পরীক্ষায় অত্যন্ত গুরুত্বপূর্ণ",
      colorKey: "AMBER",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Video source
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("sources").doc("src_1").set({
      subjectId: "sub_bangla",
      topicId: "top_rabindra",
      title: "রবীন্দ্রনাথ লেকচার ভিডিও",
      kind: "VIDEO",
      url: "https://www.youtube.com/results?search_query=Rabindranath+BCS",
      duration: "24 min",
      orderIndex: 0,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("slides").doc("sld_future").set({
      subjectId: "sub_bangla",
      topicId: "top_rabindra",
      badge: "SLIDE 02",
      orderIndex: 1,
      title: "Future",
      body: "Should fail",
      colorKey: "CYAN",
      createdAt: future,
      updatedAt: future,
    })
  );

  // Reject invalid flashcard mastery enum
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("flashcards").doc("fc_bad").set({
      subjectId: "sub_bangla",
      topicId: "top_rabindra",
      front: "Q",
      back: "A",
      badge: "TEST",
      colorKey: "CYAN",
      mastery: "INVALID_STATE",
      reviewCount: 0,
      correctCount: 0,
      streakCount: 0,
      createdAt: past,
      updatedAt: past,
    })
  );
});
