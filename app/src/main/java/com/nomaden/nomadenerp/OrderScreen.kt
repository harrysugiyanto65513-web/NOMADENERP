package com.nomaden.nomadenerp

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.ApiService
import com.nomaden.nomadenerp.data.OrderDto
import com.nomaden.nomadenerp.data.OrderLineRequest
import com.nomaden.nomadenerp.data.OrderUpdateRequest
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

// Status yang dipakai di aplikasi (Dikirim sudah tidak dipakai)
private val statusList = listOf("Baru", "Diproses", "Selesai", "Dibatalkan")
private val filterTabs = listOf("Semua") + statusList

private suspend fun apiFor(context: Context): ApiService =
    ApiClient.api(context, TokenStore.getServer(context))

private fun rupiah(v: Int): String =
    "Rp " + v.toString().reversed().chunked(3).joinToString(".").reversed()

// Angka dengan titik ribuan, tanpa "Rp", contoh 20000 -> 20.000
private fun dotted(v: Int): String =
    v.toString().reversed().chunked(3).joinToString(".").reversed()

private fun statusColors(status: String): Pair<Color, Color> = when (status) {
    "Baru" -> Color(0xFFE8EAF6) to Color(0xFF3949AB)
    "Diproses" -> Color(0xFFFFF3E0) to Color(0xFF8D6E00)
    "Selesai" -> Color(0xFFE8F5E9) to Color(0xFF2E7D32)
    else -> Color(0xFFEEEEEE) to Color(0xFF616161)
}

// Format pesan yang disalin untuk pelanggan. Rata kiri, tanpa indentasi.
private fun formatForm(order: OrderDto): String {
    val totalBbc = order.items.sumOf { (it.product?.bbcQty ?: 0) * it.qty }
    return listOf(
        "KODE ORDERAN : ${order.orderNo.removePrefix("#")}",
        "ID : ${order.gameId.orEmpty()}",
        "NICKNAME : ${order.customerName}",
        "JUMLAH PEMBELIAN : ${dotted(totalBbc)}",
        "METODE PEMBAYARAN : ${order.paymentMethod}"
    ).joinToString("\n")
}

// Ubah status saja, tanpa membuka dialog. Mengirim ulang data orderan yang sama.
// Mengembalikan null jika berhasil, atau pesan error jika gagal.
private suspend fun quickStatus(context: Context, order: OrderDto, status: String): String? {
    val lines = order.items.filter { it.qty > 0 }.map { OrderLineRequest(it.productId, it.qty) }
    if (lines.isEmpty()) return "Orderan tidak punya item"
    return try {
        val res = apiFor(context).updateOrder(
            order.id,
            OrderUpdateRequest(
                customerName = order.customerName,
                city = order.city,
                paymentMethod = order.paymentMethod,
                status = status,
                items = lines,
                gameId = order.gameId.orEmpty()
            )
        )
        if (res.isSuccessful) null else "Gagal mengubah status (${res.code()})"
    } catch (e: Exception) {
        "Tidak dapat terhubung ke server."
    }
}

