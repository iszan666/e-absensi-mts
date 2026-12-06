package com.example.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@IgnoreExtraProperties
data class JamAbsensiGuruConfig(
    val batasMasukMenit: Long = 435, // 07:15 WIB (7 * 60 + 15)
    val batasPulangMenit: Long = 840, // 14:00 WIB (14 * 60)
    val hariKerja: List<Long> = listOf(1L, 2L, 3L, 4L, 5L, 6L), // Senin - Sabtu
    val hariLibur: List<String> = emptyList() // yyyy-MM-dd
)

@IgnoreExtraProperties
data class AbsensiGuru(
    @DocumentId val id: String = "",
    val tanggal: String = "", // yyyy-MM-dd
    val bulanTahun: String = "", // yyyy-MM
    val sesi: String = "", // "masuk" / "pulang"
    val uidGuru: String = "",
    val namaGuru: String = "",
    val status: String = "", // "Hadir", "Terlambat", "Izin", "Sakit", "Dinas", "Alpa"
    @ServerTimestamp val waktu: Timestamp? = null,
    val metode: String = "", // "qr" / "manual_admin"
    val kode: String = "" // Isi QR hasil scan
)

data class RekapGuruItem(
    val uidGuru: String,
    val namaGuru: String,
    val username: String = "",
    val totalHadir: Int = 0,
    val totalTerlambat: Int = 0,
    val totalIzin: Int = 0,
    val totalSakit: Int = 0,
    val totalDinas: Int = 0,
    val totalAlpa: Int = 0
)

@IgnoreExtraProperties
data class GuruQrToken(
    @DocumentId val uidGuru: String = "",
    val namaGuru: String = "",
    val token: String = ""
) {
    val qrPayload: String get() = "GURU|$uidGuru|$token"
}

fun generateSecure24Token(): String {
    val allowedChars = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
    val random = java.security.SecureRandom()
    val sb = StringBuilder(24)
    for (i in 0 until 24) {
        sb.append(allowedChars[random.nextInt(allowedChars.length)])
    }
    return sb.toString()
}

