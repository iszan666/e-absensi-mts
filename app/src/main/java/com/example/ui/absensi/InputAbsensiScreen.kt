package com.example.ui.absensi

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Refresh
import com.example.ui.common.QrCodeUtils
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Siswa
import com.example.data.model.StatusKehadiran
import com.example.ui.beranda.BerandaViewModel
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaColor
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirColor
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinColor
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitColor
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun rememberConnectivityState(): State<Boolean> {
    val context = LocalContext.current
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    fun checkIsConnected(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    val isOnline = remember { mutableStateOf(checkIsConnected()) }

    DisposableEffect(connectivityManager) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                isOnline.value = true
            }

            override fun onLost(network: Network) {
                isOnline.value = checkIsConnected()
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                isOnline.value = networkCapabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET
                )
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { connectivityManager.registerNetworkCallback(request, callback) }
        onDispose {
            runCatching { connectivityManager.unregisterNetworkCallback(callback) }
        }
    }
    return isOnline
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InputAbsensiScreen(
    viewModel: InputAbsensiViewModel,
    namaGuru: String,
    onNavigateBack: () -> Unit,
    onSaveSuccess: (String) -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isOnline by rememberConnectivityState()

    var showConfirmSaveDialog by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var showQrScannerDialog by remember { mutableStateOf(false) }

    val hasUnsaved = (uiState as? InputAbsensiUiState.Success)?.hasUnsavedChanges == true

    BackHandler {
        if (hasUnsaved) {
            showUnsavedExitDialog = true
        } else {
            onNavigateBack()
        }
    }

    if (showUnsavedExitDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedExitDialog = false },
            title = {
                Text(
                    text = stringResource(R.string.dialog_unsaved_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_unsaved_msg),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedExitDialog = false
                        onNavigateBack()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_discard_button")
                ) {
                    Text(stringResource(R.string.action_keluar_tanpa_simpan))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showUnsavedExitDialog = false },
                    modifier = Modifier.testTag("cancel_discard_button")
                ) {
                    Text(stringResource(R.string.action_lanjut_isi))
                }
            }
        )
    }

    val currentSuccess = uiState as? InputAbsensiUiState.Success
    if (showConfirmSaveDialog && currentSuccess != null) {
        KonfirmasiSimpanDialog(
            state = currentSuccess,
            namaGuru = namaGuru,
            onDismiss = { showConfirmSaveDialog = false },
            onConfirmSave = {
                showConfirmSaveDialog = false
                viewModel.simpanAbsensi(
                    namaGuru = namaGuru,
                    isOnline = isOnline,
                    onSuccess = onSaveSuccess
                )
            }
        )
    }

    if (showQrScannerDialog && currentSuccess != null) {
        QrScannerDialog(
            onDismiss = { showQrScannerDialog = false },
            onQrCodeScanned = { rawCode ->
                val kodeDiri = QrCodeUtils.decodeStudentQrContent(rawCode)
                val matchedSiswa = currentSuccess.daftarSiswa.find { siswa ->
                    siswa.id.equals(kodeDiri, ignoreCase = true) ||
                    siswa.nis.equals(kodeDiri, ignoreCase = true) ||
                    siswa.nama.equals(kodeDiri, ignoreCase = true)
                }
                if (matchedSiswa != null) {
                    val isAlreadyHadir = currentSuccess.statusMap[matchedSiswa.id] == StatusKehadiran.HADIR
                    if (isAlreadyHadir) {
                        "${matchedSiswa.nama} (Sudah Diabsen)"
                    } else {
                        viewModel.ubahStatusSiswa(matchedSiswa.id, StatusKehadiran.HADIR)
                        matchedSiswa.nama
                    }
                } else {
                    "Kode QR '${kodeDiri}' tidak terdaftar di kelas ini"
                }
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (hasUnsaved) {
                                showUnsavedExitDialog = true
                            } else {
                                onNavigateBack()
                            }
                        },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("back_to_beranda_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_kembali_beranda)
                        )
                    }
                },
                title = {
                    val namaKelasHeader = (uiState as? InputAbsensiUiState.Success)?.namaKelas ?: ""
                    val tanggalHeader = (uiState as? InputAbsensiUiState.Success)?.tanggalIso?.let {
                        BerandaViewModel.formatTanggalIndonesia(it)
                    } ?: ""
                    Column {
                        Text(
                            text = if (namaKelasHeader.isNotBlank()) {
                                stringResource(R.string.input_absensi_header_format, namaKelasHeader)
                            } else {
                                stringResource(R.string.input_absensi_title)
                            },
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (tanggalHeader.isNotBlank()) {
                            Text(
                                text = tanggalHeader,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
            if (currentSuccess != null && currentSuccess.daftarSiswa.isNotEmpty()) {
                BottomRingkasanDanSimpanBar(
                    state = currentSuccess,
                    onSimpanClick = { showConfirmSaveDialog = true }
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
                is InputAbsensiUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp)
                            .testTag("input_absensi_loading"),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(48.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.input_absensi_loading_msg),
                            style = MaterialTheme.typography.titleMedium,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                is InputAbsensiUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(28.dp)
                            .testTag("input_absensi_error"),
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
                            onClick = { viewModel.muatDataAbsensiKelas() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 300.dp)
                                .height(54.dp)
                                .testTag("input_absensi_retry_button")
                        ) {
                            Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(R.string.action_coba_lagi))
                        }
                    }
                }

                is InputAbsensiUiState.Success -> {
                    DaftarSiswaAbsensiContent(
                        state = state,
                        isOnline = isOnline,
                        onScanQrClick = { showQrScannerDialog = true },
                        onSemuaHadirClick = { viewModel.setSemuaHadir() },
                        onStatusChange = { siswaId, status ->
                            viewModel.ubahStatusSiswa(siswaId, status)
                        },
                        onKeteranganChange = { siswaId, ket ->
                            viewModel.ubahKeteranganSiswa(siswaId, ket)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun DaftarSiswaAbsensiContent(
    state: InputAbsensiUiState.Success,
    isOnline: Boolean,
    onScanQrClick: () -> Unit,
    onSemuaHadirClick: () -> Unit,
    onStatusChange: (String, StatusKehadiran) -> Unit,
    onKeteranganChange: (String, String) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("input_absensi_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Peringatan Koneksi Terputus (Offline Banner)
        if (!isOnline) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("offline_warning_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.input_absensi_offline_warning),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Pesan Error saat gagal menyimpan
        if (state.saveError != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_error_banner"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = state.saveError,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }
        }

        // Info Mode Edit (Jika absensi kelas & tanggal ini sudah pernah disimpan)
        if (state.existingAbsensi != null) {
            item {
                val waktuLama = state.existingAbsensi.waktuInput?.toDate()?.let {
                    SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.forLanguageTag("id-ID")).format(it)
                } ?: "-"
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_mode_info_card"),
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
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.input_absensi_edit_mode_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                text = stringResource(
                                    R.string.input_absensi_edit_mode_subtitle,
                                    state.existingAbsensi.diinputOleh,
                                    waktuLama
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }
        }

        // Bar Aksi Cepat: Jumlah Siswa + Tombol "Scan QR" & "Semua Hadir"
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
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
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = stringResource(
                                R.string.beranda_jumlah_siswa_format,
                                state.daftarSiswa.size
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = stringResource(R.string.input_absensi_quick_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onScanQrClick,
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("scan_qr_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.QrCodeScanner,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Scan QR",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onSemuaHadirClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("semua_hadir_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DoneAll,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.action_semua_hadir),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Daftar Kartu Siswa dengan 4 Tombol Besar (Hadir / Izin / Sakit / Alpa)
        itemsIndexed(
            items = state.daftarSiswa,
            key = { _, siswa -> siswa.id }
        ) { index, siswa ->
            val currentStatus = state.statusMap[siswa.id] ?: StatusKehadiran.HADIR
            val currentKeterangan = state.keteranganMap[siswa.id].orEmpty()

            SiswaAbsensiCard(
                nomorUrut = index + 1,
                siswa = siswa,
                statusTerpilih = currentStatus,
                keterangan = currentKeterangan,
                onPilihStatus = { statusBaru -> onStatusChange(siswa.id, statusBaru) },
                onUbahKeterangan = { ketBaru -> onKeteranganChange(siswa.id, ketBaru) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SiswaAbsensiCard(
    nomorUrut: Int,
    siswa: Siswa,
    statusTerpilih: StatusKehadiran,
    keterangan: String,
    onPilihStatus: (StatusKehadiran) -> Unit,
    onUbahKeterangan: (String) -> Unit
) {
    val perluKeterangan = statusTerpilih == StatusKehadiran.IZIN || statusTerpilih == StatusKehadiran.SAKIT

    val accentBorderColor = when (statusTerpilih) {
        StatusKehadiran.BELUM_ABSEN -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
        StatusKehadiran.HADIR -> StatusHadirColor.copy(alpha = 0.35f)
        StatusKehadiran.IZIN -> StatusIzinColor
        StatusKehadiran.SAKIT -> StatusSakitColor
        StatusKehadiran.ALPA -> StatusAlpaColor
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("siswa_absensi_card_${siswa.nis}"),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(
            width = if (statusTerpilih == StatusKehadiran.BELUM_ABSEN || statusTerpilih == StatusKehadiran.HADIR) 1.dp else 2.dp,
            color = accentBorderColor
        ),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Baris Informasi Siswa (Nomor, Nama, NIS)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(38.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = nomorUrut.toString(),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = siswa.nama,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.beranda_nis_format, siswa.nis),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 Tombol Pilihan Status (Hadir, Izin, Sakit, Alpa)
            val pilihanStatusList = listOf(
                StatusKehadiran.HADIR,
                StatusKehadiran.IZIN,
                StatusKehadiran.SAKIT,
                StatusKehadiran.ALPA
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pilihanStatusList.forEach { opsi ->
                    val isSelected = statusTerpilih == opsi
                    TombolPilihanStatusBesar(
                        opsi = opsi,
                        isSelected = isSelected,
                        onClick = { onPilihStatus(opsi) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("btn_status_${siswa.nis}_${opsi.kode}")
                    )
                }
            }

            // Kolom Keterangan Opsional untuk Izin / Sakit
            AnimatedVisibility(visible = perluKeterangan) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = keterangan,
                        onValueChange = onUbahKeterangan,
                        label = {
                            Text(
                                text = if (statusTerpilih == StatusKehadiran.IZIN) {
                                    stringResource(R.string.label_keterangan_izin)
                                } else {
                                    stringResource(R.string.label_keterangan_sakit)
                                }
                            )
                        },
                        placeholder = {
                            Text(stringResource(R.string.placeholder_keterangan_opsional))
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Filled.EditNote,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_keterangan_${siswa.nis}")
                    )
                }
            }
        }
    }
}

@Composable
private fun TombolPilihanStatusBesar(
    opsi: StatusKehadiran,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (activeBg, activeText, softBg) = when (opsi) {
        StatusKehadiran.BELUM_ABSEN -> Triple(MaterialTheme.colorScheme.outline, Color.White, MaterialTheme.colorScheme.surfaceVariant)
        StatusKehadiran.HADIR -> Triple(StatusHadirColor, Color.White, StatusHadirBg)
        StatusKehadiran.IZIN -> Triple(StatusIzinColor, Color.White, StatusIzinBg)
        StatusKehadiran.SAKIT -> Triple(StatusSakitColor, Color.White, StatusSakitBg)
        StatusKehadiran.ALPA -> Triple(StatusAlpaColor, Color.White, StatusAlpaBg)
    }

    Surface(
        modifier = modifier
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isSelected) activeBg else softBg.copy(alpha = 0.55f),
        border = if (isSelected) {
            null
        } else {
            BorderStroke(1.dp, activeBg.copy(alpha = 0.35f))
        }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Text(
                text = opsi.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (isSelected) activeText else activeBg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun BottomRingkasanDanSimpanBar(
    state: InputAbsensiUiState.Success,
    onSimpanClick: () -> Unit
) {
    val ringkasan = state.ringkasan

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
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                // Bar Ringkasan Jumlah H / I / S / A sebelum menyimpan
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    KotakRingkasanHisa(
                        label = "Hadir",
                        jumlah = ringkasan.hadir,
                        warna = StatusHadirColor,
                        bg = StatusHadirBg,
                        modifier = Modifier.weight(1f)
                    )
                    KotakRingkasanHisa(
                        label = "Izin",
                        jumlah = ringkasan.izin,
                        warna = StatusIzinColor,
                        bg = StatusIzinBg,
                        modifier = Modifier.weight(1f)
                    )
                    KotakRingkasanHisa(
                        label = "Sakit",
                        jumlah = ringkasan.sakit,
                        warna = StatusSakitColor,
                        bg = StatusSakitBg,
                        modifier = Modifier.weight(1f)
                    )
                    KotakRingkasanHisa(
                        label = "Alpa",
                        jumlah = ringkasan.alpa,
                        warna = StatusAlpaColor,
                        bg = StatusAlpaBg,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Tombol Besar Simpan Absensi
                Button(
                    onClick = onSimpanClick,
                    enabled = !state.isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp)
                        .testTag("simpan_absensi_button")
                ) {
                    if (state.isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = stringResource(R.string.action_menyimpan_absensi),
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.Save,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (state.isEditMode) {
                                stringResource(R.string.action_simpan_perubahan_absensi)
                            } else {
                                stringResource(R.string.action_simpan_absensi)
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KotakRingkasanHisa(
    label: String,
    jumlah: Int,
    warna: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = jumlah.toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = warna
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = warna
            )
        }
    }
}

@Composable
private fun KonfirmasiSimpanDialog(
    state: InputAbsensiUiState.Success,
    namaGuru: String,
    onDismiss: () -> Unit,
    onConfirmSave: () -> Unit
) {
    val ringkasan = state.ringkasan
    val siswaTidakHadir = state.daftarSiswa.filter { siswa ->
        (state.statusMap[siswa.id] ?: StatusKehadiran.HADIR) != StatusKehadiran.HADIR
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = stringResource(R.string.dialog_konfirmasi_simpan_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "${state.namaKelas} • ${BerandaViewModel.formatTanggalIndonesia(state.tanggalIso)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    KotakRingkasanHisa(
                        label = "Hadir",
                        jumlah = ringkasan.hadir,
                        warna = StatusHadirColor,
                        bg = StatusHadirBg,
                        modifier = Modifier.weight(1f)
                    )
                    KotakRingkasanHisa(
                        label = "Izin",
                        jumlah = ringkasan.izin,
                        warna = StatusIzinColor,
                        bg = StatusIzinBg,
                        modifier = Modifier.weight(1f)
                    )
                    KotakRingkasanHisa(
                        label = "Sakit",
                        jumlah = ringkasan.sakit,
                        warna = StatusSakitColor,
                        bg = StatusSakitBg,
                        modifier = Modifier.weight(1f)
                    )
                    KotakRingkasanHisa(
                        label = "Alpa",
                        jumlah = ringkasan.alpa,
                        warna = StatusAlpaColor,
                        bg = StatusAlpaBg,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (siswaTidakHadir.isNotEmpty()) {
                    HorizontalDivider()
                    Text(
                        text = stringResource(R.string.dialog_catatan_tidak_hadir_header),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        siswaTidakHadir.take(6).forEach { siswa ->
                            val st = state.statusMap[siswa.id] ?: StatusKehadiran.HADIR
                            val ket = state.keteranganMap[siswa.id]?.trim().orEmpty()
                            val teksKet = if (ket.isNotEmpty()) " ($ket)" else ""
                            Text(
                                text = "• ${siswa.nama}: ${st.label}$teksKet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (siswaTidakHadir.size > 6) {
                            Text(
                                text = stringResource(
                                    R.string.dialog_dan_siswa_lainnya_format,
                                    siswaTidakHadir.size - 6
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Text(
                        text = stringResource(R.string.dialog_semua_siswa_hadir_info),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                HorizontalDivider()
                Text(
                    text = stringResource(R.string.dialog_pencatat_format, namaGuru),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmSave,
                modifier = Modifier.testTag("confirm_save_absensi_button")
            ) {
                Text(stringResource(R.string.action_ya_simpan))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("cancel_save_absensi_button")
            ) {
                Text(stringResource(R.string.action_periksa_lagi))
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview(name = "Layar Kecil (320x640)", widthDp = 320, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Layar Normal", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Font Scale 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun InputAbsensiScreenPreview() {
    com.example.ui.theme.MyApplicationTheme {
        KotakRingkasanHisa(
            label = "Hadir",
            jumlah = 10,
            warna = StatusHadirColor,
            bg = StatusHadirBg
        )
    }
}
