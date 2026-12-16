package com.nomaden.nomadenerp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.LoginLogDto
import com.nomaden.nomadenerp.data.TokenStore
import com.nomaden.nomadenerp.data.UserDto
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private fun serverMessage(raw: String?, fallback: String): String {
    val m = raw?.let { Regex("\\\"message\\\"\\s*:\\s*\\\"([^\\\"]+)\\\"").find(it)?.groupValues?.get(1) }
    return m ?: fallback
}

private val wibFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm:ss 'WIB'", Locale("id", "ID"))

private fun shortTime(iso: String?): String {
    if (iso.isNullOrBlank()) return "-"
    return runCatching {
        Instant.parse(iso)
            .atZone(ZoneId.of("Asia/Jakarta"))
            .format(wibFormatter)
    }.getOrElse {
        // Jangan menampilkan label WIB pada timestamp yang gagal diparse.
        iso
    }
}

@Composable
fun UserManagementScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by remember { mutableStateOf(0) }
    var users by remember { mutableStateOf<List<UserDto>>(emptyList()) }
    var logins by remember { mutableStateOf<List<LoginLogDto>>(emptyList()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var toDelete by remember { mutableStateOf<UserDto?>(null) }
    var deleting by remember { mutableStateOf(false) }

    val role by produceState<String?>(initialValue = null) {
        value = TokenStore.getRole(context)
    }

    suspend fun load() {
        loading = true
        try {
            val api = ApiClient.api(context, TokenStore.getServer(context))
            val u = api.listUsers()
            val l = api.listLogins(100)
            if (u.isSuccessful && l.isSuccessful) {
                users = u.body() ?: emptyList()
                logins = l.body() ?: emptyList()
                message = null
            } else {
                message = "Gagal mengambil data (${u.code()}/${l.code()})"
            }
        } catch (e: Exception) {
            message = "Tidak dapat terhubung ke server."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(role) {
        if (role.equals("admin", ignoreCase = true)) load()
    }

    toDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { if (!deleting) toDelete = null },
            title = { Text("Hapus pengguna?") },
            text = {
                Text(
                    "Akun ${target.username} (${target.fullName}) akan dihapus " +
                        "permanen dan langsung tidak bisa dipakai lagi. " +
                        "Tindakan ini tidak bisa dibatalkan."
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !deleting,
                    onClick = {
                        scope.launch {
                            deleting = true
                            try {
                                val api = ApiClient.api(context, TokenStore.getServer(context))
                                val r = api.deleteUser(target.id)
                                message = if (r.isSuccessful) {
                                    "Pengguna ${target.username} dihapus."
                                } else {
                                    serverMessage(r.errorBody()?.string(), "Gagal menghapus (${r.code()})")
                                }
                                toDelete = null
                                load()
                            } catch (e: Exception) {
                                message = "Tidak dapat terhubung ke server."
                                toDelete = null
                            } finally {
                                deleting = false
                            }
                        }
                    }
                ) { Text(if (deleting) "Menghapus..." else "HAPUS") }
            },
            dismissButton = {
                TextButton(enabled = !deleting, onClick = { toDelete = null }) {
                    Text("Batal")
                }
            }
        )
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
            Text("PENGGUNA", style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onBack) { Text("Kembali") }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (!role.equals("admin", ignoreCase = true)) {
            Text(
                "Akses ditolak. Halaman ini hanya untuk admin.",
                color = MaterialTheme.colorScheme.error
            )
            return@Column
        }

        TabRow(selectedTabIndex = tab) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Pengguna (${users.size})") })
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Riwayat login") })
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = { scope.launch { load() } }, enabled = !loading) {
                Text("Refresh")
            }
        }

        message?.let {
            Text(text = it, color = MaterialTheme.colorScheme.primary)
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (loading) {
            CircularProgressIndicator()
        } else if (tab == 0) {
            if (users.isEmpty()) {
                Text("Belum ada pengguna.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(users) { u ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(u.username, style = MaterialTheme.typography.titleMedium)
                                Text(u.fullName)
                                Text("Role: ${u.role}")
                                Text("Login terakhir: ${shortTime(u.lastLoginAt)}")
                                Text("Dibuat: ${shortTime(u.createdAt)}")
                                u.inviteCode?.let { Text("Kode undangan: $it") }
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { toDelete = u },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("HAPUS PENGGUNA") }
                            }
                        }
                    }
                }
            }
        } else {
            if (logins.isEmpty()) {
                Text("Belum ada riwayat login.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(logins) { l ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${l.username} - " + if (l.success) "BERHASIL" else "GAGAL",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (l.success) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.error
                                    }
                                )
                                Text(shortTime(l.createdAt))
                                if (l.ip.isNotBlank()) Text("IP: ${l.ip}")
                            }
                        }
                    }
                }
            }
        }
    }
}
