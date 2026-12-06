package com.example.ui.rekap

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableView
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Kelas
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaColor
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirColor
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinColor
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitColor
import kotlinx.coroutines.launch
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RekapBulananScreen(
    viewModel: RekapBulananViewModel,
    namaGuru: String,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    BackHandler {
        onNavigateBack()
    }

    val currentSuccess = uiState as? RekapBulananUiState.Success

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("rekap_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_kembali_beranda)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.rekap_bulanan_title),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (currentSuccess != null) {
                            Text(
                                text = "${currentSuccess.selectedKelas.nama} • ${
                                    RekapBulananViewModel.formatBulanTahunIndonesia(
                                        currentSuccess.selectedBulanTahun
                                    )
                                }",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (currentSuccess != null) {
                        IconButton(
                            onClick = {
                                val teks = viewModel.buatTeksRekapWhatsApp(currentSuccess, namaGuru)
                                salinKeClipboard(context, teks)
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.snackbar_rekap_disalin)
                                    )
                                }
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("copy_rekap_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = stringResource(R.string.cd_salin_rekap)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            if (currentSuccess != null && currentSuccess.rekapSiswaList.isNotEmpty()) {
                BottomBagikanEksporBar(
                    onBagikanTeksClick = {
                        val teks = viewModel.buatTeksRekapWhatsApp(currentSuccess, namaGuru)
                        bagikanTeksRekap(
                            context = context,
                            teks = teks,
                            judul = "Rekap Absensi ${currentSuccess.selectedKelas.nama}"
                        )
                    },
                    onEksporCsvClick = {
                        val csv = viewModel.buatKontenCsv(currentSuccess)
                        val safeKelas = currentSuccess.selectedKelas.nama.replace(" ", "_")
                        val fileName = "Rekap_Absensi_${safeKelas}_${currentSuccess.selectedBulanTahun}.csv"
                        eksporDanBagikanCsv(
                            context = context,
                            fileName = fileName,
                            csvContent = csv,
                            onError = { pesanErr ->
                                coroutineScope.launch {
                                    snackbarHostState.showSnackbar(pesanErr)
                                }
                            }
                        )
                    },
                    onEksporPdfClick = {
                        val exportDir = File(context.cacheDir, "exports")
                        try {
                            val pdfFile = viewModel.buatPdfRekap(currentSuccess, namaGuru, exportDir)
                            eksporDanBagikanPdf(
                                context = context,
                                pdfFile = pdfFile,
                                onError = { pesanErr ->
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar(pesanErr)
                                    }
                                }
                            )
                        } catch (e: Exception) {
                            coroutineScope.launch {
                                snackbarHostState.showSnackbar(e.localizedMessage ?: "Gagal mengekspor file PDF.")
                            }
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = uiState) {
                is RekapBulananUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                            .testTag("rekap_loading_state"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.rekap_loading_msg),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is RekapBulananUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp)
                            .testTag("rekap_error_state"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(56.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.beranda_error_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.pesan,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(24.dp))
                        Button(
                            onClick = { viewModel.muatRekapBulanan() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 300.dp)
                                .height(54.dp)
                                .testTag("rekap_retry_button")
                        ) {
                            Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_coba_lagi))
                        }
                    }
                }

                is RekapBulananUiState.Success -> {
                    RekapBulananContent(
                        state = state,
                        onPilihKelas = { kelasId -> viewModel.pilihKelas(kelasId) },
                        onGeserBulan = { delta -> viewModel.geserBulan(delta) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RekapBulananContent(
    state: RekapBulananUiState.Success,
    onPilihKelas: (String) -> Unit,
    onGeserBulan: (Int) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("rekap_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Pemilih Kelas & Bulan (Mudah ditekan satu tangan)
        item {
            FilterKelasDanBulanCard(
                daftarKelas = state.daftarKelas,
                selectedKelasId = state.selectedKelas.id,
                selectedBulanTahun = state.selectedBulanTahun,
                onPilihKelas = onPilihKelas,
                onGeserBulan = onGeserBulan
            )
        }

        // 2. Ringkasan Statistik Bulan Ini
        item {
            RingkasanStatistikBulanCard(state = state)
        }

        // 3. Info jika belum ada absensi tercatat pada bulan tersebut
        if (state.jumlahHariEfektifTercatat == 0) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rekap_belum_ada_hari_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(
                                R.string.rekap_belum_ada_data_bulan_msg,
                                state.selectedKelas.nama,
                                RekapBulananViewModel.formatBulanTahunIndonesia(state.selectedBulanTahun)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // 4. Header Tabel Rekap Per Siswa
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
                color = MaterialTheme.colorScheme.primary
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.rekap_col_no),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.width(28.dp)
                    )
                    Text(
                        text = stringResource(R.string.rekap_col_nama_siswa),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    HeaderKolomAngka("H", Modifier.width(34.dp))
                    HeaderKolomAngka("I", Modifier.width(34.dp))
                    HeaderKolomAngka("S", Modifier.width(34.dp))
                    HeaderKolomAngka("A", Modifier.width(34.dp))
                    HeaderKolomAngka("%", Modifier.width(48.dp))
                }
            }
        }

        // 5. Baris Tabel Per Siswa
        items(
            items = state.rekapSiswaList,
            key = { it.siswa.id }
        ) { item ->
            BarisTabelRekapSiswa(item = item)
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HeaderKolomAngka(teks: String, modifier: Modifier = Modifier) {
    Text(
        text = teks,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimary,
        textAlign = TextAlign.Center,
        modifier = modifier
    )
}

@Composable
private fun FilterKelasDanBulanCard(
    daftarKelas: List<Kelas>,
    selectedKelasId: String,
    selectedBulanTahun: String,
    onPilihKelas: (String) -> Unit,
    onGeserBulan: (Int) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rekap_filter_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = stringResource(R.string.rekap_pilih_kelas_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Tombol Pilihan Kelas Besar (Kelas 7, Kelas 8, Kelas 9)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                daftarKelas.forEach { kelas ->
                    val isSelected = kelas.id == selectedKelasId
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onPilihKelas(kelas.id) }
                            .testTag("rekap_kelas_tab_${kelas.urutan}"),
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        },
                        border = if (isSelected) {
                            null
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = kelas.nama,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)

            // Pemilih Bulan (< Bulan Tahun >)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onGeserBulan(-1) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("rekap_prev_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_bulan_sebelumnya),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = RekapBulananViewModel.formatBulanTahunIndonesia(selectedBulanTahun),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                IconButton(
                    onClick = { onGeserBulan(1) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .testTag("rekap_next_month_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_bulan_berikutnya),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun RingkasanStatistikBulanCard(
    state: RekapBulananUiState.Success
) {
    val totalHadir = state.rekapSiswaList.sumOf { it.hadir }
    val totalIzin = state.rekapSiswaList.sumOf { it.izin }
    val totalSakit = state.rekapSiswaList.sumOf { it.sakit }
    val totalAlpa = state.rekapSiswaList.sumOf { it.alpa }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rekap_summary_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(
                            R.string.rekap_hari_efektif_format,
                            state.jumlahHariEfektifTercatat
                        ),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = stringResource(
                            R.string.beranda_jumlah_siswa_format,
                            state.rekapSiswaList.size
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = stringResource(
                            R.string.rekap_rata_kehadiran_format,
                            state.rataRataKehadiranKelas
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChipBulanan("Total H: $totalHadir", StatusHadirColor, StatusHadirBg, Modifier.weight(1f))
                StatChipBulanan("Total I: $totalIzin", StatusIzinColor, StatusIzinBg, Modifier.weight(1f))
                StatChipBulanan("Total S: $totalSakit", StatusSakitColor, StatusSakitBg, Modifier.weight(1f))
                StatChipBulanan("Total A: $totalAlpa", StatusAlpaColor, StatusAlpaBg, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StatChipBulanan(
    teks: String,
    warna: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = bg
    ) {
        Text(
            text = teks,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = warna,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 4.dp)
        )
    }
}

@Composable
private fun BarisTabelRekapSiswa(item: RekapSiswaItem) {
    val warnaPersen = when {
        item.totalHariTercatat == 0 -> MaterialTheme.colorScheme.onSurfaceVariant
        item.persentaseHadir >= 85 -> StatusHadirColor
        item.persentaseHadir >= 70 -> StatusSakitColor
        else -> StatusAlpaColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("rekap_row_${item.siswa.nis}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${item.nomorUrut}",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.width(28.dp)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Text(
                    text = item.siswa.nama,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.siswa.nis,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SelAngkaTabel(
                nilai = item.hadir,
                warnaTeks = StatusHadirColor,
                warnaBg = StatusHadirBg,
                modifier = Modifier.width(34.dp)
            )
            SelAngkaTabel(
                nilai = item.izin,
                warnaTeks = StatusIzinColor,
                warnaBg = StatusIzinBg,
                modifier = Modifier.width(34.dp)
            )
            SelAngkaTabel(
                nilai = item.sakit,
                warnaTeks = StatusSakitColor,
                warnaBg = StatusSakitBg,
                modifier = Modifier.width(34.dp)
            )
            SelAngkaTabel(
                nilai = item.alpa,
                warnaTeks = StatusAlpaColor,
                warnaBg = StatusAlpaBg,
                modifier = Modifier.width(34.dp)
            )

            Text(
                text = "${item.persentaseHadir}%",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = warnaPersen,
                textAlign = TextAlign.End,
                modifier = Modifier.width(48.dp)
            )
        }
    }
}

@Composable
private fun SelAngkaTabel(
    nilai: Int,
    warnaTeks: Color,
    warnaBg: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.padding(horizontal = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = if (nilai > 0) warnaBg else Color.Transparent
        ) {
            Text(
                text = nilai.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (nilai > 0) FontWeight.Bold else FontWeight.Normal,
                color = if (nilai > 0) warnaTeks else MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun BottomBagikanEksporBar(
    onBagikanTeksClick: () -> Unit,
    onEksporCsvClick: () -> Unit,
    onEksporPdfClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onBagikanTeksClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("share_whatsapp_text_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_bagikan_teks_wa),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onEksporCsvClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("export_csv_excel_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.TableView,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_ekspor_csv_excel),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onEksporPdfClick,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("export_pdf_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PictureAsPdf,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.action_ekspor_pdf),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private fun salinKeClipboard(context: Context, teks: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    val clip = ClipData.newPlainText("Rekap Absensi MTs Al-Hikmah", teks)
    clipboard.setPrimaryClip(clip)
}

private fun bagikanTeksRekap(context: Context, teks: String, judul: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, judul)
        putExtra(Intent.EXTRA_TEXT, teks)
    }
    val chooser = Intent.createChooser(sendIntent, judul).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    context.startActivity(chooser)
}

private fun eksporDanBagikanCsv(
    context: Context,
    fileName: String,
    csvContent: String,
    onError: (String) -> Unit
) {
    try {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) {
            exportDir.mkdirs()
        }
        val csvFile = File(exportDir, fileName)
        // Tambahkan UTF-8 BOM (\uFEFF) agar Microsoft Excel otomatis mengenali pemisah kolom dan karakter UTF-8
        csvFile.writeText("\uFEFF$csvContent", Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            putExtra(Intent.EXTRA_TEXT, csvContent)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Ekspor CSV / Buka di Excel").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Gagal mengekspor file CSV.")
    }
}

private fun eksporDanBagikanPdf(
    context: Context,
    pdfFile: File,
    onError: (String) -> Unit
) {
    try {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, pdfFile.name)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Ekspor / Buka PDF").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    } catch (e: Exception) {
        onError(e.localizedMessage ?: "Gagal mengekspor file PDF.")
    }
}
