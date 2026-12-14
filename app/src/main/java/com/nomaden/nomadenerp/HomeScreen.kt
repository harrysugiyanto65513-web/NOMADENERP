package com.nomaden.nomadenerp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

// Kunci menu (dipakai untuk routing) dan label yang ditampilkan
private val menuItems = listOf(
    "STOCK" to "STOCK",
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(96.dp))
        Text(text = "MAIN MENU", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(24.dp))

        menuItems.forEach { (key, label) ->
            Button(
                onClick = { onModuleClick(key) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(label)
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))
        OutlinedButton(
            onClick = {
                scope.launch {
                    // Hapus token agar sesi berakhir, lalu reset koneksi API
                    TokenStore.clearToken(context)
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
fun ModuleScreen(name: String, onBack: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(96.dp))
        Text(text = "Modul $name", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(16.dp))
        Text("Halaman ini akan dikerjakan pada tahap berikutnya.")
        Spacer(modifier = Modifier.height(24.dp))
        Button(onClick = onBack) {
            Text("Kembali")
        }
    }
}