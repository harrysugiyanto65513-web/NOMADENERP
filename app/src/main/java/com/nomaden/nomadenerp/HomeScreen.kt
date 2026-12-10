package com.nomaden.nomadenerp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun HomeScreen(onModuleClick: (String) -> Unit) {
    val modules = listOf("STOCK", "ORDER", "SALES", "PRODUCTION", "FORECAST")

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

        modules.forEach { module ->
            Button(
                onClick = { onModuleClick(module) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(module)
            }
            Spacer(modifier = Modifier.height(12.dp))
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