const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_faizzaturriza_uid";
const ADMIN_EMAIL = "mfaizzaturriza29@gmail.com";
const ADMIN_NIK = "1106142906000001";

const SEKDES_UID = "sekdes_uid_001";
const SEKDES_NIK = "1106140107880089";

const BABINSA_UID = "babinsa_uid_002";
const BABINSA_NIK = "1106140904860001";

const CITIZEN_UID = "citizen_uid_003";
const CITIZEN_NIK = "1106140107800082";
const CITIZEN_KTA = "KTA-LB-0082";

const OTHER_CITIZEN_UID = "other_citizen_uid_004";
const OTHER_CITIZEN_NIK = "1106140510800001";

const GAMPONG_ID = "lon_baroh";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validGampongResidentPayload(uid, offsetMs = 5000) {
  const ts = pastDate(offsetMs);
  return {
    userId: uid,
    updatedByUid: uid,
    noUrut: 1,
    namaLengkap: "SAFRIZAL",
    nik: "1106140107880089",
    noKk: "1106141702110002",
    tempatLahir: "LON BAROH",
    tanggalLahir: "01-07-1988",
    jenisKelamin: "Lk",
    shdk: "KEPALA KELUARGA",
    agama: "ISLAM",
    pendidikan: "TAMAT SD/SEDERAJAT",
    pekerjaan: "PETANI/PEKEBUN",
    namaAyah: "SYARIFUDDIN ABDULLAH",
    namaIbu: "NURAINI",
    alamat: "DESA LON BAROH",
    rtRw: "000/000",
    dusun: "LON AWEE",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validGampongLetterPayload(uid, residentId, offsetMs = 5000) {
  const ts = pastDate(offsetMs);
  return {
    userId: uid,
    updatedByUid: uid,
    nomorSurat: "470/001/LB/XII/2026",
    jenisSurat: "Surat Keterangan Domisili",
    pendudukId: residentId,
    namaPemohon: "SAFRIZAL",
    nikPemohon: "1106140107880089",
    noKkPemohon: "1106141702110002",
    tempatTanggalLahir: "LON BAROH, 01-07-1988",
    jenisKelamin: "Laki-laki",
    agama: "ISLAM",
    pekerjaan: "PETANI/PEKEBUN",
    alamatPemohon: "DESA LON BAROH",
    dusunPemohon: "LON AWEE",
    keperluan: "Pengurusan administrasi perbankan",
    keteranganTambahan: "Berdomisili tetap di Gampong Lon Baroh.",
    namaPejabat: "SYARBAINI TA",
    jabatanPejabat: "Keuchik Gampong Lon Baroh",
    tanggalSurat: "14 Desember 2026",
    createdAt: ts,
    updatedAt: ts,
  };
}

async function seedAdminContext() {
  const adminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
  const ts = pastDate(10000);
  await adminDb.collection("admins").doc(ADMIN_UID).set({
    uid: ADMIN_UID,
    nik: ADMIN_NIK,
    email: ADMIN_EMAIL,
    nama: "M. FAIZZATURRIZA",
    createdAt: ts,
    updatedAt: ts,
  });
  await adminDb.collection("user_accounts").doc(ADMIN_UID).set({
    uid: ADMIN_UID,
    role: "admin",
    nik: ADMIN_NIK,
    namaLengkap: "M. FAIZZATURRIZA",
    jabatan: "Admin / Pengelola Aplikasi",
    noKta: "",
    createdAt: ts,
    updatedAt: ts,
  });
  return adminDb;
}

async function seedOfficial(adminDb, officialUid, nik, nama, jabatan, boundUid = "") {
  const ts = pastDate(9000);
  await adminDb.collection("village_officials").doc(nik).set({
    nik,
    namaLengkap: nama,
    jabatan,
    dusunTugas: "Semua Dusun",
    aktif: true,
    boundUid,
    addedByUid: ADMIN_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  if (boundUid) {
    const db = testEnv.authenticatedContext(officialUid).firestore();
    await db.collection("user_accounts").doc(boundUid).set({
      uid: boundUid,
      role: "perangkat",
      nik,
      namaLengkap: nama,
      jabatan,
      noKta: "",
      createdAt: ts,
      updatedAt: ts,
    });
  }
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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("admins").doc(ADMIN_UID).get());
  await assertFails(unauthDb.collection("village_officials").doc(SEKDES_NIK).get());
  await assertFails(unauthDb.collection("citizen_profiles").doc(CITIZEN_NIK).get());
  await assertFails(unauthDb.collection("user_accounts").doc(CITIZEN_UID).get());
  await assertFails(
    unauthDb.collection("gampong_data").doc(GAMPONG_ID).collection("residents").get()
  );
  await assertFails(unauthDb.collection("village_announcements").get());
  await assertFails(unauthDb.collection("letter_requests").get());
  await assertFails(unauthDb.collection("citizen_reports").get());
});

test("Admin bootstrap (NIK 1106142906000001 + owner email) works and non-admin cannot spoof Admin or add officials", async () => {
  const adminDb = await seedAdminContext();

  // Admin can register all village official roles including Babinsa / Bhabinkamtibmas
  const ts = pastDate(8000);
  await assertSucceeds(
    adminDb.collection("village_officials").doc(SEKDES_NIK).set({
      nik: SEKDES_NIK,
      namaLengkap: "SAFRIZAL",
      jabatan: "Sekretaris Desa (Sekdes)",
      dusunTugas: "Semua Dusun",
      aktif: true,
      boundUid: "",
      addedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    adminDb.collection("village_officials").doc(BABINSA_NIK).set({
      nik: BABINSA_NIK,
      namaLengkap: "SARYULIS",
      jabatan: "Babinsa",
      dusunTugas: "Keamanan Gampong",
      aktif: true,
      boundUid: "",
      addedByUid: ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin can read/write protected gampong_data
  await assertSucceeds(
    adminDb
      .collection("gampong_data")
      .doc(GAMPONG_ID)
      .collection("residents")
      .doc("warga_001")
      .set(validGampongResidentPayload(ADMIN_UID, 6000))
  );
  await assertSucceeds(
    adminDb.collection("gampong_data").doc(GAMPONG_ID).collection("residents").get()
  );

  // Non-admin user cannot spoof Admin email/UID or manage village_officials
  const intruderDb = testEnv
    .authenticatedContext(OTHER_CITIZEN_UID, {
      email: "intruder@example.com",
      email_verified: true,
    })
    .firestore();

  await assertFails(
    intruderDb.collection("admins").doc(OTHER_CITIZEN_UID).set({
      uid: OTHER_CITIZEN_UID,
      nik: ADMIN_NIK,
      email: "intruder@example.com",
      nama: "FAKE ADMIN",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    intruderDb.collection("user_accounts").doc(OTHER_CITIZEN_UID).set({
      uid: OTHER_CITIZEN_UID,
      role: "admin",
      nik: ADMIN_NIK,
      namaLengkap: "FAKE ADMIN",
      jabatan: "Admin",
      noKta: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    intruderDb.collection("village_officials").doc(OTHER_CITIZEN_NIK).set({
      nik: OTHER_CITIZEN_NIK,
      namaLengkap: "FAKE KADES",
      jabatan: "Kepala Desa (Kades / Keuchik)",
      dusunTugas: "",
      aktif: true,
      boundUid: "",
      addedByUid: OTHER_CITIZEN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Registered Perangkat Desa can claim NIK, access gampong_data, post announcements, and lose access when deactivated", async () => {
  const adminDb = await seedAdminContext();
  await seedOfficial(adminDb, SEKDES_UID, SEKDES_NIK, "SAFRIZAL", "Sekretaris Desa (Sekdes)", "");

  const sekdesDb = testEnv.authenticatedContext(SEKDES_UID).firestore();
  const ts = pastDate(5000);

  // Official looks up NIK & binds their UID
  await assertSucceeds(sekdesDb.collection("village_officials").doc(SEKDES_NIK).get());
  await assertSucceeds(
    sekdesDb.collection("village_officials").doc(SEKDES_NIK).update({
      boundUid: SEKDES_UID,
      updatedAt: pastDate(3000),
    })
  );

  // Official cannot edit someone else's official record or promote themselves/deactivate others
  await assertFails(
    sekdesDb.collection("village_officials").doc(SEKDES_NIK).update({
      jabatan: "Kepala Desa (Kades / Keuchik)",
      updatedAt: pastDate(2000),
    })
  );

  // Official sets verified 'perangkat' session
  await assertSucceeds(
    sekdesDb.collection("user_accounts").doc(SEKDES_UID).set({
      uid: SEKDES_UID,
      role: "perangkat",
      nik: SEKDES_NIK,
      namaLengkap: "SAFRIZAL",
      jabatan: "Sekretaris Desa (Sekdes)",
      noKta: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Official can read/write residents, letters, and announcements
  await assertSucceeds(
    sekdesDb
      .collection("gampong_data")
      .doc(GAMPONG_ID)
      .collection("residents")
      .doc("warga_001")
      .set(validGampongResidentPayload(SEKDES_UID, 4000))
  );
  await assertSucceeds(
    sekdesDb
      .collection("gampong_data")
      .doc(GAMPONG_ID)
      .collection("letters")
      .doc("surat_001")
      .set(validGampongLetterPayload(SEKDES_UID, "warga_001", 4000))
  );
  await assertSucceeds(
    sekdesDb.collection("gampong_data").doc(GAMPONG_ID).collection("residents").get()
  );
  await assertSucceeds(
    sekdesDb.collection("village_announcements").doc("info_001").set({
      judul: "Musyawarah Gampong Awal Tahun",
      kategori: "Agenda",
      isi: "Diharapkan seluruh warga hadir di Meunasah Gampong Lon Baroh pukul 20.00 WIB.",
      tanggalKegiatan: "20 Desember 2026",
      lokasi: "Meunasah Lon Baroh",
      authorUid: SEKDES_UID,
      authorName: "SAFRIZAL",
      authorJabatan: "Sekretaris Desa (Sekdes)",
      penting: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin deactivates official -> Sekdes immediately loses access to population & letters
  await assertSucceeds(
    adminDb.collection("village_officials").doc(SEKDES_NIK).update({
      aktif: false,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    sekdesDb.collection("gampong_data").doc(GAMPONG_ID).collection("residents").get()
  );
  await assertFails(
    sekdesDb.collection("gampong_data").doc(GAMPONG_ID).collection("letters").get()
  );
});

test("Optional KTA routing: empty KTA logs in as Masyarakat, filled KTA logs in as Keamanan with Kamtibmas report access only", async () => {
  const adminDb = await seedAdminContext();
  await seedOfficial(
    adminDb,
    SEKDES_UID,
    SEKDES_NIK,
    "SAFRIZAL",
    "Sekretaris Desa (Sekdes)",
    SEKDES_UID
  );

  await assertSucceeds(
    adminDb
      .collection("gampong_data")
      .doc(GAMPONG_ID)
      .collection("residents")
      .doc("warga_001")
      .set(validGampongResidentPayload(ADMIN_UID, 8000))
  );
  await assertSucceeds(
    adminDb.collection("village_announcements").doc("info_001").set({
      judul: "Jadwal Posyandu Balita",
      kategori: "Agenda",
      isi: "Pelayanan kesehatan ibu dan anak dilaksanakan hari Kamis pukul 09.00 WIB.",
      tanggalKegiatan: "22 Desember 2026",
      lokasi: "Polindes Lon Baroh",
      authorUid: ADMIN_UID,
      authorName: "M. FAIZZATURRIZA",
      authorJabatan: "Admin / Pengelola Aplikasi",
      penting: false,
      createdAt: pastDate(8000),
      updatedAt: pastDate(8000),
    })
  );

  const keamananDb = testEnv.authenticatedContext(CITIZEN_UID).firestore();
  const citizenDb = testEnv.authenticatedContext(OTHER_CITIZEN_UID).firestore();
  const ts = pastDate(5000);

  // Check unregistered NIK lookup succeeds & lists are denied
  await assertSucceeds(citizenDb.collection("village_officials").doc(OTHER_CITIZEN_NIK).get());
  await assertSucceeds(citizenDb.collection("citizen_profiles").doc(OTHER_CITIZEN_NIK).get());
  await assertFails(citizenDb.collection("village_officials").get());
  await assertFails(citizenDb.collection("citizen_profiles").get());

  // 1) Citizen WITHOUT KTA registers -> MUST get role 'masyarakat' (cannot claim 'keamanan')
  await assertSucceeds(
    citizenDb.collection("citizen_profiles").doc(OTHER_CITIZEN_NIK).set({
      uid: OTHER_CITIZEN_UID,
      nik: OTHER_CITIZEN_NIK,
      namaLengkap: "NURMANSYAH",
      noKta: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    citizenDb.collection("user_accounts").doc(OTHER_CITIZEN_UID).set({
      uid: OTHER_CITIZEN_UID,
      role: "keamanan",
      nik: OTHER_CITIZEN_NIK,
      namaLengkap: "NURMANSYAH",
      jabatan: "Keamanan",
      noKta: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    citizenDb.collection("user_accounts").doc(OTHER_CITIZEN_UID).set({
      uid: OTHER_CITIZEN_UID,
      role: "masyarakat",
      nik: OTHER_CITIZEN_NIK,
      namaLengkap: "NURMANSYAH",
      jabatan: "Masyarakat",
      noKta: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // 2) Keamanan user WITH KTA registers -> short KTA rejected, valid KTA accepted as 'keamanan'
  await assertFails(
    keamananDb.collection("citizen_profiles").doc(CITIZEN_NIK).set({
      uid: CITIZEN_UID,
      nik: CITIZEN_NIK,
      namaLengkap: "EMI FAUZI",
      noKta: "12",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    keamananDb.collection("citizen_profiles").doc(CITIZEN_NIK).set({
      uid: CITIZEN_UID,
      nik: CITIZEN_NIK,
      namaLengkap: "EMI FAUZI",
      noKta: CITIZEN_KTA,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  // Cannot claim 'perangkat' or 'masyarakat' while KTA is filled
  await assertFails(
    keamananDb.collection("user_accounts").doc(CITIZEN_UID).set({
      uid: CITIZEN_UID,
      role: "perangkat",
      nik: CITIZEN_NIK,
      namaLengkap: "EMI FAUZI",
      jabatan: "Sekretaris Desa (Sekdes)",
      noKta: CITIZEN_KTA,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    keamananDb.collection("user_accounts").doc(CITIZEN_UID).set({
      uid: CITIZEN_UID,
      role: "keamanan",
      nik: CITIZEN_NIK,
      namaLengkap: "EMI FAUZI",
      jabatan: "Keamanan",
      noKta: CITIZEN_KTA,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // CRITICAL: Both Masyarakat & Keamanan MUST be blocked from population data, issued letters, and announcements creation
  await assertFails(
    citizenDb.collection("gampong_data").doc(GAMPONG_ID).collection("residents").get()
  );
  await assertFails(
    keamananDb.collection("gampong_data").doc(GAMPONG_ID).collection("residents").get()
  );
  await assertFails(
    keamananDb.collection("gampong_data").doc(GAMPONG_ID).collection("letters").get()
  );
  await assertFails(
    keamananDb.collection("village_announcements").doc("info_fake").set({
      judul: "Pengumuman Palsu",
      kategori: "Pengumuman",
      isi: "Tidak boleh dibuat oleh keamanan atau warga.",
      tanggalKegiatan: "",
      lokasi: "",
      authorUid: CITIZEN_UID,
      authorName: "EMI FAUZI",
      authorJabatan: "Keamanan",
      penting: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Both can read announcements
  await assertSucceeds(citizenDb.collection("village_announcements").get());
  await assertSucceeds(keamananDb.collection("village_announcements").get());

  // Citizen WITHOUT KTA submits letter request & two reports (Infrastruktur + Keamanan & Ketertiban)
  const reqRef = citizenDb.collection("letter_requests").doc("req_001");
  await assertSucceeds(
    reqRef.set({
      applicantUid: OTHER_CITIZEN_UID,
      applicantNik: OTHER_CITIZEN_NIK,
      applicantNama: "NURMANSYAH",
      applicantKta: "",
      jenisSurat: "Surat Keterangan Domisili",
      keperluan: "Untuk pendaftaran sekolah anak",
      catatanPemohon: "Dusun Lon Awee",
      status: "pending",
      nomorSuratTerbit: "",
      tanggapanPerangkat: "",
      handledByUid: "",
      handledByName: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const infraRepRef = citizenDb.collection("citizen_reports").doc("rep_infra");
  await assertSucceeds(
    infraRepRef.set({
      reporterUid: OTHER_CITIZEN_UID,
      reporterNik: OTHER_CITIZEN_NIK,
      reporterNama: "NURMANSYAH",
      reporterKta: "",
      kategori: "Infrastruktur",
      judul: "Lampu Jalan Padam",
      lokasi: "Simpang Dusun Lon Awee",
      isiLaporan: "Tiga titik lampu penerangan jalan padam sejak dua malam terakhir.",
      status: "terkirim",
      tanggapanPerangkat: "",
      handledByUid: "",
      handledByName: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const secRepRef = citizenDb.collection("citizen_reports").doc("rep_kamtibmas");
  await assertSucceeds(
    secRepRef.set({
      reporterUid: OTHER_CITIZEN_UID,
      reporterNik: OTHER_CITIZEN_NIK,
      reporterNama: "NURMANSYAH",
      reporterKta: "",
      kategori: "Keamanan & Ketertiban",
      judul: "Pos Ronda Perlu Patroli Malam",
      lokasi: "Dusun Lamsutra",
      isiLaporan: "Terjadi aktivitas mencurigakan di sekitar kebun warga sekitar pukul 02.00 WIB.",
      status: "terkirim",
      tanggapanPerangkat: "",
      handledByUid: "",
      handledByName: "",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Citizen can list own docs, CANNOT read unfiltered or Keamanan's docs
  await assertSucceeds(
    citizenDb.collection("letter_requests").where("applicantUid", "==", OTHER_CITIZEN_UID).get()
  );
  await assertSucceeds(
    citizenDb.collection("citizen_reports").where("reporterUid", "==", OTHER_CITIZEN_UID).get()
  );
  await assertFails(citizenDb.collection("letter_requests").get());

  // Citizen cannot self-approve their own letter request
  await assertFails(
    reqRef.update({
      status: "selesai",
      nomorSuratTerbit: "470/999/LB/XII/2026",
      handledByUid: OTHER_CITIZEN_UID,
      handledByName: "NURMANSYAH",
      updatedAt: pastDate(2000),
    })
  );

  // Keamanan CAN list & respond to 'Keamanan & Ketertiban' reports, CANNOT read Infrastruktur report or Citizen's letter requests
  await assertSucceeds(
    keamananDb
      .collection("citizen_reports")
      .where("kategori", "==", "Keamanan & Ketertiban")
      .get()
  );
  await assertSucceeds(
    keamananDb.collection("citizen_reports").doc("rep_kamtibmas").update({
      status: "ditinjau",
      tanggapanPerangkat: "Petugas keamanan sedang melakukan patroli di Dusun Lamsutra.",
      handledByUid: CITIZEN_UID,
      handledByName: "EMI FAUZI",
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(keamananDb.collection("citizen_reports").doc("rep_infra").get());
  await assertFails(keamananDb.collection("letter_requests").doc("req_001").get());

  // Active official lists and processes citizen's request & report
  const sekdesDb = testEnv.authenticatedContext(SEKDES_UID).firestore();
  await assertSucceeds(sekdesDb.collection("letter_requests").get());
  await assertSucceeds(sekdesDb.collection("citizen_reports").get());
  await assertSucceeds(
    sekdesDb.collection("letter_requests").doc("req_001").update({
      status: "selesai",
      nomorSuratTerbit: "470/002/LB/XII/2026",
      tanggapanPerangkat: "Surat sudah diterbitkan dan siap diambil di kantor keuchik.",
      handledByUid: SEKDES_UID,
      handledByName: "SAFRIZAL",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    sekdesDb.collection("citizen_reports").doc("rep_infra").update({
      status: "ditinjau",
      tanggapanPerangkat: "Tim kebersihan & teknisi desa sedang mengecek lokasi.",
      handledByUid: SEKDES_UID,
      handledByName: "SAFRIZAL",
      updatedAt: pastDate(1000),
    })
  );
});
