package com.example.ui.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp

@Composable
fun GantiPasswordDialog(
    onDismiss: () -> Unit,
    onConfirm: (passwordLama: String, passwordBaru: String) -> Unit
) {
    var passwordLama by remember { mutableStateOf("") }
    var passwordBaru by remember { mutableStateOf("") }
    var konfirmasiPasswordBaru by remember { mutableStateOf("") }

    var showPasswordLama by remember { mutableStateOf(false) }
    var showPasswordBaru by remember { mutableStateOf(false) }

    val isPasswordBaruValid = passwordBaru.length >= 8
    val isKonfirmasiCocok = passwordBaru == konfirmasiPasswordBaru && konfirmasiPasswordBaru.isNotBlank()
    val canSubmit = passwordLama.isNotBlank() && isPasswordBaruValid && isKonfirmasiCocok

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Ganti Password",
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
                    value = passwordLama,
                    onValueChange = { passwordLama = it },
                    label = { Text("Password Saat Ini") },
                    singleLine = true,
                    visualTransformation = if (showPasswordLama) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPasswordLama = !showPasswordLama }) {
                            Icon(
                                imageVector = if (showPasswordLama) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = passwordBaru,
                    onValueChange = { passwordBaru = it },
                    label = { Text("Password Baru") },
                    placeholder = { Text("Minimal 8 karakter") },
                    isError = passwordBaru.isNotBlank() && !isPasswordBaruValid,
                    singleLine = true,
                    visualTransformation = if (showPasswordBaru) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPasswordBaru = !showPasswordBaru }) {
                            Icon(
                                imageVector = if (showPasswordBaru) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = null
                            )
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = konfirmasiPasswordBaru,
                    onValueChange = { konfirmasiPasswordBaru = it },
                    label = { Text("Konfirmasi Password Baru") },
                    isError = konfirmasiPasswordBaru.isNotBlank() && !isKonfirmasiCocok,
                    supportingText = {
                        if (konfirmasiPasswordBaru.isNotBlank() && !isKonfirmasiCocok) {
                            Text("Konfirmasi password baru tidak cocok")
                        }
                    },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (canSubmit) {
                        onConfirm(passwordLama, passwordBaru)
                    }
                },
                enabled = canSubmit
            ) {
                Text("Ganti Password")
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
private fun GantiPasswordDialogPreview() {
    com.example.ui.theme.MyApplicationTheme {
        GantiPasswordDialog(onDismiss = {}, onConfirm = { _, _ -> })
    }
}
