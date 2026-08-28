package com.statswrap.ui

import android.app.Application
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.statswrap.BuildConfig
import com.statswrap.premium.PremiumHost
import com.statswrap.premium.PremiumSettingsCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(application))
    val scope = rememberCoroutineScope()

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings

    // ----- Time picker dialog state -----
    var showTimePicker by remember { mutableStateOf(false) }

    // ----- SAF: create a JSON file to write into -----
    val createDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val json = uiState.exportResult
        if (json == null) {
            Toast.makeText(context, "Nothing to export yet", Toast.LENGTH_SHORT).show()
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                        out.flush()
                    } ?: throw IllegalStateException("Could not open file for writing")
                }
                Toast.makeText(context, "Export saved", Toast.LENGTH_SHORT).show()
                viewModel.clearExportResult()
            } catch (e: Exception) {
                Toast.makeText(context, "Export failed: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    // ----- SAF: open a JSON file to read from -----
    val openDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        viewModel.importJson(uri, context)
    }

    // Kick off the actual export-then-save flow when the user taps Export.
    LaunchedEffect(uiState.exportResult) {
        val json = uiState.exportResult
        if (json != null) {
            createDocumentLauncher.launch("statswrap-export.json")
        }
    }

    // Surface success / error messages as Toasts.
    LaunchedEffect(uiState.successMessage, uiState.error) {
        val msg = uiState.successMessage
        if (msg != null) {
            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            viewModel.clearMessages()
        }
        val err = uiState.error
        if (err != null) {
            Toast.makeText(context, err, Toast.LENGTH_LONG).show()
            viewModel.clearMessages()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        val premiumManager = (application as? PremiumHost)?.premiumManager
        if (premiumManager != null) {
            PremiumSettingsCard(premiumManager = premiumManager)
            Divider(modifier = Modifier.padding(vertical = 16.dp))
        }

        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { viewModel.setTheme("system") },
                modifier = Modifier.weight(1f)
            ) { Text("System") }
            OutlinedButton(
                onClick = { viewModel.setTheme("light") },
                modifier = Modifier.weight(1f)
            ) { Text("Light") }
            OutlinedButton(
                onClick = { viewModel.setTheme("dark") },
                modifier = Modifier.weight(1f)
            ) { Text("Dark") }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Notifications",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        ListItem(
            headlineContent = { Text("Daily Reminders") },
            supportingContent = { Text("At ${settings.reminderTime}") },
            trailingContent = {
                Switch(
                    checked = settings.notificationsEnabled,
                    onCheckedChange = { viewModel.toggleNotifications(context) }
                )
            }
        )
        ListItem(
            headlineContent = { Text("Reminder time") },
            supportingContent = { Text("Tap to change when we nudge you") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )
        // Separate clickable row that opens the time picker. ListItem itself
        // doesn't accept an onClick in Material3 1.1.x without an opt-in, so we
        // wrap a clickable modifier on the second ListItem above.
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedButton(onClick = { showTimePicker = true }) {
                Text("Change reminder time (${settings.reminderTime})")
            }
        }

        if (showTimePicker) {
            TimePickerDialog(
                initialTime = settings.reminderTime,
                onDismiss = { showTimePicker = false },
                onConfirm = { hour, minute ->
                    val formatted = String.format(Locale.US, "%02d:%02d", hour, minute)
                    viewModel.setReminderTime(formatted, context)
                    showTimePicker = false
                }
            )
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "Data",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        ListItem(
            headlineContent = { Text("Cloud Sync") },
            supportingContent = { Text("Sync across devices (Premium)") },
            trailingContent = {
                Switch(
                    checked = settings.cloudSyncEnabled,
                    onCheckedChange = { viewModel.toggleCloudSync() }
                )
            }
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Button(
                onClick = { viewModel.exportData() },
                enabled = !uiState.isExporting,
                modifier = Modifier.weight(1f)
            ) { Text(if (uiState.isExporting) "Exporting..." else "Export data") }
            OutlinedButton(
                onClick = { openDocumentLauncher.launch(arrayOf("application/json", "*/*")) },
                enabled = !uiState.isImporting,
                modifier = Modifier.weight(1f)
            ) { Text(if (uiState.isImporting) "Importing..." else "Import data") }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))

        Text(
            text = "About",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        ListItem(
            headlineContent = { Text("Version") },
            supportingContent = { Text("1.0.0") }
        )
        ListItem(
            headlineContent = { Text("Rate the app") },
            supportingContent = { Text("Love StatsWrap? Leave a review") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedButton(onClick = { openPlayStoreForRating(context) }) {
                Text("Open Play Store listing")
            }
        }

        Divider(modifier = Modifier.padding(vertical = 16.dp))
        ListItem(
            headlineContent = { Text("Share StatsWrap") },
            supportingContent = { Text("Tell a friend about the app") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        )
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            OutlinedButton(onClick = { shareApp(context) }) {
                Text("Share with friends")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    initialTime: String,
    onDismiss: () -> Unit,
    onConfirm: (hour: Int, minute: Int) -> Unit
) {
    val parts = initialTime.split(":")
    val initialHour = parts.getOrNull(0)?.toIntOrNull()?.coerceIn(0, 23) ?: 9
    val initialMinute = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 59) ?: 0
    val timePickerState = androidx.compose.material3.rememberTimePickerState(
        initialHour = initialHour,
        initialMinute = initialMinute,
        is24Hour = true
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pick a time") },
        text = {
            TimePicker(
                state = timePickerState,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(timePickerState.hour, timePickerState.minute) }) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

/**
 * Open the Play Store listing for this app. Falls back to the browser if the
 * Play Store is not installed (rare, but possible on dev / emulators).
 */
private fun openPlayStoreForRating(context: android.content.Context) {
    val appPackage = BuildConfig.APPLICATION_ID
    val marketUri = Uri.parse("market://details?id=$appPackage")
    val marketIntent = Intent(Intent.ACTION_VIEW, marketUri).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    try {
        context.startActivity(marketIntent)
    } catch (e: ActivityNotFoundException) {
        val webUri = Uri.parse("https://play.google.com/store/apps/details?id=$appPackage")
        val webIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        try {
            context.startActivity(webIntent)
        } catch (e2: ActivityNotFoundException) {
            Toast.makeText(context, "No browser available", Toast.LENGTH_SHORT).show()
        }
    }
}

/** Open the system share sheet with a "tell-a-friend" message. */
private fun shareApp(context: android.content.Context) {
    val shareText = "Track your stats and generate wrap cards with StatsWrap: https://play.google.com/store/apps/details?id=${BuildConfig.APPLICATION_ID}"
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, shareText)
        putExtra(Intent.EXTRA_SUBJECT, "StatsWrap — track anything, beautifully")
    }
    val chooser = Intent.createChooser(sendIntent, "Share StatsWrap").apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK
    }
    try {
        context.startActivity(chooser)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "No app available to share", Toast.LENGTH_SHORT).show()
    }
}
