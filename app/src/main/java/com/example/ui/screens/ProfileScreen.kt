package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.CleanCard
import com.example.ui.components.SectionHeader
import com.example.ui.model.MainUiState
import com.example.ui.model.SubScreen
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.SavingsBlue
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.WarningAmber

@Composable
fun ProfileScreen(
    state: MainUiState,
    onOpenSubScreen: (SubScreen) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetFamilyName: (String) -> Unit,
    onBackupClick: () -> Unit,
    onRestoreClick: () -> Unit,
    onClearAllData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFamilyNameDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Profile & Settings",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            // Family Profile Card
            item {
                CleanCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Home,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = state.preferences.familyName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${state.familyMembers.size} members • ${state.transactions.size} entries • INR (₹)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { showFamilyNameDialog = true }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Rename household")
                        }
                    }
                }
            }

            // Household Management Tools
            item { SectionHeader(title = "Household Management") }
            item {
                CleanCard {
                    Column {
                        ProfileRowItem(
                            title = "Monthly Budgets",
                            subtitle = "${state.budgetStatuses.size} budget${if (state.budgetStatuses.size == 1) "" else "s"} configured",
                            icon = Icons.Rounded.PieChart,
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = { onOpenSubScreen(SubScreen.Budgets) },
                            testTag = "profile_budgets"
                        )
                        ProfileRowItem(
                            title = "Bills & Payments",
                            subtitle = "${state.dashboard.pendingBillsCount} pending bill${if (state.dashboard.pendingBillsCount == 1) "" else "s"}",
                            icon = Icons.Rounded.ReceiptLong,
                            iconColor = WarningAmber,
                            onClick = { onOpenSubScreen(SubScreen.Bills) },
                            testTag = "profile_bills"
                        )
                        ProfileRowItem(
                            title = "Family Members",
                            subtitle = "${state.familyMembers.size} member${if (state.familyMembers.size == 1) "" else "s"} tracked",
                            icon = Icons.Rounded.Group,
                            iconColor = SavingsBlue,
                            onClick = { onOpenSubScreen(SubScreen.Family) },
                            testTag = "profile_family"
                        )
                        ProfileRowItem(
                            title = "Savings Goals",
                            subtitle = "${state.savingsGoals.size} active goal${if (state.savingsGoals.size == 1) "" else "s"}",
                            icon = Icons.Rounded.Savings,
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = { onOpenSubScreen(SubScreen.Savings) },
                            testTag = "profile_savings"
                        )
                        ProfileRowItem(
                            title = "Categories",
                            subtitle = "${state.categories.size} expense & income categories",
                            icon = Icons.Rounded.Category,
                            iconColor = Color(0xFF7C3AED),
                            onClick = { onOpenSubScreen(SubScreen.Categories) },
                            testTag = "profile_categories"
                        )
                        ProfileRowItem(
                            title = "Smart Alerts & Reminders",
                            subtitle = "${state.smartAlerts.size} active insights",
                            icon = Icons.Rounded.NotificationsActive,
                            iconColor = ExpenseRed,
                            onClick = { onOpenSubScreen(SubScreen.Alerts) },
                            testTag = "profile_alerts"
                        )
                    }
                }
            }

            // Appearance Theme
            item { SectionHeader(title = "Appearance") }
            item {
                CleanCard {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Text("Theme Mode", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.preferences.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(mode.label) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name}")
                                )
                            }
                        }
                    }
                }
            }

            // Backup & Restore
            item { SectionHeader(title = "Data & Backup (Local Room DB)") }
            item {
                CleanCard {
                    Column {
                        ProfileRowItem(
                            title = "Backup Data (JSON)",
                            subtitle = "Save all transactions, budgets, bills & goals safely",
                            icon = Icons.Rounded.Backup,
                            iconColor = MaterialTheme.colorScheme.primary,
                            onClick = onBackupClick,
                            testTag = "profile_backup"
                        )
                        ProfileRowItem(
                            title = "Restore Backup",
                            subtitle = "Import a previously saved JSON backup file",
                            icon = Icons.Rounded.Restore,
                            iconColor = SavingsBlue,
                            onClick = onRestoreClick,
                            testTag = "profile_restore"
                        )
                        ProfileRowItem(
                            title = "Clear All Data",
                            subtitle = "Reset all family records (keeps default categories)",
                            icon = Icons.Rounded.DeleteForever,
                            iconColor = ExpenseRed,
                            onClick = { showClearConfirm = true },
                            testTag = "profile_clear"
                        )
                    }
                }
            }

            item {
                Text(
                    text = "All data is stored privately on this device using Room. Currency: INR (₹) • Date format: DD/MM/YYYY",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showFamilyNameDialog) {
        var name by remember { mutableStateOf(state.preferences.familyName) }
        AlertDialog(
            onDismissRequest = { showFamilyNameDialog = false },
            title = { Text("Household Name") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Family Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(onClick = {
                    onSetFamilyName(name)
                    showFamilyNameDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showFamilyNameDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear All Household Data?") },
            text = {
                Text("This will permanently delete all transactions, budgets, bills, savings goals, family members, and custom categories from this device. Export a backup first if needed.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAllData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Clear Everything") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileRowItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
