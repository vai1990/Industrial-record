const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const LEAD_UID = "lead_electrician_01";
const COLLEAGUE_UID = "colleague_02";
const OUTSIDER_UID = "outsider_99";
const FACTORY_ID = "factory_main_01";
const JOIN_CODE = "ET4K9M";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
}

async function createFactoryAsLead(leadDb) {
  const ts = pastTime(5000);
  const batch = leadDb.batch();
  batch.set(leadDb.collection("factories").doc(FACTORY_ID), {
    name: "मुख्य प्लॅन्ट युनिट १",
    plantLocation: "पुणे MIDC",
    joinCode: JOIN_CODE,
    ownerId: LEAD_UID,
    memberUids: [LEAD_UID],
    createdAt: ts,
    updatedAt: ts,
  });
  batch.set(leadDb.collection("factory_invites").doc(JOIN_CODE), {
    factoryId: FACTORY_ID,
    factoryName: "मुख्य प्लॅन्ट युनिट १",
    ownerId: LEAD_UID,
    active: true,
    createdAt: ts,
  });
  batch.set(leadDb.collection("factories").doc(FACTORY_ID).collection("members").doc(LEAD_UID), {
    userId: LEAD_UID,
    displayName: "वैभव (इलेक्ट्रिशन)",
    role: "LEAD",
    designation: "मुख्य इलेक्ट्रिशन",
    joinCode: JOIN_CODE,
    joinedAt: ts,
    updatedAt: ts,
  });
  return batch.commit();
}

async function joinFactoryAsColleague(colleagueDb) {
  const ts = pastTime(3000);
  const batch = colleagueDb.batch();
  batch.set(colleagueDb.collection("factories").doc(FACTORY_ID).collection("members").doc(COLLEAGUE_UID), {
    userId: COLLEAGUE_UID,
    displayName: "संतोष पाटील",
    role: "COLLEAGUE",
    designation: "शिफ्ट सहकारी",
    joinCode: JOIN_CODE,
    joinedAt: ts,
    updatedAt: ts,
  });
  batch.update(leadlessRef(colleagueDb), {
    memberUids: [LEAD_UID, COLLEAGUE_UID],
    updatedAt: ts,
  });
  return batch.commit();
}

function leadlessRef(db) {
  return db.collection("factories").doc(FACTORY_ID);
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("factories").get());
  await assertFails(unauth.collection("factory_invites").doc(JOIN_CODE).get());
  await assertFails(unauth.collection("users").doc(LEAD_UID).get());
  await assertFails(
    unauth.collection("factories").doc(FACTORY_ID).collection("assets").get()
  );
});

