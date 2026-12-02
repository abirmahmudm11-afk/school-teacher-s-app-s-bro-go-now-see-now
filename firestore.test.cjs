const { test, before, after, beforeEach } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs");
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  deleteDoc,
  collection,
  getDocs,
  query,
  serverTimestamp,
} = require("firebase/firestore");

const PROJECT_ID = "school-connect-3deaf";
let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules: fs.readFileSync("firestore.rules", "utf8"),
      host: "127.0.0.1",
      port: 8085,
    },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  await testEnv.clearFirestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await setDoc(doc(db, "authorized_staff", "jahidul08c@gmail.com"), {
      schoolId: "SCH-DHAKA-108421",
      email: "jahidul08c@gmail.com",
      fullNameBn: "মোঃ জাহিদুল ইসলাম",
      designationBn: "সহকারী শিক্ষক",
      mobile: "01711000001",
      roleCode: "TEACHER",
      isActive: true,
      assignedClasses: ["পঞ্চম শ্রেণি (ক)"],
      updatedAt: serverTimestamp(),
    });
    await setDoc(doc(db, "students", "SHK-2026-001"), {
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
      updatedAt: serverTimestamp(),
    });
    await setDoc(doc(db, "marks", "annual_math_SHK-2026-001"), {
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
      updatedAt: serverTimestamp(),
    });
  });
});

test("unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(unauthDb, "students", "SHK-2026-001")));
  await assertFails(getDocs(query(collection(unauthDb, "students"))));
  await assertFails(setDoc(doc(unauthDb, "notices", "N-1"), { titleBn: "Test" }));
});

test("unverified email or unauthorized user cannot access admin collections", async () => {
  const unverifiedDb = testEnv.authenticatedContext("spoof-uid", {
    email: "abirmahmudm11@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(getDoc(doc(unverifiedDb, "students", "SHK-2026-001")));

  const outsiderDb = testEnv.authenticatedContext("outsider-uid", {
    email: "random@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(getDoc(doc(outsiderDb, "students", "SHK-2026-001")));
  await assertFails(getDocs(query(collection(outsiderDb, "teachers"))));
});

test("bootstrap admin can add teacher to authorized_staff and teacher record", async () => {
  const adminDb = testEnv.authenticatedContext("admin-uid", {
    email: "abirmahmudm11@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(setDoc(doc(adminDb, "authorized_staff", "newteacher@gmail.com"), {
    schoolId: "SCH-DHAKA-108421",
    email: "newteacher@gmail.com",
    fullNameBn: "নতুন শিক্ষক",
    designationBn: "সহকারী শিক্ষক",
    mobile: "01711999888",
    roleCode: "TEACHER",
    isActive: true,
    assignedClasses: ["তৃতীয় শ্রেণি (ক)"],
    updatedAt: serverTimestamp(),
  }));

  await assertSucceeds(setDoc(doc(adminDb, "teachers", "TCH-04"), {
    schoolId: "SCH-DHAKA-108421",
    nameBn: "নতুন শিক্ষক",
    subjectBn: "ইংরেজি",
    mobile: "01711999888",
    email: "newteacher@gmail.com",
    assignedClasses: ["তৃতীয় শ্রেণি (ক)"],
    attendancePercent: 100,
    salaryAmount: 21000,
    salaryStatus: "সক্রিয়",
    joiningDate: "৩০/১১/২০২৬",
    accountActive: true,
    timeInToday: "০৮:০০ AM",
    timeOutToday: "—",
    todayStatus: "PRESENT",
    updatedAt: serverTimestamp(),
  }));
});

test("authorized teacher can read students, mark attendance, and save marks but cannot delete students", async () => {
  const teacherDb = testEnv.authenticatedContext("teacher-uid", {
    email: "jahidul08c@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(getDoc(doc(teacherDb, "students", "SHK-2026-001")));
  await assertSucceeds(getDocs(query(collection(teacherDb, "students"))));
  await assertSucceeds(setDoc(doc(teacherDb, "attendance", "2026-11-30_SHK-2026-001"), {
    schoolId: "SCH-DHAKA-108421",
    studentId: "SHK-2026-001",
    dateKey: "2026-11-30",
    status: "PRESENT",
    timeIn: "০৮:০৫ AM",
    updatedAt: serverTimestamp(),
  }));
  await assertSucceeds(updateDoc(doc(teacherDb, "marks", "annual_math_SHK-2026-001"), {
    obtainedMarks: 95,
    updatedAt: serverTimestamp(),
  }));
  await assertFails(deleteDoc(doc(teacherDb, "students", "SHK-2026-001")));
});

test("guardian in parent app can read only their own student and published marks or exams", async () => {
  const teacherDb = testEnv.authenticatedContext("teacher-uid", {
    email: "jahidul08c@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(setDoc(doc(teacherDb, "exams", "EXM-2026-1"), {
    schoolId: "SCH-DHAKA-108421",
    examName: "বার্ষিক পরীক্ষা ২০২৬",
    examType: "বার্ষিক",
    academicYear: "২০২৬",
    className: "পঞ্চম শ্রেণি",
    examDateBn: "০১/১২/২০২৬",
    status: "PUBLISHED",
    resultLink: "https://schoolmanage.edu.bd/result?exam=EXM-2026-1",
    linkActive: true,
    updatedAt: serverTimestamp(),
  }));

  const parentDb = testEnv.authenticatedContext("parent-uid-1", {
    email: "parent1@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(getDoc(doc(parentDb, "students", "SHK-2026-001")));
  await assertSucceeds(getDoc(doc(parentDb, "marks", "annual_math_SHK-2026-001")));
  await assertSucceeds(getDoc(doc(parentDb, "exams", "EXM-2026-1")));

  const otherParentDb = testEnv.authenticatedContext("parent-uid-2", {
    email: "parent2@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(getDoc(doc(otherParentDb, "students", "SHK-2026-001")));
});

test("admin can manage users/{uid} roles and student user is strictly isolated from staff writes", async () => {
  const adminDb = testEnv.authenticatedContext("admin-uid", {
    email: "abirmahmudm11@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(setDoc(doc(adminDb, "users", "student-uid-1"), {
    uid: "student-uid-1",
    schoolId: "SCH-DHAKA-108421",
    email: "student1@gmail.com",
    displayName: "তানহা তাবাসসুম",
    role: "STUDENT",
    roleCode: "STUDENT",
    studentId: "SHK-2026-001",
    assignedClasses: [],
    isActive: true,
    updatedAt: serverTimestamp(),
  }));

  const studentDb = testEnv.authenticatedContext("student-uid-1", {
    email: "student1@gmail.com",
    email_verified: true,
  }).firestore();

  await assertSucceeds(getDoc(doc(studentDb, "users", "student-uid-1")));
  await assertSucceeds(getDoc(doc(studentDb, "marks", "annual_math_SHK-2026-001")));
  await assertFails(getDoc(doc(studentDb, "students", "SHK-2026-001")));
  await assertFails(setDoc(doc(studentDb, "notices", "N-2"), {
    schoolId: "SCH-DHAKA-108421",
    titleBn: "Fake Notice",
    bodyBn: "Body",
    audienceBn: "All",
    dateBn: "০১/১২/২০২৬",
    hasAttachment: false,
    updatedAt: serverTimestamp(),
  }));
});
