package com.example.ui.admin

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.CsvSiswaRow
import com.example.data.model.GuruQrToken
import com.example.data.model.Kelas
import com.example.data.model.Pengguna
import com.example.data.model.PeranPengguna
import com.example.data.model.Siswa
import com.example.data.repository.AbsensiRepository
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FilterStatusSiswa(val label: String) {
    SEMUA("Semua"),
    AKTIF("Aktif"),
    NONAKTIF("Nonaktif")
}

sealed interface AdminUiState {
    data object Loading : AdminUiState
    data class Success(
        val daftarKelas: List<Kelas>,
        val daftarSiswa: List<Siswa>,
        val daftarPengguna: List<Pengguna>,
        val guruQrTokens: List<GuruQrToken> = emptyList(),
        val filterKelasId: String?, // null = semua kelas
        val filterStatusSiswa: FilterStatusSiswa,
        val isBusy: Boolean = false
    ) : AdminUiState {
        val guruQrTokenMap: Map<String, String>
            get() = guruQrTokens.associate { it.uidGuru to it.token }

        val siswaTerfilter: List<Siswa>
            get() = daftarSiswa.filter { siswa ->
                val cocokKelas = filterKelasId == null || siswa.kelasId == filterKelasId
                val cocokStatus = when (filterStatusSiswa) {
                    FilterStatusSiswa.SEMUA -> true
                    FilterStatusSiswa.AKTIF -> siswa.aktif
                    FilterStatusSiswa.NONAKTIF -> !siswa.aktif
                }
                cocokKelas && cocokStatus
            }
    }

    data class Error(val pesan: String) : AdminUiState
}

