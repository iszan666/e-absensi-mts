package com.example.ui.absensi

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Absensi
import com.example.data.model.Siswa
import com.example.data.model.StatusKehadiran
import com.example.data.repository.AbsensiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout

data class RingkasanHisa(
    val hadir: Int = 0,
    val izin: Int = 0,
    val sakit: Int = 0,
    val alpa: Int = 0
) {
    val total: Int get() = hadir + izin + sakit + alpa
}

sealed interface InputAbsensiUiState {
    data object Loading : InputAbsensiUiState
    data class Success(
        val kelasId: String,
        val namaKelas: String,
        val waliGuruEmail: String,
        val tanggalIso: String,
        val daftarSiswa: List<Siswa>,
        val statusMap: Map<String, StatusKehadiran>,
        val keteranganMap: Map<String, String>,
        val existingAbsensi: Absensi?,
        val isSaving: Boolean = false,
        val saveError: String? = null,
        val hasUnsavedChanges: Boolean = false
    ) : InputAbsensiUiState {
        val isEditMode: Boolean get() = existingAbsensi != null

        val ringkasan: RingkasanHisa
            get() {
                var h = 0
                var i = 0
                var s = 0
                var a = 0
                daftarSiswa.forEach { siswa ->
                    when (statusMap[siswa.id] ?: StatusKehadiran.BELUM_ABSEN) {
                        StatusKehadiran.BELUM_ABSEN -> {}
                        StatusKehadiran.HADIR -> h++
                        StatusKehadiran.IZIN -> i++
                        StatusKehadiran.SAKIT -> s++
                        StatusKehadiran.ALPA -> a++
                    }
                }
                return RingkasanHisa(hadir = h, izin = i, sakit = s, alpa = a)
            }
    }

    data class Error(val pesan: String) : InputAbsensiUiState
}

