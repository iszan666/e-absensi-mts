package com.example.ui.absensi

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.AbsensiGuru
import com.example.data.model.Pengguna
import com.example.data.model.RekapGuruItem
import com.example.ui.theme.StatusAlpaBg
import com.example.ui.theme.StatusAlpaColor
import com.example.ui.theme.StatusHadirBg
import com.example.ui.theme.StatusHadirColor
import com.example.ui.theme.StatusIzinBg
import com.example.ui.theme.StatusIzinColor
import com.example.ui.theme.StatusSakitBg
import com.example.ui.theme.StatusSakitColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AbsensiGuruScreen(
    viewModel: AbsensiGuruViewModel,
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    var activeScanSesi by remember { mutableStateOf<String?>(null) } // "masuk" / "pulang"
    var showKoreksiDialog by remember { mutableStateOf(false) }
    var selectedTabIndex by remember { mutableIntStateOf(0) }

    val successState = uiState as? AbsensiGuruUiState.Success

    LaunchedEffect(successState?.message) {
        val msg = successState?.message
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    if (activeScanSesi != null && successState != null) {
        val currentSesi = activeScanSesi!!
        QrScannerDialog(
            onDismiss = { activeScanSesi = null },
            onQrCodeScanned = { scannedCode ->
                activeScanSesi = null
                viewModel.simpanAbsensiGuruOlehPetugas(
                    sesi = currentSesi,
                    rawQrCode = scannedCode,
                    onSuccess = {}
                )
                "Memproses Pemindaian Kartu Guru..."
            }
        )
    }

    if (showKoreksiDialog && successState != null) {
        KoreksiAbsensiGuruDialog(
            daftarGuru = successState.daftarGuruAll,
            initialTanggalIso = successState.todayIso,
            onDismiss = { showKoreksiDialog = false },
            onConfirm = { targetUid, targetNama, tanggalIso, sesi, status ->
                showKoreksiDialog = false
                viewModel.koreksiAbsensiGuruAdmin(
                    targetUid = targetUid,
                    targetNama = targetNama,
                    tanggalIso = tanggalIso,
                    sesi = sesi,
                    status = status,
                    onSuccess = {}
                )
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("back_from_absensi_guru")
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
                            text = "Absensi Guru & Staf",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Presensi kehadiran pendidik MTs Al-Hikmah",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            when (val state = uiState) {
                is AbsensiGuruUiState.Loading -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(32.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(48.dp))
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Memuat data absensi guru...")
                    }
                }

                is AbsensiGuruUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Gagal Memuat Data",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = state.pesan,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.muatDataAbsensiGuru() }) {
                            Text("Coba Lagi")
                        }
                    }
                }

                is AbsensiGuruUiState.Success -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 600.dp)
                    ) {
                        if (state.isAdmin) {
                            PrimaryTabRow(
                                selectedTabIndex = selectedTabIndex,
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                Tab(
                                    selected = selectedTabIndex == 0,
                                    onClick = { selectedTabIndex = 0 },
                                    text = {
                                        Text(
                                            text = "Absensi Saya",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.EventAvailable,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                                Tab(
                                    selected = selectedTabIndex == 1,
                                    onClick = { selectedTabIndex = 1 },
                                    text = {
                                        Text(
                                            text = "Rekap Guru (Admin)",
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = Icons.Filled.Assessment,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                            }
                        }

                        if (selectedTabIndex == 0) {
                            TabAbsensiSayaContent(
                                state = state,
                                onScanMasuk = { activeScanSesi = "masuk" },
                                onScanPulang = { activeScanSesi = "pulang" }
                            )
                        } else {
                            TabRekapGuruAdminContent(
                                state = state,
                                onOpenKoreksiDialog = { showKoreksiDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabAbsensiSayaContent(
    state: AbsensiGuruUiState.Success,
    onScanMasuk: () -> Unit,
    onScanPulang: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Card Presensi Hari Ini
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Presensi Hari Ini",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = SimpleDateFormat("EEEE, dd MMMM yyyy", Locale("id", "ID")).format(Date()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = state.namaGuru,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // 2 Baris Presensi: Masuk & Pulang
                    ItemPresensiSesiCard(
                        judulSesi = "Absen Masuk",
                        icon = Icons.Filled.Login,
                        absensi = state.sudahAbsenMasuk,
                        onScanClick = onScanMasuk
                    )

                    ItemPresensiSesiCard(
                        judulSesi = "Absen Pulang",
                        icon = Icons.Filled.Logout,
                        absensi = state.sudahAbsenPulang,
                        onScanClick = onScanPulang
                    )
                }
            }
        }

        // Section Riwayat Bulan Ini
        item {
            Text(
                text = "Riwayat Absensi Bulan Ini",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.riwayatSaya.isEmpty()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Belum ada riwayat absensi guru bulan ini",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(state.riwayatSaya, key = { it.id }) { item ->
                CardItemRiwayatGuru(item = item)
            }
        }
    }
}

@Composable
private fun ItemPresensiSesiCard(
    judulSesi: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    absensi: AbsensiGuru?,
    onScanClick: () -> Unit
) {
    val sudahAbsen = absensi != null
    val waktuFormatted = absensi?.waktu?.toDate()?.let {
        SimpleDateFormat("HH:mm WIB", Locale.getDefault()).format(it)
    } ?: ""

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (sudahAbsen) StatusHadirBg.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        border = BorderStroke(
            1.dp,
            if (sudahAbsen) StatusHadirColor.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = if (sudahAbsen) StatusHadirColor else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (sudahAbsen) Color.White else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = judulSesi,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (sudahAbsen) {
                            "Sudah • $waktuFormatted (${absensi?.status})"
                        } else {
                            "Belum Absen"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (sudahAbsen) StatusHadirColor else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            if (!sudahAbsen) {
                Button(
                    onClick = onScanClick,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.QrCodeScanner,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Scan QR",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = StatusHadirColor.copy(alpha = 0.15f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = StatusHadirColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Tercatat",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = StatusHadirColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CardItemRiwayatGuru(item: AbsensiGuru) {
    val (statusWarna, statusBg) = when (item.status.lowercase(Locale.US)) {
        "hadir" -> StatusHadirColor to StatusHadirBg
        "terlambat" -> StatusSakitColor to StatusSakitBg
        "izin" -> StatusIzinColor to StatusIzinBg
        "sakit" -> StatusSakitColor to StatusSakitBg
        "dinas" -> MaterialTheme.colorScheme.primary to MaterialTheme.colorScheme.primaryContainer
        else -> StatusAlpaColor to StatusAlpaBg
    }

    val waktuStr = item.waktu?.toDate()?.let {
        SimpleDateFormat("HH:mm WIB", Locale.getDefault()).format(it)
    } ?: "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${item.tanggal} • Sesi ${item.sesi.uppercase(Locale.US)}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Jam: $waktuStr (${item.metode.uppercase(Locale.US)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = statusBg
            ) {
                Text(
                    text = item.status,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = statusWarna,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun TabRekapGuruAdminContent(
    state: AbsensiGuruUiState.Success,
    onOpenKoreksiDialog: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Rekap Bulanan Guru",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Ringkasan kehadiran & koreksi status guru",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onOpenKoreksiDialog,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Koreksi Status",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        items(state.rekapGuruAdmin, key = { it.uidGuru }) { item ->
            CardRekapGuruAdmin(item = item)
        }
    }
}

@Composable
private fun CardRekapGuruAdmin(item: RekapGuruItem) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.size(42.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = item.namaGuru,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = item.username,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Stat Badges
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                BadgeStatItem("Hadir: ${item.totalHadir}", StatusHadirColor, StatusHadirBg)
                BadgeStatItem("Telat: ${item.totalTerlambat}", StatusSakitColor, StatusSakitBg)
                BadgeStatItem("Izin: ${item.totalIzin}", StatusIzinColor, StatusIzinBg)
                BadgeStatItem("Sakit: ${item.totalSakit}", StatusSakitColor, StatusSakitBg)
                BadgeStatItem("Dinas: ${item.totalDinas}", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
            }
        }
    }
}

@Composable
private fun BadgeStatItem(
    teks: String,
    warna: Color,
    bg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
        ) {
            Text(
                text = teks,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = warna,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun KoreksiAbsensiGuruDialog(
    daftarGuru: List<Pengguna>,
    initialTanggalIso: String,
    onDismiss: () -> Unit,
    onConfirm: (targetUid: String, targetNama: String, tanggalIso: String, sesi: String, status: String) -> Unit
) {
    var selectedGuru by remember { mutableStateOf(daftarGuru.firstOrNull()) }
    var tanggalIso by remember { mutableStateOf(initialTanggalIso) }
    var selectedSesi by remember { mutableStateOf("masuk") }
    var selectedStatus by remember { mutableStateOf("Izin") }

    var expandedGuruMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Koreksi / Input Absensi Guru",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Dropdown Guru
                ExposedDropdownMenuBox(
                    expanded = expandedGuruMenu,
                    onExpandedChange = { expandedGuruMenu = !expandedGuruMenu }
                ) {
                    OutlinedTextField(
                        value = selectedGuru?.nama?.ifBlank { selectedGuru?.username }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Pilih Guru") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedGuruMenu) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = expandedGuruMenu,
                        onDismissRequest = { expandedGuruMenu = false }
                    ) {
                        daftarGuru.forEach { guru ->
                            DropdownMenuItem(
                                text = { Text(guru.nama.ifBlank { guru.username }) },
                                onClick = {
                                    selectedGuru = guru
                                    expandedGuruMenu = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = tanggalIso,
                    onValueChange = { tanggalIso = it },
                    label = { Text("Tanggal (yyyy-MM-dd)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("masuk", "pulang").forEach { s ->
                        val isSel = selectedSesi == s
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedSesi = s },
                            label = { Text("Sesi ${s.uppercase(Locale.US)}") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Pilih Status Koreksi:", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Izin", "Sakit", "Dinas", "Hadir").forEach { st ->
                        val isSel = selectedStatus == st
                        FilterChip(
                            selected = isSel,
                            onClick = { selectedStatus = st },
                            label = { Text(st) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val guru = selectedGuru ?: return@Button
                    onConfirm(
                        guru.uid,
                        guru.nama.ifBlank { guru.username },
                        tanggalIso.trim(),
                        selectedSesi,
                        selectedStatus
                    )
                },
                enabled = selectedGuru != null && tanggalIso.isNotBlank()
            ) {
                Text("Simpan Koreksi")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal")
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview(name = "Layar Kecil (320x640)", widthDp = 320, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Layar Normal", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Font Scale 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun AbsensiGuruScreenPreview() {
    com.example.ui.theme.MyApplicationTheme {
        ItemPresensiSesiCard(
            judulSesi = "Absen Masuk",
            icon = Icons.Filled.Login,
            absensi = null,
            onScanClick = {}
        )
    }
}
