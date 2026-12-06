package com.example.data.repository

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.CsvSiswaRow
import com.example.data.model.PeranPengguna
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.net.HttpURLConnection
import java.net.URL

class AbsensiRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Before
    fun resetEmulatorData(): Unit = runBlocking {
        withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(
                    "http://127.0.0.1:8085/emulator/v1/projects/demo-no-project/databases/$databaseId/documents"
                )
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "DELETE"
                    connectTimeout = 3000
                    readTimeout = 3000
                }
                conn.responseCode
                conn.disconnect()
            }
        }
        Unit
    }

    @Test
    fun verifikasiAtauBootstrapPengguna_firstUserBecomesAdminAndSeedsThreeClasses() = runBlocking {
        val adminEmail = "admin1@mtsalhikmah.sch.id"
        val adminUid = signInTestUser(adminEmail)
        val repository = AbsensiRepository(firestore)

        val bootstrapResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.verifikasiAtauBootstrapPengguna(
                email = adminEmail,
                nama = "Kepala Madrasah",
                uid = adminUid
            )
        }
        assertTrue("Bootstrap failed: ${bootstrapResult.exceptionOrNull()}", bootstrapResult.isSuccess)
        val penggunaAdmin = bootstrapResult.getOrNull()
        assertNotNull(penggunaAdmin)
        assertEquals(PeranPengguna.ADMIN, penggunaAdmin?.peranEnum)

        val emittedKelas = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeKelasList(isAdmin = true, userEmail = adminEmail).first { it.size == 3 }
        }
        assertEquals(listOf("Kelas 7", "Kelas 8", "Kelas 9"), emittedKelas.map { it.nama })

        // Pengguna kedua yang belum didaftarkan harus ditolak (mengembalikan null)
        val unregisteredEmail = "asing@gmail.com"
        val unregisteredUid = signInTestUser(unregisteredEmail)
        val secondCheck = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.verifikasiAtauBootstrapPengguna(
                email = unregisteredEmail,
                nama = "Pengguna Asing",
                uid = unregisteredUid
            )
        }
        assertTrue(secondCheck.isSuccess)
        assertNull(secondCheck.getOrNull())
    }

    @Test
    fun adminKelolaKelasSiswaCsvDanGuruPengampu_guruHanyaAksesKelasYangDiampu() = runBlocking {
        val adminEmail = "admin_utama@mtsalhikmah.sch.id"
        val adminUid = signInTestUser(adminEmail)
        val repository = AbsensiRepository(firestore)

        // 1. Bootstrap Admin Utama
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.verifikasiAtauBootstrapPengguna(adminEmail, "Admin Utama", adminUid).getOrThrow()
        }

        // 2. Admin mendaftarkan Guru Kelas 7 dan mengatur wali kelas_7
        val guru7Email = "guru7@mtsalhikmah.sch.id"
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.simpanPengguna(
                email = guru7Email,
                nama = "Ustadz Ahmad",
                peran = PeranPengguna.GURU,
                aktif = true
            ).getOrThrow()
        }

        val kelas7 = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.getKelasById("kelas_7").getOrThrow()!!
        }
        withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.aturWaliGuruKelas(
                kelas = kelas7,
                waliGuruEmail = guru7Email,
                waliGuruNama = "Ustadz Ahmad"
            ).getOrThrow()
        }

        // 3. Admin mengimpor CSV siswa baru ke Kelas 7
        val semuaKelas = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeKelasList(isAdmin = true, userEmail = adminEmail).first { it.size == 3 }
        }
        val imporResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.imporSiswaDariCsv(
                barisCsv = listOf(
                    CsvSiswaRow(nis = "2607099", nama = "Zaki Mubarak", namaKelas = "Kelas 7")
                ),
                daftarKelasSaatIni = semuaKelas,
                adminUid = adminUid
            )
        }
        assertEquals(1, imporResult.getOrThrow())

        // 4. Masuk sebagai Guru Kelas 7
        val guru7Uid = signInTestUser(guru7Email)
        val verifikasiGuru = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.verifikasiAtauBootstrapPengguna(guru7Email, "Ustadz Ahmad", guru7Uid).getOrThrow()
        }
        assertNotNull(verifikasiGuru)
        assertEquals(PeranPengguna.GURU, verifikasiGuru?.peranEnum)

        // Guru Kelas 7 hanya melihat Kelas 7
        val kelasGuru7 = withTimeout(FLOW_TIMEOUT_MS) {
            repository.observeKelasList(isAdmin = false, userEmail = guru7Email).first { it.isNotEmpty() }
        }
        assertEquals(1, kelasGuru7.size)
        assertEquals("kelas_7", kelasGuru7.first().id)

        // Guru Kelas 7 menyimpan & mengedit absensi Kelas 7
        val tanggal = "2026-11-02"
        val simpanResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.simpanAbsensiHarian(
                kelasId = "kelas_7",
                namaKelas = "Kelas 7",
                waliGuruEmail = guru7Email,
                tanggal = tanggal,
                statusSiswa = mapOf("siswa_2607001" to "HADIR", "siswa_2607099" to "IZIN"),
                keteranganSiswa = mapOf("siswa_2607099" to "Lomba MTQ"),
                diinputOleh = "Ustadz Ahmad",
                isAdmin = false,
                userEmail = guru7Email,
                userId = guru7Uid
            )
        }
        assertTrue("Guru simpan absensi gagal: ${simpanResult.exceptionOrNull()}", simpanResult.isSuccess)

        // Guru Kelas 7 ditolak saat membaca Kelas 8 yang tidak diampu
        val aksesKelas8 = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.getKelasById("kelas_8")
        }
        assertTrue(aksesKelas8.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            aksesKelas8.exceptionOrNull()?.unwrapFirestoreException()?.code
        )

        // Guru Kelas 7 ditolak saat mencoba mengubah master data siswa
        val ubahSiswaResult = withTimeout(DEFAULT_TIMEOUT_MS) {
            repository.ubahStatusAktifSiswa("siswa_2607001", false)
        }
        assertTrue(ubahSiswaResult.isFailure)
        assertEquals(
            FirebaseFirestoreException.Code.PERMISSION_DENIED,
            ubahSiswaResult.exceptionOrNull()?.unwrapFirestoreException()?.code
        )
    }

    @Test
    fun observeKelasList_unauthenticatedUser_failsWithPermissionDenied() = runBlocking {
        auth.signOut()
        val repository = AbsensiRepository(firestore)

        var caughtException: Throwable? = null
        try {
            withTimeout(FLOW_TIMEOUT_MS) {
                repository.observeKelasList(isAdmin = false, userEmail = "anon@gmail.com").first()
            }
        } catch (e: Throwable) {
            caughtException = e
        }
        assertNotNull(caughtException)
        val firestoreException = caughtException?.unwrapFirestoreException()
        assertNotNull(firestoreException)
        assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, firestoreException?.code)
    }

    private companion object {
        const val DEFAULT_TIMEOUT_MS = 8000L
        const val FLOW_TIMEOUT_MS = 5000L
    }
}
