package com.statswrap.ui

import android.app.Application
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Divider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.statswrap.premium.PremiumHost
import com.statswrap.premium.PremiumSettingsCard

@Composable
fun SettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val application = context.applicationContext as Application
    val viewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.factory(application))

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings = uiState.settings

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
                    onCheckedChange = { viewModel.toggleNotifications() }
                )
            }
        )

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
            Button(onClick = { viewModel.exportData() }, modifier = Modifier.weight(1f)) {
                Text("Export data")
            }
            OutlinedButton(onClick = { viewModel.importData("{}") }, modifier = Modifier.weight(1f)) {
                Text("Import data")
            }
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
            supportingContent = { Text("Love StatsWrap? Leave a review") }
        )
    }
}
