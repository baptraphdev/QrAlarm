package com.example.qralarm

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.qralarm.ui.theme.QrAlarmTheme
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ScanHistoryItem(
    val timestamp: String,
    val summary: String,
    val rawContent: String
)

class MainActivity : ComponentActivity() {

    private fun getAppVersionName(): String {
        return try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getPackageInfo(
                    packageName,
                    android.content.pm.PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo(packageName, 0)
            }
            packageInfo.versionName ?: "1.0.2"
        } catch (_: Exception) {
            "1.0.2"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appVersion = getAppVersionName()

        val options = GmsBarcodeScannerOptions.Builder()
            .setBarcodeFormats(Barcode.FORMAT_QR_CODE)
            .enableAutoZoom()
            .build()
        val scanner = GmsBarcodeScanning.getClient(this, options)

        setContent {
            QrAlarmTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var statusText by remember { mutableStateOf("") }
                    val history = remember { mutableStateListOf<ScanHistoryItem>() }

                    AlarmScannerScreen(
                        appVersion = appVersion,
                        statusText = statusText,
                        history = history,
                        onScanClick = {
                            scanner.startScan()
                                .addOnSuccessListener { barcode ->
                                    val raw = barcode.rawValue
                                    if (raw.isNullOrBlank()) {
                                        statusText = "QR Code vide."
                                    } else {
                                        val result = createDayAlarms(raw)
                                        statusText = result.summary
                                        val now = SimpleDateFormat("HH:mm:ss", Locale.FRANCE)
                                            .format(Date())
                                        history.add(
                                            0,
                                            ScanHistoryItem(
                                                timestamp = now,
                                                summary = result.summary,
                                                rawContent = raw
                                            )
                                        )
                                    }
                                }
                                .addOnFailureListener { e ->
                                    Toast.makeText(
                                        this,
                                        "Erreur scan : ${e.message}",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                        },
                        onOpenClocksToDeletePastClick = {
                            openClockAlarmsForCleanup()
                        }
                    )
                }
            }
        }
    }

    private fun openClockAlarmsForCleanup() {
        try {
            val intent = Intent(AlarmClock.ACTION_SHOW_ALARMS)
            startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(
                this,
                "Aucune application Horloge trouvée sur l'appareil.",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    private data class AlarmCreationResult(val summary: String)

    private fun createDayAlarms(jsonString: String): AlarmCreationResult {
        return try {
            val jsonArray = JSONArray(jsonString)
            val log = StringBuilder("Alarmes envoyées :\n")
            var createdCount = 0

            for (i in 0 until jsonArray.length()) {
                val item = jsonArray.getJSONObject(i)
                val hour = item.getInt("h")
                val minute = item.getInt("m")
                val rawTitle = item.optString("t", "Réunion").trim().ifEmpty { "Réunion" }
                val title = if (rawTitle.startsWith("QrA ", ignoreCase = true)) {
                    rawTitle
                } else {
                    "QrA $rawTitle"
                }

                val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                    putExtra(AlarmClock.EXTRA_HOUR, hour)
                    putExtra(AlarmClock.EXTRA_MINUTES, minute)
                    putExtra(AlarmClock.EXTRA_MESSAGE, title)
                    putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                }

                startActivity(intent)
                createdCount++
                val formatted = String.format(Locale.FRANCE, "%02d:%02d", hour, minute)
                log.append("• $formatted — $title\n")
            }

            if (createdCount == 0) {
                AlarmCreationResult("Aucune alarme dans le JSON.")
            } else {
                AlarmCreationResult(log.toString().trim())
            }
        } catch (_: ActivityNotFoundException) {
            AlarmCreationResult("Aucune application Horloge trouvée sur l'appareil.")
        } catch (e: Exception) {
            AlarmCreationResult("QR Code invalide : ${e.message}")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlarmScannerScreen(
    appVersion: String,
    statusText: String,
    history: List<ScanHistoryItem>,
    onScanClick: () -> Unit,
    onOpenClocksToDeletePastClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "QrAlarm")
                        Text(
                            text = "v$appVersion",
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                Button(onClick = onScanClick) {
                    Text("Scanner")
                }

                OutlinedButton(onClick = onOpenClocksToDeletePastClick) {
                    Text("Alarmes passées")
                }
            }

            if (statusText.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Historique des scans",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (history.isEmpty()) {
                Text(
                    text = "Aucun scan effectué pour l'instant.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(history) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Scan à ${item.timestamp}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.summary,
                                    style = MaterialTheme.typography.bodySmall
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Contenu : ${item.rawContent}",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}