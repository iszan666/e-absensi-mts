package com.example.ui.beranda

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Class
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.Key
import com.example.data.repository.AbsensiRepository
import com.example.ui.auth.GantiPasswordDialog
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.StatusKehadiran
import com.example.ui.auth.signOutGuru
import com.example.ui.theme.StatusAlpaColor
import com.example.ui.theme.StatusHadirColor
import com.example.ui.theme.StatusIzinColor
import com.example.ui.theme.StatusSakitColor
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BerandaScreen(
    viewModel: BerandaViewModel,
    namaGuru: String,
    emailGuru: String,
    isAdmin: Boolean = false,
    initialSnackbarMessage: String? = null,
    onConsumeSnackbarMessage: () -> Unit = {},
    onOpenAdminPanel: () -> Unit = {},
    onOpenAbsensiGuru: () -> Unit = {},
    onOpenInputAbsensi: (kelasId: String, namaKelas: String, waliGuruEmail: String, tanggalIso: String) -> Unit,
    onOpenRekapBulanan: (kelasId: String, bulanTahun: String) -> Unit,
    onSignOutComplete: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(initialSnackbarMessage) {
        if (!initialSnackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(initialSnackbarMessage)
            onConsumeSnackbarMessage()
        }
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var showDatePicker by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showGantiPasswordDialog by remember { mutableStateOf(false) }

    if (showGantiPasswordDialog) {
        GantiPasswordDialog(
            onDismiss = { showGantiPasswordDialog = false },
            onConfirm = { passwordLama, passwordBaru ->
                showGantiPasswordDialog = false
                coroutineScope.launch {
                    val repo = AbsensiRepository(context)
                    val result = repo.gantiPasswordPengguna(passwordLama, passwordBaru)
                    result.onSuccess {
                        snackbarHostState.showSnackbar("Password berhasil diperbarui.")
                    }.onFailure { err ->
                        snackbarHostState.showSnackbar(err.localizedMessage ?: "Gagal mengganti password.")
                    }
                }
            }
        )
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Logout,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.dialog_logout_title),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.dialog_logout_message),
                    style = MaterialTheme.typography.bodyLarge
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showLogoutDialog = false
                        signOutGuru(
                            credentialManager = credentialManager,
                            onSignOutComplete = onSignOutComplete,
                            scope = coroutineScope
                        )
                    },
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(stringResource(R.string.action_keluar))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutDialog = false },
                    modifier = Modifier.testTag("cancel_logout_button")
                ) {
                    Text(stringResource(R.string.action_batal))
                }
            }
        )
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            viewModel.pilihTanggalFromMillis(millis)
                        }
                        showDatePicker = false
                    },
                    modifier = Modifier.testTag("confirm_date_button")
                ) {
                    Text(stringResource(R.string.action_pilih))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDatePicker = false }
                ) {
                    Text(stringResource(R.string.action_batal))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val roleLabel = if (isAdmin) {
                                stringResource(R.string.role_badge_admin)
                            } else {
                                stringResource(R.string.role_badge_guru)
                            }
                            Text(
                                text = "${namaGuru.ifBlank { emailGuru }} • $roleLabel",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                actions = {
                    if (isAdmin) {
                        FilledTonalButton(
                            onClick = onOpenAdminPanel,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                            modifier = Modifier
                                .padding(end = 4.dp)
                                .testTag("open_admin_panel_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AdminPanelSettings,
                                contentDescription = stringResource(R.string.action_panel_admin),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Admin",
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                    IconButton(
                        onClick = { showGantiPasswordDialog = true },
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .testTag("ganti_password_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Key,
                            contentDescription = "Ganti Password",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = { showLogoutDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                        modifier = Modifier
                            .padding(end = 6.dp)
                            .testTag("logout_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.cd_tombol_keluar),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.action_keluar),
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            val currentState = uiState
            if (currentState is BerandaUiState.Success && currentState.daftarKelas.isNotEmpty()) {
                val selectedKelasUi = currentState.daftarKelas.find {
                    it.kelas.id == currentState.selectedKelasId
                } ?: currentState.daftarKelas.first()

                BottomActionPanel(
                    selectedKelasUi = selectedKelasUi,
                    selectedTanggalIso = currentState.selectedTanggalIso,
                    onMulaiAbsensiClick = {
                        onOpenInputAbsensi(
                            selectedKelasUi.kelas.id,
                            selectedKelasUi.kelas.nama,
                            selectedKelasUi.kelas.waliGuruEmail,
                            currentState.selectedTanggalIso
                        )
                    },
                    onLihatRekapClick = {
                        val bulanTahun = if (currentState.selectedTanggalIso.length >= 7) {
                            currentState.selectedTanggalIso.substring(0, 7)
                        } else {
                            currentState.selectedTanggalIso
                        }
                        onOpenRekapBulanan(
                            selectedKelasUi.kelas.id,
                            bulanTahun
                        )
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
                is BerandaUiState.Loading -> {
                    LoadingBerandaSection()
                }
                is BerandaUiState.Error -> {
                    ErrorBerandaSection(
                        pesan = state.pesan,
                        onRetry = { viewModel.inisialisasiDataContohOtomatis(force = false) }
                    )
                }
                is BerandaUiState.Success -> {
                    if (state.daftarKelas.isEmpty()) {
                        EmptyBerandaSection(
                            isAdmin = isAdmin,
                            emailGuru = emailGuru,
                            isSeeding = state.isSeeding,
                            onMuatDataContoh = { viewModel.inisialisasiDataContohOtomatis(force = true) },
                            onOpenAdminPanel = onOpenAdminPanel
                        )
                    } else {
                        BerandaContentList(
                            state = state,
                            isAdmin = isAdmin,
                            onOpenAdminPanel = onOpenAdminPanel,
                            onOpenAbsensiGuru = onOpenAbsensiGuru,
                            onPilihTanggalDialog = { showDatePicker = true },
                            onPilihHariIni = { viewModel.pilihHariIni() },
                            onGeserHari = { delta -> viewModel.geserHari(delta) },
                            onPilihKelas = { kelasId -> viewModel.pilihKelas(kelasId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BerandaContentList(
    state: BerandaUiState.Success,
    isAdmin: Boolean,
    onOpenAdminPanel: () -> Unit,
    onOpenAbsensiGuru: () -> Unit,
    onPilihTanggalDialog: () -> Unit,
    onPilihHariIni: () -> Unit,
    onGeserHari: (Int) -> Unit,
    onPilihKelas: (String) -> Unit
) {
    val selectedKelasUi = state.daftarKelas.find { it.kelas.id == state.selectedKelasId }
        ?: state.daftarKelas.firstOrNull()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 600.dp)
            .testTag("beranda_lazy_column"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 0. Banner Quick Action Absensi Guru
        item {
            Card(
                onClick = onOpenAbsensiGuru,
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("banner_absensi_guru")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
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
                            color = MaterialTheme.colorScheme.primary
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Filled.HowToReg,
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Absensi Guru & Staf",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Pencatatan presensi kehadiran pendidik",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
        // 1. Kartu Pemilih Tanggal (Mudah dijangkau & jelas)
        item {
            TanggalSelectorCard(
                selectedTanggalIso = state.selectedTanggalIso,
                onPilihTanggalDialog = onPilihTanggalDialog,
                onPilihHariIni = onPilihHariIni,
                onGeserHari = onGeserHari
            )
        }

        // 2. Judul Seksi Pilih Kelas
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.beranda_pilih_kelas_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.beranda_pilih_kelas_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = stringResource(R.string.beranda_tahun_ajaran_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }

        // 3. Daftar Kartu Kelas Besar (Kelas 7, Kelas 8, Kelas 9)
        items(
            items = state.daftarKelas,
            key = { it.kelas.id }
        ) { itemKelas ->
            val isSelected = itemKelas.kelas.id == state.selectedKelasId
            KartuKelasBesar(
                ringkasan = itemKelas,
                isSelected = isSelected,
                onClick = { onPilihKelas(itemKelas.kelas.id) }
            )
        }

        // 4. Pratinjau Daftar Siswa Aktif di Kelas Terpilih
        if (selectedKelasUi != null) {
            item {
                PratinjauSiswaKelasCard(ringkasan = selectedKelasUi)
            }
        }

        item {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun TanggalSelectorCard(
    selectedTanggalIso: String,
    onPilihTanggalDialog: () -> Unit,
    onPilihHariIni: () -> Unit,
    onGeserHari: (Int) -> Unit
) {
    val isToday = selectedTanggalIso == BerandaViewModel.getTodayIsoString()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("tanggal_selector_card"),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.beranda_tanggal_absensi_label),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                if (!isToday) {
                    FilledTonalButton(
                        onClick = onPilihHariIni,
                        shape = RoundedCornerShape(50),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("today_quick_button")
                    ) {
                        Text(
                            text = stringResource(R.string.action_hari_ini),
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = stringResource(R.string.badge_hari_ini),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onGeserHari(-1) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                        .testTag("prev_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = stringResource(R.string.cd_hari_sebelumnya),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }

                Surface(
                    onClick = onPilihTanggalDialog,
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .height(56.dp)
                        .testTag("open_datepicker_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EditCalendar,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = BerandaViewModel.formatTanggalIndonesia(selectedTanggalIso),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { onGeserHari(1) },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.7f))
                        .testTag("next_day_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = stringResource(R.string.cd_hari_berikutnya),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun KartuKelasBesar(
    ringkasan: KelasRingkasanUi,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val absensi = ringkasan.absensiHariIni
    val sudahDiabsen = absensi != null

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag("kelas_card_${ringkasan.kelas.urutan}"),
        shape = RoundedCornerShape(20.dp),
        border = if (isSelected) {
            BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        },
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
            }
        ),
        elevation = CardDefaults.cardElevation(
            defaultElevation = if (isSelected) 4.dp else 1.dp
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.size(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = ringkasan.kelas.urutan.toString(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column {
                        Text(
                            text = ringkasan.kelas.nama,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Groups,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(
                                    R.string.beranda_jumlah_siswa_format,
                                    ringkasan.jumlahSiswaAktif
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            val namaWali = ringkasan.kelas.waliGuruNama.ifBlank {
                                ringkasan.kelas.waliGuruEmail
                            }
                            Text(
                                text = if (namaWali.isNotBlank()) {
                                    stringResource(R.string.beranda_wali_kelas_format, namaWali)
                                } else {
                                    stringResource(R.string.beranda_wali_belum_diatur)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Lencana Status Absensi Hari Itu
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (sudahDiabsen) {
                        Color(0xFFDCFCE7)
                    } else {
                        MaterialTheme.colorScheme.secondaryContainer
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (sudahDiabsen) Icons.Filled.CheckCircle else Icons.Filled.Schedule,
                            contentDescription = null,
                            tint = if (sudahDiabsen) StatusHadirColor else MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (sudahDiabsen) {
                                stringResource(R.string.status_sudah_diabsen)
                            } else {
                                stringResource(R.string.status_belum_diabsen)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (sudahDiabsen) StatusHadirColor else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            if (absensi != null) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                Spacer(modifier = Modifier.height(10.dp))

                val hitungHadir = absensi.statusSiswa.values.count { it == StatusKehadiran.HADIR.kode }
                val hitungIzin = absensi.statusSiswa.values.count { it == StatusKehadiran.IZIN.kode }
                val hitungSakit = absensi.statusSiswa.values.count { it == StatusKehadiran.SAKIT.kode }
                val hitungAlpa = absensi.statusSiswa.values.count { it == StatusKehadiran.ALPA.kode }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        MiniRekapBadge("H: $hitungHadir", StatusHadirColor)
                        MiniRekapBadge("I: $hitungIzin", StatusIzinColor)
                        MiniRekapBadge("S: $hitungSakit", StatusSakitColor)
                        MiniRekapBadge("A: $hitungAlpa", StatusAlpaColor)
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val waktuStr = absensi.waktuInput?.toDate()?.let {
                        SimpleDateFormat("HH:mm", Locale.getDefault()).format(it)
                    } ?: "-"
                    Text(
                        text = stringResource(
                            R.string.beranda_diinput_oleh_format,
                            absensi.diinputOleh,
                            waktuStr
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniRekapBadge(teks: String, warna: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = warna.copy(alpha = 0.12f)
    ) {
        Text(
            text = teks,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = warna,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PratinjauSiswaKelasCard(
    ringkasan: KelasRingkasanUi
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pratinjau_siswa_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Class,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.beranda_daftar_siswa_kelas_title,
                            ringkasan.kelas.nama
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = stringResource(
                        R.string.beranda_jumlah_siswa_format,
                        ringkasan.jumlahSiswaAktif
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (ringkasan.daftarSiswa.isEmpty()) {
                Text(
                    text = stringResource(R.string.beranda_siswa_kosong_msg),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ringkasan.daftarSiswa.forEachIndexed { idx, siswa ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Surface(
                                    modifier = Modifier.size(32.dp),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = siswa.nama,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(R.string.beranda_nis_format, siswa.nis),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            val statusHariIni = ringkasan.absensiHariIni?.statusSiswa?.get(siswa.id)
                            val ketHariIni = ringkasan.absensiHariIni?.keteranganSiswa?.get(siswa.id).orEmpty()
                            if (statusHariIni != null) {
                                val enumStatus = StatusKehadiran.fromKode(statusHariIni)
                                val warna = when (enumStatus) {
                                    StatusKehadiran.BELUM_ABSEN -> MaterialTheme.colorScheme.outline
                                    StatusKehadiran.HADIR -> StatusHadirColor
                                    StatusKehadiran.IZIN -> StatusIzinColor
                                    StatusKehadiran.SAKIT -> StatusSakitColor
                                    StatusKehadiran.ALPA -> StatusAlpaColor
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    MiniRekapBadge(enumStatus.label, warna)
                                    if (ketHariIni.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = ketHariIni,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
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
    }
}

@Composable
private fun BottomActionPanel(
    selectedKelasUi: KelasRingkasanUi,
    selectedTanggalIso: String,
    onMulaiAbsensiClick: () -> Unit,
    onLihatRekapClick: () -> Unit
) {
    val sudahDiabsen = selectedKelasUi.absensiHariIni != null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp,
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${selectedKelasUi.kelas.nama} • ${BerandaViewModel.formatTanggalIndonesia(selectedTanggalIso)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onMulaiAbsensiClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(56.dp)
                            .testTag("action_input_absensi_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.HowToReg,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (sudahDiabsen) {
                                stringResource(R.string.action_edit_absensi)
                            } else {
                                stringResource(R.string.action_input_absensi)
                            },
                            style = MaterialTheme.typography.titleSmall
                        )
                    }

                    FilledTonalButton(
                        onClick = onLihatRekapClick,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .testTag("action_rekap_bulanan_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Assessment,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.action_rekap_bulanan),
                            style = MaterialTheme.typography.titleSmall
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingBerandaSection() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp)
            .testTag("beranda_loading_state"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(48.dp),
            color = MaterialTheme.colorScheme.primary,
            strokeWidth = 4.dp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = stringResource(R.string.beranda_loading_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.beranda_loading_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun ErrorBerandaSection(
    pesan: String,
    onRetry: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp)
            .testTag("beranda_error_state"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.errorContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.size(36.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.beranda_error_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = pesan,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 320.dp)
                .height(54.dp)
                .testTag("beranda_retry_button")
        ) {
            Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.action_coba_lagi))
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Layar Kecil (320x640)", widthDp = 320, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Layar Normal", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Font Scale 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun BerandaScreenPreview() {
    com.example.ui.theme.MyApplicationTheme {
        LoadingBerandaSection()
    }
}

@Composable
private fun EmptyBerandaSection(
    isAdmin: Boolean,
    emailGuru: String,
    isSeeding: Boolean,
    onMuatDataContoh: () -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp)
            .testTag("beranda_empty_state"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            modifier = Modifier.size(76.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(38.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isAdmin) {
                stringResource(R.string.beranda_empty_title)
            } else {
                stringResource(R.string.beranda_guru_belum_ada_kelas_title)
            },
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (isAdmin) {
                stringResource(R.string.beranda_empty_subtitle)
            } else {
                stringResource(R.string.beranda_guru_belum_ada_kelas_subtitle)
            },
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (isAdmin) {
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onMuatDataContoh,
                enabled = !isSeeding,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .height(56.dp)
                    .testTag("beranda_seed_button")
            ) {
                if (isSeeding) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                } else {
                    Icon(imageVector = Icons.Filled.Refresh, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(stringResource(R.string.action_muat_data_contoh))
            }
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                onClick = onOpenAdminPanel,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .height(52.dp)
            ) {
                Icon(imageVector = Icons.Filled.AdminPanelSettings, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_panel_admin))
            }
        }
    }
}
