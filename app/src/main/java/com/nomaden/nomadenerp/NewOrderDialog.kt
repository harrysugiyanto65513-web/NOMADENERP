package com.nomaden.nomadenerp

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.ApiService
import com.nomaden.nomadenerp.data.OrderCreateRequest
import com.nomaden.nomadenerp.data.OrderLineRequest
import com.nomaden.nomadenerp.data.ParseRequest
import com.nomaden.nomadenerp.data.ParseResponse
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

private suspend fun apiForDialog(context: Context): ApiService =
    ApiClient.api(context, TokenStore.getServer(context))

// Ambil pesan error dari body JSON backend, atau pakai pesan default
private fun parseErrorMessage(code: Int, body: String?): String {
    if (code == 503) return "Layanan AI sedang sibuk. Coba lagi beberapa saat lagi."
    val msg = Regex("\"message\"\\s*:\\s*\"([^\"]+)\"").find(body.orEmpty())?.groupValues?.get(1)
    return msg ?: "Gagal memproses (kode $code)"
}

@Composable
fun NewOrderDialog(
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var text by remember { mutableStateOf("") }
    var parsing by remember { mutableStateOf(false) }
    var parsed by remember { mutableStateOf<ParseResponse?>(null) }

    var customer by remember { mutableStateOf("") }
    var gameId by remember { mutableStateOf("") }
    var payment by remember { mutableStateOf("") }
    var itemIds by remember { mutableStateOf<List<Int>>(emptyList()) }
    val qtys = remember { mutableStateListOf<String>() }
    var productNames by remember { mutableStateOf<Map<Int, String>>(emptyMap()) }

    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    // Ambil nama produk untuk ditampilkan di kolom item
    LaunchedEffect(Unit) {
        try {
            val res = apiForDialog(context).listProducts()
            if (res.isSuccessful) {
                productNames = res.body().orEmpty().associate { it.id to it.name }
            }
        } catch (e: Exception) {
            // Kalau gagal, nama produk tampil sebagai "Produk #id"
        }
    }

    fun runParse() {
        scope.launch {
            parsing = true
            error = null
            try {
                val res = apiForDialog(context).parseOrder(ParseRequest(text.trim()))
                if (res.isSuccessful) {
                    val body = res.body()
                    if (body == null) {
                        error = "Respons kosong dari server"
                    } else {
                        parsed = body
                        customer = body.customerName
                        gameId = body.gameId.orEmpty()
                        payment = body.paymentMethod
                        itemIds = body.items.map { it.productId }
                        qtys.clear()
                        qtys.addAll(body.items.map { it.qty.toString() })
                    }
                } else {
                    error = parseErrorMessage(res.code(), res.errorBody()?.string())
                }
            } catch (e: Exception) {
                error = "Tidak dapat terhubung ke server. Cek alamat dan WiFi."
            }
            parsing = false
        }
    }

    fun save() {
        if (customer.isBlank()) {
            error = "Nama pelanggan (NICK) wajib diisi"
            return
        }
        val lines = itemIds.mapIndexedNotNull { i, id ->
            val q = qtys.getOrNull(i)?.toIntOrNull() ?: 0
            if (q > 0) OrderLineRequest(id, q) else null
        }
        if (lines.isEmpty()) {
            error = "Minimal satu item dengan qty lebih dari 0"
            return
        }
        scope.launch {
            saving = true
            error = null
            try {
                val res = apiForDialog(context).createOrder(
                    OrderCreateRequest(
                        customerName = customer.trim(),
                        city = "",
                        paymentMethod = payment.trim(),
                        items = lines,
                        gameId = gameId.trim()
                    )
                )
                if (res.isSuccessful) {
                    onSaved()
                } else {
                    error = parseErrorMessage(res.code(), res.errorBody()?.string())
                }
            } catch (e: Exception) {
                error = "Tidak dapat terhubung ke server."
            }
            saving = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!saving && !parsing) onDismiss() },
        title = { Text("Orderan dari WA") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (parsed == null) {
                    Text(
                        "Tempel isi chat WhatsApp di bawah, lalu tekan Cek.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = text,
                        onValueChange = { text = it },
                        label = { Text("Pesan WA") },
                        minLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text("Cek data di bawah sebelum menyimpan.", style = MaterialTheme.typography.bodySmall)
                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedTextField(
                        value = customer,
                        onValueChange = { customer = it },
                        label = { Text("NICK") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = gameId,
                        onValueChange = { gameId = it },
                        label = { Text("ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = payment,
                        onValueChange = { payment = it },
                        label = { Text("Pembayaran") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Text("Item (qty 0 = dihapus)", style = MaterialTheme.typography.labelMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    itemIds.forEachIndexed { i, id ->
                        OutlinedTextField(
                            value = qtys[i],
                            onValueChange = { qtys[i] = it },
                            label = { Text(productNames[id] ?: "Produk #$id") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                    }

                    parsed?.warnings?.forEach { w ->
                        Text(w, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }

                error?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (parsed == null) {
                TextButton(
                    enabled = !parsing && text.isNotBlank(),
                    onClick = { runParse() }
                ) {
                    Text(if (parsing) "Mengecek..." else "Cek")
                }
            } else {
                TextButton(
                    enabled = !saving,
                    onClick = { save() }
                ) {
                    Text(if (saving) "Menyimpan..." else "Simpan")
                }
            }
        },
        dismissButton = {
            if (parsed == null) {
                TextButton(enabled = !parsing, onClick = onDismiss) { Text("Batal") }
            } else {
                TextButton(enabled = !saving, onClick = {
                    parsed = null
                    error = null
                }) { Text("Ubah pesan") }
            }
        }
    )
}