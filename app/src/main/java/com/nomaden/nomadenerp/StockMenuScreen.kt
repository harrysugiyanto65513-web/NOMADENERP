package com.nomaden.nomadenerp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun StockMenuScreen(
    onOptionClick: (String) -> Unit,
    onTotalClick: () -> Unit,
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
        Text(text = "STOCK", style = MaterialTheme.typography.headlineSmall)
        Spacer(modifier = Modifier.height(24.dp))

        Button(onClick = { onOptionClick("on") }, modifier = Modifier.fillMaxWidth()) {
            Text("STOCK BBC DB ON")
        }
        Spacer(modifier = Modifier.height(12.dp))

        Button(onClick = { onOptionClick("off") }, modifier = Modifier.fillMaxWidth()) {
            Text("STOCK BBC DB OFF")
        }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedButton(onClick = onTotalClick, modifier = Modifier.fillMaxWidth()) {
            Text("TOTAL BBC")
        }
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedButton(onClick = onBack) {
            Text("Kembali")
        }
    }
}