test("Lead creates factory atomically, colleague joins via invite code, outsider blocked", async () => {
  const leadDb = testEnv.authenticatedContext(LEAD_UID).firestore();
  const colleagueDb = testEnv.authenticatedContext(COLLEAGUE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();

  // Lead creates factory + invite + LEAD member atomically
  await assertSucceeds(createFactoryAsLead(leadDb));

  // Unfiltered factories list must fail (rules are not filters)
  await assertFails(leadDb.collection("factories").get());

  // Filtered factories list matches Kotlin repository query
  await assertSucceeds(
    leadDb.collection("factories").where("memberUids", "array-contains", LEAD_UID).get()
  );

  // Listing invites must be forbidden
  await assertFails(colleagueDb.collection("factory_invites").get());

  // Exact invite get works for signed-in colleague
  await assertSucceeds(colleagueDb.collection("factory_invites").doc(JOIN_CODE).get());

  // Outsider cannot read factory or assets before joining
  await assertFails(outsiderDb.collection("factories").doc(FACTORY_ID).get());
  await assertFails(
    outsiderDb.collection("factories").doc(FACTORY_ID).collection("assets").get()
  );

  // Colleague cannot escalate role to LEAD on join
  const ts = pastTime(2000);
  const badBatch = colleagueDb.batch();
  badBatch.set(colleagueDb.collection("factories").doc(FACTORY_ID).collection("members").doc(COLLEAGUE_UID), {
    userId: COLLEAGUE_UID,
    displayName: "Bad Actor",
    role: "LEAD",
    joinCode: JOIN_CODE,
    joinedAt: ts,
    updatedAt: ts,
  });
  badBatch.update(leadlessRef(colleagueDb), {
    memberUids: [LEAD_UID, COLLEAGUE_UID],
    updatedAt: ts,
  });
  await assertFails(badBatch.commit());

  // Valid colleague join succeeds atomically
  await assertSucceeds(joinFactoryAsColleague(colleagueDb));

  // Joined colleague can now list factories with their uid filter
  await assertSucceeds(
    colleagueDb.collection("factories").where("memberUids", "array-contains", COLLEAGUE_UID).get()
  );
});

test("Private user profile PII is strictly owner-only", async () => {
  const leadDb = testEnv.authenticatedContext(LEAD_UID).firestore();
  const colleagueDb = testEnv.authenticatedContext(COLLEAGUE_UID).firestore();
  const ts = pastTime(2000);

  await assertSucceeds(
    leadDb.collection("users").doc(LEAD_UID).set({
      userId: LEAD_UID,
      displayName: "वैभव",
      email: "vaibhav@example.com",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(leadDb.collection("users").doc(LEAD_UID).get());
  await assertFails(colleagueDb.collection("users").doc(LEAD_UID).get());
  await assertFails(leadDb.collection("users").get());
});

test("Asset lifecycle, colleague fault report, electrician repair update, immutable history & terminal lock", async () => {
  const leadDb = testEnv.authenticatedContext(LEAD_UID).firestore();
  const colleagueDb = testEnv.authenticatedContext(COLLEAGUE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const ts = pastTime(4000);

  await assertSucceeds(createFactoryAsLead(leadDb));
  await assertSucceeds(joinFactoryAsColleague(colleagueDb));

  const factoryRef = leadDb.collection("factories").doc(FACTORY_ID);
  const cFactoryRef = colleagueDb.collection("factories").doc(FACTORY_ID);

  // Lead adds an electrical asset (NO @DocumentId `id` field)
  await assertSucceeds(
    factoryRef.collection("assets").doc("asset_1").set({
      assetCode: "MTR-104",
      name: "15 HP Induction Motor",
      category: "MOTOR",
      currentLocation: "Line 2 Compressor",
      status: "INSTALLED",
      serialNumber: "SN-4489",
      specs: "15 HP, 415V, 3-Phase",
      updatedByUid: LEAD_UID,
      updatedByName: "वैभव",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Reject ghost `id` field on create
  await assertFails(
    factoryRef.collection("assets").doc("asset_bad").set({
      id: "asset_bad",
      assetCode: "MTR-105",
      name: "Ghost ID",
      category: "MOTOR",
      currentLocation: "Store",
      status: "STORE",
      updatedByUid: LEAD_UID,
      updatedByName: "वैभव",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Colleague reports breakdown ticket + logs immutable history event
  await assertSucceeds(
    cFactoryRef.collection("tickets").doc("ticket_1").set({
      assetId: "asset_1",
      assetCode: "MTR-104",
      assetName: "15 HP Induction Motor",
      status: "REPORTED",
      priority: "CRITICAL",
      removedFromLocation: "Line 2 Compressor",
      faultDescription: "Bearing noise and overheating",
      reportedByUid: COLLEAGUE_UID,
      reportedByName: "संतोष",
      repairCostInr: 0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Outsider cannot read tickets
  await assertFails(
    outsiderDb.collection("factories").doc(FACTORY_ID).collection("tickets").get()
  );

  // Lead updates repair dispatch details
  await assertSucceeds(
    factoryRef.collection("tickets").doc("ticket_1").update({
      status: "SENT_FOR_REPAIR",
      vendorOrDestination: "Shree Ganesh Rewinding",
      workRequired: "Replace bearing & coil varnish",
      expectedReturnDate: "2026-12-25",
      dispatchDate: "2026-12-19",
      repairCostInr: 3500,
      assignedToUid: LEAD_UID,
      assignedToName: "वैभव",
      updatedAt: pastTime(1000),
    })
  );

  // Cannot mutate future timestamp
  await assertFails(
    factoryRef.collection("tickets").doc("ticket_1").update({
      repairNotes: "Future ts",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable history event creation succeeds; update/delete fail
  await assertSucceeds(
    factoryRef.collection("history").doc("evt_1").set({
      assetId: "asset_1",
      assetCode: "MTR-104",
      assetName: "15 HP Induction Motor",
      ticketId: "ticket_1",
      eventType: "SENT_FOR_REPAIR",
      fromLocation: "Line 2 Compressor",
      toLocation: "Shree Ganesh Rewinding",
      summary: "Sent for bearing & rewinding",
      expectedReturnDate: "2026-12-25",
      performedByUid: LEAD_UID,
      performedByName: "वैभव",
      performedByRole: "LEAD",
      createdAt: pastTime(1000),
    })
  );
  await assertFails(
    factoryRef.collection("history").doc("evt_1").update({ summary: "Tampered" })
  );
  await assertFails(factoryRef.collection("history").doc("evt_1").delete());

  // Close ticket -> terminal state lock prevents any further updates
  await assertSucceeds(
    factoryRef.collection("tickets").doc("ticket_1").update({
      status: "CLOSED",
      reinstalledLocation: "Line 3 Pump",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    factoryRef.collection("tickets").doc("ticket_1").update({
      repairNotes: "Should be locked",
      updatedAt: pastTime(100),
    })
  );
  await assertFails(factoryRef.collection("tickets").doc("ticket_1").delete());

  // Colleague cannot delete asset; owner can
  await assertFails(cFactoryRef.collection("assets").doc("asset_1").delete());
  await assertSucceeds(factoryRef.collection("assets").doc("asset_1").delete());
});
