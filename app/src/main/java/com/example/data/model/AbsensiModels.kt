package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PeranPengguna(val kode: String, val label: String) {
    ADMIN("admin", "Admin Madrasah"),
    GURU("guru", "Guru / Wali Kelas");

    companion object {
        fun fromKode(kode: String?): PeranPengguna {
            return entries.find { it.kode.equals(kode, ignoreCase = true) } ?: GURU
        }
    }
}

@IgnoreExtraProperties
data class Pengguna(
    @DocumentId val id: String = "",
    val uid: String = "",
    val username: String = "",
    val email: String = "",
    val nama: String = "",
    val peran: String = "guru",
    val kelasIds: List<String> = emptyList(),
    val aktif: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val peranEnum: PeranPengguna get() = PeranPengguna.fromKode(peran)
    val isAdmin: Boolean get() = peranEnum == PeranPengguna.ADMIN && aktif
    val isGuru: Boolean get() = peranEnum == PeranPengguna.GURU && aktif
}

@IgnoreExtraProperties
data class Kelas(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nama: String = "",
    val tahunAjaran: String = "2026/2027",
    val urutan: Long = 0L,
    val waliGuruEmail: String = "",
    val waliGuruNama: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@IgnoreExtraProperties
data class Siswa(
    @DocumentId val id: String = "",
    val userId: String = "",
    val nama: String = "",
    val nis: String = "",
    val kelasId: String = "",
    val waliGuruEmail: String = "",
    val aktif: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class StatusKehadiran(val kode: String, val label: String) {
    BELUM_ABSEN("BELUM_ABSEN", "Belum"),
    HADIR("HADIR", "Hadir"),
    IZIN("IZIN", "Izin"),
    SAKIT("SAKIT", "Sakit"),
    ALPA("ALPA", "Alpa");

    companion object {
        fun fromKode(kode: String?): StatusKehadiran {
            return entries.find { it.kode == kode } ?: BELUM_ABSEN
        }
    }
}

@IgnoreExtraProperties
data class Absensi(
    @DocumentId val id: String = "",
    val userId: String = "",
    val kelasId: String = "",
    val namaKelas: String = "",
    val waliGuruEmail: String = "",
    val tanggal: String = "",
    val bulanTahun: String = "",
    val statusSiswa: Map<String, String> = emptyMap(),
    val keteranganSiswa: Map<String, String> = emptyMap(),
    val diinputOleh: String = "",
    val diinputOlehUid: String = "",
    @ServerTimestamp val waktuInput: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class CsvSiswaRow(
    val nis: String,
    val nama: String,
    val namaKelas: String
)
