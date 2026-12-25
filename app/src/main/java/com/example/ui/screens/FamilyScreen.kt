package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FamilyMemberEntity
import com.example.data.local.FamilyRelation
import com.example.ui.components.CleanCard
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateIllustrated
import com.example.ui.components.MonthSelector
import com.example.ui.components.SubScreenTopBar
import com.example.ui.model.MainUiState
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.util.Formatters

private val MemberColors = listOf(0xFF0B6E4FL, 0xFF0284C7L, 0xFFD97706L, 0xFF7C3AEDL, 0xFFDC2626L, 0xFF0D9488L)

@Composable
fun FamilyScreen(
    state: MainUiState,
    onShiftMonth: (Int) -> Unit,
    onSaveMember: (FamilyMemberEntity) -> Unit,
    onDeleteMember: (FamilyMemberEntity) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    var showDialog by remember { mutableStateOf(false) }
    var editingMember by remember { mutableStateOf<FamilyMemberEntity?>(null) }
    var deleteCandidate by remember { mutableStateOf<FamilyMemberEntity?>(null) }

    Scaffold(
        modifier = modifier,
        topBar = {
            SubScreenTopBar(title = "Family Members", onBack = onBack)
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingMember = null
                    showDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_member_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add family member")
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        MonthSelector(
                            yearMonth = state.selectedMonth,
                            onPrevious = { onShiftMonth(-1) },
                            onNext = { onShiftMonth(1) }
                        )
                    }
                }

                if (state.memberSpends.isEmpty()) {
                    item {
                        CleanCard {
                            EmptyStateIllustrated(
                                title = "No family members added",
                                subtitle = "Add Father, Mother, Brother, Sister, or other members to track who spent or earned each amount.",
                                actionLabel = "Add Family Member",
                                onAction = {
                                    editingMember = null
                                    showDialog = true
                                },
                                showIllustration = false,
                                icon = Icons.Rounded.Group
                            )
                        }
                    }
                } else {
                    items(state.memberSpends, key = { it.member.id }) { ms ->
                        val color = Color(ms.member.colorHex)
                        CleanCard {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(color.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ms.member.name.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = color
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = ms.member.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${ms.member.relation} • ${ms.transactionCount} entries",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Text(
                                            text = "Spent ${Formatters.formatRupee(ms.totalExpense)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = ExpenseRed
                                        )
                                        if (ms.totalIncome > 0) {
                                            Text(
                                                text = "In ${Formatters.formatRupee(ms.totalIncome)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = IncomeGreen
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = {
                                    editingMember = ms.member
                                    showDialog = true
                                }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit), modifier = Modifier.size(18.dp))
                                }
                                IconButton(onClick = { deleteCandidate = ms.member }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(72.dp)) }
            }
        }
    }

    if (showDialog) {
        var name by remember(editingMember) { mutableStateOf(editingMember?.name ?: "") }
        var relation by remember(editingMember) { mutableStateOf(editingMember?.relation ?: FamilyRelation.ALL.first()) }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(if (editingMember == null) "Add Family Member" else "Edit Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Relationship", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FamilyRelation.ALL.forEach { rel ->
                            FilterChip(
                                selected = relation == rel,
                                onClick = { relation = rel },
                                label = { Text(rel) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; error = null },
                        label = { Text("Member Name") },
                        placeholder = { Text("e.g., Rajesh, Priya") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("member_name_input")
                    )
                    if (error != null) {
                        Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = name.trim()
                        if (clean.isEmpty()) {
                            error = "Enter a name"
                        } else {
                            val color = editingMember?.colorHex ?: MemberColors[state.familyMembers.size % MemberColors.size]
                            onSaveMember(
                                FamilyMemberEntity(
                                    id = editingMember?.id ?: 0L,
                                    name = clean,
                                    relation = relation,
                                    colorHex = color
                                )
                            )
                            showDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_member_button")
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Cancel") }
            }
        )
    }

    deleteCandidate?.let { member ->
        ConfirmDeleteDialog(
            title = "Remove Member?",
            message = "Remove \"${member.name}\" from your family list? Existing transactions will keep their history.",
            onConfirm = {
                onDeleteMember(member)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null }
        )
    }
}
