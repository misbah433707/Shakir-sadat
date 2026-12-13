const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "misbahullahsadat2@gmail.com";
const ADMIN_UID = "admin_uid_1";
const MANAGER_UID = "manager_uid_1";
const EMPLOYEE_UID = "employee_uid_1";
const OUTSIDER_UID = "outsider_uid_1";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msOffset = 5000) {
  return new Date(Date.now() - msOffset);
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("projects").get());
  await assertFails(unauth.collection("expenses").get());
  await assertFails(unauth.collection("users").get());
  await assertFails(
    unauth.collection("users").doc(EMPLOYEE_UID).set({
      userId: EMPLOYEE_UID,
      fullName: "Ahmad",
      jobTitle: "Engineer",
      role: "employee",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User profile: self-create employee allowed, role self-escalation rejected, PII isolated", async () => {
  const empDb = testEnv.authenticatedContext(EMPLOYEE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  // Employee cannot self-assign admin or manager role
  await assertFails(
    empDb.collection("users").doc(EMPLOYEE_UID).set({
      userId: EMPLOYEE_UID,
      fullName: "Karim Khan",
      jobTitle: "Site Worker",
      role: "admin",
      active: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Valid employee profile creation succeeds
  const created = pastDate(10000);
  await assertSucceeds(
    empDb.collection("users").doc(EMPLOYEE_UID).set({
      userId: EMPLOYEE_UID,
      fullName: "Karim Khan",
      jobTitle: "Site Engineer",
      department: "Structure",
      role: "employee",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Private PII contact doc
  await assertSucceeds(
    empDb
      .collection("users")
      .doc(EMPLOYEE_UID)
      .collection("private")
      .doc("contact")
      .set({
        userId: EMPLOYEE_UID,
        email: "karim@example.com",
        phone: "0700123456",
        updatedAt: pastDate(),
      })
  );

  // Outsider cannot read employee profile or private contact
  await assertFails(outsiderDb.collection("users").doc(EMPLOYEE_UID).get());
  await assertFails(
    outsiderDb
      .collection("users")
      .doc(EMPLOYEE_UID)
      .collection("private")
      .doc("contact")
      .get()
  );

  // Employee cannot promote own role or include ghost fields
  await assertFails(
    empDb.collection("users").doc(EMPLOYEE_UID).update({
      role: "manager",
      updatedAt: pastDate(),
    })
  );
  await assertFails(
    empDb.collection("users").doc(EMPLOYEE_UID).update({
      fullName: "Karim Khan",
      ghostField: true,
      updatedAt: pastDate(),
    })
  );

  // Bootstrapped admin (verified email) can list all users and promote employee to manager
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(
    adminDb.collection("users").doc(EMPLOYEE_UID).update({
      role: "manager",
      updatedAt: pastDate(),
    })
  );

  // Unverified spoofed email cannot act as admin
  const spoofDb = testEnv
    .authenticatedContext("spoof_uid", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  await assertFails(spoofDb.collection("users").get());
});

test("Projects & Invite Codes: manager creates, employee joins via exact code, invite list blocked", async () => {
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const empDb = testEnv.authenticatedContext(EMPLOYEE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const created = pastDate(10000);

  // Manager creates project
  await assertSucceeds(
    managerDb.collection("projects").doc("proj_1").set({
      name: "Kabul Residential Block A",
      location: "Kabul, Karte 4",
      budgetAfn: 2500000,
      managerId: MANAGER_UID,
      managerName: "Eng. Sadat",
      joinCode: "SS4821",
      status: "active",
      memberUids: [MANAGER_UID],
      description: "Phase 1 foundation and concrete",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Manager creates invite lookup doc
  await assertSucceeds(
    managerDb.collection("project_invites").doc("SS4821").set({
      projectId: "proj_1",
      projectName: "Kabul Residential Block A",
      managerId: MANAGER_UID,
      managerName: "Eng. Sadat",
      active: true,
      createdAt: created,
    })
  );

  // Manager creates roster member doc
  await assertSucceeds(
    managerDb
      .collection("projects")
      .doc("proj_1")
      .collection("members")
      .doc(MANAGER_UID)
      .set({
        userId: MANAGER_UID,
        projectId: "proj_1",
        projectManagerId: MANAGER_UID,
        fullName: "Eng. Sadat",
        jobTitle: "Project Manager",
        role: "manager",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Listing project_invites is strictly denied (no enumeration)
  await assertFails(empDb.collection("project_invites").get());

  // Employee can look up exact invite code
  await assertSucceeds(empDb.collection("project_invites").doc("SS4821").get());

  // Outsider cannot read project before joining, and unfiltered list fails
  await assertFails(outsiderDb.collection("projects").doc("proj_1").get());
  await assertFails(outsiderDb.collection("projects").get());

  // Employee joins project by adding only own UID to memberUids
  await assertSucceeds(
    empDb.collection("projects").doc("proj_1").update({
      memberUids: [MANAGER_UID, EMPLOYEE_UID],
      updatedAt: pastDate(),
    })
  );

  // Employee creates own roster entry
  await assertSucceeds(
    empDb
      .collection("projects")
      .doc("proj_1")
      .collection("members")
      .doc(EMPLOYEE_UID)
      .set({
        userId: EMPLOYEE_UID,
        projectId: "proj_1",
        projectManagerId: MANAGER_UID,
        fullName: "Karim Khan",
        jobTitle: "Site Engineer",
        role: "employee",
        createdAt: pastDate(),
        updatedAt: pastDate(),
      })
  );

  // Employee filtered query (matching Kotlin repository) succeeds
  await assertSucceeds(
    empDb
      .collection("projects")
      .where("memberUids", "array-contains", EMPLOYEE_UID)
      .get()
  );
});

test("Daily Expenses & Manager Approval: employee submits pending expense, cannot self-approve, manager approves once", async () => {
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  const empDb = testEnv.authenticatedContext(EMPLOYEE_UID).firestore();
  const outsiderDb = testEnv.authenticatedContext(OUTSIDER_UID).firestore();
  const created = pastDate(15000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("projects").doc("proj_1").set({
      name: "Herat Commercial Plaza",
      location: "Herat",
      budgetAfn: 5000000,
      managerId: MANAGER_UID,
      managerName: "Eng. Sadat",
      joinCode: "SS9911",
      status: "active",
      memberUids: [MANAGER_UID, EMPLOYEE_UID],
      createdAt: created,
      updatedAt: created,
    });
  });

  // Employee cannot submit expense with pre-approved status
  await assertFails(
    empDb.collection("expenses").doc("exp_bad").set({
      projectId: "proj_1",
      projectName: "Herat Commercial Plaza",
      employeeId: EMPLOYEE_UID,
      employeeName: "Karim Khan",
      managerId: MANAGER_UID,
      title: "Cement 40 bags",
      category: "materials",
      amountAfn: 18000,
      expenseDate: "2026-12-13",
      status: "approved",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Outsider (non-member) cannot submit expense to proj_1
  await assertFails(
    outsiderDb.collection("expenses").doc("exp_out").set({
      projectId: "proj_1",
      projectName: "Herat Commercial Plaza",
      employeeId: OUTSIDER_UID,
      employeeName: "Outsider",
      managerId: MANAGER_UID,
      title: "Fake expense",
      category: "other",
      amountAfn: 5000,
      expenseDate: "2026-12-13",
      status: "pending",
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Valid employee expense creation succeeds
  await assertSucceeds(
    empDb.collection("expenses").doc("exp_1").set({
      projectId: "proj_1",
      projectName: "Herat Commercial Plaza",
      employeeId: EMPLOYEE_UID,
      employeeName: "Karim Khan",
      managerId: MANAGER_UID,
      title: "Cement 40 bags",
      category: "materials",
      amountAfn: 18000,
      expenseDate: "2026-12-13",
      notes: "Delivered to Block B",
      receiptPhotoBase64: "dGVzdF9iYXNlNjQ=",
      status: "pending",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Employee cannot self-approve
  await assertFails(
    empDb.collection("expenses").doc("exp_1").update({
      status: "approved",
      reviewerId: EMPLOYEE_UID,
      reviewedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );

  // Employee can edit title/amount while pending
  await assertSucceeds(
    empDb.collection("expenses").doc("exp_1").update({
      amountAfn: 18500,
      updatedAt: pastDate(2000),
    })
  );

  // Filtered Kotlin queries succeed; unfiltered fails
  await assertSucceeds(
    empDb.collection("expenses").where("employeeId", "==", EMPLOYEE_UID).get()
  );
  await assertSucceeds(
    managerDb.collection("expenses").where("managerId", "==", MANAGER_UID).get()
  );
  await assertFails(empDb.collection("expenses").get());

  // Manager approves pending expense
  await assertSucceeds(
    managerDb.collection("expenses").doc("exp_1").update({
      status: "approved",
      reviewerId: MANAGER_UID,
      reviewerName: "Eng. Sadat",
      reviewComment: "Receipt verified",
      reviewedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Terminal state lock: employee cannot edit or delete after approval, manager cannot re-flip without admin
  await assertFails(
    empDb.collection("expenses").doc("exp_1").update({
      amountAfn: 99999,
      updatedAt: pastDate(),
    })
  );
  await assertFails(empDb.collection("expenses").doc("exp_1").delete());
  await assertFails(
    managerDb.collection("expenses").doc("exp_1").update({
      status: "rejected",
      reviewerId: MANAGER_UID,
      reviewedAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});
