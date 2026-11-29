package com.niftyseller.footprint

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.niftyseller.footprint.config.AppConfig
import com.niftyseller.footprint.filter.FootprintFilter
import com.niftyseller.footprint.importer.ImportResult
import com.niftyseller.footprint.importer.ZipImporter
import com.niftyseller.footprint.model.DownloadState
import com.niftyseller.footprint.model.SessionFootprint
import com.niftyseller.footprint.orchestrator.DownloadOrchestrator
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { RootScreen() } }
    }
}

@Composable
private fun RootScreen() {
    var selectedTab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Auto Download") })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Import ZIP") })
        }
        when (selectedTab) {
            0 -> AutoDownloadScreen()
            else -> ImportScreen()
        }
    }
}

@Composable
private fun AutoDownloadScreen() {
    val scope = rememberCoroutineScope()
    var endDateInput by remember { mutableStateOf(LocalDate.now().toString()) }
    var expiryInput by remember { mutableStateOf("") }
    var sessionsInput by remember { mutableStateOf(AppConfig.DEFAULT_SESSIONS.toString()) }
    var state by remember { mutableStateOf<DownloadState>(DownloadState.Idle) }
    val busy = state is DownloadState.Downloading || state is DownloadState.Filtering || state is DownloadState.Resolving

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Download verified daily Releases from GitHub", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(endDateInput, { endDateInput = it }, label = { Text("End date (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(expiryInput, { expiryInput = it }, label = { Text("Option expiry (YYYY-MM-DD / DD-MMM-YYYY)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(sessionsInput, { sessionsInput = it }, label = { Text("Sessions (default ${AppConfig.DEFAULT_SESSIONS})") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        Button(onClick = {
            val end = FootprintFilter.parseDate(endDateInput)
            val expiry = FootprintFilter.parseDate(expiryInput)
            val count = sessionsInput.toIntOrNull()
            if (end == null || expiry == null || count == null || count !in 1..100) {
                state = DownloadState.Error("Enter valid dates and a session count from 1 to 100.")
            } else {
                state = DownloadState.Resolving("Starting…")
                scope.launch { state = DownloadOrchestrator().run(end, expiry, count) { state = it } }
            }
        }, enabled = !busy) { Text(if (busy) "Working…" else "Download & Analyze") }
        Spacer(Modifier.height(12.dp))
        when (val current = state) {
            is DownloadState.Idle -> Text("Enter an end date and expiry to begin.")
            is DownloadState.Resolving -> Text(current.message)
            is DownloadState.Downloading -> {
                Text("Downloading ${current.done + 1}/${current.total}: ${current.currentDate}")
                LinearProgressIndicator(progress = { (current.done + 1f) / current.total }, modifier = Modifier.fillMaxWidth())
            }
            is DownloadState.Filtering -> {
                Text("Analyzing ${current.done + 1}/${current.total}: ${current.currentDate}")
                LinearProgressIndicator(progress = { (current.done + 1f) / current.total }, modifier = Modifier.fillMaxWidth())
            }
            is DownloadState.Error -> Text(current.message, color = MaterialTheme.colorScheme.error)
            is DownloadState.Done -> ResultsView(current.sessions, current.skipped)
        }
    }
}

@Composable
private fun ResultsView(sessions: List<SessionFootprint>, skipped: List<String>) {
    Text("${sessions.size} sessions analyzed", style = MaterialTheme.typography.titleMedium)
    if (skipped.isNotEmpty()) {
        Text("Skipped: ${skipped.size}", style = MaterialTheme.typography.bodySmall)
        skipped.take(5).forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
    }
    LazyColumn {
        items(sessions) { session ->
            Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                Column(Modifier.padding(10.dp)) {
                    Text(session.date.toString(), style = MaterialTheme.typography.titleSmall)
                    Text("PCR ${"%.2f".format(session.pcr)}  Put OI ${session.totalPutOi}  Call OI ${session.totalCallOi}", style = MaterialTheme.typography.bodySmall)
                    Text("Largest put OI: ${session.topPutStrikes.joinToString { it.strike.toLong().toString() }}", style = MaterialTheme.typography.bodySmall)
                    Text("Largest call OI: ${session.topCallStrikes.joinToString { it.strike.toLong().toString() }}", style = MaterialTheme.typography.bodySmall)
                    session.maxPain?.let { Text("Max pain: ${it.toLong()}", style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
    }
}

@Composable
private fun ImportScreen() {
    val context = LocalContext.current
    var result by remember { mutableStateOf<ImportResult?>(null) }
    var busy by remember { mutableStateOf(false) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            busy = true
            try {
                val temporaryFile = File(context.cacheDir, "stage1-import.zip")
                val input = context.contentResolver.openInputStream(uri) ?: error("Unable to open selected file")
                input.use { source -> temporaryFile.outputStream().use { destination -> source.copyTo(destination) } }
                result = ZipImporter.importZip(temporaryFile)
            } catch (exception: Exception) {
                result = ImportResult(false, "Import failed: ${exception.message ?: "unknown error"}")
            } finally {
                busy = false
            }
        }
    }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Manual import fallback", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        Button(onClick = { picker.launch(arrayOf("application/zip", "application/octet-stream")) }, enabled = !busy) {
            Text(if (busy) "Importing…" else "Pick ZIP")
        }
        result?.let { imported ->
            Spacer(Modifier.height(12.dp))
            Text(imported.message, style = MaterialTheme.typography.bodyMedium)
            LazyColumn {
                items(imported.entries) { entry ->
                    Card(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Column(Modifier.padding(10.dp)) {
                            Text(entry.name, style = MaterialTheme.typography.titleSmall)
                            Text("size=${entry.size}B sha256=${entry.sha256.take(12)}…", style = MaterialTheme.typography.bodySmall)
                            entry.rows?.let { Text("rows=$it", style = MaterialTheme.typography.bodySmall) }
                            entry.headerPreview?.let { Text("header: $it", style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
    }
}
