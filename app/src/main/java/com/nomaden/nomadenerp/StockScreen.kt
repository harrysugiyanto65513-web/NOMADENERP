package com.nomaden.nomadenerp

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nomaden.nomadenerp.data.AccountDto
import com.nomaden.nomadenerp.data.AccountRequest
import com.nomaden.nomadenerp.data.ApiClient
import com.nomaden.nomadenerp.data.ApiService
import com.nomaden.nomadenerp.data.TokenStore
import kotlinx.coroutines.launch

private const val NETWORK_ERROR = "Tidak dapat terhubung ke server. Cek alamat dan WiFi."

// VNU = CV + 130 (sama dengan rumus di backend)
private const val VNU_OFFSET = 130.0

private suspend fun apiFor(context: Context): ApiService =
    ApiClient.api(context, TokenStore.getServer(context))

private fun errorText(code: Int): String = when (code) {
    401 -> "Sesi habis. Logout lalu login ulang."
    403 -> "Akses ditolak."
    404 -> "Akun tidak ditemukan."
    409 -> "Data sudah diubah pengguna lain. Muat ulang."
    else -> "Server error ($code)"
}

private fun formatQty(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()

// Rumus TBBC: semua Double VG = 0 -> CV x server; ada yang ON -> CV x server x 2
private fun calcTotalBbc(servers: Double, dbValues: List<Double>, cv: Double): Double {
    val anyOn = dbValues.any { it != 0.0 }
    return cv * (if (anyOn) servers * 2 else servers)
}

// ===================== Daftar server =====================

@Composable
fun ServerGroupScreen(title: String, onGroupClick: (Int) -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    var accounts by remember { mutableStateOf<List<AccountDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var showAdd by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val res = apiFor(context).listAccounts()
            if (res.isSuccessful) accounts = res.body().orEmpty() else error = errorText(res.code())
        } catch (e: Exception) {
            error = NETWORK_ERROR
        }
        loading = false
    }

    val groups = accounts.groupingBy { it.serverCode }.eachCount().toSortedMap()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(96.dp))
        Text(text = title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        Spacer(modifier = Modifier.height(24.dp))

        if (loading) Text("Memuat data...")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (!loading && error == null && groups.isEmpty()) {
            Text("Belum ada akun.")
            Spacer(modifier = Modifier.height(12.dp))
        }

        groups.forEach { (code, count) ->
            Button(onClick = { onGroupClick(code) }, modifier = Modifier.fillMaxWidth()) {
                Text("$code Server  ·  $count akun")
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Tambah Akun")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onBack) {
            Text("Kembali")
        }
    }

    if (showAdd) {
        AccountFormDialog(
            initial = null,
            defaultServer = 0,
            onDismiss = { showAdd = false },
            onChanged = {
                showAdd = false
                reload++
            }
        )
    }
}

// ===================== Daftar akun per server =====================

@Composable
fun StockScreen(title: String, serverCode: Int, onBack: () -> Unit) {
    val context = LocalContext.current
    var rows by remember { mutableStateOf<List<AccountDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableStateOf(0) }
    var editing by remember { mutableStateOf<AccountDto?>(null) }
    var showAdd by remember { mutableStateOf(false) }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            val res = apiFor(context).listAccounts(serverCode)
            if (res.isSuccessful) rows = res.body().orEmpty() else error = errorText(res.code())
        } catch (e: Exception) {
            error = NETWORK_ERROR
        }
        loading = false
    }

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
            text = "$title\n$serverCode Server",
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (loading) Text("Memuat data...")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

        if (!loading && error == null && rows.isEmpty()) {
            Text("Belum ada akun untuk server ini.")
            Spacer(modifier = Modifier.height(12.dp))
        }

        rows.forEach { row ->
            AccountCard(row = row, onClick = { editing = row })
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(4.dp))
        OutlinedButton(onClick = { showAdd = true }, modifier = Modifier.fillMaxWidth()) {
            Text("+ Tambah Akun")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = onBack) {
            Text("Kembali")
        }
    }

    editing?.let { row ->
        AccountFormDialog(
            initial = row,
            defaultServer = serverCode,
            onDismiss = { editing = null },
            onChanged = {
                editing = null
                reload++
            }
        )
    }

    if (showAdd) {
        AccountFormDialog(
            initial = null,
            defaultServer = serverCode,
            onDismiss = { showAdd = false },
            onChanged = {
                showAdd = false
                reload++
            }
        )
    }
}

// ===================== Kartu satu akun =====================

@Composable
private fun AccountCard(row: AccountDto, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = row.account,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Text(
            text = "${row.serverCode} Server",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Double VG",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            row.dbValues.forEach { value ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatQty(value),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            InfoCell("QS", formatQty(row.qs.toDouble()), Modifier.weight(1f))
            InfoCell("CV", formatQty(row.currentVg), Modifier.weight(1f))
            InfoCell("TBBC", formatQty(row.tbbc), Modifier.weight(1f))
            InfoCell("VNU", formatQty(row.vgNextUpdate), Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(12.dp))

        CopyBox(label = "DEV ID", value = row.devId)
        Spacer(modifier = Modifier.height(6.dp))
        CopyBox(label = "EMAIL", value = row.email)
        Spacer(modifier = Modifier.height(6.dp))
        CopyBox(label = "KETERANGAN", value = row.keterangan)
    }
}

