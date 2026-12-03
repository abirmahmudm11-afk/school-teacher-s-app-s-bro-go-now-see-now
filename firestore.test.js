const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

const pastTime = (offsetMs = 1000) => new Date(Date.now() - offsetMs);
const futureTime = (offsetMs = 60000) => new Date(Date.now() + offsetMs);

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("./firestore.rules", "utf8"),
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
  await testEnv.clearFirestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = pastTime(5000);
    await db.collection("authorized_staff").doc("jahidul08c@gmail.com").set({
      schoolId: "SCH-DHAKA-108421",
      email: "jahidul08c@gmail.com",
      fullNameBn: "মোঃ জাহিদুল ইসলাম",
      designationBn: "সহকারী শিক্ষক",
      mobile: "01711000001",
      roleCode: "TEACHER",
      isActive: true,
      assignedClasses: ["পঞ্চম শ্রেণি (ক)"],
      updatedAt: now,
    });
    await db.collection("students").doc("SHK-2026-001").set({
      schoolId: "SCH-DHAKA-108421",
      registrationNo: "REG-260101",
      nameBn: "তানহা তাবাসসুম",
      roll: 1,
      className: "পঞ্চম শ্রেণি",
      section: "ক",
      shift: "প্রভাতি",
      academicYear: "২০২৬",
      guardianName: "মোঃ জহিরুল ইসলাম",
      guardianMobile: "০১৭১২-৩৪৫৬৭৮",
      guardianUid: "parent-uid-1",
      monthlyFee: 800,
      paidThisMonth: 800,
      totalDue: 0,
      status: "সক্রিয়",
      updatedAt: now,
    });
    await db.collection("marks").doc("annual_math_SHK-2026-001").set({
      schoolId: "SCH-DHAKA-108421",
      studentId: "SHK-2026-001",
      nameBn: "তানহা তাবাসসুম",
      roll: 1,
      examName: "বার্ষিক পরীক্ষা ২০২৬",
      subjectName: "গণিত",
      fullMarks: 100,
      obtainedMarks: 92,
      isDraft: false,
      published: true,
      updatedAt: now,
    });
    await db.collection("marks").doc("draft_math_SHK-2026-001").set({
      schoolId: "SCH-DHAKA-108421",
      studentId: "SHK-2026-001",
      nameBn: "তানহা তাবাসসুম",
      roll: 1,
      examName: "বার্ষিক পরীক্ষা ২০২৬",
      subjectName: "ইংরেজি",
      fullMarks: 100,
      obtainedMarks: 88,
      isDraft: true,
      published: false,
      updatedAt: now,
    });
  });
});

test("unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("students").doc("SHK-2026-001").get());
  await assertFails(unauthDb.collection("students").get());
  await assertFails(
    unauthDb.collection("notices").doc("N-1").set({
      schoolId: "SCH-DHAKA-108421",
      titleBn: "Test",
      bodyBn: "Body",
      audienceBn: "All",
      dateBn: "০১/১২/২০২৬",
      hasAttachment: false,
      updatedAt: pastTime(),
    })
  );
});

