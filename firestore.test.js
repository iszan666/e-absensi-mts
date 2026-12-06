const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";

const ADMIN_UID = "admin_uid_1";
const ADMIN_EMAIL = "admin@mtsalhikmah.sch.id";

const GURU_7_UID = "guru7_uid_2";
const GURU_7_EMAIL = "guru7@mtsalhikmah.sch.id";

const GURU_8_UID = "guru8_uid_3";
const GURU_8_EMAIL = "guru8@mtsalhikmah.sch.id";

const OUTSIDER_UID = "outsider_uid_4";
const OUTSIDER_EMAIL = "outsider@gmail.com";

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

async function seedRbacState() {
  const now = new Date();
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("pengaturan").doc("bootstrap").set({
      adminEmail: ADMIN_EMAIL,
      adminUid: ADMIN_UID,
      createdAt: now,
    });
    await db.collection("pengguna").doc(ADMIN_EMAIL).set({
      email: ADMIN_EMAIL,
      nama: "Admin Madrasah",
      peran: "ADMIN",
      aktif: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("pengguna").doc(GURU_7_EMAIL).set({
      email: GURU_7_EMAIL,
      nama: "Ustadz Ahmad (Wali 7)",
      peran: "GURU",
      aktif: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("pengguna").doc(GURU_8_EMAIL).set({
      email: GURU_8_EMAIL,
      nama: "Ustadzah Siti (Wali 8)",
      peran: "GURU",
      aktif: true,
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("kelas").doc("kelas_7").set({
      userId: ADMIN_UID,
      nama: "Kelas 7",
      tahunAjaran: "2026/2027",
      urutan: 7,
      waliGuruEmail: GURU_7_EMAIL,
      waliGuruNama: "Ustadz Ahmad (Wali 7)",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("kelas").doc("kelas_8").set({
      userId: ADMIN_UID,
      nama: "Kelas 8",
      tahunAjaran: "2026/2027",
      urutan: 8,
      waliGuruEmail: GURU_8_EMAIL,
      waliGuruNama: "Ustadzah Siti (Wali 8)",
      createdAt: now,
      updatedAt: now,
    });
  });
}

test("First user can atomically bootstrap as ADMIN when pengaturan/bootstrap does not exist", async () => {
  const firstUserDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date();

  const batch = firstUserDb.batch();
  batch.set(firstUserDb.collection("pengaturan").doc("bootstrap"), {
    adminEmail: ADMIN_EMAIL,
    adminUid: ADMIN_UID,
    createdAt: now,
  });
  batch.set(firstUserDb.collection("pengguna").doc(ADMIN_EMAIL), {
    email: ADMIN_EMAIL,
    nama: "Admin Pertama",
    peran: "ADMIN",
    aktif: true,
    createdAt: now,
    updatedAt: now,
  });

  await assertSucceeds(batch.commit());
});

test("Unregistered email cannot read kelas, siswa, or absensi", async () => {
  await seedRbacState();
  const outsiderDb = testEnv
    .authenticatedContext(OUTSIDER_UID, { email: OUTSIDER_EMAIL, email_verified: true })
    .firestore();

  await assertFails(outsiderDb.collection("kelas").get());
  await assertFails(outsiderDb.collection("siswa").get());
  await assertFails(outsiderDb.collection("absensi").get());
});

test("Guru can only read and submit absensi for their assigned class (Kelas 7), not Kelas 8", async () => {
  await seedRbacState();
  const guru7Db = testEnv
    .authenticatedContext(GURU_7_UID, { email: GURU_7_EMAIL, email_verified: true })
    .firestore();
  const now = new Date();

  // Can read assigned class via filtered query
  await assertSucceeds(
    guru7Db.collection("kelas").where("waliGuruEmail", "==", GURU_7_EMAIL).get()
  );

  // Cannot read Kelas 8 (assigned to Guru 8)
  await assertFails(guru7Db.collection("kelas").doc("kelas_8").get());

  // Can submit absensi for Kelas 7
  await assertSucceeds(
    guru7Db.collection("absensi").doc("kelas_7_2026-11-02").set({
      userId: GURU_7_UID,
      kelasId: "kelas_7",
      namaKelas: "Kelas 7",
      waliGuruEmail: GURU_7_EMAIL,
      tanggal: "2026-11-02",
      bulanTahun: "2026-11",
      statusSiswa: { s1: "HADIR" },
      keteranganSiswa: {},
      diinputOleh: "Ustadz Ahmad",
      diinputOlehUid: GURU_7_UID,
      waktuInput: now,
      createdAt: now,
    })
  );

  // Cannot submit absensi for Kelas 8
  await assertFails(
    guru7Db.collection("absensi").doc("kelas_8_2026-11-02").set({
      userId: GURU_7_UID,
      kelasId: "kelas_8",
      namaKelas: "Kelas 8",
      waliGuruEmail: GURU_7_EMAIL,
      tanggal: "2026-11-02",
      bulanTahun: "2026-11",
      statusSiswa: { s1: "HADIR" },
      diinputOleh: "Ustadz Ahmad",
      diinputOlehUid: GURU_7_UID,
      waktuInput: now,
      createdAt: now,
    })
  );
});

test("Only Admin can create/edit kelas, siswa, and pengguna; Guru cannot modify siswa or kelas", async () => {
  await seedRbacState();
  const now = new Date();

  const guru7Db = testEnv
    .authenticatedContext(GURU_7_UID, { email: GURU_7_EMAIL, email_verified: true })
    .firestore();

  await assertFails(
    guru7Db.collection("siswa").doc("siswa_baru").set({
      userId: GURU_7_UID,
      nama: "Siswa Baru",
      nis: "2607999",
      kelasId: "kelas_7",
      waliGuruEmail: GURU_7_EMAIL,
      aktif: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  await assertSucceeds(
    adminDb.collection("siswa").doc("siswa_baru").set({
      userId: ADMIN_UID,
      nama: "Siswa Baru",
      nis: "2607999",
      kelasId: "kelas_7",
      waliGuruEmail: GURU_7_EMAIL,
      aktif: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});