class InputAbsensiViewModel(
    private val repository: AbsensiRepository,
    private val currentUserId: String,
    private val userEmail: String,
    private val isAdmin: Boolean,
    private val kelasId: String,
    private val namaKelas: String,
    private val waliGuruEmail: String,
    private val tanggalIso: String
) : ViewModel() {

    private val _uiState = MutableStateFlow<InputAbsensiUiState>(InputAbsensiUiState.Loading)
    val uiState: StateFlow<InputAbsensiUiState> = _uiState.asStateFlow()

    init {
        muatDataAbsensiKelas()
    }

    fun muatDataAbsensiKelas() {
        viewModelScope.launch {
            _uiState.value = InputAbsensiUiState.Loading
            try {
                val siswaResult = repository.getSiswaAktifByKelas(
                    kelasId = kelasId,
                    isAdmin = isAdmin,
                    userEmail = userEmail
                )
                val absensiResult = repository.getAbsensiByKelasDanTanggal(
                    kelasId = kelasId,
                    tanggal = tanggalIso,
                    isAdmin = isAdmin,
                    userEmail = userEmail
                )

                val daftarSiswa = siswaResult.getOrThrow()
                val existingAbsensi = absensiResult.getOrThrow()

                val initialStatusMap = mutableMapOf<String, StatusKehadiran>()
                val initialKeteranganMap = mutableMapOf<String, String>()

                daftarSiswa.forEach { siswa ->
                    val savedKode = existingAbsensi?.statusSiswa?.get(siswa.id)
                    initialStatusMap[siswa.id] = StatusKehadiran.fromKode(savedKode)

                    val savedKet = existingAbsensi?.keteranganSiswa?.get(siswa.id).orEmpty()
                    if (savedKet.isNotBlank()) {
                        initialKeteranganMap[siswa.id] = savedKet
                    }
                }

                _uiState.value = InputAbsensiUiState.Success(
                    kelasId = kelasId,
                    namaKelas = namaKelas,
                    waliGuruEmail = waliGuruEmail,
                    tanggalIso = tanggalIso,
                    daftarSiswa = daftarSiswa,
                    statusMap = initialStatusMap,
                    keteranganMap = initialKeteranganMap,
                    existingAbsensi = existingAbsensi,
                    isSaving = false,
                    saveError = null,
                    hasUnsavedChanges = false
                )
            } catch (e: Exception) {
                Log.w(TAG, "Gagal memuat daftar siswa dan absensi", e)
                _uiState.value = InputAbsensiUiState.Error(
                    e.localizedMessage ?: "Gagal memuat daftar siswa. Periksa koneksi internet Anda dan coba lagi."
                )
            }
        }
    }

    fun ubahStatusSiswa(siswaId: String, statusBaru: StatusKehadiran) {
        _uiState.update { state ->
            if (state is InputAbsensiUiState.Success) {
                val updatedStatus = state.statusMap.toMutableMap().apply {
                    this[siswaId] = statusBaru
                }
                val updatedKeterangan = state.keteranganMap.toMutableMap().apply {
                    if (statusBaru != StatusKehadiran.IZIN && statusBaru != StatusKehadiran.SAKIT) {
                        remove(siswaId)
                    }
                }
                state.copy(
                    statusMap = updatedStatus,
                    keteranganMap = updatedKeterangan,
                    saveError = null,
                    hasUnsavedChanges = true
                )
            } else {
                state
            }
        }
    }

    fun ubahKeteranganSiswa(siswaId: String, keteranganBaru: String) {
        _uiState.update { state ->
            if (state is InputAbsensiUiState.Success) {
                val updatedKeterangan = state.keteranganMap.toMutableMap().apply {
                    this[siswaId] = keteranganBaru.take(250)
                }
                state.copy(
                    keteranganMap = updatedKeterangan,
                    saveError = null,
                    hasUnsavedChanges = true
                )
            } else {
                state
            }
        }
    }

    fun setSemuaHadir() {
        _uiState.update { state ->
            if (state is InputAbsensiUiState.Success) {
                val semuaHadirMap = state.daftarSiswa.associate { it.id to StatusKehadiran.HADIR }
                state.copy(
                    statusMap = semuaHadirMap,
                    keteranganMap = emptyMap(),
                    saveError = null,
                    hasUnsavedChanges = true
                )
            } else {
                state
            }
        }
    }

    fun simpanAbsensi(
        namaGuru: String,
        isOnline: Boolean,
        onSuccess: (String) -> Unit
    ) {
        val currentState = _uiState.value as? InputAbsensiUiState.Success ?: return
        if (currentState.isSaving) return

        if (!isOnline) {
            _uiState.update { state ->
                if (state is InputAbsensiUiState.Success) {
                    state.copy(
                        saveError = "Koneksi internet terputus. Periksa jaringan HP Anda lalu tekan Simpan kembali."
                    )
                } else {
                    state
                }
            }
            return
        }

        viewModelScope.launch {
            _uiState.update { state ->
                if (state is InputAbsensiUiState.Success) {
                    state.copy(isSaving = true, saveError = null)
                } else {
                    state
                }
            }

            val statusKodeMap = currentState.daftarSiswa.associate { siswa ->
                val rawStatus = currentState.statusMap[siswa.id]
                val status = if (rawStatus == null || rawStatus == StatusKehadiran.BELUM_ABSEN) {
                    StatusKehadiran.HADIR
                } else {
                    rawStatus
                }
                siswa.id to status.kode
            }

            val filteredKeteranganMap = currentState.daftarSiswa.mapNotNull { siswa ->
                val status = currentState.statusMap[siswa.id] ?: StatusKehadiran.HADIR
                val ket = currentState.keteranganMap[siswa.id]?.trim().orEmpty()
                if ((status == StatusKehadiran.IZIN || status == StatusKehadiran.SAKIT) && ket.isNotEmpty()) {
                    siswa.id to ket
                } else {
                    null
                }
            }.toMap()

            val result = runCatching {
                withTimeout(SAVE_TIMEOUT_MS) {
                    repository.simpanAbsensiHarian(
                        kelasId = kelasId,
                        namaKelas = namaKelas,
                        waliGuruEmail = waliGuruEmail,
                        tanggal = tanggalIso,
                        statusSiswa = statusKodeMap,
                        keteranganSiswa = filteredKeteranganMap,
                        diinputOleh = namaGuru,
                        isAdmin = isAdmin,
                        userEmail = userEmail,
                        userId = currentUserId
                    ).getOrThrow()
                }
            }

            result.onSuccess {
                val ringkasan = currentState.ringkasan
                val pesanSukses = "Absensi $namaKelas berhasil disimpan (H:${ringkasan.hadir} I:${ringkasan.izin} S:${ringkasan.sakit} A:${ringkasan.alpa})"
                onSuccess(pesanSukses)
            }.onFailure { err ->
                Log.w(TAG, "Gagal menyimpan absensi", err)
                _uiState.update { state ->
                    if (state is InputAbsensiUiState.Success) {
                        state.copy(
                            isSaving = false,
                            saveError = err.localizedMessage
                                ?: "Gagal menyimpan absensi ke server. Pastikan koneksi internet stabil dan coba lagi."
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    companion object {
        private const val TAG = "InputAbsensiVM"
        private const val SAVE_TIMEOUT_MS = 12000L
    }
}