@Composable
fun OrderScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var orders by remember { mutableStateOf<List<OrderDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var selectedTab by remember { mutableStateOf("Semua") }
    var editing by remember { mutableStateOf<OrderDto?>(null) }
    var showNew by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val res = apiFor(context).listOrders()
            if (res.isSuccessful) orders = res.body().orEmpty()
            else error = "Gagal memuat (${res.code()})"
        } catch (e: Exception) {
            error = "Tidak dapat terhubung ke server. Cek alamat dan WiFi."
        }
        loading = false
    }

    val shown = if (selectedTab == "Semua") orders else orders.filter { it.status == selectedTab }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text("Orderan", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Tekan orderan untuk mengubah status atau isinya.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Button(
            onClick = { showNew = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ Orderan dari WA")
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("Orderan baru", orders.count { it.status == "Baru" }, "Perlu dikonfirmasi", Color(0xFF3949AB), Modifier.weight(1f))
            SummaryCard("Diproses", orders.count { it.status == "Diproses" }, "Sedang diproses", Color(0xFF8D6E00), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SummaryCard("Selesai", orders.count { it.status == "Selesai" }, "Sudah diterima", Color(0xFF2E7D32), Modifier.weight(1f))
            SummaryCard("Dibatalkan", orders.count { it.status == "Dibatalkan" }, "Tidak diproses", Color(0xFF616161), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterTabs.forEach { tab ->
                FilterChip(
                    selected = selectedTab == tab,
                    onClick = { selectedTab = tab },
                    label = { Text(tab) }
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        if (loading) Text("Memuat data...")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (!loading && error == null && shown.isEmpty()) Text("Belum ada orderan.")

        shown.forEach { order ->
            OrderCard(
                order = order,
                onClick = { editing = order },
                onChanged = { reload++ }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Kembali")
        }
    }

    editing?.let { order ->
        OrderEditDialog(
            order = order,
            onDismiss = { editing = null },
            onChanged = {
                editing = null
                reload++
            }
        )
    }

    if (showNew) {
        NewOrderDialog(
            onDismiss = { showNew = false },
            onSaved = {
                showNew = false
                reload++
            }
        )
    }
}

@Composable
private fun SummaryCard(
    title: String,
    value: Int,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value.toString(), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(subtitle, style = MaterialTheme.typography.labelSmall, color = accent)
    }
}

// Teks kecil yang bisa diklik untuk menyalin. Tingginya mengikuti teks.
@Composable
private fun CopyLink(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 2.dp)
    )
}

@Composable
private fun OrderCard(order: OrderDto, onClick: () -> Unit, onChanged: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val (badgeBg, badgeFg) = statusColors(order.status)
    val totalBbc = order.items.sumOf { (it.product?.bbcQty ?: 0) * it.qty }

    var busy by remember { mutableStateOf(false) }
    var cardError by remember { mutableStateOf<String?>(null) }

    fun copy(text: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(context, "Tersalin", Toast.LENGTH_SHORT).show()
    }

    fun changeStatus(status: String) {
        scope.launch {
            busy = true
            cardError = quickStatus(context, order, status)
            busy = false
            if (cardError == null) onChanged()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                order.orderNo,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF0B7A5E),
                modifier = Modifier.weight(1f)
            )
            Text(
                order.status,
                style = MaterialTheme.typography.labelSmall,
                color = badgeFg,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "ID : ${order.gameId.orEmpty().ifBlank { "-" }}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            CopyLink("Salin ID") { copy(order.gameId.orEmpty()) }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "NICKNAME : ${order.customerName}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            CopyLink("Salin NICK") { copy(order.customerName) }
        }

        Text(
            "METODE PEMBAYARAN : ${order.paymentMethod}",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            "JUMLAH BBC : ${dotted(totalBbc)}",
            style = MaterialTheme.typography.bodySmall
        )
        Text(
            rupiah(order.total),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedButton(
            onClick = { copy(formatForm(order)) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Salin format pesan")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(
                onClick = { changeStatus("Selesai") },
                enabled = !busy && order.status != "Selesai",
                modifier = Modifier.weight(1f)
            ) {
                Text("Tandai selesai", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
            OutlinedButton(
                onClick = { changeStatus("Diproses") },
                enabled = !busy && order.status != "Diproses",
                modifier = Modifier.weight(1f)
            ) {
                Text("Dalam proses", style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }

        cardError?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun OrderEditDialog(
    order: OrderDto,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var status by remember { mutableStateOf(order.status) }
    var customer by remember { mutableStateOf(order.customerName) }
    var gameId by remember { mutableStateOf(order.gameId.orEmpty()) }
    var payment by remember { mutableStateOf(order.paymentMethod) }
    val qtys = remember {
        mutableStateListOf<String>().apply { addAll(order.items.map { it.qty.toString() }) }
    }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text("Edit ${order.orderNo}") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                Text("Status", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusList.forEach { s ->
                        FilterChip(selected = status == s, onClick = { status = s }, label = { Text(s) })
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = customer, onValueChange = { customer = it },
                    label = { Text("NICK") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = gameId, onValueChange = { gameId = it },
                    label = { Text("ID") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = payment, onValueChange = { payment = it },
                    label = { Text("Pembayaran") }, singleLine = true, modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(12.dp))

                Text("Item (qty 0 = dihapus)", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(6.dp))
                order.items.forEachIndexed { i, line ->
                    OutlinedTextField(
                        value = qtys[i],
                        onValueChange = { qtys[i] = it },
                        label = { Text(line.product?.name ?: "Produk #${line.productId}") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

                error?.let {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }

                Spacer(modifier = Modifier.height(12.dp))
                TextButton(
                    onClick = { confirmDelete = true },
                    enabled = !saving,
                    colors = ButtonDefaults.textButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Text("Hapus orderan")
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !saving && customer.isNotBlank(),
                onClick = {
                    val lines = order.items.mapIndexedNotNull { i, line ->
                        val q = qtys[i].toIntOrNull() ?: 0
                        if (q > 0) OrderLineRequest(line.productId, q) else null
                    }
                    if (lines.isEmpty()) {
                        error = "Minimal satu item dengan qty lebih dari 0"
                        return@TextButton
                    }
                    scope.launch {
                        saving = true
                        error = null
                        try {
                            val res = apiFor(context).updateOrder(
                                order.id,
                                OrderUpdateRequest(
                                    customerName = customer.trim(),
                                    city = order.city,
                                    paymentMethod = payment.trim(),
                                    status = status,
                                    items = lines,
                                    gameId = gameId.trim()
                                )
                            )
                            if (res.isSuccessful) onChanged() else error = "Gagal menyimpan (${res.code()})"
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

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus ${order.orderNo}?") },
            text = { Text("Orderan ini akan dihapus permanen dan tidak bisa dikembalikan.") },
            confirmButton = {
                TextButton(
                    enabled = !saving,
                    onClick = {
                        confirmDelete = false
                        scope.launch {
                            saving = true
                            error = null
                            try {
                                val res = apiFor(context).deleteOrder(order.id)
                                if (res.isSuccessful) onChanged()
                                else error = "Gagal menghapus (${res.code()})"
                            } catch (e: Exception) {
                                error = "Tidak dapat terhubung ke server."
                            }
                            saving = false
                        }
                    }
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Batal") }
            }
        )
    }
}