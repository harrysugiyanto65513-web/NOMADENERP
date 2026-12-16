package com.nomaden.nomadenerp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

// Menu utama untuk user (key untuk navigasi to label yang tampil)
private val userMenuItems = listOf(
    "STOCK" to "STOCK BBC",
    "STOCK_ACC" to "STOCK ACC",
    "ORDER" to "ORDER",
    "SALES" to "REKAP SALES",
    "PRODUCTION" to "PRODUCTION",
    "FORECAST" to "FORECAST",
    "LIST PRODUK" to "LIST PRODUK"
)

@Composable
fun HomeScreen(
    onModuleClick: (String) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Membaca role pengguna dari penyimpanan lokal
    val userRole by produceState<String?>(
        initialValue = null
    ) {
        value = TokenStore.getRole(context)
    }

    val isAdmin = userRole.equals("admin", ignoreCase = true)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(96.dp))

        Text(
            text = "MAIN MENU",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(24.dp))

        when {
            // Role belum terbaca: tampilkan loading, jangan tampilkan menu apa pun
            userRole == null -> {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(12.dp))
            }

            // Admin: hanya mengelola undangan, pengguna, dan riwayat login
            isAdmin -> {
                Button(
                    onClick = { onModuleClick("INVITATION MANAGEMENT") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("INVITATION MANAGEMENT")
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = { onModuleClick("USER MANAGEMENT") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("PENGGUNA & RIWAYAT LOGIN")
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            // User: semua menu kerja
            else -> {
                userMenuItems.forEach { (key, label) ->
                    Button(
                        onClick = { onModuleClick(key) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(label)
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(
            onClick = {
                scope.launch {
                    // Hapus token dan role saat logout
                    TokenStore.clearSession(context)

                    // Reset koneksi API
                    ApiClient.reset()

                    onLogout()
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("LOGOUT")
        }
    }
}

@Composable
fun ModuleScreen(
    name: String,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(96.dp))

        Text(
            text = "Modul $name",
            style = MaterialTheme.typography.headlineSmall
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text("Halaman ini akan dikerjakan pada tahap berikutnya.")

        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = onBack) {
            Text("Kembali")
        }
    }
}