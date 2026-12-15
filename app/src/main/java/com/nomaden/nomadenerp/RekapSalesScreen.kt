package com.nomaden.nomadenerp

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.ApiService
import com.nomaden.nomadenerp.data.SalesBucketDto
import com.nomaden.nomadenerp.data.SalesOrderDto
import com.nomaden.nomadenerp.data.SalesSummaryDto
import com.nomaden.nomadenerp.data.TokenStore
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private suspend fun apiFor(context: Context): ApiService =
    ApiClient.api(context, TokenStore.getServer(context))

private fun rupiah(v: Int): String =
    "Rp " + v.toString().reversed().chunked(3).joinToString(".").reversed()

private fun dotted(v: Int): String =
    v.toString().reversed().chunked(3).joinToString(".").reversed()

// Ubah waktu UTC dari server (ISO) menjadi "dd/MM HH:mm" dalam WIB
private fun formatWib(iso: String): String {
    return try {
        val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val date = parser.parse(iso.substring(0, 19)) ?: return iso
        SimpleDateFormat("dd/MM HH:mm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("Asia/Jakarta")
        }.format(date)
    } catch (e: Exception) {
        iso
    }
}

// Rentang tanggal default per periode, dihitung mundur dari hari ini
private fun rangeFor(period: String): Pair<String, String> {
    val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val to = fmt.format(cal.time)
    val days = when (period) {
        "day" -> 30
        "week" -> 84
        else -> 365
    }
    cal.add(Calendar.DAY_OF_YEAR, -(days - 1))
    return fmt.format(cal.time) to to
}

private val periodTabs = listOf("day" to "Per Hari", "week" to "Per Minggu", "month" to "Per Bulan")

@Composable
fun RekapSalesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var period by remember { mutableStateOf("day") }
    var summary by remember { mutableStateOf<SalesSummaryDto?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    // Periode yang sedang dibuka (berdasarkan label)
    var expanded by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(period, reload) {
        loading = true
        error = null
        val (from, to) = rangeFor(period)
        try {
            val res = apiFor(context).salesSummary(period, from, to)
            if (res.isSuccessful) summary = res.body()
            else error = "Gagal memuat (${res.code()})"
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
        Text("Rekap Sales", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
            "Hanya orderan berstatus Selesai yang dihitung. Ketuk periode untuk melihat orderannya.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            periodTabs.forEach { (key, label) ->
                FilterChip(
                    selected = period == key,
                    onClick = {
                        period = key
                        expanded = emptySet()
                    },
                    label = { Text(label) }
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        val totals = summary?.totals
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TotalCard("Orderan", (totals?.orders ?: 0).toString(), Modifier.weight(1f))
            TotalCard("Total BBC", dotted(totals?.bbc ?: 0), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(10.dp))
        TotalCard("Total penjualan", rupiah(totals?.revenue ?: 0), Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(16.dp))

        if (loading) Text("Memuat data...")
        error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = { reload++ }) { Text("Coba lagi") }
        }
        if (!loading && error == null && summary?.buckets.isNullOrEmpty()) {
            Text("Belum ada orderan selesai pada periode ini.")
        }

        summary?.buckets?.forEach { b ->
            BucketCard(
                bucket = b,
                isOpen = b.label in expanded,
                onToggle = {
                    expanded = if (b.label in expanded) expanded - b.label else expanded + b.label
                }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(8.dp))
        OutlinedButton(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Kembali")
        }
    }
}

@Composable
private fun BucketCard(bucket: SalesBucketDto, isOpen: Boolean, onToggle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable { onToggle() }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                bucket.label,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                "${bucket.orders} orderan",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "BBC : ${dotted(bucket.bbc)}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                rupiah(bucket.revenue),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End
            )
        }
        Text(
            if (isOpen) "Tutup detail ▲" else "Lihat detail orderan ▼",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary
        )

        if (isOpen) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            bucket.items.forEach { o -> OrderDetailRow(o) }
        }
    }
}

@Composable
private fun OrderDetailRow(o: SalesOrderDto) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                o.orderNo,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Text(
                formatWib(o.completedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text("NICK : ${o.customerName}", style = MaterialTheme.typography.bodySmall)
        Text("ID : ${o.gameId.ifBlank { "-" }}", style = MaterialTheme.typography.bodySmall)
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "BBC ${dotted(o.bbc)} • ${o.paymentMethod}",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.weight(1f)
            )
            Text(
                rupiah(o.total),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun TotalCard(title: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
    }
}