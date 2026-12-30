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

test("Unauthenticated users are denied all reads and writes", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(db.collection("users").doc(ALICE_UID).collection("shoppingLists").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_1").set({
      userId: ALICE_UID,
      name: "Weekly Shop",
      themeKey: "emerald",
      iconKey: "basket",
      shoppingTypeKey: "food",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(db.collection("users").doc(ALICE_UID).collection("shoppingItems").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("menus").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("menuIngredients").get());
});

test("Owner can list empty user-scoped subcollections", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("shoppingLists").get());
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("shoppingItems").get());
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("menus").get());
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("menuIngredients").get());
});

test("Owner can create, update, and delete Food and COSHH shopping lists", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const listRef = db.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_1");

  await assertSucceeds(
    listRef.set({
      userId: ALICE_UID,
      name: "Sunday Roast",
      themeKey: "amber",
      iconKey: "dining",
      shoppingTypeKey: "food",
      linkedMenuId: "menu_1",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    listRef.update({
      name: "Sunday Roast Updated",
      shoppingTypeKey: "coshh",
      updatedAt: updated,
    })
  );

  // Reject invalid shoppingTypeKey
  await assertFails(
    listRef.update({
      shoppingTypeKey: "invalid",
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    listRef.update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Reject shadow/ghost field on create
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_bad").set({
      id: "list_bad",
      userId: ALICE_UID,
      name: "Bad",
      themeKey: "emerald",
      iconKey: "basket",
      shoppingTypeKey: "food",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_future").set({
      userId: ALICE_UID,
      name: "Future",
      themeKey: "emerald",
      iconKey: "basket",
      shoppingTypeKey: "food",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  await assertSucceeds(listRef.delete());
});

test("Owner can manage shopping items with UK supermarket £ prices", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const itemRef = db.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("item_1");

  await assertSucceeds(
    itemRef.set({
      userId: ALICE_UID,
      listId: "list_1",
      name: "Semi-skimmed milk",
      quantity: 2,
      checked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    itemRef.update({
      priceTesco: 1.55,
      priceAsda: 1.48,
      priceLidl: 1.39,
      priceMorrisons: 1.59,
      priceAldi: 1.35,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    itemRef.update({
      checked: true,
      quantity: 3,
      updatedAt: updated,
    })
  );

  // Reject negative price or out-of-range quantity
  await assertFails(
    itemRef.update({
      priceTesco: -1.0,
      updatedAt: updated,
    })
  );
  await assertFails(
    itemRef.update({
      quantity: 100,
      updatedAt: updated,
    })
  );

  await assertSucceeds(itemRef.delete());
});

test("Owner can manage menus and menu ingredients", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const updated = new Date(Date.now() - 1000);
  const menuRef = db.collection("users").doc(ALICE_UID).collection("menus").doc("menu_1");
  const ingRef = db.collection("users").doc(ALICE_UID).collection("menuIngredients").doc("ing_1");

  await assertSucceeds(
    menuRef.set({
      userId: ALICE_UID,
      name: "Monday Menu",
      dishesNote: "Cottage pie & greens",
      themeKey: "amber",
      linkedListId: "list_1",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    menuRef.update({
      name: "Monday Supper",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    ingRef.set({
      userId: ALICE_UID,
      menuId: "menu_1",
      name: "Beef mince",
      quantity: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(ingRef.delete());
  await assertSucceeds(menuRef.delete());
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_a").set({
      userId: ALICE_UID,
      name: "Alice List",
      themeKey: "emerald",
      iconKey: "basket",
      shoppingTypeKey: "food",
      createdAt: now,
      updatedAt: now,
    });
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("shoppingItems").doc("item_a").set({
      userId: ALICE_UID,
      listId: "list_a",
      name: "Tea bags",
      quantity: 1,
      checked: false,
      createdAt: now,
      updatedAt: now,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shoppingLists").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_a").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_a").update({ name: "Hijacked", updatedAt: now }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shoppingLists").doc("list_a").delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("shoppingItems").doc("item_a").get());
});
