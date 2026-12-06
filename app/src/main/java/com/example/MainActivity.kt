package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.LockPerson
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import com.example.ui.absensi.AbsensiGuruScreen
import com.example.ui.absensi.AbsensiGuruViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.Pengguna
import com.example.data.model.PeranPengguna
import com.example.data.repository.AbsensiRepository
import com.example.ui.absensi.InputAbsensiScreen
import com.example.ui.absensi.InputAbsensiViewModel
import com.example.ui.admin.AdminScreen
import com.example.ui.admin.AdminViewModel
import com.example.ui.auth.LoginScreen
import com.example.ui.auth.signOutGuru
import com.example.ui.beranda.BerandaScreen
import com.example.ui.beranda.BerandaViewModel
import com.example.ui.rekap.RekapBulananScreen
import com.example.ui.rekap.RekapBulananViewModel
import com.example.ui.theme.MyApplicationTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface ActiveScreen {
    data object Beranda : ActiveScreen
    data object AdminPanel : ActiveScreen
    data object AbsensiGuru : ActiveScreen
    data class InputAbsensi(
        val kelasId: String,
        val namaKelas: String,
        val waliGuruEmail: String,
        val tanggalIso: String
    ) : ActiveScreen

    data class RekapBulanan(
        val initialKelasId: String,
        val initialBulanTahun: String
    ) : ActiveScreen
}

private sealed interface VerifikasiAksesState {
    data object Loading : VerifikasiAksesState
    data class Authorized(val pengguna: Pengguna) : VerifikasiAksesState
    data class Unauthorized(val uid: String, val pesanTambahan: String? = null) : VerifikasiAksesState
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                EAbsensiApp()
            }
        }
    }
}

