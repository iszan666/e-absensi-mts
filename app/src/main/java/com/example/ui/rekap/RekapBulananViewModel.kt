package com.example.ui.rekap

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.Kelas
import com.example.data.model.Siswa
import com.example.data.model.StatusKehadiran
import com.example.data.repository.AbsensiRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class RekapSiswaItem(
    val nomorUrut: Int,
    val siswa: Siswa,
    val hadir: Int,
    val izin: Int,
    val sakit: Int,
    val alpa: Int,
    val totalHariTercatat: Int,
    val persentaseHadir: Int
)

sealed interface RekapBulananUiState {
    data object Loading : RekapBulananUiState
    data class Success(
        val daftarKelas: List<Kelas>,
        val selectedKelas: Kelas,
        val selectedBulanTahun: String, // yyyy-MM
        val jumlahHariEfektifTercatat: Int,
        val rekapSiswaList: List<RekapSiswaItem>,
        val rataRataKehadiranKelas: Int
    ) : RekapBulananUiState

    data class Error(val pesan: String) : RekapBulananUiState
}

class RekapBulananViewModel(
    private val repository: AbsensiRepository,
    private val userEmail: String,
    private val isAdmin: Boolean,
    initialKelasId: String,
    initialBulanTahun: String
) : ViewModel() {

    private val _selectedKelasId = MutableStateFlow(initialKelasId)
    private val _selectedBulanTahun = MutableStateFlow(
        if (initialBulanTahun.length >= 7) initialBulanTahun.substring(0, 7) else getCurrentBulanTahun()
    )

    private val _uiState = MutableStateFlow<RekapBulananUiState>(RekapBulananUiState.Loading)
    val uiState: StateFlow<RekapBulananUiState> = _uiState.asStateFlow()

    init {
        muatRekapBulanan()
    }

    fun pilihKelas(kelasId: String) {
        if (_selectedKelasId.value != kelasId) {
            _selectedKelasId.value = kelasId
            muatRekapBulanan()
        }
    }

    fun geserBulan(deltaBulan: Int) {
        val current = _selectedBulanTahun.value
        val sdf = SimpleDateFormat("yyyy-MM", Locale.US)
        val parsed = runCatching { sdf.parse(current) }.getOrNull() ?: Date()
        val cal = Calendar.getInstance().apply {
            time = parsed
            add(Calendar.MONTH, deltaBulan)
        }
        _selectedBulanTahun.value = sdf.format(cal.time)
        muatRekapBulanan()
    }

    fun muatRekapBulanan() {
        viewModelScope.launch {
            _uiState.value = RekapBulananUiState.Loading
            try {
                val daftarKelas = repository.observeKelasList(
                    isAdmin = isAdmin,
                    userEmail = userEmail
                ).first()
                if (daftarKelas.isEmpty()) {
                    _uiState.value = RekapBulananUiState.Error("Belum ada kelas yang diampu atau tersedia.")
                    return@launch
                }

                val targetKelas = daftarKelas.find { it.id == _selectedKelasId.value }
                    ?: daftarKelas.first().also { _selectedKelasId.value = it.id }

                val bulanTahun = _selectedBulanTahun.value
                val daftarSiswa = repository.getSiswaAktifByKelas(
                    kelasId = targetKelas.id,
                    isAdmin = isAdmin,
                    userEmail = userEmail
                ).getOrThrow()

                val daftarAbsensiBulan = repository.getAbsensiByKelasDanBulan(
                    kelasId = targetKelas.id,
                    bulanTahun = bulanTahun,
                    isAdmin = isAdmin,
                    userEmail = userEmail
                ).getOrThrow()

                val jumlahHari = daftarAbsensiBulan.size

                val rekapList = daftarSiswa.mapIndexed { idx, siswa ->
                    var h = 0
                    var i = 0
                    var s = 0
                    var a = 0

                    daftarAbsensiBulan.forEach { absensiDoc ->
                        val kode = absensiDoc.statusSiswa[siswa.id]
                        if (kode != null) {
                            when (StatusKehadiran.fromKode(kode)) {
                                StatusKehadiran.BELUM_ABSEN -> {}
                                StatusKehadiran.HADIR -> h++
                                StatusKehadiran.IZIN -> i++
                                StatusKehadiran.SAKIT -> s++
                                StatusKehadiran.ALPA -> a++
                            }
                        }
                    }

                    val totalHariSiswa = h + i + s + a
                    val persen = if (totalHariSiswa > 0) {
                        ((h.toDouble() / totalHariSiswa.toDouble()) * 100.0).roundToInt()
                    } else {
                        0
                    }

                    RekapSiswaItem(
                        nomorUrut = idx + 1,
                        siswa = siswa,
                        hadir = h,
                        izin = i,
                        sakit = s,
                        alpa = a,
                        totalHariTercatat = totalHariSiswa,
                        persentaseHadir = persen
                    )
                }

                val rataRataKelas = if (jumlahHari > 0 && rekapList.isNotEmpty()) {
                    rekapList.map { it.persentaseHadir }.average().roundToInt()
                } else {
                    0
                }

                _uiState.value = RekapBulananUiState.Success(
                    daftarKelas = daftarKelas,
                    selectedKelas = targetKelas,
                    selectedBulanTahun = bulanTahun,
                    jumlahHariEfektifTercatat = jumlahHari,
                    rekapSiswaList = rekapList,
                    rataRataKehadiranKelas = rataRataKelas
                )
            } catch (e: Exception) {
                Log.w(TAG, "Gagal memuat rekap bulanan", e)
                _uiState.value = RekapBulananUiState.Error(
                    e.localizedMessage ?: "Gagal memuat data rekap bulanan. Periksa koneksi internet Anda."
                )
            }
        }
    }

    fun buatTeksRekapWhatsApp(state: RekapBulananUiState.Success, namaGuru: String): String {
        val namaBulan = formatBulanTahunIndonesia(state.selectedBulanTahun)
        return buildString {
            appendLine("*REKAP ABSENSI BULANAN MTs AL-HIKMAH*")
            appendLine("Kelas: *${state.selectedKelas.nama}* (${state.selectedKelas.tahunAjaran})")
            if (state.selectedKelas.waliGuruNama.isNotBlank()) {
                appendLine("Wali/Pengampu: *${state.selectedKelas.waliGuruNama}*")
            }
            appendLine("Periode: *$namaBulan*")
            appendLine("Jumlah Hari Absensi Tercatat: *${state.jumlahHariEfektifTercatat} hari*")
            appendLine("Rata-rata Kehadiran Kelas: *${state.rataRataKehadiranKelas}%*")
            appendLine("----------------------------------------")
            state.rekapSiswaList.forEach { item ->
                appendLine(
                    "${item.nomorUrut}. *${item.siswa.nama}* (NIS: ${item.siswa.nis})\n" +
                        "   H: ${item.hadir} | I: ${item.izin} | S: ${item.sakit} | A: ${item.alpa} -> *${item.persentaseHadir}%*"
                )
            }
            appendLine("----------------------------------------")
            appendLine("Dicetak oleh: $namaGuru")
            append("Aplikasi E-Absensi MTs Al-Hikmah")
        }
    }

    fun buatKontenCsv(state: RekapBulananUiState.Success): String {
        val namaBulan = formatBulanTahunIndonesia(state.selectedBulanTahun)
        return buildString {
            appendLine("REKAP ABSENSI BULANAN MTs AL-HIKMAH")
            appendLine("Kelas,${escapeCsv(state.selectedKelas.nama)}")
            appendLine("Tahun Ajaran,${escapeCsv(state.selectedKelas.tahunAjaran)}")
            appendLine("Wali Kelas,${escapeCsv(state.selectedKelas.waliGuruNama)}")
            appendLine("Bulan,${escapeCsv(namaBulan)}")
            appendLine("Jumlah Hari Tercatat,${state.jumlahHariEfektifTercatat}")
            appendLine()
            appendLine("No,NIS,Nama Siswa,Hadir (H),Izin (I),Sakit (S),Alpa (A),Total Hari,Persentase Kehadiran (%)")
            state.rekapSiswaList.forEach { item ->
                appendLine(
                    "${item.nomorUrut}," +
                        "${escapeCsv(item.siswa.nis)}," +
                        "${escapeCsv(item.siswa.nama)}," +
                        "${item.hadir}," +
                        "${item.izin}," +
                        "${item.sakit}," +
                        "${item.alpa}," +
                        "${item.totalHariTercatat}," +
                        "${item.persentaseHadir}%"
                )
            }
        }
    }

    private fun escapeCsv(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n")) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    /**
     * Membuat konten PDF rekap absensi bulanan menggunakan android.graphics.pdf.PdfDocument
     * (API bawaan Android, tanpa library tambahan). Mengembalikan file PDF di cacheDir/exports.
     */
    fun buatPdfRekap(state: RekapBulananUiState.Success, namaGuru: String, exportDir: File): File {
        val namaBulan = formatBulanTahunIndonesia(state.selectedBulanTahun)
        val safeKelas = state.selectedKelas.nama.replace(" ", "_")
        val fileName = "Rekap_Absensi_${safeKelas}_${state.selectedBulanTahun}.pdf"

        if (!exportDir.exists()) exportDir.mkdirs()
        val pdfFile = File(exportDir, fileName)

        val pageWidth = 595
        val pageHeight = 842
        val margin = 40f
        var cursorY = margin + 20f
        var pageNumber = 1

        val doc = android.graphics.pdf.PdfDocument()
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas

        val paintTitle = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(7, 66, 44)
            textSize = 18f
            isFakeBoldText = true
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val paintHeader = android.graphics.Paint().apply {
            color = android.graphics.Color.rgb(7, 66, 44)
            textSize = 12f
            isFakeBoldText = true
        }
        val paintBody = android.graphics.Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 11f
        }
        val paintMuted = android.graphics.Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 10f
        }
        val linePaint = android.graphics.Paint().apply {
            color = android.graphics.Color.LTGRAY
            strokeWidth = 1f
        }

        canvas.drawText("REKAP ABSENSI BULANAN MTs AL-HIKMAH", margin, cursorY, paintTitle)
        cursorY += 22f
        canvas.drawText("Kelas: ${state.selectedKelas.nama} (${state.selectedKelas.tahunAjaran})", margin, cursorY, paintBody)
        cursorY += 16f
        if (state.selectedKelas.waliGuruNama.isNotBlank()) {
            canvas.drawText("Wali/Pengampu: ${state.selectedKelas.waliGuruNama}", margin, cursorY, paintBody)
            cursorY += 16f
        }
        canvas.drawText("Periode: $namaBulan", margin, cursorY, paintBody)
        cursorY += 16f
        canvas.drawText(
            "Jumlah Hari Tercatat: ${state.jumlahHariEfektifTercatat} hari | Rata-rata Kehadiran: ${state.rataRataKehadiranKelas}%",
            margin,
            cursorY,
            paintBody
        )
        cursorY += 10f
        canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, linePaint)
        cursorY += 18f

        // Header kolom tabel
        val colNo = margin
        val colNis = margin + 30f
        val colNama = margin + 100f
        val colH = margin + 280f
        val colI = margin + 320f
        val colS = margin + 360f
        val colA = margin + 400f
        val colTotal = margin + 440f
        val colPersen = margin + 500f

        fun drawTableHeader() {
            canvas.drawText("No", colNo, cursorY, paintHeader)
            canvas.drawText("NIS", colNis, cursorY, paintHeader)
            canvas.drawText("Nama Siswa", colNama, cursorY, paintHeader)
            canvas.drawText("H", colH, cursorY, paintHeader)
            canvas.drawText("I", colI, cursorY, paintHeader)
            canvas.drawText("S", colS, cursorY, paintHeader)
            canvas.drawText("A", colA, cursorY, paintHeader)
            canvas.drawText("Total", colTotal, cursorY, paintHeader)
            canvas.drawText("%", colPersen, cursorY, paintHeader)
            cursorY += 6f
            canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, linePaint)
            cursorY += 16f
        }

        drawTableHeader()

        state.rekapSiswaList.forEach { item ->
            if (cursorY > pageHeight - margin - 40) {
                doc.finishPage(page)
                pageNumber++
                val nextInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                page = doc.startPage(nextInfo)
                canvas = page.canvas
                cursorY = margin + 20f
                drawTableHeader()
            }
            canvas.drawText(item.nomorUrut.toString(), colNo, cursorY, paintBody)
            canvas.drawText(item.siswa.nis, colNis, cursorY, paintBody)
            canvas.drawText(item.siswa.nama.take(30), colNama, cursorY, paintBody)
            canvas.drawText(item.hadir.toString(), colH, cursorY, paintBody)
            canvas.drawText(item.izin.toString(), colI, cursorY, paintBody)
            canvas.drawText(item.sakit.toString(), colS, cursorY, paintBody)
            canvas.drawText(item.alpa.toString(), colA, cursorY, paintBody)
            canvas.drawText(item.totalHariTercatat.toString(), colTotal, cursorY, paintBody)
            canvas.drawText("${item.persentaseHadir}%", colPersen, cursorY, paintBody)
            cursorY += 16f
        }

        if (cursorY > pageHeight - margin - 60) {
            doc.finishPage(page)
            pageNumber++
            val nextInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
            page = doc.startPage(nextInfo)
            canvas = page.canvas
            cursorY = margin + 20f
        }

        cursorY += 8f
        canvas.drawLine(margin, cursorY, pageWidth - margin, cursorY, linePaint)
        cursorY += 18f
        canvas.drawText("Dicetak oleh: $namaGuru", margin, cursorY, paintMuted)
        cursorY += 14f
        canvas.drawText("Aplikasi E-Absensi MTs Al-Hikmah", margin, cursorY, paintMuted)

        doc.finishPage(page)
        try {
            FileOutputStream(pdfFile).use { out ->
                doc.writeTo(out)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Gagal menulis file PDF", e)
            throw e
        } finally {
            doc.close()
        }
        return pdfFile
    }

    companion object {
        private const val TAG = "RekapBulananVM"

        fun getCurrentBulanTahun(): String {
            return SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        }

        fun formatBulanTahunIndonesia(bulanTahun: String): String {
            return try {
                val parser = SimpleDateFormat("yyyy-MM", Locale.US)
                val date = parser.parse(bulanTahun) ?: return bulanTahun
                val formatter = SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID"))
                formatter.format(date).replaceFirstChar {
                    if (it.isLowerCase()) it.titlecase(Locale.forLanguageTag("id-ID")) else it.toString()
                }
            } catch (e: Exception) {
                bulanTahun
            }
        }
    }
}