@Composable
private fun InfoCell(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun CopyBox(label: String, value: String) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current
    val hasValue = value.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = if (hasValue) value else "Belum diisi",
            style = MaterialTheme.typography.bodySmall,
            textAlign = TextAlign.Center
        )
        TextButton(
            enabled = hasValue,
            onClick = {
                clipboard.setText(AnnotatedString(value))
                Toast.makeText(context, "$label tersalin", Toast.LENGTH_SHORT).show()
            }
        ) {
            Text("📋 Salin")
        }
    }
}

// ===================== Form tambah / edit (langsung ke server) =====================

@Composable
private fun AccountFormDialog(
    initial: AccountDto?,
    defaultServer: Int,
    onDismiss: () -> Unit,
    onChanged: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var account by remember { mutableStateOf(initial?.account ?: "") }
    var serverText by remember {
        mutableStateOf(
            when {
                initial != null -> initial.serverCode.toString()
                defaultServer > 0 -> defaultServer.toString()
                else -> ""
            }
        )
    }
    val dbInputs = remember {
        mutableStateListOf<String>().apply {
            addAll(initial?.dbValues?.map { formatQty(it) } ?: listOf("0", "0", "0", "0"))
        }
    }
    var cv by remember { mutableStateOf(initial?.let { formatQty(it.currentVg) } ?: "0") }
    var devId by remember { mutableStateOf(initial?.devId ?: "") }
    var email by remember { mutableStateOf(initial?.email ?: "") }
    var keterangan by remember { mutableStateOf(initial?.keterangan ?: "") }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val serverNum = serverText.toIntOrNull() ?: 0
    val dbNums = dbInputs.map { it.toDoubleOrNull() ?: 0.0 }
    val cvNum = cv.toDoubleOrNull() ?: 0.0
    val preview = calcTotalBbc(serverNum.toDouble(), dbNums, cvNum)
    val vnuCalc = cvNum + VNU_OFFSET
    val canSave = !saving && account.isNotBlank() && serverNum > 0

    AlertDialog(
        onDismissRequest = { if (!saving) onDismiss() },
        title = { Text(if (initial == null) "Tambah Akun" else "Edit Akun") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                FormField("NICK", account, numeric = false) { account = it }
                FormField("JUMLAH SERVER", serverText) { serverText = it }
                dbInputs.forEachIndexed { i, value ->
                    FormField("Double VG ${i + 1}", value) { dbInputs[i] = it }
                }
                FormField("CV (Current VG)", cv) { cv = it }
                FormField("DEV ID", devId, numeric = false) { devId = it }
                FormField("EMAIL", email, numeric = false) { email = it }
                FormField("KETERANGAN", keterangan, numeric = false) { keterangan = it }

                Text(
                    text = "TBBC otomatis: ${formatQty(preview)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = "VNU otomatis (CV + 130): ${formatQty(vnuCalc)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                error?.let {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(it, color = MaterialTheme.colorScheme.error)
                }

                if (initial != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        enabled = !saving,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            scope.launch {
                                saving = true
                                error = null
                                try {
                                    val res = apiFor(context).deleteAccount(initial.id)
                                    if (res.isSuccessful) onChanged() else error = errorText(res.code())
                                } catch (e: Exception) {
                                    error = NETWORK_ERROR
                                }
                                saving = false
                            }
                        }
                    ) {
                        Text("Hapus Akun", color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canSave,
                onClick = {
                    val req = AccountRequest(
                        account = account.trim(),
                        serverCode = serverNum,
                        dbValues = dbNums,
                        currentVg = cvNum,
                        vgNextUpdate = vnuCalc,
                        devId = devId.trim(),
                        email = email.trim(),
                        keterangan = keterangan.trim(),
                        version = initial?.version
                    )
                    scope.launch {
                        saving = true
                        error = null
                        try {
                            val api = apiFor(context)
                            val res = if (initial == null) {
                                api.createAccount(req)
                            } else {
                                api.updateAccount(initial.id, req)
                            }
                            if (res.isSuccessful) onChanged() else error = errorText(res.code())
                        } catch (e: Exception) {
                            error = NETWORK_ERROR
                        }
                        saving = false
                    }
                }
            ) {
                Text(if (saving) "Menyimpan..." else "Simpan")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !saving) {
                Text("Batal")
            }
        }
    )
}

@Composable
private fun FormField(
    label: String,
    value: String,
    numeric: Boolean = true,
    onChange: (String) -> Unit
) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = if (numeric) {
            KeyboardOptions(keyboardType = KeyboardType.Number)
        } else {
            KeyboardOptions.Default
        },
        modifier = Modifier.fillMaxWidth()
    )
    Spacer(modifier = Modifier.height(8.dp))
}