test("unverified email or unauthorized user cannot access staff collections", async () => {
  const unverifiedDb = testEnv.authenticatedContext("spoof-uid", {
    email: "abirmahmudm116@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(unverifiedDb.collection("students").doc("SHK-2026-001").get());
  await assertFails(
    unverifiedDb.collection("authorized_staff").doc("abirmahmudm116@gmail.com").get()
  );

  const outsiderDb = testEnv.authenticatedContext("outsider-uid", {
    email: "random@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(outsiderDb.collection("students").doc("SHK-2026-001").get());
  await assertFails(outsiderDb.collection("teachers").get());
  await assertFails(outsiderDb.collection("authorized_staff").doc("jahidul08c@gmail.com").get());
});

test("bootstrap admin (abirmahmudm116@gmail.com) can bootstrap profile, staff allowlist, school, and teachers", async () => {
  const adminDb = testEnv.authenticatedContext("admin-uid-116", {
    email: "abirmahmudm116@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(
    adminDb.collection("authorized_staff").doc("abirmahmudm116@gmail.com").set({
      schoolId: "SCH-DHAKA-108421",
      email: "abirmahmudm116@gmail.com",
      fullNameBn: "আবির মাহমুদ",
      designationBn: "সুপার অ্যাডমিন",
      mobile: "",
      roleCode: "SUPER_ADMIN",
      isActive: true,
      assignedClasses: ["সকল শ্রেণি"],
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("users").doc("admin-uid-116").set({
      uid: "admin-uid-116",
      schoolId: "SCH-DHAKA-108421",
      email: "abirmahmudm116@gmail.com",
      displayName: "আবির মাহমুদ",
      role: "ADMIN",
      roleCode: "SUPER_ADMIN",
      studentId: "",
      assignedClasses: ["সকল শ্রেণি"],
      isActive: true,
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("schools").doc("SCH-DHAKA-108421").set({
      nameBn: "আমার বিদ্যালয়",
      institutionType: "স্কুল",
      eiin: "",
      addressBn: "",
      phone: "",
      principalName: "",
      academicYear: "২০২৬",
      resultPublished: false,
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("authorized_staff").doc("newteacher@gmail.com").set({
      schoolId: "SCH-DHAKA-108421",
      email: "newteacher@gmail.com",
      fullNameBn: "নতুন শিক্ষক",
      designationBn: "সহকারী শিক্ষক",
      mobile: "01711999888",
      roleCode: "TEACHER",
      isActive: true,
      assignedClasses: ["তৃতীয় শ্রেণি (ক)"],
      updatedAt: pastTime(),
    })
  );

  await assertSucceeds(
    adminDb.collection("teachers").doc("TCH-04").set({
      schoolId: "SCH-DHAKA-108421",
      nameBn: "নতুন শিক্ষক",
      subjectBn: "ইংরেজি",
      mobile: "01711999888",
      email: "newteacher@gmail.com",
      address: "ঢাকা",
      assignedClasses: ["তৃতীয় শ্রেণি (ক)"],
      attendancePercent: 100,
      salaryAmount: 21000,
      salaryStatus: "সক্রিয়",
      joiningDate: "৩০/১১/২০২৬",
      accountActive: true,
      timeInToday: "০৮:০০ AM",
      timeOutToday: "—",
      todayStatus: "PRESENT",
      updatedAt: pastTime(),
    })
  );

  // Tampered future timestamp must fail
  await assertFails(
    adminDb.collection("schools").doc("SCH-DHAKA-108421").set({
      nameBn: "আমার বিদ্যালয়",
      institutionType: "স্কুল",
      eiin: "",
      addressBn: "",
      phone: "",
      principalName: "",
      academicYear: "২০২৬",
      resultPublished: false,
      updatedAt: futureTime(),
    })
  );
});

test("authorized teacher can read students, mark attendance, save marks and exams, but cannot delete students or write teachers", async () => {
  const teacherDb = testEnv.authenticatedContext("teacher-uid", {
    email: "jahidul08c@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(teacherDb.collection("students").doc("SHK-2026-001").get());
  await assertSucceeds(teacherDb.collection("students").get());
  await assertSucceeds(
    teacherDb.collection("attendance").doc("2026-11-30_SHK-2026-001").set({
      schoolId: "SCH-DHAKA-108421",
      studentId: "SHK-2026-001",
      dateKey: "2026-11-30",
      status: "PRESENT",
      timeIn: "০৮:০৫ AM",
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    teacherDb.collection("marks").doc("annual_math_SHK-2026-001").update({
      obtainedMarks: 95,
      updatedAt: pastTime(),
    })
  );
  await assertSucceeds(
    teacherDb.collection("exams").doc("EXM-2026-1").set({
      schoolId: "SCH-DHAKA-108421",
      examName: "বার্ষিক পরীক্ষা ২০২৬",
      examType: "বার্ষিক",
      academicYear: "২০২৬",
      className: "পঞ্চম শ্রেণি",
      examDateBn: "০১/১২/২০২৬",
      status: "PUBLISHED",
      resultLink: "https://schoolmanage.edu.bd/result?exam=EXM-2026-1",
      linkActive: true,
      updatedAt: pastTime(),
    })
  );
  await assertFails(teacherDb.collection("students").doc("SHK-2026-001").delete());
  await assertFails(
    teacherDb.collection("teachers").doc("TCH-99").set({
      schoolId: "SCH-DHAKA-108421",
      nameBn: "অননুমোদিত শিক্ষক",
      subjectBn: "গণিত",
      mobile: "01700000000",
      email: "x@gmail.com",
      salaryAmount: 15000,
      accountActive: true,
      todayStatus: "PRESENT",
      updatedAt: pastTime(),
    })
  );
});

test("guardian / student queries match Kotlin filters and enforce isolation", async () => {
  const teacherDb = testEnv.authenticatedContext("teacher-uid", {
    email: "jahidul08c@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    teacherDb.collection("exams").doc("EXM-2026-1").set({
      schoolId: "SCH-DHAKA-108421",
      examName: "বার্ষিক পরীক্ষা ২০২৬",
      examType: "বার্ষিক",
      academicYear: "২০২৬",
      className: "পঞ্চম শ্রেণি",
      examDateBn: "০১/১২/২০২৬",
      status: "PUBLISHED",
      resultLink: "https://schoolmanage.edu.bd/result?exam=EXM-2026-1",
      linkActive: true,
      updatedAt: pastTime(),
    })
  );

  const parentDb = testEnv.authenticatedContext("parent-uid-1", {
    email: "parent1@gmail.com",
    email_verified: true,
  }).firestore();

  // Matches FirebaseSchoolDataSource.startRealtimeSync STUDENT queries
  await assertSucceeds(
    parentDb.collection("students").where("guardianUid", "==", "parent-uid-1").get()
  );
  await assertSucceeds(
    parentDb.collection("exams").where("status", "==", "PUBLISHED").where("linkActive", "==", true).get()
  );
  await assertSucceeds(
    parentDb.collection("marks").where("published", "==", true).get()
  );
  await assertSucceeds(parentDb.collection("marks").doc("annual_math_SHK-2026-001").get());
  await assertFails(parentDb.collection("marks").doc("draft_math_SHK-2026-001").get());
  await assertFails(parentDb.collection("students").get());

  const otherParentDb = testEnv.authenticatedContext("parent-uid-2", {
    email: "parent2@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(otherParentDb.collection("students").doc("SHK-2026-001").get());
});

test("deactivated staff cannot access or modify school data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("authorized_staff").doc("inactive@gmail.com").set({
      schoolId: "SCH-DHAKA-108421",
      email: "inactive@gmail.com",
      fullNameBn: "নিষ্ক্রিয় স্টাফ",
      designationBn: "সহকারী শিক্ষক",
      mobile: "01711000009",
      roleCode: "TEACHER",
      isActive: false,
      assignedClasses: [],
      updatedAt: pastTime(5000),
    });
  });

  const inactiveDb = testEnv.authenticatedContext("inactive-uid", {
    email: "inactive@gmail.com",
    email_verified: true,
  }).firestore();

  await assertFails(inactiveDb.collection("students").get());
  await assertFails(
    inactiveDb.collection("notices").doc("N-FAIL").set({
      schoolId: "SCH-DHAKA-108421",
      titleBn: "Test",
      bodyBn: "Body",
      audienceBn: "All",
      dateBn: "০১/১২/২০২৬",
      hasAttachment: false,
      updatedAt: pastTime(),
    })
  );
});
