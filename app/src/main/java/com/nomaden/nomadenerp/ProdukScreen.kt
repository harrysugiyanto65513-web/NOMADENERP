package com.nomaden.nomadenerp

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.ApiService
import com.nomaden.nomadenerp.data.ProductDto
import com.nomaden.nomadenerp.data.ProductRequest
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

private suspend fun apiFor(context: Context): ApiService =
    ApiClient.api(context, TokenStore.getServer(context))

private fun rupiah(v: Int): String =
    "Rp " + v.toString().reversed().chunked(3).joinToString(".").reversed()

@Composable
fun ProdukScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var products by remember { mutableStateOf<List<ProductDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<ProductDto?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val res = apiFor(context).listProducts()
            if (res.isSuccessful) products = res.body().orEmpty()
            else error = "Gagal memuat produk (${res.code()})"
        } catch (e: Exception) {
            error = "Tidak dapat terhubung ke server. Cek alamat dan WiFi."
        }
        loading = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("List Produk", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Tekan produk untuk mengubah harga.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        if (loading) Text("Memuat data...")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        products.forEach { p ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surface)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { editing = p }
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(p.name, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Kode ${p.code}" + if (!p.isActive) " · nonaktif" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(rupiah(p.price), fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Tambah Produk")
        }
        Spacer(modifier = Modifier.height(12.dp))
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Kembali")
        }
    }

    editing?.let { p ->
        ProductFormDialog(
            initial = p,
            onDismiss = { editing = null },
            onChanged = { editing = null; reload++ }
        )
    }
    if (showAdd) {
        ProductFormDialog(
            initial = null,
            onDismiss = { showAdd = false },
            onChanged = { showAdd = false; reload++ }
        )
    }
}

@Composable
private fun ProductFormDialog(
    initial: ProductDto?,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var code by remember { mutableStateOf(initial?.code ?: "") }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var bbc by remember { mutableStateOf(initial?.bbcQty?.toString() ?: "") }
    var price by remember { mutableStateOf(initial?.price?.toString() ?: "") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val bbcNum = bbc.toIntOrNull() ?: 0
    val priceNum = price.toIntOrNull()
    val canSave = !saving && code.isNotBlank() && bbcNum > 0 && priceNum != null

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "Tambah Produk" else "Edit Produk") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = code, onValueChange = { code = it },
                    label = { Text("Kode (contoh: 1K)") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("Nama produk") }, singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = bbc, onValueChange = { bbc = it },
                    label = { Text("Jumlah BBC") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = price, onValueChange = { price = it },
                    label = { Text("Harga (Rp)") }, singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val req = ProductRequest(
                        code = code.trim(),
                        name = name.trim().ifBlank { "$bbcNum BBC" },
                        bbcQty = bbcNum,
                        price = priceNum ?: 0,
                        isActive = initial?.isActive ?: true
                    )
                    scope.launch {
                        saving = true
                        error = null
                        try {
                            val api = apiFor(context)
                            val res = if (initial == null) api.createProduct(req)
                            else api.updateProduct(initial.id, req)
                            if (res.isSuccessful) onChanged()
                            else error = "Gagal menyimpan (${res.code()})"
                        } catch (e: Exception) {
                            error = "Tidak dapat terhubung ke server."
                        }
                        saving = false
                    }
                }
            ) {
                Text(if (saving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) { Text("Batal") }
        }
    )
}