package com.nomaden.nomadenerp

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.AccountDto
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.TokenStore

// Format angka dengan pemisah ribuan titik, misalnya 10000 -> 10.000
private fun fmtNum(v: Double): String {
    if (v % 1.0 != 0.0) return v.toString()
    val neg = v < 0
    val whole = kotlin.math.abs(v).toLong()
    val grouped = whole.toString().reversed().chunked(3).joinToString(".").reversed()
    return if (neg) "-$grouped" else grouped
}

@Composable
fun TotalBbcScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var accounts by remember { mutableStateOf<List<AccountDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val api = ApiClient.api(context, TokenStore.getServer(context))
            val res = api.listAccounts()
            if (res.isSuccessful) {
                accounts = res.body().orEmpty()
            } else {
                error = "Gagal memuat data (${res.code()})"
            }
        } catch (e: Exception) {
            error = "Tidak dapat terhubung ke server. Cek alamat dan WiFi."
        }
        loading = false
    }

    val grandTotal = accounts.sumOf { it.tbbc }
    val groups = accounts.groupBy { it.serverCode }.toSortedMap()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(96.dp))

        Text(
            text = "TOTAL BBC",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (loading) Text("Memuat data...")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (!loading && error == null) {
            // Total seluruh akun
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Total seluruh BBC",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = fmtNum(grandTotal),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${accounts.size} akun",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))

            if (groups.isEmpty()) {
                Text("Belum ada akun.")
            }

            // Per server: subtotal dan rincian per akun
            groups.forEach { (code, rows) ->
                val subTotal = rows.sumOf { it.tbbc }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "$code Server",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = fmtNum(subTotal),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        rows.forEach { r ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = r.account,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = fmtNum(r.tbbc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = { reload++ }, modifier = Modifier.fillMaxWidth()) {
            Text("Muat ulang")
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onBack) {
            Text("Kembali")
        }
    }
}