
package com.nomaden.nomadenerp

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.CreateInviteRequest
import com.nomaden.nomadenerp.data.InviteDto
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

@Composable
fun InvitationScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current

    var label by remember { mutableStateOf("") }
    var invites by remember { mutableStateOf<List<InviteDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var creating by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val role by produceState<String?>(initialValue = null) {
        value = TokenStore.getRole(context)
    }

    suspend fun loadInvites() {
        loading = true
        try {
            val api = ApiClient.api(
                context,
                TokenStore.getServer(context)
            )
            val response = api.listInvites()

            if (response.isSuccessful) {
                invites = response.body() ?: emptyList()
                message = null
            } else {
                message = "Gagal mengambil daftar undangan (${response.code()})"
            }
        } catch (e: Exception) {
            message = "Tidak dapat terhubung ke server."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(role) {
        if (role.equals("admin", ignoreCase = true)) {
            loadInvites()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "INVITATION MANAGEMENT",
                style = MaterialTheme.typography.titleLarge
            )
            TextButton(onClick = onBack) {
                Text("Kembali")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        if (!role.equals("admin", ignoreCase = true)) {
            Text(
                "Akses ditolak. Halaman ini hanya untuk admin.",
                color = MaterialTheme.colorScheme.error
            )
        } else {
            Text(
                "BUAT KODE UNDANGAN",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Label undangan") },
                placeholder = { Text("Contoh: Staff Outlet Bandung") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = {
                    scope.launch {
                        creating = true
                        message = null

                        try {
                            val api = ApiClient.api(
                                context,
                                TokenStore.getServer(context)
                            )

                            val response = api.createInvite(
                                CreateInviteRequest(label.trim())
                            )

                            if (response.isSuccessful) {
                                label = ""
                                message = "Kode undangan berhasil dibuat."
                                loadInvites()
                            } else {
                                message = "Gagal membuat undangan (${response.code()})"
                            }
                        } catch (e: Exception) {
                            message = "Tidak dapat terhubung ke server."
                        } finally {
                            creating = false
                        }
                    }
                },
                enabled = !creating && label.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (creating) "Membuat..." else "GENERATE INVITATION CODE"
                )
            }

            message?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "DAFTAR KODE UNDANGAN",
                    style = MaterialTheme.typography.titleMedium
                )

                TextButton(
                    onClick = {
                        scope.launch { loadInvites() }
                    },
                    enabled = !loading
                ) {
                    Text("Refresh")
                }
            }

            if (loading) {
                CircularProgressIndicator()
            } else if (invites.isEmpty()) {
                Text("Belum ada kode undangan.")
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(invites) { invite ->
                        val isUsed = !invite.usedBy.isNullOrBlank()

                        Card(
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp)
                            ) {
                                Text(
                                    text = invite.label.ifBlank {
                                        "Tanpa label"
                                    },
                                    style = MaterialTheme.typography.titleMedium
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = invite.code,
                                    style = MaterialTheme.typography.bodyLarge
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = if (isUsed) {
                                        "STATUS: USED"
                                    } else {
                                        "STATUS: AVAILABLE"
                                    },
                                    color = if (isUsed) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    }
                                )

                                if (isUsed) {
                                    Text("Digunakan oleh: ${invite.usedBy}")
                                    invite.usedAt?.let {
                                        Text("Waktu digunakan: $it")
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                OutlinedButton(
                                    onClick = {
                                        val manager = context.getSystemService(
                                            Context.CLIPBOARD_SERVICE
                                        ) as ClipboardManager

                                        manager.setPrimaryClip(
                                            ClipData.newPlainText(
                                                "Invitation Code",
                                                invite.code
                                            )
                                        )

                                        message = "Kode ${invite.code} disalin."
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("SALIN KODE")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
