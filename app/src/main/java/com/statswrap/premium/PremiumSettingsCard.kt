package com.statswrap.premium

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Settings → "Premium" card. Shows current tier, renewal date, upgrade / cancel.
 */
@Composable
fun PremiumSettingsCard(
    premiumManager: PremiumManager,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val status by premiumManager.status().collectAsStateWithLifecycleSafe()
    val scope = rememberCoroutineScope()
    var showDialog by remember { mutableStateOf(false) }

    Column(modifier = modifier.fillMaxWidth().padding(16.dp)) {
        Text("Premium", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))

        if (status.isPaid) {
            Text("You're on ${status.variantName ?: status.tier.name} 🎉",
                style = MaterialTheme.typography.bodyMedium)
            status.renewsAt?.let {
                val date = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(it))
                Text("Renews on $date", style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { premiumManager.openCustomerPortal() }) {
                    Text("Manage subscription")
                }
                OutlinedButton(onClick = {
                    scope.launch { premiumManager.restorePurchases() }
                }) {
                    Text("Restore")
                }
            }
        } else {
            Text("Free tier", style = MaterialTheme.typography.bodyMedium)
            Text(
                "5 categories, 10 cards/month, on-device only. " +
                        "Upgrade for unlimited everything + cloud sync.",
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showDialog = true }) { Text("Upgrade") }
                OutlinedButton(onClick = { premiumManager.openMarketingPage() }) {
                    Text("Learn more")
                }
            }
        }
    }

    if (showDialog) {
        UpgradeDialog(
            onDismiss = { showDialog = false },
            onMonthly = { premiumManager.openPremiumMonthlyCheckout(); showDialog = false },
            onYearly  = { premiumManager.openPremiumYearlyCheckout();  showDialog = false },
            onTeam    = { premiumManager.openTeamMonthlyCheckout();    showDialog = false }
        )
    }
}

@Composable
private fun UpgradeDialog(
    onDismiss: () -> Unit,
    onMonthly: () -> Unit,
    onYearly: () -> Unit,
    onTeam: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Choose your plan") },
        text = {
            Column {
                Text("Monthly", fontWeight = FontWeight.SemiBold)
                Text("$2.99 / month — cancel anytime", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Text("Yearly", fontWeight = FontWeight.SemiBold)
                Text("$19.99 / year — save 44%", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Text("Team", fontWeight = FontWeight.SemiBold)
                Text("$4.99 / month / seat — leaderboards + challenges",
                    style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            Column {
                Button(onClick = onYearly)  { Text("Get Yearly") }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onMonthly) { Text("Monthly") }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onTeam) { Text("Team plan") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Maybe later") }
        }
    )
}

/** Compose helper that doesn't crash if status is empty. */
@Composable
private fun <T> kotlinx.coroutines.flow.StateFlow<T>.collectAsStateWithLifecycleSafe()
    : androidx.compose.runtime.State<T> {
    return androidx.lifecycle.compose.collectAsStateWithLifecycle(this)
}