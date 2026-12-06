package com.example.ui.absensi

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AbsensiGuru
import com.example.data.model.JamAbsensiGuruConfig
import com.example.data.model.Pengguna
import com.example.data.model.RekapGuruItem
import com.example.data.repository.AbsensiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed interface AbsensiGuruUiState {
    data object Loading : AbsensiGuruUiState
    data class Success(
        val uidGuru: String,
        val namaGuru: String,
        val isAdmin: Boolean,
        val config: JamAbsensiGuruConfig,
        val selectedBulanTahun: String,
        val todayIso: String,
        val absensiHariIni: List<AbsensiGuru>,
        val riwayatSaya: List<AbsensiGuru>,
        val rekapGuruAdmin: List<RekapGuruItem>,
        val daftarGuruAll: List<Pengguna>,
        val isProcessing: Boolean = false,
        val message: String? = null,
        val isErrorMessage: Boolean = false
    ) : AbsensiGuruUiState {
        val sudahAbsenMasuk: AbsensiGuru?
            get() = absensiHariIni.find { it.sesi == "masuk" }

        val sudahAbsenPulang: AbsensiGuru?
            get() = absensiHariIni.find { it.sesi == "pulang" }
    }

    data class Error(val pesan: String) : AbsensiGuruUiState
}

class AbsensiGuruViewModel(
    private val repository: AbsensiRepository,
    private val currentUid: String,
    private val currentNamaGuru: String,
    private val isAdmin: Boolean
) : ViewModel() {

    private val _uiState = MutableStateFlow<AbsensiGuruUiState>(AbsensiGuruUiState.Loading)
    val uiState: StateFlow<AbsensiGuruUiState> = _uiState.asStateFlow()

    private val todayIso: String
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private val currentBulanTahunIso: String
        get() = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())

    private val _selectedBulanTahun = MutableStateFlow(currentBulanTahunIso)

    init {
        muatDataAbsensiGuru()
    }

    fun muatDataAbsensiGuru() {
        viewModelScope.launch {
            _uiState.value = AbsensiGuruUiState.Loading
            try {
                val config = repository.getJamAbsensiGuruConfig()
                val today = todayIso

                combine(
                    _selectedBulanTahun,
                    repository.observeAbsensiGuruHariIni(currentUid, today),
                    repository.observeAbsensiGuruBulanan(currentUid, _selectedBulanTahun.value),
                    repository.observeAllAbsensiGuruBulanan(_selectedBulanTahun.value),
                    if (isAdmin) repository.observeDaftarPenggunaAdmin() else MutableStateFlow(emptyList())
                ) { bulan, hariIniList, riwayatList, allBulananList, penggunaList ->
                    val allUsers = penggunaList.filter { it.aktif }

                    val rekapAdminList = if (isAdmin) {
                        hitungRekapGuruAdmin(allUsers, allBulananList)
                    } else {
                        emptyList()
                    }

                    AbsensiGuruUiState.Success(
                        uidGuru = currentUid,
                        namaGuru = currentNamaGuru,
                        isAdmin = isAdmin,
                        config = config,
                        selectedBulanTahun = bulan,
                        todayIso = today,
                        absensiHariIni = hariIniList,
                        riwayatSaya = riwayatList.sortedByDescending { it.tanggal },
                        rekapGuruAdmin = rekapAdminList,
                        daftarGuruAll = allUsers
                    )
                }.catch { err ->
                    Log.w("AbsensiGuruVM", "Error observe data absensi guru", err)
                    _uiState.value = AbsensiGuruUiState.Error(
                        err.localizedMessage ?: "Gagal memuat data absensi guru."
                    )
                }.collect { state ->
                    _uiState.value = state
                }
            } catch (e: Exception) {
                Log.w("AbsensiGuruVM", "Gagal inisialisasi absensi guru", e)
                _uiState.value = AbsensiGuruUiState.Error(
                    e.localizedMessage ?: "Terjadi kesalahan saat memuat absensi guru."
                )
            }
        }
    }

    fun gantiBulanTahun(bulanTahunIso: String) {
        _selectedBulanTahun.value = bulanTahunIso
    }

    fun clearMessage() {
        _uiState.update { state ->
            if (state is AbsensiGuruUiState.Success) {
                state.copy(message = null, isErrorMessage = false)
            } else state
        }
    }

    fun simpanAbsensiQr(
        sesi: String,
        scannedCode: String,
        onSuccess: (String) -> Unit
    ) {
        val state = _uiState.value as? AbsensiGuruUiState.Success ?: return
        if (state.isProcessing) return

        viewModelScope.launch {
            _uiState.update {
                if (it is AbsensiGuruUiState.Success) it.copy(isProcessing = true, message = null) else it
            }

            val cal = Calendar.getInstance()
            val jamHpMenit = (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).toLong()

            val result = repository.simpanAbsensiGuruQr(
                uidGuru = currentUid,
                namaGuru = currentNamaGuru,
                sesi = sesi,
                tanggalIso = todayIso,
                bulanTahunIso = currentBulanTahunIso,
                scannedCode = scannedCode,
                jamHpMenit = jamHpMenit,
                config = state.config
            )

            result.onSuccess {
                val msg = "Absen $sesi berhasil dicatat"
                _uiState.update { s ->
                    if (s is AbsensiGuruUiState.Success) s.copy(isProcessing = false, message = msg, isErrorMessage = false) else s
                }
                onSuccess(msg)
            }.onFailure { err ->
                val errMsg = err.localizedMessage ?: "Gagal mencatat absensi guru."
                _uiState.update { s ->
                    if (s is AbsensiGuruUiState.Success) s.copy(isProcessing = false, message = errMsg, isErrorMessage = true) else s
                }
            }
        }
    }

    fun simpanAbsensiGuruOlehPetugas(
        sesi: String,
        rawQrCode: String,
        onSuccess: (String) -> Unit
    ) {
        val state = _uiState.value as? AbsensiGuruUiState.Success ?: return
        if (state.isProcessing) return

        viewModelScope.launch {
            _uiState.update {
                if (it is AbsensiGuruUiState.Success) it.copy(isProcessing = true, message = null) else it
            }

            val cal = Calendar.getInstance()
            val jamHpMenit = (cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)).toLong()

            val result = repository.simpanAbsensiGuruOlehPetugas(
                adminUid = currentUid,
                sesi = sesi,
                rawQrCode = rawQrCode,
                tanggalIso = todayIso,
                bulanTahunIso = currentBulanTahunIso,
                jamHpMenit = jamHpMenit,
                config = state.config
            )

            result.onSuccess { (namaGuru, status, jamStr) ->
                val msg = "✔ $namaGuru -> $status (Sesi ${sesi.uppercase(Locale.US)} jam $jamStr)"
                _uiState.update { s ->
                    if (s is AbsensiGuruUiState.Success) s.copy(isProcessing = false, message = msg, isErrorMessage = false) else s
                }
                onSuccess(msg)
            }.onFailure { err ->
                val errMsg = err.localizedMessage ?: "Bukan QR Guru atau Token QR tidak valid"
                _uiState.update { s ->
                    if (s is AbsensiGuruUiState.Success) s.copy(isProcessing = false, message = errMsg, isErrorMessage = true) else s
                }
            }
        }
    }

    fun koreksiAbsensiGuruAdmin(
        targetUid: String,
        targetNama: String,
        tanggalIso: String,
        sesi: String,
        status: String,
        onSuccess: () -> Unit
    ) {
        if (!isAdmin) return
        val bulanTahunIso = if (tanggalIso.length >= 7) tanggalIso.substring(0, 7) else currentBulanTahunIso

        viewModelScope.launch {
            _uiState.update {
                if (it is AbsensiGuruUiState.Success) it.copy(isProcessing = true, message = null) else it
            }

            val result = repository.simpanKoreksiAbsensiGuruAdmin(
                uidGuru = targetUid,
                namaGuru = targetNama,
                tanggalIso = tanggalIso,
                bulanTahunIso = bulanTahunIso,
                sesi = sesi,
                status = status
            )

            result.onSuccess {
                _uiState.update { s ->
                    if (s is AbsensiGuruUiState.Success) s.copy(
                        isProcessing = false,
                        message = "Koreksi absensi $targetNama ($sesi) berhasil disimpan",
                        isErrorMessage = false
                    ) else s
                }
                onSuccess()
            }.onFailure { err ->
                _uiState.update { s ->
                    if (s is AbsensiGuruUiState.Success) s.copy(
                        isProcessing = false,
                        message = err.localizedMessage ?: "Gagal mengoreksi absensi guru.",
                        isErrorMessage = true
                    ) else s
                }
            }
        }
    }

    private fun hitungRekapGuruAdmin(
        daftarGuru: List<Pengguna>,
        absensiBulanan: List<AbsensiGuru>
    ): List<RekapGuruItem> {
        val groupedByGuru = absensiBulanan.groupBy { it.uidGuru }

        return daftarGuru.map { guru ->
            val listGuruDoc = groupedByGuru[guru.uid] ?: emptyList()
            var hadir = 0
            var terlambat = 0
            var izin = 0
            var sakit = 0
            var dinas = 0
            var alpa = 0

            listGuruDoc.forEach { doc ->
                when (doc.status.lowercase(Locale.US)) {
                    "hadir" -> hadir++
                    "terlambat" -> terlambat++
                    "izin" -> izin++
                    "sakit" -> sakit++
                    "dinas" -> dinas++
                    "alpa" -> alpa++
                }
            }

            RekapGuruItem(
                uidGuru = guru.uid,
                namaGuru = guru.nama.ifBlank { guru.username },
                username = guru.username,
                totalHadir = hadir,
                totalTerlambat = terlambat,
                totalIzin = izin,
                totalSakit = sakit,
                totalDinas = dinas,
                totalAlpa = alpa
            )
        }
    }
}