internal fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun EAbsensiApp(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)
    val user = currentUser

    if (user == null) {
        LoginScreen(
            onAuthSuccess = {
                // AuthStateListener otomatis memperbarui currentUser
            }
        )
    } else {
        val currentUserId = user.uid
        val userEmail = (user.email ?: "").trim().lowercase()
        val displayName = user.displayName?.takeIf { it.isNotBlank() }
            ?: userEmail.substringBefore("@").ifBlank { "Guru MTs Al-Hikmah" }

        var retryTrigger by remember(currentUserId) { mutableIntStateOf(0) }
        var aksesState by remember(currentUserId) {
            mutableStateOf<VerifikasiAksesState>(VerifikasiAksesState.Loading)
        }

        LaunchedEffect(currentUserId, retryTrigger) {
            aksesState = VerifikasiAksesState.Loading
            val repository = AbsensiRepository(FirebaseFirestore.getInstance())
            val result = repository.muatPenggunaByUid(currentUserId)
            result.onSuccess { pengguna ->
                if (pengguna != null && pengguna.aktif) {
                    aksesState = VerifikasiAksesState.Authorized(pengguna)
                } else {
                    aksesState = VerifikasiAksesState.Unauthorized(uid = currentUserId)
                }
            }.onFailure { err ->
                aksesState = VerifikasiAksesState.Unauthorized(
                    uid = currentUserId,
                    pesanTambahan = err.localizedMessage
                )
            }
        }

        when (val state = aksesState) {
            is VerifikasiAksesState.Loading -> {
                VerifikasiLoadingScreen()
            }

            is VerifikasiAksesState.Unauthorized -> {
                UnauthorizedAccessScreen(
                    uid = state.uid,
                    pesanTambahan = state.pesanTambahan,
                    onRetry = { retryTrigger++ },
                    onSignedOut = {}
                )
            }

            is VerifikasiAksesState.Authorized -> {
                val penggunaAktif = state.pengguna
                val isAdmin = penggunaAktif.peranEnum == PeranPengguna.ADMIN
                val namaTampil = penggunaAktif.nama.ifBlank { displayName }

                var currentScreen by remember(currentUserId, penggunaAktif.peran) {
                    mutableStateOf<ActiveScreen>(ActiveScreen.Beranda)
                }
                var snackbarNotification by remember(currentUserId) {
                    mutableStateOf<String?>(null)
                }

                val berandaViewModel: BerandaViewModel = viewModel(
                    key = "beranda_${currentUserId}_${penggunaAktif.username}_${penggunaAktif.peran}",
                    factory = viewModelFactory {
                        initializer {
                            val db = FirebaseFirestore.getInstance()
                            BerandaViewModel(
                                repository = AbsensiRepository(db),
                                currentUserId = currentUserId,
                                userEmail = penggunaAktif.username,
                                isAdmin = isAdmin,
                                kelasIds = penggunaAktif.kelasIds
                            )
                        }
                    }
                )

                when (val screen = currentScreen) {
                    is ActiveScreen.Beranda -> {
                        BerandaScreen(
                            viewModel = berandaViewModel,
                            namaGuru = namaTampil,
                            emailGuru = penggunaAktif.email,
                            isAdmin = isAdmin,
                            initialSnackbarMessage = snackbarNotification,
                            onConsumeSnackbarMessage = { snackbarNotification = null },
                            onOpenAdminPanel = {
                                if (isAdmin) {
                                    currentScreen = ActiveScreen.AdminPanel
                                }
                            },
                            onOpenAbsensiGuru = {
                                currentScreen = ActiveScreen.AbsensiGuru
                            },
                            onOpenInputAbsensi = { kelasId, namaKelas, waliGuruEmail, tanggalIso ->
                                currentScreen = ActiveScreen.InputAbsensi(
                                    kelasId = kelasId,
                                    namaKelas = namaKelas,
                                    waliGuruEmail = waliGuruEmail,
                                    tanggalIso = tanggalIso
                                )
                            },
                            onOpenRekapBulanan = { kelasId, bulanTahun ->
                                currentScreen = ActiveScreen.RekapBulanan(
                                    initialKelasId = kelasId,
                                    initialBulanTahun = bulanTahun
                                )
                            },
                            onSignOutComplete = {
                                currentScreen = ActiveScreen.Beranda
                            }
                        )
                    }

                    is ActiveScreen.AbsensiGuru -> {
                        val guruKey = "absensi_guru_${currentUserId}"
                        val guruViewModel: AbsensiGuruViewModel = viewModel(
                            key = guruKey,
                            factory = viewModelFactory {
                                initializer {
                                    val db = FirebaseFirestore.getInstance()
                                    AbsensiGuruViewModel(
                                        repository = AbsensiRepository(db),
                                        currentUid = currentUserId,
                                        currentNamaGuru = namaTampil,
                                        isAdmin = isAdmin
                                    )
                                }
                            }
                        )

                        AbsensiGuruScreen(
                            viewModel = guruViewModel,
                            onNavigateBack = {
                                currentScreen = ActiveScreen.Beranda
                            }
                        )
                    }

                    is ActiveScreen.AdminPanel -> {
                        val adminViewModel: AdminViewModel = viewModel(
                            key = "admin_${currentUserId}_${penggunaAktif.username}",
                            factory = viewModelFactory {
                                initializer {
                                    val db = FirebaseFirestore.getInstance()
                                    AdminViewModel(
                                        repository = AbsensiRepository(db),
                                        adminUid = currentUserId,
                                        adminEmail = penggunaAktif.username
                                    )
                                }
                            }
                        )

                        AdminScreen(
                            viewModel = adminViewModel,
                            onNavigateBack = {
                                currentScreen = ActiveScreen.Beranda
                            }
                        )
                    }

                    is ActiveScreen.InputAbsensi -> {
                        val inputKey = "input_${currentUserId}_${screen.kelasId}_${screen.tanggalIso}"
                        val inputViewModel: InputAbsensiViewModel = viewModel(
                            key = inputKey,
                            factory = viewModelFactory {
                                initializer {
                                    val db = FirebaseFirestore.getInstance()
                                    InputAbsensiViewModel(
                                        repository = AbsensiRepository(db),
                                        currentUserId = currentUserId,
                                        userEmail = penggunaAktif.username,
                                        isAdmin = isAdmin,
                                        kelasId = screen.kelasId,
                                        namaKelas = screen.namaKelas,
                                        waliGuruEmail = screen.waliGuruEmail,
                                        tanggalIso = screen.tanggalIso
                                    )
                                }
                            }
                        )

                        InputAbsensiScreen(
                            viewModel = inputViewModel,
                            namaGuru = namaTampil,
                            onNavigateBack = {
                                currentScreen = ActiveScreen.Beranda
                            },
                            onSaveSuccess = { pesanSukses ->
                                snackbarNotification = pesanSukses
                                currentScreen = ActiveScreen.Beranda
                            }
                        )
                    }

                    is ActiveScreen.RekapBulanan -> {
                        val rekapKey = "rekap_${currentUserId}_${screen.initialKelasId}_${screen.initialBulanTahun}"
                        val rekapViewModel: RekapBulananViewModel = viewModel(
                            key = rekapKey,
                            factory = viewModelFactory {
                                initializer {
                                    val db = FirebaseFirestore.getInstance()
                                    RekapBulananViewModel(
                                        repository = AbsensiRepository(db),
                                        userEmail = penggunaAktif.username,
                                        isAdmin = isAdmin,
                                        initialKelasId = screen.initialKelasId,
                                        initialBulanTahun = screen.initialBulanTahun
                                    )
                                }
                            }
                        )

                        RekapBulananScreen(
                            viewModel = rekapViewModel,
                            namaGuru = namaTampil,
                            onNavigateBack = {
                                currentScreen = ActiveScreen.Beranda
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VerifikasiLoadingScreen() {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(32.dp)
                .testTag("verifikasi_akses_loading"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.verifikasi_peran_loading),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun UnauthorizedAccessScreen(
    uid: String,
    pesanTambahan: String?,
    onRetry: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(28.dp)
                .testTag("unauthorized_access_screen"),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                modifier = Modifier.size(80.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.LockPerson,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = stringResource(R.string.unauth_title),
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = stringResource(R.string.unauth_subtitle),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = stringResource(R.string.unauth_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            if (!pesanTambahan.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = pesanTambahan,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(28.dp))

            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .height(54.dp)
                    .testTag("unauth_retry_button")
            ) {
                Icon(Icons.Filled.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_periksa_ulang_akses))
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedButton(
                onClick = {
                    signOutGuru(
                        credentialManager = credentialManager,
                        onSignOutComplete = onSignedOut,
                        scope = scope
                    )
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 340.dp)
                    .height(54.dp)
                    .testTag("unauth_logout_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_ganti_akun_google))
            }
        }
    }
}
