package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.PayoutProvider
import com.example.model.UserProfile
import com.example.ui.MadaMainUiState
import com.example.ui.MadaSocialViewModel
import com.example.ui.components.CreatorBadge
import com.example.ui.components.UserAvatar
import com.example.ui.formatAriary
import com.example.ui.formatRelativeTime
import com.example.ui.theme.CreatorGold
import com.example.ui.theme.MadaBlue
import com.example.ui.theme.MadaBlueDark
import com.example.ui.theme.MadaOnlineGreen

@Composable
fun MonetizationScreen(
    uiState: MadaMainUiState,
    viewModel: MadaSocialViewModel,
    onOpenUserProfile: (String) -> Unit
) {
    val me = uiState.currentUser ?: return
    val summary = uiState.monetizationSummary ?: return
    var showPayoutDialog by remember { mutableStateOf(false) }

    val otherCreators = remember(uiState.allUsers, me.id) {
        uiState.allUsers.filter { it.id != me.id && it.isCreator }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Revenue Hero Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(MadaBlue, MadaBlueDark, Color(0xFF06080D))
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Filled.Stars, contentDescription = null, tint = CreatorGold)
                                    Text(
                                        text = "Studio Créateurs MADA",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = MadaOnlineGreen.copy(alpha = 0.22f)
                                ) {
                                    Text(
                                        text = "Programme Actif ✓",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF6EE7B7),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Solde disponible",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                            Text(
                                text = formatAriary(summary.availableBalanceAriary),
                                style = MaterialTheme.typography.displaySmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { showPayoutDialog = true },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = MadaBlueDark
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("monetization_withdraw_button")
                                ) {
                                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Retirer (Mobile Money)")
                                }
                            }
                        }
                    }
                }
            }

            // Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        title = "Revenus cumulés",
                        value = formatAriary(summary.monthlyEarningsAriary),
                        icon = Icons.Outlined.TrendingUp,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Vues totales",
                        value = "${summary.totalPostViews}",
                        icon = Icons.Outlined.Visibility,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricTile(
                        title = "Étoiles reçues",
                        value = "${summary.starsReceivedCount}",
                        icon = Icons.Filled.Stars,
                        modifier = Modifier.weight(1f)
                    )
                    MetricTile(
                        title = "Abonnés créateur",
                        value = "${summary.activeSubscribersCount}",
                        icon = Icons.Outlined.WorkspacePremium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Support Other Creators Section
            if (otherCreators.isNotEmpty()) {
                item {
                    Text(
                        text = "Soutenir les créateurs malgaches",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(otherCreators, key = { it.id }) { creator ->
                    CreatorSupportCard(
                        creator = creator,
                        onOpenProfile = { onOpenUserProfile(creator.id) },
                        onSendStars = { viewModel.sendCreatorTip(creator, 1_000L) },
                        onSubscribe = { viewModel.subscribeToCreator(creator) }
                    )
                }
            }

            // Transaction History
            item {
                Text(
                    text = "Historique des revenus & retraits",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (summary.transactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            text = "Aucune transaction enregistrée pour le moment.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(18.dp)
                        )
                    }
                }
            } else {
                items(summary.transactions, key = { it.id }) { tx ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (tx.isCredit) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                                contentDescription = null,
                                tint = if (tx.isCredit) MadaOnlineGreen else MaterialTheme.colorScheme.error
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${tx.sourceType} · ${tx.status} · ${formatRelativeTime(tx.createdAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = (if (tx.isCredit) "+" else "-") + formatAriary(tx.amountAriary),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (tx.isCredit) MadaOnlineGreen else MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPayoutDialog) {
        PayoutRequestDialog(
            maxBalance = summary.availableBalanceAriary,
            onDismiss = { showPayoutDialog = false },
            onConfirm = { provider, account, amount ->
                viewModel.requestPayout(provider, account, amount)
                showPayoutDialog = false
            }
        )
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
            Text(title, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CreatorSupportCard(
    creator: UserProfile,
    onOpenProfile: () -> Unit,
    onSendStars: () -> Unit,
    onSubscribe: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    name = creator.fullName,
                    avatarUri = creator.avatarUri,
                    size = 46.dp,
                    isOnline = creator.isOnline,
                    showOnlineDot = true
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(creator.fullName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        CreatorBadge()
                    }
                    Text(
                        text = "${creator.city} · ${creator.followersCount} abonnés",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onOpenProfile) {
                    Text("Voir")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onSendStars,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Stars, contentDescription = null, tint = CreatorGold, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("1 000 Ar Étoiles")
                }
                Button(
                    onClick = onSubscribe,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("S'abonner (10k Ar)")
                }
            }
        }
    }
}

@Composable
private fun PayoutRequestDialog(
    maxBalance: Long,
    onDismiss: () -> Unit,
    onConfirm: (PayoutProvider, String, Long) -> Unit
) {
    var selectedProvider by remember { mutableStateOf(PayoutProvider.MVOLA) }
    var accountNumber by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf(maxBalance.coerceAtLeast(5_000L).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Retrait des gains créateur") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Solde disponible : ${formatAriary(maxBalance)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PayoutProvider.entries.forEach { provider ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RadioButton(
                                selected = selectedProvider == provider,
                                onClick = { selectedProvider = provider }
                            )
                            Text("${provider.label} (${provider.prefix})", style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it },
                    label = { Text("Numéro ${selectedProvider.label}") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() } },
                    label = { Text("Montant (Ariary)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val amount = amountText.toLongOrNull() ?: 0L
            Button(
                onClick = { onConfirm(selectedProvider, accountNumber, amount) },
                enabled = accountNumber.isNotBlank() && amount >= 5_000L && amount <= maxBalance
            ) {
                Text("Confirmer le retrait")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