class AdminViewModel(
    private val repository: AbsensiRepository,
    private val adminUid: String,
    private val adminEmail: String
) : ViewModel() {

    private val _filterKelasId = MutableStateFlow<String?>(null)
    private val _filterStatusSiswa = MutableStateFlow(FilterStatusSiswa.SEMUA)
    private val _isBusy = MutableStateFlow(false)

    private val _pesanNotifikasi = MutableStateFlow<String?>(null)
    val pesanNotifikasi: StateFlow<String?> = _pesanNotifikasi.asStateFlow()

    val uiState: StateFlow<AdminUiState> = combine(
        combine(
            repository.observeKelasList(isAdmin = true, userEmail = adminEmail),
            repository.observeSemuaSiswaAdmin(),
            repository.observeDaftarPenggunaAdmin()
        ) { k, s, p -> Triple(k, s, p) },
        combine(
            repository.observeGuruQrTokens(),
            _filterKelasId,
            combine(_filterStatusSiswa, _isBusy) { status, busy -> status to busy }
        ) { g, f, (st, b) -> Triple(g, f, st to b) }
    ) { group1, group2 ->
        val (kelasList, siswaList, penggunaList) = group1
        val (guruQrList, filterKelas, statusAndBusy) = group2
        val (filterStatus, busy) = statusAndBusy

        AdminUiState.Success(
            daftarKelas = kelasList,
            daftarSiswa = siswaList,
            daftarPengguna = penggunaList,
            guruQrTokens = guruQrList,
            filterKelasId = filterKelas,
            filterStatusSiswa = filterStatus,
            isBusy = busy
        ) as AdminUiState
    }
        .catch { e ->
            Log.w(TAG, "Gagal memuat data panel admin", e)
            emit(
                AdminUiState.Error(
                    e.localizedMessage ?: "Gagal memuat data manajemen admin."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = AdminUiState.Loading
        )

    fun setFilterKelas(kelasId: String?) {
        _filterKelasId.value = kelasId
    }

    fun setFilterStatusSiswa(filter: FilterStatusSiswa) {
        _filterStatusSiswa.value = filter
    }

    fun konsumsiNotifikasi() {
        _pesanNotifikasi.value = null
    }

    fun simpanKelas(
        kelasId: String?,
        nama: String,
        tahunAjaran: String,
        urutan: Long,
        waliGuruEmail: String,
        waliGuruNama: String
    ) {
        if (nama.isBlank()) {
            _pesanNotifikasi.value = "Nama kelas tidak boleh kosong."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.tambahAtauEditKelas(
                kelasId = kelasId,
                nama = nama,
                tahunAjaran = tahunAjaran.ifBlank { "2026/2027" },
                urutan = urutan,
                waliGuruEmail = waliGuruEmail,
                waliGuruNama = waliGuruNama,
                adminUid = adminUid
            )
            _isBusy.value = false
            result.onSuccess {
                _pesanNotifikasi.value = "Data kelas ${nama.trim()} berhasil disimpan."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal menyimpan data kelas."
            }
        }
    }

    fun aturGuruPengampuKelas(kelas: Kelas, guru: Pengguna?) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.aturWaliGuruKelas(
                kelas = kelas,
                waliGuruEmail = guru?.email.orEmpty(),
                waliGuruNama = guru?.nama.orEmpty()
            )
            _isBusy.value = false
            result.onSuccess {
                val info = if (guru != null) {
                    "${guru.nama} ditetapkan mengampu ${kelas.nama}."
                } else {
                    "Guru pengampu ${kelas.nama} dikosongkan."
                }
                _pesanNotifikasi.value = info
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal mengatur guru pengampu kelas."
            }
        }
    }

    fun simpanSiswa(
        siswaId: String?,
        nis: String,
        nama: String,
        kelas: Kelas,
        aktif: Boolean = true
    ) {
        if (nis.isBlank() || nama.isBlank()) {
            _pesanNotifikasi.value = "NIS dan Nama Siswa wajib diisi."
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.tambahAtauEditSiswa(
                siswaId = siswaId,
                nis = nis,
                nama = nama,
                kelas = kelas,
                aktif = aktif,
                adminUid = adminUid
            )
            _isBusy.value = false
            result.onSuccess {
                _pesanNotifikasi.value = "Data siswa ${nama.trim()} berhasil disimpan."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal menyimpan data siswa."
            }
        }
    }

    fun toggleAktifSiswa(siswa: Siswa) {
        viewModelScope.launch {
            _isBusy.value = true
            val statusBaru = !siswa.aktif
            val result = repository.ubahStatusAktifSiswa(siswa.id, statusBaru)
            _isBusy.value = false
            result.onSuccess {
                val label = if (statusBaru) "diaktifkan kembali" else "dinonaktifkan"
                _pesanNotifikasi.value = "Siswa ${siswa.nama} berhasil $label."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal mengubah status siswa."
            }
        }
    }

    fun pindahkanKelasSiswa(siswa: Siswa, kelasTujuan: Kelas) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.pindahKelasSiswa(siswa.id, kelasTujuan)
            _isBusy.value = false
            result.onSuccess {
                _pesanNotifikasi.value = "${siswa.nama} dipindahkan ke ${kelasTujuan.nama}."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal memindahkan kelas siswa."
            }
        }
    }

    fun imporCsvSiswa(teksCsv: String) {
        val currentState = uiState.value as? AdminUiState.Success ?: return
        val barisTerurai = parseCsvSiswa(teksCsv)
        if (barisTerurai.isEmpty()) {
            _pesanNotifikasi.value = "Format CSV tidak valid atau kosong. Gunakan kolom: nis, nama, kelas"
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.imporSiswaDariCsv(
                barisCsv = barisTerurai,
                daftarKelasSaatIni = currentState.daftarKelas,
                adminUid = adminUid
            )
            _isBusy.value = false
            result.onSuccess { jumlah ->
                _pesanNotifikasi.value = "Berhasil mengimpor $jumlah data siswa dari CSV."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal mengimpor data CSV siswa."
            }
        }
    }

    fun editAkunPengguna(
        penggunaTarget: Pengguna,
        namaBaru: String,
        peranBaru: String,
        aktifBaru: Boolean,
        kelasIdsBaru: List<String>
    ) {
        val currentState = uiState.value as? AdminUiState.Success ?: return

        val targetUid = penggunaTarget.uid.ifBlank { penggunaTarget.id }
        val isSelf = targetUid == adminUid

        if (isSelf) {
            if (peranBaru.trim().lowercase() != "admin" || !aktifBaru) {
                _pesanNotifikasi.value = "Anda tidak dapat mengubah peran atau menonaktifkan akun sendiri."
                return
            }
        }

        if (penggunaTarget.isAdmin && (!aktifBaru || peranBaru.trim().lowercase() != "admin")) {
            val adminAktifLain = currentState.daftarPengguna.count {
                it.isAdmin && (it.uid.ifBlank { it.id } != targetUid)
            }
            if (adminAktifLain < 1) {
                _pesanNotifikasi.value = "Harus tersisa minimal satu Admin aktif di sistem."
                return
            }
        }

        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updatePenggunaByUid(
                uid = targetUid,
                nama = namaBaru,
                peran = peranBaru,
                kelasIds = kelasIdsBaru,
                aktif = aktifBaru
            )
            _isBusy.value = false
            result.onSuccess {
                _pesanNotifikasi.value = "Data akun ${namaBaru.trim()} berhasil diperbarui."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal memperbarui akun pengguna."
            }
        }
    }

    fun tambahPenggunaOlehAdmin(
        context: android.content.Context,
        nama: String,
        username: String,
        password: String,
        peran: String,
        kelasIds: List<String>
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.tambahPenggunaOlehAdmin(
                context = context,
                nama = nama,
                username = username,
                password = password,
                peran = peran,
                kelasIds = kelasIds
            )
            _isBusy.value = false
            result.onSuccess {
                _pesanNotifikasi.value = "Akun $peran '$username' berhasil dibuat."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal membuat akun baru."
            }
        }
    }

    // ==================== KARTU QR GURU & SCAN OLEH PETUGAS ====================

    fun buatAtauResetTokenQrGuru(uidGuru: String, namaGuru: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.buatAtauResetTokenQrGuru(uidGuru, namaGuru)
            _isBusy.value = false
            result.onSuccess {
                _pesanNotifikasi.value = "Kartu QR untuk $namaGuru berhasil diperbarui."
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal memperbarui Kartu QR Guru."
            }
        }
    }

    fun buatTokenQrUntukSemuaGuru() {
        val currentState = uiState.value as? AdminUiState.Success ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.buatTokenQrUntukSemuaGuru(currentState.daftarPengguna)
            _isBusy.value = false
            result.onSuccess { count ->
                if (count > 0) {
                    _pesanNotifikasi.value = "Berhasil membuat Kartu QR untuk $count guru baru."
                } else {
                    _pesanNotifikasi.value = "Semua guru sudah memiliki Kartu QR."
                }
            }.onFailure { err ->
                _pesanNotifikasi.value = err.localizedMessage ?: "Gagal membuat Kartu QR guru."
            }
        }
    }

    fun eksporKartuQrGuruPdf(context: android.content.Context, onSuccess: (File) -> Unit) {
        val currentState = uiState.value as? AdminUiState.Success ?: return
        val activeGuru = currentState.daftarPengguna.filter { it.aktif }

        if (activeGuru.isEmpty()) {
            _pesanNotifikasi.value = "Tidak ada data guru aktif untuk diekspor."
            return
        }

        viewModelScope.launch {
            _isBusy.value = true
            try {
                val pdfFile = KartuQrGuruPdfExporter.eksporKartuQrGuruPdf(
                    context = context,
                    daftarGuru = activeGuru,
                    tokenMap = currentState.guruQrTokenMap
                )
                _isBusy.value = false
                _pesanNotifikasi.value = "Kartu QR Guru (PDF A4) berhasil diekspor."
                onSuccess(pdfFile)
            } catch (e: Exception) {
                _isBusy.value = false
                _pesanNotifikasi.value = e.localizedMessage ?: "Gagal mengekspor PDF Kartu QR Guru."
            }
        }
    }

    fun simpanAbsensiGuruOlehPetugas(
        sesi: String,
        rawQrCode: String,
        onSuccess: (String) -> Unit
    ) {
        val cal = java.util.Calendar.getInstance()
        val jamHpMenit = (cal.get(java.util.Calendar.HOUR_OF_DAY) * 60 + cal.get(java.util.Calendar.MINUTE)).toLong()
        val todayIso = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val bulanTahunIso = java.text.SimpleDateFormat("yyyy-MM", java.util.Locale.getDefault()).format(java.util.Date())

        viewModelScope.launch {
            _isBusy.value = true
            val config = repository.getJamAbsensiGuruConfig()
            val result = repository.simpanAbsensiGuruOlehPetugas(
                adminUid = adminUid,
                sesi = sesi,
                rawQrCode = rawQrCode,
                tanggalIso = todayIso,
                bulanTahunIso = bulanTahunIso,
                jamHpMenit = jamHpMenit,
                config = config
            )
            _isBusy.value = false

            result.onSuccess { (namaGuru, status, jamStr) ->
                val pesan = "✔ $namaGuru -> $status (Sesi ${sesi.uppercase(java.util.Locale.US)} jam $jamStr)"
                _pesanNotifikasi.value = pesan
                onSuccess(pesan)
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "Bukan QR Guru atau Token QR tidak valid"
                _pesanNotifikasi.value = msg
            }
        }
    }

    companion object {
        private const val TAG = "AdminViewModel"

        /**
         * Mengurai teks CSV dengan kolom `nis, nama, kelas` (mendukung pemisah koma `,` atau titik koma `;`).
         * Otomatis melewati baris header jika baris pertama adalah `nis,nama,kelas`.
         */
        fun parseCsvSiswa(rawText: String): List<CsvSiswaRow> {
            val cleanText = rawText.removePrefix("\uFEFF").trim()
            if (cleanText.isEmpty()) return emptyList()

            val lines = cleanText.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }

            if (lines.isEmpty()) return emptyList()

            val result = mutableListOf<CsvSiswaRow>()
            lines.forEachIndexed { index, line ->
                val delimiter = if (line.contains(";") && !line.contains(",")) ';' else ','
                val parts = line.split(delimiter).map {
                    it.trim().removeSurrounding("\"")
                }
                if (parts.size >= 3) {
                    val col0 = parts[0]
                    val col1 = parts[1]
                    val col2 = parts[2]
                    val isHeader = index == 0 && (
                        col0.equals("nis", ignoreCase = true) ||
                            col1.equals("nama", ignoreCase = true)
                        )
                    if (!isHeader && col0.isNotBlank() && col1.isNotBlank() && col2.isNotBlank()) {
                        result.add(CsvSiswaRow(nis = col0, nama = col1, namaKelas = col2))
                    }
                }
            }
            return result
        }
    }
}
