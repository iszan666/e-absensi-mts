package com.example.ui.beranda

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Absensi
import com.example.data.model.Kelas
import com.example.data.model.Siswa
import com.example.data.repository.AbsensiRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class KelasRingkasanUi(
    val kelas: Kelas,
    val jumlahSiswaAktif: Int,
    val daftarSiswa: List<Siswa>,
    val absensiHariIni: Absensi?
)

sealed interface BerandaUiState {
    data object Loading : BerandaUiState
    data class Success(
        val daftarKelas: List<KelasRingkasanUi>,
        val selectedKelasId: String?,
        val selectedTanggalIso: String,
        val isSeeding: Boolean = false
    ) : BerandaUiState
    data class Error(val pesan: String) : BerandaUiState
}

@OptIn(ExperimentalCoroutinesApi::class)
class BerandaViewModel(
    private val repository: AbsensiRepository,
    private val currentUserId: String,
    private val userEmail: String,
    private val isAdmin: Boolean,
    private val kelasIds: List<String> = emptyList()
) : ViewModel() {

    private val _selectedTanggalIso = MutableStateFlow(getTodayIsoString())
    val selectedTanggalIso: StateFlow<String> = _selectedTanggalIso.asStateFlow()

    private val _selectedKelasId = MutableStateFlow<String?>(null)
    val selectedKelasId: StateFlow<String?> = _selectedKelasId.asStateFlow()

    private val _isSeeding = MutableStateFlow(false)
    private val _manualError = MutableStateFlow<String?>(null)

    fun inisialisasiDataContohOtomatis(force: Boolean = false) {
        if (!isAdmin) return
        viewModelScope.launch {
            _isSeeding.value = true
            _manualError.value = null
            val result = repository.seedInitialDataIfEmpty(
                forceSeed = force,
                userId = currentUserId,
                userEmail = userEmail
            )
            result.onFailure { err ->
                Log.w(TAG, "Gagal membuat data contoh awal", err)
                _manualError.value = err.localizedMessage ?: "Gagal memuat data contoh kelas dan siswa."
            }
            _isSeeding.value = false
        }
    }

    private val absensiTanggalFlow = _selectedTanggalIso.flatMapLatest { tanggal ->
        repository.observeAbsensiPadaTanggal(
            tanggal = tanggal,
            isAdmin = isAdmin,
            userEmail = userEmail,
            kelasIds = kelasIds
        )
    }

    val uiState: StateFlow<BerandaUiState> = combine(
        repository.observeKelasList(isAdmin = isAdmin, userEmail = userEmail, kelasIds = kelasIds),
        repository.observeAllActiveSiswa(isAdmin = isAdmin, userEmail = userEmail, kelasIds = kelasIds),
        absensiTanggalFlow,
        _selectedKelasId,
        combine(_selectedTanggalIso, _isSeeding, _manualError) { tgl, seeding, err -> Triple(tgl, seeding, err) }
    ) { kelasList, semuaSiswa, absensiList, chosenKelasId, (tanggalIso, isSeeding, manualErr) ->
        if (manualErr != null && kelasList.isEmpty()) {
            return@combine BerandaUiState.Error(manualErr)
        }
        if (isSeeding && kelasList.isEmpty()) {
            return@combine BerandaUiState.Loading
        }

        val siswaByKelas = semuaSiswa.groupBy { it.kelasId }
        val absensiByKelas = absensiList.associateBy { it.kelasId }

        val ringkasanList = kelasList.map { kelas ->
            val siswaKelas = siswaByKelas[kelas.id].orEmpty()
            KelasRingkasanUi(
                kelas = kelas,
                jumlahSiswaAktif = siswaKelas.size,
                daftarSiswa = siswaKelas,
                absensiHariIni = absensiByKelas[kelas.id]
            )
        }

        val activeKelasId = when {
            chosenKelasId != null && ringkasanList.any { it.kelas.id == chosenKelasId } -> chosenKelasId
            ringkasanList.isNotEmpty() -> ringkasanList.first().kelas.id
            else -> null
        }

        BerandaUiState.Success(
            daftarKelas = ringkasanList,
            selectedKelasId = activeKelasId,
            selectedTanggalIso = tanggalIso,
            isSeeding = isSeeding
        )
    }
        .catch { e ->
            Log.w(TAG, "Error observing beranda state", e)
            emit(
                BerandaUiState.Error(
                    e.localizedMessage ?: "Terjadi kesalahan saat memuat data beranda dari server."
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = BerandaUiState.Loading
        )

    fun pilihKelas(kelasId: String) {
        _selectedKelasId.value = kelasId
    }

    fun pilihTanggalFromMillis(utcMillis: Long) {
        val calendar = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        _selectedTanggalIso.value = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun pilihHariIni() {
        _selectedTanggalIso.value = getTodayIsoString()
    }

    fun geserHari(deltaHari: Int) {
        val currentIso = _selectedTanggalIso.value
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val parsed = runCatching { sdf.parse(currentIso) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.DAY_OF_YEAR, deltaHari)
        }
        _selectedTanggalIso.value = sdf.format(cal.time)
    }

    companion object {
        private const val TAG = "BerandaViewModel"

        fun getTodayIsoString(): String {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            return sdf.format(Date())
        }

        fun formatTanggalIndonesia(isoDate: String): String {
            return try {
                val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val date = parser.parse(isoDate) ?: return isoDate
                val formatter = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.forLanguageTag("id-ID"))
                formatter.format(date)
            } catch (e: Exception) {
                isoDate
            }
        }
    }
}
