package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.HandoverAuditEntity
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HandoverStatusBadge
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import com.example.util.DateUtils
import com.example.util.LocalStrings

@Composable
fun OfficeHandoverScreen(
    allBills: List<BillEntity>,
    handoverAudits: List<HandoverAuditEntity>,
    onToggleHandover: (BillEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali

    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var showAuditDialog by remember { mutableStateOf(false) }

    val dayBills = remember(allBills, selectedDate) {
        allBills.filter { it.collectionDate == selectedDate }
    }
    val dayAudits = remember(handoverAudits, selectedDate) {
        handoverAudits.filter { it.collectionDate == selectedDate }
    }

    val totalCollected = dayBills.sumOf { it.billAmount }
    val totalCount = dayBills.size
    val handedOverBills = dayBills.filter { it.isHandedOver }
    val pendingBills = dayBills.filter { !it.isHandedOver }
    val handedOverAmount = handedOverBills.sumOf { it.billAmount }
    val pendingAmount = pendingBills.sumOf { it.billAmount }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            DatePickerRow(
                selectedIsoDate = selectedDate,
                label = strings.collectionDate,
                onDateSelected = { selectedDate = it }
            )
        }

        // Clarification note: Pending handover ≠ customer due
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SkyBlueSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Info,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.handoverNote,
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyPrimary
                    )
                }
            }
        }

        // Daily Closing Report Card (All 6 required metrics!)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(colors = listOf(NavyDeep, NavyPrimary, RoyalBlue))
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.dailyClosingReport,
                                color = Color.White,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = DateUtils.formatDisplayDate(selectedDate, isBn),
                                color = Color.White.copy(alpha = 0.85f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClosingStatMini(
                                label = strings.totalCollected,
                                value = DateUtils.formatMoney(totalCollected, isBn),
                                color = NavyPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.totalBillsCollected,
                                value = "${DateUtils.formatNumber(totalCount, isBn)} ${strings.billsUnit}",
                                color = RoyalBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClosingStatMini(
                                label = strings.totalHandedOver,
                                value = DateUtils.formatMoney(handedOverAmount, isBn),
                                color = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.handedOverBillsCount,
                                value = "${DateUtils.formatNumber(handedOverBills.size, isBn)} ${strings.billsUnit}",
                                color = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ClosingStatMini(
                                label = strings.totalHandoverPending,
                                value = DateUtils.formatMoney(pendingAmount, isBn),
                                color = WarningOrange,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.pendingBillsCount,
                                value = "${DateUtils.formatNumber(pendingBills.size, isBn)} ${strings.billsUnit}",
                                color = WarningOrange,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedButton(
                            onClick = { showAuditDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("handover_history_button")
                        ) {
                            Icon(Icons.Filled.History, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoyalBlue)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "${strings.handoverHistory} (${DateUtils.formatNumber(dayAudits.size, isBn)})",
                                color = NavyPrimary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Bills List with Persistent Tick Mark Checkboxes
        if (dayBills.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.AssignmentTurnedIn,
                    message = strings.noBillsOnDate
                )
            }
        } else {
            items(dayBills, key = { it.id }) { bill ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleHandover(bill, !bill.isHandedOver) }
                        .testTag("handover_item_${bill.customerId}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = bill.isHandedOver,
                            onCheckedChange = { checked -> onToggleHandover(bill, checked) },
                            colors = CheckboxDefaults.colors(
                                checkedColor = SuccessGreen,
                                uncheckedColor = WarningOrange
                            ),
                            modifier = Modifier.testTag("handover_checkbox_${bill.id}")
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = bill.customerId,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = RoyalBlue
                                    )
                                )
                                HandoverStatusBadge(isHandedOver = bill.isHandedOver)
                            }
                            Text(
                                text = bill.customerName,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = TextDarkNavy
                            )
                            Text(
                                text = bill.address,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Text(
                            text = DateUtils.formatMoney(bill.billAmount, isBn),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                color = if (bill.isHandedOver) SuccessGreen else NavyPrimary
                            )
                        )
                    }
                }
            }
        }

        item { DeveloperFooter() }
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.handoverHistory, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                if (dayAudits.isEmpty()) {
                    Text(strings.noAuditLogs, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dayAudits.take(15).forEach { audit ->
                            Column {
                                Text(
                                    text = "${audit.customerId} • ${audit.customerName} (${DateUtils.formatMoney(audit.billAmount, isBn)})",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = TextDarkNavy
                                )
                                Text(
                                    text = "${if (audit.oldStatus) strings.statusHandedOver else strings.statusNotHandedOver} → ${if (audit.newStatus) strings.statusHandedOver else strings.statusNotHandedOver}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (audit.newStatus) SuccessGreen else WarningOrange
                                )
                                Text(
                                    text = DateUtils.formatDisplayDateTime(audit.changedAt, isBn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                                HorizontalDivider(color = BorderSlate, modifier = Modifier.padding(top = 6.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAuditDialog = false }) {
                    Text(strings.close, color = RoyalBlue, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
private fun ClosingStatMini(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8FAFC),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    color = color
                ),
                maxLines = 1
            )
        }
    }
}
