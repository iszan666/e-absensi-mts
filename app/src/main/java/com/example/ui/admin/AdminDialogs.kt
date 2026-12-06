package com.example.ui.admin

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Kelas
import com.example.data.model.Pengguna
import com.example.data.model.PeranPengguna
import com.example.data.model.Siswa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KelasFormDialog(
    initialKelas: Kelas?,
    daftarPengguna: List<Pengguna>,
    onDismiss: () -> Unit,
    onConfirm: (nama: String, tahunAjaran: String, urutan: Long, waliEmail: String, waliNama: String) -> Unit
) {
    var nama by remember { mutableStateOf(initialKelas?.nama ?: "") }
    var tahunAjaran by remember { mutableStateOf(initialKelas?.tahunAjaran ?: "2026/2027") }
    var urutanText by remember { mutableStateOf((initialKelas?.urutan ?: 7L).toString()) }
    var selectedGuruEmail by remember { mutableStateOf(initialKelas?.waliGuruEmail ?: "") }
    var selectedGuruNama by remember { mutableStateOf(initialKelas?.waliGuruNama ?: "") }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val guruAktifList = remember(daftarPengguna) {
        daftarPengguna.filter { it.aktif }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialKelas == null) "Tambah Kelas Baru" else "Edit ${initialKelas.nama}",
                style = MaterialTheme.typography.titleLarge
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
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Kelas (contoh: Kelas 7A)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_nama_kelas")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = urutanText,
                        onValueChange = { urutanText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Tingkat / Urutan") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("input_urutan_kelas")
                    )

                    OutlinedTextField(
                        value = tahunAjaran,
                        onValueChange = { tahunAjaran = it },
                        label = { Text("Tahun Ajaran") },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("input_tahun_ajaran_kelas")
                    )
                }

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    val labelWali = if (selectedGuruEmail.isNotBlank()) {
                        "$selectedGuruNama ($selectedGuruEmail)"
                    } else {
                        "Belum dipilih"
                    }
                    OutlinedTextField(
                        value = labelWali,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Guru Pengampu / Wali Kelas") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("dropdown_wali_guru")
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("-- Kosongkan Pengampu --") },
                            onClick = {
                                selectedGuruEmail = ""
                                selectedGuruNama = ""
                                dropdownExpanded = false
                            }
                        )
                        guruAktifList.forEach { guru ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(guru.nama, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            "${guru.email} • ${guru.peranEnum.label}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                },
                                onClick = {
                                    selectedGuruEmail = guru.email
                                    selectedGuruNama = guru.nama
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val urutan = urutanText.toLongOrNull() ?: 7L
                    onConfirm(nama, tahunAjaran, urutan, selectedGuruEmail, selectedGuruNama)
                },
                enabled = nama.isNotBlank(),
                modifier = Modifier.testTag("confirm_simpan_kelas_button")
            ) {
                Text(stringResource(R.string.action_simpan))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@Composable
fun AturWaliGuruDialog(
    kelas: Kelas,
    daftarPengguna: List<Pengguna>,
    onDismiss: () -> Unit,
    onSelectGuru: (Pengguna?) -> Unit
) {
    val guruAktif = remember(daftarPengguna) { daftarPengguna.filter { it.aktif } }
    var selectedEmail by remember { mutableStateOf(kelas.waliGuruEmail) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Guru Pengampu ${kelas.nama}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Pilih satu guru/wali kelas yang berhak mengisi dan melihat absensi ${kelas.nama}:",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (selectedEmail.isBlank()) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedEmail = "" }
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedEmail.isBlank(),
                            onClick = { selectedEmail = "" }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Belum ada guru pengampu", style = MaterialTheme.typography.bodyLarge)
                    }
                }

                guruAktif.forEach { pengguna ->
                    val isPicked = selectedEmail.equals(pengguna.email, ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isPicked) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedEmail = pengguna.email }
                            .testTag("pilih_wali_${pengguna.email}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isPicked,
                                onClick = { selectedEmail = pengguna.email }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = pengguna.nama,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${pengguna.email} (${pengguna.peranEnum.label})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val chosen = guruAktif.find { it.email.equals(selectedEmail, ignoreCase = true) }
                    onSelectGuru(chosen)
                },
                modifier = Modifier.testTag("confirm_wali_guru_button")
            ) {
                Text(stringResource(R.string.action_simpan))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiswaFormDialog(
    initialSiswa: Siswa?,
    daftarKelas: List<Kelas>,
    defaultKelasId: String?,
    onDismiss: () -> Unit,
    onConfirm: (nis: String, nama: String, kelas: Kelas, aktif: Boolean) -> Unit
) {
    var nis by remember { mutableStateOf(initialSiswa?.nis ?: "") }
    var nama by remember { mutableStateOf(initialSiswa?.nama ?: "") }
    var aktif by remember { mutableStateOf(initialSiswa?.aktif ?: true) }
    var selectedKelasId by remember {
        mutableStateOf(
            initialSiswa?.kelasId
                ?: defaultKelasId
                ?: daftarKelas.firstOrNull()?.id.orEmpty()
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val selectedKelas = daftarKelas.find { it.id == selectedKelasId } ?: daftarKelas.firstOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (initialSiswa == null) "Tambah Siswa Baru" else "Edit Data Siswa",
                style = MaterialTheme.typography.titleLarge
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
                OutlinedTextField(
                    value = nis,
                    onValueChange = { nis = it },
                    label = { Text("Nomor Induk Siswa (NIS)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_nis_siswa")
                )

                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap Siswa") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_nama_siswa")
                )

                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedKelas?.nama ?: "Pilih Kelas",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Kelas") },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                            .testTag("dropdown_kelas_siswa")
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        daftarKelas.forEach { kelas ->
                            DropdownMenuItem(
                                text = { Text(kelas.nama) },
                                onClick = {
                                    selectedKelasId = kelas.id
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Status Siswa Aktif", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = aktif,
                        onCheckedChange = { aktif = it }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (selectedKelas != null) {
                        onConfirm(nis, nama, selectedKelas, aktif)
                    }
                },
                enabled = nis.isNotBlank() && nama.isNotBlank() && selectedKelas != null,
                modifier = Modifier.testTag("confirm_simpan_siswa_button")
            ) {
                Text(stringResource(R.string.action_simpan))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@Composable
fun PindahKelasSiswaDialog(
    siswa: Siswa,
    daftarKelas: List<Kelas>,
    onDismiss: () -> Unit,
    onConfirmPindah: (Kelas) -> Unit
) {
    var selectedKelasId by remember { mutableStateOf(siswa.kelasId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Pindah Kelas • ${siswa.nama}",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pilih kelas tujuan baru untuk ${siswa.nama} (NIS: ${siswa.nis}):",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                daftarKelas.forEach { kelas ->
                    val isSelected = kelas.id == selectedKelasId
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedKelasId = kelas.id }
                            .testTag("pindah_ke_${kelas.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { selectedKelasId = kelas.id }
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(kelas.nama, fontWeight = FontWeight.SemiBold)
                                if (kelas.waliGuruNama.isNotBlank()) {
                                    Text(
                                        text = "Pengampu: ${kelas.waliGuruNama}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val target = daftarKelas.find { it.id == selectedKelasId }
                    if (target != null) onConfirmPindah(target)
                },
                enabled = selectedKelasId != siswa.kelasId,
                modifier = Modifier.testTag("confirm_pindah_kelas_button")
            ) {
                Text(stringResource(R.string.action_pindah_kelas))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@Composable
fun ImporCsvSiswaDialog(
    onDismiss: () -> Unit,
    onConfirmCsv: (String) -> Unit
) {
    val context = LocalContext.current
    var csvText by remember {
        mutableStateOf("nis,nama,kelas\n2607009,Farhan Habibi,Kelas 7\n2508009,Siti Aminah,Kelas 8")
    }
    var namaFileTerpilih by remember { mutableStateOf<String?>(null) }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { content ->
                if (!content.isNullOrBlank()) {
                    csvText = content
                    namaFileTerpilih = uri.lastPathSegment ?: "file.csv"
                }
            }
        }
    }

    val previewCount = remember(csvText) {
        AdminViewModel.parseCsvSiswa(csvText).size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.dialog_impor_csv_title),
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.dialog_impor_csv_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = { filePickerLauncher.launch("text/*") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_csv_file_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = namaFileTerpilih?.let { "File: $it" }
                            ?: stringResource(R.string.action_pilih_file_csv_hp)
                    )
                }

                Text(
                    text = stringResource(R.string.label_tempel_csv),
                    style = MaterialTheme.typography.labelLarge
                )

                OutlinedTextField(
                    value = csvText,
                    onValueChange = { csvText = it },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_csv_siswa_textarea")
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "Terdeteksi $previewCount baris siswa siap diimpor.",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmCsv(csvText) },
                enabled = previewCount > 0,
                modifier = Modifier.testTag("confirm_impor_csv_button")
            ) {
                Text("Impor $previewCount Siswa")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PenggunaFormDialog(
    initialPengguna: Pengguna,
    daftarKelas: List<Kelas>,
    currentAdminUid: String,
    onDismiss: () -> Unit,
    onConfirm: (namaBaru: String, peranBaru: String, aktifBaru: Boolean, kelasIdsBaru: List<String>) -> Unit
) {
    val targetUid = initialPengguna.uid.ifBlank { initialPengguna.id }
    val isSelf = targetUid == currentAdminUid

    var nama by remember { mutableStateOf(initialPengguna.nama) }
    var peranKode by remember { mutableStateOf(if (initialPengguna.isAdmin) "admin" else "guru") }
    var aktif by remember { mutableStateOf(initialPengguna.aktif) }
    var selectedKelasIds by remember { mutableStateOf(initialPengguna.kelasIds.toSet()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Edit Akun Pengguna",
                style = MaterialTheme.typography.titleLarge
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
                OutlinedTextField(
                    value = initialPengguna.username.ifBlank { initialPengguna.email },
                    onValueChange = {},
                    readOnly = true,
                    enabled = false,
                    label = { Text("Username") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_username_pengguna")
                )

                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap Guru / Admin") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_nama_pengguna")
                )

                Text("Peran Pengguna:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = peranKode == "admin",
                        onClick = { if (!isSelf) peranKode = "admin" },
                        enabled = !isSelf,
                        label = { Text("Admin Madrasah") },
                        modifier = Modifier.testTag("chip_peran_admin")
                    )
                    FilterChip(
                        selected = peranKode == "guru",
                        onClick = { if (!isSelf) peranKode = "guru" },
                        enabled = !isSelf,
                        label = { Text("Guru / Wali Kelas") },
                        modifier = Modifier.testTag("chip_peran_guru")
                    )
                }
                if (isSelf) {
                    Text(
                        text = "Peran diri sendiri tidak dapat diubah.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Text("Tugaskan Mengampu Kelas (Opsional):", style = MaterialTheme.typography.labelLarge)
                if (daftarKelas.isEmpty()) {
                    Text(
                        text = "Belum ada kelas terdaftar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        daftarKelas.forEach { k ->
                            val isChecked = selectedKelasIds.contains(k.id)
                            FilterChip(
                                selected = isChecked,
                                onClick = {
                                    selectedKelasIds = if (isChecked) {
                                        selectedKelasIds - k.id
                                    } else {
                                        selectedKelasIds + k.id
                                    }
                                },
                                label = { Text("${k.nama} (${k.tahunAjaran})") },
                                modifier = Modifier.testTag("chip_kelas_${k.id}")
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Izinkan Masuk Aplikasi (Aktif)", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = aktif,
                        onCheckedChange = { if (!isSelf) aktif = it },
                        enabled = !isSelf
                    )
                }
                if (isSelf) {
                    Text(
                        text = "Akun sendiri tidak dapat dinonaktifkan.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(nama.trim(), peranKode, aktif, selectedKelasIds.toList())
                },
                enabled = nama.trim().isNotBlank(),
                modifier = Modifier.testTag("confirm_simpan_pengguna_button")
            ) {
                Text(stringResource(R.string.action_simpan))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TambahGuruDialog(
    daftarKelas: List<Kelas>,
    onDismiss: () -> Unit,
    onConfirm: (nama: String, username: String, password: String, peran: String, kelasIds: List<String>) -> Unit
) {
    var nama by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var peranKode by remember { mutableStateOf("guru") }
    var selectedKelasIds by remember { mutableStateOf(emptySet<String>()) }

    val cleanUsername = username.trim().lowercase(java.util.Locale.US)
    val isUsernameValid = cleanUsername.matches(Regex("^[a-z0-9]{3,}$"))
    val isPasswordValid = password.length >= 8
    val isNamaValid = nama.trim().isNotBlank()

    val canSubmit = isNamaValid && isUsernameValid && isPasswordValid

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Tambah Akun Guru / Admin Baru",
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
                OutlinedTextField(
                    value = nama,
                    onValueChange = { nama = it },
                    label = { Text("Nama Lengkap Guru / Admin") },
                    placeholder = { Text("Contoh: Ahmad Fauzan, S.Pd.") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    placeholder = { Text("Contoh: ahmadfauzan") },
                    supportingText = { Text("Huruf kecil & angka saja, min 3 karakter, tanpa spasi (@alhikmah.com)") },
                    isError = username.isNotBlank() && !isUsernameValid,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password Awal") },
                    placeholder = { Text("Minimal 8 karakter") },
                    isError = password.isNotBlank() && !isPasswordValid,
                    singleLine = true,
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (showPassword) "Sembunyikan password" else "Tampilkan password"
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Peran Pengguna:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = peranKode == "guru",
                        onClick = { peranKode = "guru" },
                        label = { Text("Guru / Wali Kelas") }
                    )
                    FilterChip(
                        selected = peranKode == "admin",
                        onClick = { peranKode = "admin" },
                        label = { Text("Admin Madrasah") }
                    )
                }

                Text("Tugaskan Mengampu Kelas (Opsional):", style = MaterialTheme.typography.labelLarge)
                if (daftarKelas.isEmpty()) {
                    Text(
                        text = "Belum ada kelas terdaftar.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        daftarKelas.forEach { k ->
                            val isChecked = selectedKelasIds.contains(k.id)
                            FilterChip(
                                selected = isChecked,
                                onClick = {
                                    selectedKelasIds = if (isChecked) {
                                        selectedKelasIds - k.id
                                    } else {
                                        selectedKelasIds + k.id
                                    }
                                },
                                label = { Text("${k.nama} (${k.tahunAjaran})") }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSubmit) {
                        onConfirm(nama.trim(), cleanUsername, password, peranKode, selectedKelasIds.toList())
                    }
                },
                enabled = canSubmit
            ) {
                Text("Buat Akun Guru")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_batal))
            }
        }
    )
}

@androidx.compose.ui.tooling.preview.Preview(name = "Layar Kecil (320x640)", widthDp = 320, heightDp = 640)
@androidx.compose.ui.tooling.preview.Preview(name = "Layar Normal", showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Font Scale 1.3", fontScale = 1.3f, showBackground = true)
@Composable
private fun TambahGuruDialogPreview() {
    com.example.ui.theme.MyApplicationTheme {
        TambahGuruDialog(
            daftarKelas = emptyList(),
            onDismiss = {},
            onConfirm = { _, _, _, _, _ -> }
        )
    }
}
