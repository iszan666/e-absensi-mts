package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Absensi
import com.example.data.model.AbsensiGuru
import com.example.data.model.CsvSiswaRow
import com.example.data.model.GuruQrToken
import com.example.data.model.JamAbsensiGuruConfig
import com.example.data.model.Kelas
import com.example.data.model.Pengguna
import com.example.data.model.PeranPengguna
import com.example.data.model.Siswa
import com.example.data.model.generateSecure24Token
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

class AbsensiRepository(private val db: FirebaseFirestore = FirebaseFirestore.getInstance()) {

    constructor(context: Context) : this(FirebaseFirestore.getInstance())

    private val auth
        get() = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Pengguna belum masuk.")
    }

    private fun normalizeEmail(email: String): String {
        return email.trim().lowercase(Locale.US)
    }

    private fun sanitizeId(raw: String): String {
        return raw.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
    }

    /**
     * Membaca dokumen pengguna dari Firestore koleksi `users/{uid}`.
     * Mengembalikan object [Pengguna] jika ada dan [Pengguna.aktif] == true, atau null jika tidak ada.
     */
    suspend fun muatPenggunaByUid(
        uid: String = requireUserId()
    ): Result<Pengguna?> = runCatching {
        require(uid.isNotBlank()) { "UID pengguna tidak ditemukan." }

        val userRef = db.collection("users").document(uid)
        val userSnap = try {
            userRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, userRef.path)
            throw e
        }

        if (!userSnap.exists()) {
            return@runCatching null
        }

        val pengguna = userSnap.toObject(
            Pengguna::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
        )
        if (pengguna != null && pengguna.aktif) pengguna else null
    }

    suspend fun verifikasiAtauBootstrapPengguna(
        email: String,
        nama: String,
        uid: String = requireUserId()
    ): Result<Pengguna?> {
        return muatPenggunaByUid(uid)
    }

    private fun tambahkanSeedKelasDanSiswaKeBatch(
        batch: com.google.firebase.firestore.WriteBatch,
        adminUid: String,
        defaultWaliEmail: String,
        defaultWaliNama: String
    ) {
        val daftarKelas = listOf(
            Triple("kelas_7", "Kelas 7", 7L),
            Triple("kelas_8", "Kelas 8", 8L),
            Triple("kelas_9", "Kelas 9", 9L)
        )

        for ((kelasDocId, namaKelas, urutan) in daftarKelas) {
            val kelasRef = db.collection("kelas").document(kelasDocId)
            val payload = mapOf(
                "userId" to adminUid,
                "nama" to namaKelas,
                "tahunAjaran" to "2026/2027",
                "urutan" to urutan,
                "waliGuruEmail" to defaultWaliEmail,
                "waliGuruNama" to defaultWaliNama,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(kelasRef, payload)
        }

        val siswaPerKelas = mapOf(
            "kelas_7" to listOf(
                "2607001" to "Ahmad Fauzan Al-Farisi",
                "2607002" to "Aisyah Putri Rahmawati",
                "2607003" to "Bagas Pratama Wijaya",
                "2607004" to "Citra Lestari Ningsih",
                "2607005" to "Dimas Aditya Saputra",
                "2607006" to "Fatimah Az-Zahra",
                "2607007" to "Gilang Ramadhan Putra",
                "2607008" to "Hana Khairunnisa"
            ),
            "kelas_8" to listOf(
                "2508001" to "Irfan Maulana Hakim",
                "2508002" to "Jasmine Nurul Aini",
                "2508003" to "Khoirul Anam Syahputra",
                "2508004" to "Lailaatul Badriyah",
                "2508005" to "Muhammad Rizky Hidayat",
                "2508006" to "Nabila Syifa Azzahra",
                "2508007" to "Omar Faruq Abdillah",
                "2508008" to "Putri Maharani Kusuma"
            ),
            "kelas_9" to listOf(
                "2409001" to "Qoriatul Hasanah",
                "2409002" to "Rafi Ahmad Zulkarnain",
                "2409003" to "Salma Salsabila Humaira",
                "2409004" to "Taufiqurrahman Siddiq",
                "2409005" to "Umi Kulsum Mardiyah",
                "2409006" to "Vino Bastian Firmansyah",
                "2409007" to "Wulan Guritno Sari",
                "2409008" to "Zaidan Al-Ghifari"
            )
        )

        siswaPerKelas.forEach { (kelasDocId, siswaList) ->
            siswaList.forEach { (nis, namaSiswa) ->
                val siswaDocId = "siswa_$nis"
                val siswaRef = db.collection("siswa").document(siswaDocId)
                val siswaPayload = mapOf(
                    "userId" to adminUid,
                    "nama" to namaSiswa,
                    "nis" to nis,
                    "kelasId" to kelasDocId,
                    "waliGuruEmail" to defaultWaliEmail,
                    "aktif" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(siswaRef, siswaPayload)
            }
        }
    }

    // ==================== OBSERVERS (SESUAI PERAN ADMIN / GURU) ====================

    fun observeKelasList(
        isAdmin: Boolean,
        userEmail: String = "",
        kelasIds: List<String> = emptyList()
    ): Flow<List<Kelas>> = flow {
        val path = "kelas"
        val cleanKelasIds = kelasIds.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanEmail = normalizeEmail(userEmail)
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Kelas::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { kelas ->
                            isAdmin || cleanKelasIds.contains(kelas.id) || (cleanEmail.isNotBlank() && kelas.waliGuruEmail.equals(cleanEmail, ignoreCase = true))
                        }
                        .sortedWith(compareBy<Kelas> { it.urutan }.thenBy { it.nama })
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAllActiveSiswa(
        isAdmin: Boolean,
        userEmail: String = "",
        kelasIds: List<String> = emptyList()
    ): Flow<List<Siswa>> = flow {
        val path = "siswa"
        val cleanKelasIds = kelasIds.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanEmail = normalizeEmail(userEmail)
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Siswa::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { siswa ->
                            siswa.aktif && (isAdmin || cleanKelasIds.contains(siswa.kelasId) || (cleanEmail.isNotBlank() && siswa.waliGuruEmail.equals(cleanEmail, ignoreCase = true)))
                        }
                        .sortedBy { it.nama }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeSemuaSiswaAdmin(): Flow<List<Siswa>> = flow {
        val path = "siswa"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Siswa::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Siswa> { it.kelasId }.thenBy { it.nis })
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeDaftarPenggunaAdmin(): Flow<List<Pengguna>> = flow {
        val path = "users"
        emitAll(
            db.collection(path)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Pengguna::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy<Pengguna> { it.peran }.thenBy { it.nama })
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeAbsensiPadaTanggal(
        tanggal: String,
        isAdmin: Boolean,
        userEmail: String = "",
        kelasIds: List<String> = emptyList()
    ): Flow<List<Absensi>> = flow {
        val path = "absensi"
        val cleanKelasIds = kelasIds.map { it.trim() }.filter { it.isNotEmpty() }
        val cleanEmail = normalizeEmail(userEmail)
        emitAll(
            db.collection(path)
                .whereEqualTo("tanggal", tanggal)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Absensi::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { abs ->
                            isAdmin || cleanKelasIds.contains(abs.kelasId) || (cleanEmail.isNotBlank() && abs.waliGuruEmail.equals(cleanEmail, ignoreCase = true))
                        }
                }
                .catch { error ->
                    if (error is Exception) handleFirestoreError(error, OperationType.LIST, path)
                    throw error
                }
        )
    }

    // ==================== OPERASI BACA & SIMPAN ABSENSI ====================

    suspend fun getKelasById(kelasId: String): Result<Kelas?> = runCatching {
        val docRef = db.collection("kelas").document(kelasId)
        try {
            val snapshot = docRef.get().await()
            snapshot.toObject(Kelas::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }
    }

    suspend fun getSiswaAktifByKelas(
        kelasId: String,
        isAdmin: Boolean = true,
        userEmail: String = ""
    ): Result<List<Siswa>> = runCatching {
        val path = "siswa"
        try {
            val query = db.collection(path)
                .whereEqualTo("kelasId", kelasId)
                .whereEqualTo("aktif", true)
            val snapshot = query.get().await()
            snapshot.toObjects(Siswa::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .sortedBy { it.nama }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            throw e
        }
    }

    suspend fun getAbsensiByKelasDanTanggal(
        kelasId: String,
        tanggal: String,
        isAdmin: Boolean = true,
        userEmail: String = ""
    ): Result<Absensi?> = runCatching {
        val path = "absensi"
        try {
            val query = db.collection(path)
                .whereEqualTo("kelasId", kelasId)
                .whereEqualTo("tanggal", tanggal)
            val querySnapshot = query.get().await()
            querySnapshot.documents.firstOrNull()?.toObject(
                Absensi::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            throw e
        }
    }

    suspend fun getAbsensiByKelasDanBulan(
        kelasId: String,
        bulanTahun: String,
        isAdmin: Boolean = true,
        userEmail: String = ""
    ): Result<List<Absensi>> = runCatching {
        val path = "absensi"
        try {
            val query = db.collection(path)
                .whereEqualTo("kelasId", kelasId)
                .whereEqualTo("bulanTahun", bulanTahun)
            val querySnapshot = query.get().await()
            querySnapshot.toObjects(
                Absensi::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedBy { it.tanggal }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            throw e
        }
    }

    suspend fun simpanAbsensiHarian(
        kelasId: String,
        namaKelas: String,
        waliGuruEmail: String,
        tanggal: String,
        statusSiswa: Map<String, String>,
        keteranganSiswa: Map<String, String>,
        diinputOleh: String,
        isAdmin: Boolean,
        userEmail: String,
        userId: String = requireUserId()
    ): Result<String> = runCatching {
        val docId = "${kelasId}_$tanggal"
        val docRef = db.collection("absensi").document(docId)
        val bulanTahun = if (tanggal.length >= 7) tanggal.substring(0, 7) else tanggal
        val cleanWaliEmail = normalizeEmail(waliGuruEmail)
        val cleanedKeterangan = keteranganSiswa
            .mapValues { (_, v) -> v.trim().take(500) }
            .filterValues { it.isNotEmpty() }

        val existingAbsensi = getAbsensiByKelasDanTanggal(
            kelasId = kelasId,
            tanggal = tanggal,
            isAdmin = isAdmin,
            userEmail = userEmail
        ).getOrNull()

        if (existingAbsensi != null) {
            val updateRef = db.collection("absensi").document(existingAbsensi.id)
            val updatePayload = mapOf(
                "namaKelas" to namaKelas,
                "waliGuruEmail" to cleanWaliEmail,
                "bulanTahun" to bulanTahun,
                "statusSiswa" to statusSiswa,
                "keteranganSiswa" to cleanedKeterangan,
                "diinputOleh" to diinputOleh.ifBlank { "Guru MTs Al-Hikmah" },
                "diinputOlehUid" to userId,
                "waktuInput" to FieldValue.serverTimestamp()
            )
            try {
                updateRef.update(updatePayload).await()
                existingAbsensi.id
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, updateRef.path)
                throw e
            }
        } else {
            val createPayload = mapOf(
                "userId" to userId,
                "kelasId" to kelasId,
                "namaKelas" to namaKelas,
                "waliGuruEmail" to cleanWaliEmail,
                "tanggal" to tanggal,
                "bulanTahun" to bulanTahun,
                "statusSiswa" to statusSiswa,
                "keteranganSiswa" to cleanedKeterangan,
                "diinputOleh" to diinputOleh.ifBlank { "Guru MTs Al-Hikmah" },
                "diinputOlehUid" to userId,
                "waktuInput" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(createPayload).await()
                docId
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                throw e
            }
        }
    }

    // ==================== OPERASI MANAJEMEN ADMIN ====================

    suspend fun seedInitialDataIfEmpty(
        forceSeed: Boolean = false,
        userId: String = requireUserId(),
        userEmail: String = auth.currentUser?.email.orEmpty(),
        userName: String = auth.currentUser?.displayName ?: "Admin Madrasah"
    ): Result<Boolean> = runCatching {
        val cleanEmail = normalizeEmail(userEmail)
        val existingKelas = try {
            db.collection("kelas").get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "kelas")
            throw e
        }

        if (!existingKelas.isEmpty && !forceSeed) {
            return@runCatching false
        }

        val batch = db.batch()
        tambahkanSeedKelasDanSiswaKeBatch(
            batch = batch,
            adminUid = userId,
            defaultWaliEmail = cleanEmail,
            defaultWaliNama = userName
        )

        try {
            batch.commit().await()
            true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "seed_initial_data")
            throw e
        }
    }

    suspend fun updatePenggunaByUid(
        uid: String,
        nama: String,
        peran: String,
        kelasIds: List<String>,
        aktif: Boolean
    ): Result<Unit> = runCatching {
        require(uid.isNotBlank()) { "UID pengguna tidak valid." }
        val cleanNama = nama.trim()
        require(cleanNama.isNotBlank()) { "Nama pengguna tidak boleh kosong." }
        val cleanPeran = peran.trim().lowercase(Locale.US)
        require(cleanPeran == "admin" || cleanPeran == "guru") { "Peran tidak valid." }
        val cleanKelasIds = kelasIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()

        val docRef = db.collection("users").document(uid)
        val updatePayload = mapOf(
            "nama" to cleanNama,
            "peran" to cleanPeran,
            "kelasIds" to cleanKelasIds,
            "aktif" to aktif,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.update(updatePayload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun tambahAtauEditKelas(
        kelasId: String?,
        nama: String,
        tahunAjaran: String,
        urutan: Long,
        waliGuruEmail: String,
        waliGuruNama: String,
        adminUid: String = requireUserId()
    ): Result<String> = runCatching {
        val cleanWaliEmail = normalizeEmail(waliGuruEmail)
        val targetDocId = if (!kelasId.isNullOrBlank()) {
            kelasId
        } else {
            "kelas_${sanitizeId(nama.lowercase(Locale.US))}_${System.currentTimeMillis()}"
        }
        val docRef = db.collection("kelas").document(targetDocId)

        if (!kelasId.isNullOrBlank()) {
            // Update kelas dan sinkronkan waliGuruEmail ke siswa & absensi di kelas tersebut
            val siswaSnap = db.collection("siswa").whereEqualTo("kelasId", targetDocId).get().await()
            val absensiSnap = db.collection("absensi").whereEqualTo("kelasId", targetDocId).get().await()

            val batch = db.batch()
            batch.update(
                docRef,
                mapOf(
                    "nama" to nama.trim(),
                    "tahunAjaran" to tahunAjaran.trim(),
                    "urutan" to urutan,
                    "waliGuruEmail" to cleanWaliEmail,
                    "waliGuruNama" to waliGuruNama.trim(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            siswaSnap.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "waliGuruEmail" to cleanWaliEmail,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            absensiSnap.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf(
                        "namaKelas" to nama.trim(),
                        "waliGuruEmail" to cleanWaliEmail
                    )
                )
            }
            try {
                batch.commit().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
                throw e
            }
        } else {
            val payload = mapOf(
                "userId" to adminUid,
                "nama" to nama.trim(),
                "tahunAjaran" to tahunAjaran.trim(),
                "urutan" to urutan,
                "waliGuruEmail" to cleanWaliEmail,
                "waliGuruNama" to waliGuruNama.trim(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(payload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                throw e
            }
        }
        targetDocId
    }

    suspend fun aturWaliGuruKelas(
        kelas: Kelas,
        waliGuruEmail: String,
        waliGuruNama: String
    ): Result<Unit> = runCatching {
        tambahAtauEditKelas(
            kelasId = kelas.id,
            nama = kelas.nama,
            tahunAjaran = kelas.tahunAjaran,
            urutan = kelas.urutan,
            waliGuruEmail = waliGuruEmail,
            waliGuruNama = waliGuruNama
        ).getOrThrow()
    }

    suspend fun tambahAtauEditSiswa(
        siswaId: String?,
        nis: String,
        nama: String,
        kelas: Kelas,
        aktif: Boolean = true,
        adminUid: String = requireUserId()
    ): Result<String> = runCatching {
        val cleanNis = nis.trim()
        val cleanNama = nama.trim()
        require(cleanNis.isNotBlank() && cleanNama.isNotBlank()) {
            "NIS dan Nama Siswa wajib diisi."
        }
        val docId = if (!siswaId.isNullOrBlank()) {
            siswaId
        } else {
            "siswa_${sanitizeId(cleanNis)}"
        }
        val docRef = db.collection("siswa").document(docId)
        val snap = docRef.get().await()

        if (snap.exists()) {
            val updatePayload = mapOf(
                "nama" to cleanNama,
                "nis" to cleanNis,
                "kelasId" to kelas.id,
                "waliGuruEmail" to normalizeEmail(kelas.waliGuruEmail),
                "aktif" to aktif,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.update(updatePayload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.UPDATE, docRef.path)
                throw e
            }
        } else {
            val createPayload = mapOf(
                "userId" to adminUid,
                "nama" to cleanNama,
                "nis" to cleanNis,
                "kelasId" to kelas.id,
                "waliGuruEmail" to normalizeEmail(kelas.waliGuruEmail),
                "aktif" to aktif,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            try {
                docRef.set(createPayload).await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                throw e
            }
        }
        docId
    }

    suspend fun ubahStatusAktifSiswa(siswaId: String, aktifBaru: Boolean): Result<Unit> = runCatching {
        val docRef = db.collection("siswa").document(siswaId)
        try {
            docRef.update(
                mapOf(
                    "aktif" to aktifBaru,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    suspend fun pindahKelasSiswa(siswaId: String, kelasTujuan: Kelas): Result<Unit> = runCatching {
        val docRef = db.collection("siswa").document(siswaId)
        try {
            docRef.update(
                mapOf(
                    "kelasId" to kelasTujuan.id,
                    "waliGuruEmail" to normalizeEmail(kelasTujuan.waliGuruEmail),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            throw e
        }
    }

    /**
     * Mengimpor daftar siswa dari CSV (kolom: nis, nama, kelas).
     * Jika nama kelas pada baris CSV belum ada di koleksi `kelas`, kelas tersebut dibuat otomatis.
     */
    suspend fun imporSiswaDariCsv(
        barisCsv: List<CsvSiswaRow>,
        daftarKelasSaatIni: List<Kelas>,
        adminUid: String = requireUserId()
    ): Result<Int> = runCatching {
        require(barisCsv.isNotEmpty()) { "Tidak ada baris data siswa yang valid di dalam CSV." }

        val kelasMapByName = daftarKelasSaatIni.associateBy {
            it.nama.trim().lowercase(Locale.US)
        }.toMutableMap()

        // Muat juga variasi pencocokan angka (mis. "7", "7A", "Kelas 7")
        daftarKelasSaatIni.forEach { k ->
            val shortKey = k.nama.lowercase(Locale.US).removePrefix("kelas").trim()
            if (shortKey.isNotEmpty()) {
                kelasMapByName.putIfAbsent(shortKey, k)
            }
        }

        val existingSiswaSnap = db.collection("siswa").get().await()
        val existingSiswaIds = existingSiswaSnap.documents.map { it.id }.toSet()

        val batch = db.batch()
        var jumlahBerhasil = 0

        for (row in barisCsv) {
            val cleanNis = row.nis.trim()
            val cleanNama = row.nama.trim()
            val rawKelas = row.namaKelas.trim()
            if (cleanNis.isEmpty() || cleanNama.isEmpty() || rawKelas.isEmpty()) continue

            val lookupKey = rawKelas.lowercase(Locale.US)
            val normalizedNamaKelas = if (lookupKey.startsWith("kelas")) {
                rawKelas
            } else {
                "Kelas $rawKelas"
            }

            val targetKelas = kelasMapByName[lookupKey]
                ?: kelasMapByName[normalizedNamaKelas.lowercase(Locale.US)]
                ?: run {
                    // Buat kelas baru jika belum ada
                    val newKelasId = "kelas_${sanitizeId(normalizedNamaKelas.lowercase(Locale.US))}"
                    val angkaUrutan = Regex("\\d+").find(normalizedNamaKelas)?.value?.toLongOrNull() ?: 10L
                    val newKelasObj = Kelas(
                        id = newKelasId,
                        userId = adminUid,
                        nama = normalizedNamaKelas,
                        tahunAjaran = "2026/2027",
                        urutan = angkaUrutan,
                        waliGuruEmail = "",
                        waliGuruNama = ""
                    )
                    val kelasRef = db.collection("kelas").document(newKelasId)
                    batch.set(
                        kelasRef,
                        mapOf(
                            "userId" to adminUid,
                            "nama" to normalizedNamaKelas,
                            "tahunAjaran" to "2026/2027",
                            "urutan" to angkaUrutan,
                            "waliGuruEmail" to "",
                            "waliGuruNama" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    kelasMapByName[lookupKey] = newKelasObj
                    kelasMapByName[normalizedNamaKelas.lowercase(Locale.US)] = newKelasObj
                    newKelasObj
                }

            val siswaDocId = "siswa_${sanitizeId(cleanNis)}"
            val siswaRef = db.collection("siswa").document(siswaDocId)

            if (existingSiswaIds.contains(siswaDocId)) {
                batch.update(
                    siswaRef,
                    mapOf(
                        "nama" to cleanNama,
                        "nis" to cleanNis,
                        "kelasId" to targetKelas.id,
                        "waliGuruEmail" to normalizeEmail(targetKelas.waliGuruEmail),
                        "aktif" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    siswaRef,
                    mapOf(
                        "userId" to adminUid,
                        "nama" to cleanNama,
                        "nis" to cleanNis,
                        "kelasId" to targetKelas.id,
                        "waliGuruEmail" to normalizeEmail(targetKelas.waliGuruEmail),
                        "aktif" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            jumlahBerhasil++
        }

        try {
            batch.commit().await()
            jumlahBerhasil
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "impor_csv_siswa")
            throw e
        }
    }

    // ==================== OPERASI ABSENSI GURU ====================

    suspend fun getJamAbsensiGuruConfig(): JamAbsensiGuruConfig {
        return try {
            val docSnap = db.collection("config").document("jamAbsensiGuru").get().await()
            if (docSnap.exists()) {
                docSnap.toObject(JamAbsensiGuruConfig::class.java) ?: JamAbsensiGuruConfig()
            } else {
                JamAbsensiGuruConfig()
            }
        } catch (e: Exception) {
            JamAbsensiGuruConfig()
        }
    }

    suspend fun simpanAbsensiGuruQr(
        uidGuru: String = requireUserId(),
        namaGuru: String,
        sesi: String, // "masuk" / "pulang"
        tanggalIso: String, // "yyyy-MM-dd"
        bulanTahunIso: String, // "yyyy-MM"
        scannedCode: String,
        jamHpMenit: Long,
        config: JamAbsensiGuruConfig
    ): Result<Unit> = runCatching {
        val yyyyMMdd = tanggalIso.replace("-", "")
        val docId = "${yyyyMMdd}_${sesi}_${uidGuru}"
        val docRef = db.collection("absensiGuru").document(docId)

        val status = if (sesi == "masuk") {
            if (jamHpMenit <= config.batasMasukMenit) "Hadir" else "Terlambat"
        } else {
            "Hadir"
        }

        // Tepat 9 field persis
        val payload = mapOf(
            "tanggal" to tanggalIso,
            "bulanTahun" to bulanTahunIso,
            "sesi" to sesi,
            "uidGuru" to uidGuru,
            "namaGuru" to namaGuru,
            "status" to status,
            "waktu" to FieldValue.serverTimestamp(),
            "metode" to "qr",
            "kode" to scannedCode
        )

        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
            if (msg.contains("permission-denied") || msg.contains("permission denied")) {
                throw IllegalStateException("QR tidak valid atau absen di luar ketentuan")
            } else if (msg.contains("already exists")) {
                throw IllegalStateException("Anda sudah absen $sesi hari ini")
            } else {
                throw IllegalStateException("Anda sudah absen atau tidak diizinkan")
            }
        }
    }

    fun observeAbsensiGuruHariIni(
        uidGuru: String = requireUserId(),
        tanggalIso: String
    ): Flow<List<AbsensiGuru>> {
        return db.collection("absensiGuru")
            .whereEqualTo("uidGuru", uidGuru)
            .whereEqualTo("tanggal", tanggalIso)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(AbsensiGuru::class.java) }
            }
            .catch { emit(emptyList()) }
    }

    fun observeAbsensiGuruBulanan(
        uidGuru: String = requireUserId(),
        bulanTahunIso: String
    ): Flow<List<AbsensiGuru>> {
        return db.collection("absensiGuru")
            .whereEqualTo("uidGuru", uidGuru)
            .whereEqualTo("bulanTahun", bulanTahunIso)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(AbsensiGuru::class.java) }
            }
            .catch { emit(emptyList()) }
    }

    fun observeAllAbsensiGuruBulanan(
        bulanTahunIso: String
    ): Flow<List<AbsensiGuru>> {
        return db.collection("absensiGuru")
            .whereEqualTo("bulanTahun", bulanTahunIso)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(AbsensiGuru::class.java) }
            }
            .catch { emit(emptyList()) }
    }

    suspend fun simpanKoreksiAbsensiGuruAdmin(
        uidGuru: String,
        namaGuru: String,
        tanggalIso: String,
        bulanTahunIso: String,
        sesi: String,
        status: String
    ): Result<Unit> = runCatching {
        val yyyyMMdd = tanggalIso.replace("-", "")
        val docId = "${yyyyMMdd}_${sesi}_${uidGuru}"
        val docRef = db.collection("absensiGuru").document(docId)

        val payload = mapOf(
            "tanggal" to tanggalIso,
            "bulanTahun" to bulanTahunIso,
            "sesi" to sesi,
            "uidGuru" to uidGuru,
            "namaGuru" to namaGuru,
            "status" to status,
            "waktu" to FieldValue.serverTimestamp(),
            "metode" to "manual_admin",
            "kode" to "ADMIN_KOREKSI"
        )

        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    // ==================== KARTU QR GURU & SCAN OLEH PETUGAS ====================

    suspend fun buatAtauResetTokenQrGuru(
        uidGuru: String,
        namaGuru: String
    ): Result<String> = runCatching {
        require(uidGuru.isNotBlank()) { "UID Guru tidak boleh kosong." }
        val newToken = generateSecure24Token()
        val docRef = db.collection("guruQr").document(uidGuru)
        val payload = mapOf(
            "uidGuru" to uidGuru,
            "namaGuru" to namaGuru.ifBlank { "Guru MTs" },
            "token" to newToken
        )
        try {
            docRef.set(payload).await()
            newToken
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docRef.path)
            throw e
        }
    }

    suspend fun buatTokenQrUntukSemuaGuru(
        daftarGuru: List<Pengguna>
    ): Result<Int> = runCatching {
        val existingSnap = db.collection("guruQr").get().await()
        val existingUids = existingSnap.documents.map { it.id }.toSet()

        val batch = db.batch()
        var totalDibuat = 0

        daftarGuru.filter { it.aktif }.forEach { guru ->
            val uid = guru.uid.ifBlank { guru.id }
            if (uid.isNotBlank() && !existingUids.contains(uid)) {
                val newToken = generateSecure24Token()
                val docRef = db.collection("guruQr").document(uid)
                batch.set(
                    docRef,
                    mapOf(
                        "uidGuru" to uid,
                        "namaGuru" to guru.nama.ifBlank { guru.username },
                        "token" to newToken
                    )
                )
                totalDibuat++
            }
        }

        if (totalDibuat > 0) {
            batch.commit().await()
        }
        totalDibuat
    }

    fun observeGuruQrTokens(): Flow<List<GuruQrToken>> {
        return db.collection("guruQr")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { it.toObject(GuruQrToken::class.java) }
            }
            .catch { emit(emptyList()) }
    }

    suspend fun simpanAbsensiGuruOlehPetugas(
        adminUid: String = requireUserId(),
        sesi: String,
        rawQrCode: String,
        tanggalIso: String,
        bulanTahunIso: String,
        jamHpMenit: Long,
        config: JamAbsensiGuruConfig
    ): Result<Triple<String, String, String>> = runCatching {
        val cleanQr = rawQrCode.trim()
        if (!cleanQr.startsWith("GURU|")) {
            throw IllegalArgumentException("Bukan QR Guru atau Token QR tidak valid")
        }

        val parts = cleanQr.split("|")
        if (parts.size < 3) {
            throw IllegalArgumentException("Bukan QR Guru atau Token QR tidak valid")
        }

        val targetUidGuru = parts[1].trim()
        val targetToken = parts[2].trim()

        if (targetUidGuru.isBlank() || targetToken.isBlank()) {
            throw IllegalArgumentException("Bukan QR Guru atau Token QR tidak valid")
        }

        val qrDocSnap = db.collection("guruQr").document(targetUidGuru).get().await()
        if (!qrDocSnap.exists()) {
            throw IllegalArgumentException("Bukan QR Guru atau Token QR tidak valid")
        }

        val storedToken = qrDocSnap.getString("token").orEmpty()
        val namaGuru = qrDocSnap.getString("namaGuru") ?: "Guru MTs"

        if (storedToken != targetToken) {
            throw IllegalArgumentException("Bukan QR Guru atau Token QR tidak valid")
        }

        val yyyyMMdd = tanggalIso.replace("-", "")
        val docId = "${yyyyMMdd}_${sesi}_${targetUidGuru}"
        val docRef = db.collection("absensiGuru").document(docId)

        val existingDocSnap = docRef.get().await()
        if (existingDocSnap.exists()) {
            val existingWaktu = existingDocSnap.getTimestamp("waktu")?.toDate()
            val jamFormat = if (existingWaktu != null) {
                java.text.SimpleDateFormat("HH:mm", Locale.getDefault()).format(existingWaktu)
            } else {
                "-"
            }
            throw IllegalStateException("$namaGuru sudah absen $sesi jam $jamFormat")
        }

        val status = if (sesi == "masuk") {
            if (jamHpMenit <= config.batasMasukMenit) "Hadir" else "Terlambat"
        } else {
            "Hadir"
        }

        val payload = mapOf(
            "tanggal" to tanggalIso,
            "bulanTahun" to bulanTahunIso,
            "sesi" to sesi,
            "uidGuru" to targetUidGuru,
            "namaGuru" to namaGuru,
            "status" to status,
            "waktu" to FieldValue.serverTimestamp(),
            "metode" to "qr_guru",
            "diinputOlehUid" to adminUid
        )

        try {
            docRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
            if (msg.contains("already exists")) {
                throw IllegalStateException("$namaGuru sudah absen $sesi hari ini")
            } else {
                handleFirestoreError(e, OperationType.CREATE, docRef.path)
                throw e
            }
        }

        val jamHpFormatted = String.format(Locale.US, "%02d:%02d WIB", jamHpMenit / 60, jamHpMenit % 60)
        Triple(namaGuru, status, jamHpFormatted)
    }

    // ==================== PEMBUATAN PENGGUNA OLEH ADMIN & GANTI PASSWORD ====================

    suspend fun tambahPenggunaOlehAdmin(
        context: Context,
        nama: String,
        username: String,
        password: String,
        peran: String,
        kelasIds: List<String>
    ): Result<String> = runCatching {
        val cleanNama = nama.trim()
        require(cleanNama.isNotBlank()) { "Nama pengguna tidak boleh kosong." }

        val cleanUsername = username.trim().lowercase(Locale.US)
        require(cleanUsername.matches(Regex("^[a-z0-9]{3,}$"))) {
            "Username harus berupa huruf kecil dan angka saja, minimal 3 karakter, tanpa spasi."
        }

        require(password.length >= 8) {
            "Password awal minimal 8 karakter."
        }

        val cleanPeran = peran.trim().lowercase(Locale.US)
        require(cleanPeran == "admin" || cleanPeran == "guru") {
            "Peran harus 'admin' atau 'guru'."
        }

        // Pembersihan kelasIds dari string kosong dan spasi
        val cleanKelasIds = kelasIds.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
        val emailInternal = "$cleanUsername@alhikmah.com"

        // Reusable secondary FirebaseApp
        val mainApp = FirebaseApp.getInstance()
        val secondaryAppName = "secondaryApp"
        val secondaryApp = FirebaseApp.getApps(context).find { it.name == secondaryAppName }
            ?: FirebaseApp.initializeApp(context, mainApp.options, secondaryAppName)

        val secondaryAuth = FirebaseAuth.getInstance(secondaryApp)

        var newUid: String? = null
        try {
            val authResult = secondaryAuth.createUserWithEmailAndPassword(emailInternal, password).await()
            newUid = authResult.user?.uid ?: throw IllegalStateException("Gagal mendapatkan UID pengguna baru.")
            secondaryAuth.signOut()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthUserCollisionException) {
            throw IllegalArgumentException("Username '$cleanUsername' sudah dipakai. Silakan gunakan username lain.")
        } catch (e: FirebaseAuthWeakPasswordException) {
            throw IllegalArgumentException("Password terlalu lemah. Minimal 8 karakter.")
        } catch (e: FirebaseNetworkException) {
            throw IllegalStateException("Koneksi internet terputus. Periksa jaringan HP Anda dan coba lagi.")
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
            if (msg.contains("email-already-in-use") || msg.contains("collision")) {
                throw IllegalArgumentException("Username '$cleanUsername' sudah dipakai. Silakan gunakan username lain.")
            } else if (msg.contains("weak-password")) {
                throw IllegalArgumentException("Password terlalu lemah. Minimal 8 karakter.")
            } else if (msg.contains("network")) {
                throw IllegalStateException("Koneksi internet terputus. Periksa jaringan HP Anda dan coba lagi.")
            } else {
                throw e
            }
        }

        val createdUid = newUid ?: throw IllegalStateException("Gagal memproses pendaftaran pengguna.")

        val userDocRef = db.collection("users").document(createdUid)
        val payload = mapOf(
            "uid" to createdUid,
            "nama" to cleanNama,
            "username" to cleanUsername,
            "peran" to cleanPeran,
            "kelasIds" to cleanKelasIds,
            "aktif" to true,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        try {
            userDocRef.set(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
            val errorReason = if (msg.contains("permission-denied") || msg.contains("permission denied")) {
                "Permission denied saat membuat dokumen users/$createdUid"
            } else {
                e.localizedMessage ?: "Gagal menulis dokumen users/$createdUid"
            }
            throw FirestoreUserDocWriteException(createdUid, cleanUsername, IllegalStateException(errorReason, e))
        }

        createdUid
    }

    suspend fun gantiPasswordPengguna(
        passwordLama: String,
        passwordBaru: String
    ): Result<Unit> = runCatching {
        require(passwordLama.isNotBlank()) { "Password lama tidak boleh kosong." }
        require(passwordBaru.length >= 8) { "Password baru minimal 8 karakter." }

        val user = auth.currentUser ?: throw IllegalStateException("Pengguna belum masuk.")
        val userEmail = user.email ?: throw IllegalStateException("Email pengguna tidak ditemukan.")

        val credential = EmailAuthProvider.getCredential(userEmail, passwordLama)

        try {
            user.reauthenticate(credential).await()
            user.updatePassword(passwordBaru).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw IllegalArgumentException("Password lama yang Anda masukkan salah.")
        } catch (e: FirebaseAuthWeakPasswordException) {
            throw IllegalArgumentException("Password baru terlalu lemah. Minimal 8 karakter.")
        } catch (e: FirebaseNetworkException) {
            throw IllegalStateException("Koneksi internet terputus. Periksa jaringan HP Anda dan coba lagi.")
        } catch (e: Exception) {
            val msg = e.localizedMessage.orEmpty().lowercase(Locale.US)
            if (msg.contains("invalid-credential") || msg.contains("wrong-password") || msg.contains("invalid credential")) {
                throw IllegalArgumentException("Password lama yang Anda masukkan salah.")
            } else if (msg.contains("weak-password")) {
                throw IllegalArgumentException("Password baru terlalu lemah. Minimal 8 karakter.")
            } else if (msg.contains("network")) {
                throw IllegalStateException("Koneksi internet terputus. Periksa jaringan HP Anda dan coba lagi.")
            } else {
                throw e
            }
        }
    }
}

class FirestoreUserDocWriteException(
    val uid: String,
    val username: String,
    cause: Throwable
) : Exception("Akun terbuat (UID: $uid), tetapi gagal membuat dokumen profile di database. Silakan buat dokumen users/$uid manual di Firebase Console.", cause)


