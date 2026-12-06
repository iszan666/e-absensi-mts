package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.QrCode
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Kelas
import com.example.data.model.Pengguna
import com.example.data.model.PeranPengguna
import com.example.data.model.Siswa
import com.example.ui.theme.StatusAlpaColor
import com.example.ui.theme.StatusHadirColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    viewModel: AdminViewModel,
    onNavigateBack: () -> Unit
) {
    BackHandler {
        onNavigateBack()
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pesanNotifikasi by viewModel.pesanNotifikasi.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(pesanNotifikasi) {
        val msg = pesanNotifikasi
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.konsumsiNotifikasi()
        }
    }

    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }

    // Dialog states
    var showTambahKelasDialog by remember { mutableStateOf(false) }
    var editingKelas by remember { mutableStateOf<Kelas?>(null) }
    var assigningWaliKelas by remember { mutableStateOf<Kelas?>(null) }

    var showTambahSiswaDialog by remember { mutableStateOf(false) }
    var editingSiswa by remember { mutableStateOf<Siswa?>(null) }
    var movingSiswa by remember { mutableStateOf<Siswa?>(null) }
    var showingKartuQrSiswa by remember { mutableStateOf<Siswa?>(null) }
    var showImporCsvDialog by remember { mutableStateOf(false) }

    var showTambahPenggunaDialog by remember { mutableStateOf(false) }
    var editingPengguna by remember { mutableStateOf<Pengguna?>(null) }
    var showingKartuQrGuru by remember { mutableStateOf<Pengguna?>(null) }

    val successState = uiState as? AdminUiState.Success

    if (showTambahKelasDialog && successState != null) {
        KelasFormDialog(
            initialKelas = null,
            daftarPengguna = successState.daftarPengguna,
            onDismiss = { showTambahKelasDialog = false },
            onConfirm = { nama, tahun, urutan, waliEmail, waliNama ->
                showTambahKelasDialog = false
                viewModel.simpanKelas(null, nama, tahun, urutan, waliEmail, waliNama)
            }
        )
    }

    editingKelas?.let { kelasTarget ->
        if (successState != null) {
            KelasFormDialog(
                initialKelas = kelasTarget,
                daftarPengguna = successState.daftarPengguna,
                onDismiss = { editingKelas = null },
                onConfirm = { nama, tahun, urutan, waliEmail, waliNama ->
                    editingKelas = null
                    viewModel.simpanKelas(kelasTarget.id, nama, tahun, urutan, waliEmail, waliNama)
                }
            )
        }
    }

    assigningWaliKelas?.let { kelasTarget ->
        if (successState != null) {
            AturWaliGuruDialog(
                kelas = kelasTarget,
                daftarPengguna = successState.daftarPengguna,
                onDismiss = { assigningWaliKelas = null },
                onSelectGuru = { guru ->
                    assigningWaliKelas = null
                    viewModel.aturGuruPengampuKelas(kelasTarget, guru)
                }
            )
        }
    }

    if (showTambahSiswaDialog && successState != null) {
        SiswaFormDialog(
            initialSiswa = null,
            daftarKelas = successState.daftarKelas,
            defaultKelasId = successState.filterKelasId,
            onDismiss = { showTambahSiswaDialog = false },
            onConfirm = { nis, nama, kelas, aktif ->
                showTambahSiswaDialog = false
                viewModel.simpanSiswa(null, nis, nama, kelas, aktif)
            }
        )
    }

    editingSiswa?.let { siswaTarget ->
        if (successState != null) {
            SiswaFormDialog(
                initialSiswa = siswaTarget,
                daftarKelas = successState.daftarKelas,
                defaultKelasId = siswaTarget.kelasId,
                onDismiss = { editingSiswa = null },
                onConfirm = { nis, nama, kelas, aktif ->
                    editingSiswa = null
                    viewModel.simpanSiswa(siswaTarget.id, nis, nama, kelas, aktif)
                }
            )
        }
    }

    movingSiswa?.let { siswaTarget ->
        if (successState != null) {
            PindahKelasSiswaDialog(
                siswa = siswaTarget,
                daftarKelas = successState.daftarKelas,
                onDismiss = { movingSiswa = null },
                onConfirmPindah = { kelasTujuan ->
                    movingSiswa = null
                    viewModel.pindahkanKelasSiswa(siswaTarget, kelasTujuan)
                }
            )
        }
    }

    if (showImporCsvDialog) {
        ImporCsvSiswaDialog(
            onDismiss = { showImporCsvDialog = false },
            onConfirmCsv = { csvText ->
                showImporCsvDialog = false
                viewModel.imporCsvSiswa(csvText)
            }
        )
    }

    showingKartuQrSiswa?.let { targetSiswa ->
        if (successState != null) {
            val namaKelas = successState.daftarKelas.find { it.id == targetSiswa.kelasId }?.nama ?: targetSiswa.kelasId
            LihatKartuQrDialog(
                siswa = targetSiswa,
                namaKelas = namaKelas,
                onDismiss = { showingKartuQrSiswa = null }
            )
        }
    }

    editingPengguna?.let { penggunaTarget ->
        if (successState != null) {
            PenggunaFormDialog(
                initialPengguna = penggunaTarget,
                daftarKelas = successState.daftarKelas,
                currentAdminUid = successState.daftarPengguna.find { it.isAdmin }?.uid ?: "",
                onDismiss = { editingPengguna = null },
                onConfirm = { namaBaru, peranBaru, aktifBaru, kelasIdsBaru ->
                    editingPengguna = null
                    viewModel.editAkunPengguna(penggunaTarget, namaBaru, peranBaru, aktifBaru, kelasIdsBaru)
                }
            )
        }
    }

    showingKartuQrGuru?.let { guruTarget ->
        if (successState != null) {
            val uid = guruTarget.uid.ifBlank { guruTarget.id }
            val token = successState.guruQrTokenMap[uid].orEmpty()
            LihatKartuQrGuruDialog(
                pengguna = guruTarget,
                token = token,
                onDismiss = { showingKartuQrGuru = null },
                onResetToken = {
                    viewModel.buatAtauResetTokenQrGuru(uid, guruTarget.nama)
                }
            )
        }
    }

    if (showTambahPenggunaDialog && successState != null) {
        val context = LocalContext.current
        TambahGuruDialog(
            daftarKelas = successState.daftarKelas,
            onDismiss = { showTambahPenggunaDialog = false },
            onConfirm = { nama, username, password, peran, kelasIds ->
                showTambahPenggunaDialog = false
                viewModel.tambahPenggunaOlehAdmin(
                    context = context,
                    nama = nama,
                    username = username,
                    password = password,
                    peran = peran,
                    kelasIds = kelasIds
                )
            }
        )
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    navigationIcon = {
                        IconButton(
                            onClick = onNavigateBack,
                            modifier = Modifier.testTag("admin_back_button")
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
                                text = stringResource(R.string.admin_panel_title),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.admin_panel_subtitle),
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

                PrimaryTabRow(
                    selectedTabIndex = selectedTabIndex,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTabIndex == 0,
                        onClick = { selectedTabIndex = 0 },
                        text = {
                            Text(
                                text = stringResource(R.string.admin_tab_kelas),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Class,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_kelas")
                    )
                    Tab(
                        selected = selectedTabIndex == 1,
                        onClick = { selectedTabIndex = 1 },
                        text = {
                            Text(
                                text = stringResource(R.string.admin_tab_siswa),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_siswa")
                    )
                    Tab(
                        selected = selectedTabIndex == 2,
                        onClick = { selectedTabIndex = 2 },
                        text = {
                            Text(
                                text = stringResource(R.string.admin_tab_guru),
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        icon = {
                            Icon(
                                imageVector = Icons.Filled.ManageAccounts,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        modifier = Modifier.testTag("admin_tab_guru")
                    )
                }

                if (successState?.isBusy == true) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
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
                is AdminUiState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                is AdminUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = state.pesan,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                is AdminUiState.Success -> {
                    when (selectedTabIndex) {
                        0 -> TabKelasDanWaliContent(
                            state = state,
                            onTambahKelas = { showTambahKelasDialog = true },
                            onEditKelas = { editingKelas = it },
                            onAturWaliKelas = { assigningWaliKelas = it }
                        )
                        1 -> TabSiswaDanCsvContent(
                            state = state,
                            onFilterKelasChange = { viewModel.setFilterKelas(it) },
                            onFilterStatusChange = { viewModel.setFilterStatusSiswa(it) },
                            onTambahSiswa = { showTambahSiswaDialog = true },
                            onImporCsv = { showImporCsvDialog = true },
                            onEditSiswa = { editingSiswa = it },
                            onPindahKelasSiswa = { movingSiswa = it },
                            onLihatKartuQr = { showingKartuQrSiswa = it },
                            onToggleAktifSiswa = { viewModel.toggleAktifSiswa(it) }
                        )
                        else -> {
                            val context = LocalContext.current
                            TabGuruDanAdminContent(
                                state = state,
                                onTambahPengguna = { showTambahPenggunaDialog = true },
                                onBuatQrSemuaGuru = { viewModel.buatTokenQrUntukSemuaGuru() },
                                onEksporPdfGuru = { viewModel.eksporKartuQrGuruPdf(context, onSuccess = {}) },
                                onLihatKartuQrGuru = { showingKartuQrGuru = it },
                                onEditPengguna = { editingPengguna = it }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabKelasDanWaliContent(
    state: AdminUiState.Success,
    onTambahKelas: () -> Unit,
    onEditKelas: (Kelas) -> Unit,
    onAturWaliKelas: (Kelas) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("admin_kelas_list"),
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
                        text = "Kelola Kelas & Wali",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Pengaturan kelas dan penugasan guru pengampu",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = onTambahKelas,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                    modifier = Modifier.testTag("admin_tambah_kelas_button")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_tambah_kelas),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        items(state.daftarKelas, key = { it.id }) { kelas ->
            val jumlahSiswaAktif = state.daftarSiswa.count { it.kelasId == kelas.id && it.aktif }
            val namaWali = kelas.waliGuruNama.ifBlank { kelas.waliGuruEmail }
            val adaWali = namaWali.isNotBlank()

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_kelas_card_${kelas.id}"),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Kartu Kelas: Nomor Urut Gradasi + Nama Kelas + Pill Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    brush = Brush.linearGradient(
                                        colors = listOf(
                                            MaterialTheme.colorScheme.primary,
                                            Color(0xFF07422C)
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${kelas.urutan}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = kelas.nama,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "TA ${kelas.tahunAjaran}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }

                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = "$jumlahSiswaAktif Siswa",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Wadah Dalam (Inner Box): Status Guru Pengampu
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    modifier = Modifier.size(38.dp),
                                    shape = CircleShape,
                                    color = if (adaWali) {
                                        Color(0xFFDCFCE7)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (adaWali) Icons.Filled.Person else Icons.Filled.PersonOff,
                                            contentDescription = null,
                                            tint = if (adaWali) StatusHadirColor else MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "Wali / Guru Pengampu",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (adaWali) namaWali else "Belum Diatur",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (adaWali) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    // Baris Tombol Aksi (Edit Kelas & Atur Pengampu 50:50)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onEditKelas(kelas) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("edit_kelas_${kelas.id}")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Edit Kelas",
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = { onAturWaliKelas(kelas) },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("atur_wali_${kelas.id}")
                        ) {
                            Icon(Icons.Filled.ManageAccounts, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Atur Pengampu",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSiswaDanCsvContent(
    state: AdminUiState.Success,
    onFilterKelasChange: (String?) -> Unit,
    onFilterStatusChange: (FilterStatusSiswa) -> Unit,
    onTambahSiswa: () -> Unit,
    onImporCsv: () -> Unit,
    onEditSiswa: (Siswa) -> Unit,
    onPindahKelasSiswa: (Siswa) -> Unit,
    onLihatKartuQr: (Siswa) -> Unit,
    onToggleAktifSiswa: (Siswa) -> Unit
) {
    val kelasMap = remember(state.daftarKelas) {
        state.daftarKelas.associateBy { it.id }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("admin_siswa_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onTambahSiswa,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_tambah_siswa_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_tambah_siswa),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                FilledTonalButton(
                    onClick = onImporCsv,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_impor_csv_button")
                ) {
                    Icon(Icons.Filled.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_impor_csv),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Filter Kelas & Status
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.filterKelasId == null,
                        onClick = { onFilterKelasChange(null) },
                        label = { Text("Semua Kelas") }
                    )
                    state.daftarKelas.forEach { kelas ->
                        FilterChip(
                            selected = state.filterKelasId == kelas.id,
                            onClick = { onFilterKelasChange(kelas.id) },
                            label = { Text(kelas.nama) }
                        )
                    }
                }

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterStatusSiswa.entries.forEach { status ->
                        FilterChip(
                            selected = state.filterStatusSiswa == status,
                            onClick = { onFilterStatusChange(status) },
                            label = { Text(status.label) }
                        )
                    }
                }
            }
        }

        items(state.siswaTerfilter, key = { it.id }) { siswa ->
            val namaKelas = kelasMap[siswa.kelasId]?.nama ?: siswa.kelasId
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_siswa_card_${siswa.nis}"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (siswa.aktif) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    }
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = siswa.nama,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "NIS: ${siswa.nis} • $namaKelas",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (siswa.aktif) {
                                StatusHadirColor.copy(alpha = 0.14f)
                            } else {
                                StatusAlpaColor.copy(alpha = 0.14f)
                            }
                        ) {
                            Text(
                                text = if (siswa.aktif) "Aktif" else "Nonaktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (siswa.aktif) StatusHadirColor else StatusAlpaColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onLihatKartuQr(siswa) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Kartu QR",
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = { onEditSiswa(siswa) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_edit_kelas),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onPindahKelasSiswa(siswa) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.SwapHoriz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.action_pindah_kelas),
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            FilledTonalButton(
                                onClick = { onToggleAktifSiswa(siswa) },
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = if (siswa.aktif) Icons.Filled.PersonOff else Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (siswa.aktif) {
                                        stringResource(R.string.action_nonaktifkan)
                                    } else {
                                        stringResource(R.string.action_aktifkan)
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabGuruDanAdminContent(
    state: AdminUiState.Success,
    onTambahPengguna: () -> Unit,
    onBuatQrSemuaGuru: () -> Unit,
    onEksporPdfGuru: () -> Unit,
    onLihatKartuQrGuru: (Pengguna) -> Unit,
    onEditPengguna: (Pengguna) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("admin_pengguna_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Manajemen Guru & Admin",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Kelola akun pengguna dan Kartu QR guru",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onTambahPengguna,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.testTag("admin_tambah_pengguna_button")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tambah Guru",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilledTonalButton(
                        onClick = onBuatQrSemuaGuru,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Buat QR Semua Guru", style = MaterialTheme.typography.labelMedium)
                    }

                    FilledTonalButton(
                        onClick = onEksporPdfGuru,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Ekspor PDF (A4)", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        items(state.daftarPengguna, key = { it.id.ifBlank { it.uid.ifBlank { it.username } } }) { pengguna ->
            val kelasYangDiampu = state.daftarKelas
                .filter {
                    pengguna.kelasIds.contains(it.id) ||
                    (pengguna.username.isNotBlank() && it.waliGuruEmail.contains(pengguna.username, ignoreCase = true)) ||
                    (pengguna.email.isNotBlank() && it.waliGuruEmail.equals(pengguna.email, ignoreCase = true))
                }
                .joinToString(", ") { it.nama }

            val itemKey = pengguna.id.ifBlank { pengguna.uid.ifBlank { pengguna.username } }

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_pengguna_card_$itemKey"),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = if (pengguna.peranEnum == PeranPengguna.ADMIN) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = if (pengguna.peranEnum == PeranPengguna.ADMIN) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        }
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = pengguna.nama,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (pengguna.peranEnum == PeranPengguna.ADMIN) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer
                                        }
                                    ) {
                                        Text(
                                            text = pengguna.peranEnum.label,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = if (pengguna.username.isNotBlank()) "@${pengguna.username}" else pengguna.email,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = if (kelasYangDiampu.isNotBlank()) {
                                        "Mengampu: $kelasYangDiampu"
                                    } else {
                                        "Mengampu: -"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onLihatKartuQrGuru(pengguna) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.QrCode, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Kartu QR", style = MaterialTheme.typography.labelMedium)
                        }

                        OutlinedButton(
                            onClick = { onEditPengguna(pengguna) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.action_edit_kelas), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Layar Kecil (320x640)", widthDp = 320, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Layar Normal", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Font Scale 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun AdminScreenPreview() {
    com.example.ui.theme.MyApplicationTheme {
        TabGuruDanAdminContent(
            state = AdminUiState.Success(
                daftarKelas = emptyList(),
                daftarSiswa = emptyList(),
                daftarPengguna = emptyList(),
                filterKelasId = null,
                filterStatusSiswa = FilterStatusSiswa.SEMUA
            ),
            onTambahPengguna = {},
            onBuatQrSemuaGuru = {},
            onEksporPdfGuru = {},
            onLihatKartuQrGuru = {},
            onEditPengguna = {}
        )
    }
}
