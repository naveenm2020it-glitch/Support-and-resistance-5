package com.niftyseller.footprint

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.niftyseller.footprint.importer.ImportResult
import com.niftyseller.footprint.importer.ZipImporter
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ImportScreen()
                }
            }
        }
    }
}

@Composable
fun ImportScreen() {
    val context = LocalContext.current
    var result by remember { mutableStateOf<ImportResult?>(null) }
    var busy by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            busy = true
            try {
                val temporaryFile = File(context.cacheDir, "stage1-import.zip")
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Unable to open the selected document")
                input.use { source ->
                    temporaryFile.outputStream().use { destination ->
                        source.copyTo(destination)
                    }
                }
                result = ZipImporter.importZip(temporaryFile)
            } catch (exception: Exception) {
                result = ImportResult(
                    ok = false,
                    message = "Import failed: ${exception.message ?: "unknown error"}"
                )
            } finally {
                busy = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Top
    ) {
        Text(
            text = "NIFTY Seller Footprint — Stage 1",
            style = MaterialTheme.typography.headlineSmall
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "Import a validated daily ZIP published by the GitHub Actions downloader.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) },
            enabled = !busy
        ) {
            Text(if (busy) "Importing…" else "Import ZIP")
        }
        Spacer(Modifier.height(16.dp))

        result?.let { imported ->
            Text(
                text = imported.message,
                style = MaterialTheme.typography.titleMedium
            )
            imported.validationSummary?.let { summary ->
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "validation_summary.json present (ok=${summary.contains("\"ok\": true")})",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Spacer(Modifier.height(8.dp))
            LazyColumn {
                items(imported.entries) { entry ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "size=${entry.size}B sha256=${entry.sha256.take(12)}…",
                                style = MaterialTheme.typography.bodySmall
                            )
                            entry.rows?.let { rowCount ->
                                Text("rows=$rowCount", style = MaterialTheme.typography.bodySmall)
                            }
                            entry.headerPreview?.let { header ->
                                Text("header: $header", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
