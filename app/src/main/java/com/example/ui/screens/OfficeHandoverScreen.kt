package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.HandoverAuditEntity
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HandoverStatusBadge
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import com.example.util.DateUtils
import com.example.util.LocalStrings

private enum class HandoverPeriod {
    DAILY,
    WEEKLY,
    MONTHLY
}

private enum class HandoverStatusFilter {
    ALL,
    PENDING,
    HANDED_OVER
}

@Composable
fun OfficeHandoverScreen(
    allBills: List<BillEntity>,
    handoverAudits: List<HandoverAuditEntity>,
    onToggleHandover: (BillEntity, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali

    var selectedPeriod by remember { mutableStateOf(HandoverPeriod.DAILY) }
    var selectedStatusFilter by remember { mutableStateOf(HandoverStatusFilter.ALL) }
    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var showAuditDialog by remember { mutableStateOf(false) }
    var billToUncheck by remember { mutableStateOf<BillEntity?>(null) }

    val weekStart = remember(selectedDate) { DateUtils.shiftDate(selectedDate, -6) }
    val selectedMonth = remember(selectedDate) { DateUtils.extractYearMonth(selectedDate) }

    val periodBills = remember(allBills, selectedPeriod, selectedDate, weekStart, selectedMonth) {
        when (selectedPeriod) {
            HandoverPeriod.DAILY -> allBills.filter { it.collectionDate == selectedDate }
            HandoverPeriod.WEEKLY -> allBills.filter { it.collectionDate in weekStart..selectedDate }
            HandoverPeriod.MONTHLY -> allBills.filter { it.collectionMonth == selectedMonth }
        }
    }
    val periodAudits = remember(handoverAudits, selectedPeriod, selectedDate, weekStart, selectedMonth) {
        when (selectedPeriod) {
            HandoverPeriod.DAILY -> handoverAudits.filter { it.collectionDate == selectedDate }
            HandoverPeriod.WEEKLY -> handoverAudits.filter { it.collectionDate in weekStart..selectedDate }
            HandoverPeriod.MONTHLY -> handoverAudits.filter { DateUtils.extractYearMonth(it.collectionDate) == selectedMonth }
        }
    }

    val totalCollected = periodBills.sumOf { it.billAmount }
    val totalCount = periodBills.size
    val handedOverBills = periodBills.filter { it.isHandedOver }
    val pendingBills = periodBills.filter { !it.isHandedOver }
    val handedOverAmount = handedOverBills.sumOf { it.billAmount }
    val pendingAmount = pendingBills.sumOf { it.billAmount }

    val displayedBills = remember(periodBills, selectedStatusFilter) {
        when (selectedStatusFilter) {
            HandoverStatusFilter.ALL -> periodBills
            HandoverStatusFilter.PENDING -> periodBills.filter { !it.isHandedOver }
            HandoverStatusFilter.HANDED_OVER -> periodBills.filter { it.isHandedOver }
        }
    }

    val reportTitle = when (selectedPeriod) {
        HandoverPeriod.DAILY -> strings.dailyClosingReport
        HandoverPeriod.WEEKLY -> strings.weeklyClosingReport
        HandoverPeriod.MONTHLY -> strings.monthlyClosingReport
    }
    val reportRangeLabel = when (selectedPeriod) {
        HandoverPeriod.DAILY -> DateUtils.formatDisplayDate(selectedDate, isBn)
        HandoverPeriod.WEEKLY -> "${DateUtils.formatDisplayDate(weekStart, isBn)} – ${DateUtils.formatDisplayDate(selectedDate, isBn)}"
        HandoverPeriod.MONTHLY -> DateUtils.formatMonthYear(selectedMonth, isBn)
    }
    val emptyMessage = when (selectedPeriod) {
        HandoverPeriod.DAILY -> strings.noBillsOnDate
        HandoverPeriod.WEEKLY -> strings.noBillsInWeek
        HandoverPeriod.MONTHLY -> strings.noBillsInMonth
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Daily / Weekly / Monthly Period Switcher
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SurfaceWhite,
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("handover_period_tabs")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val options = listOf(
                        Triple(HandoverPeriod.DAILY, strings.periodDaily, "handover_tab_daily"),
                        Triple(HandoverPeriod.WEEKLY, strings.periodWeekly, "handover_tab_weekly"),
                        Triple(HandoverPeriod.MONTHLY, strings.periodMonthly, "handover_tab_monthly")
                    )
                    options.forEach { (period, label, tag) ->
                        val isSelected = selectedPeriod == period
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (isSelected) NavyPrimary else Color.Transparent,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable { selectedPeriod = period }
                                .testTag(tag)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    color = if (isSelected) Color.White else TextSecondary,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Compact Status Filter Row (All / Pending / Handed Over) right under period tabs
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("handover_status_filter_row"),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val filters = listOf(
                    Triple(
                        HandoverStatusFilter.ALL,
                        "${strings.filterAllBills} (${DateUtils.formatNumber(totalCount, isBn)})",
                        Pair(RoyalBlue, "handover_filter_all")
                    ),
                    Triple(
                        HandoverStatusFilter.PENDING,
                        "${strings.filterPendingBills} (${DateUtils.formatNumber(pendingBills.size, isBn)})",
                        Pair(WarningOrange, "handover_filter_pending")
                    ),
                    Triple(
                        HandoverStatusFilter.HANDED_OVER,
                        "${strings.filterHandedOverBills} (${DateUtils.formatNumber(handedOverBills.size, isBn)})",
                        Pair(SuccessGreen, "handover_filter_handed_over")
                    )
                )
                filters.forEach { (filter, label, meta) ->
                    val (activeColor, tag) = meta
                    val isSelected = selectedStatusFilter == filter
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) activeColor else SurfaceWhite,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .height(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) activeColor else BorderSlate,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { selectedStatusFilter = filter }
                            .testTag(tag)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color.White else TextSecondary,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Date / Week / Month Selector
        item {
            when (selectedPeriod) {
                HandoverPeriod.DAILY -> {
                    DatePickerRow(
                        selectedIsoDate = selectedDate,
                        label = strings.collectionDate,
                        compact = true,
                        onDateSelected = { selectedDate = it }
                    )
                }
                HandoverPeriod.WEEKLY -> {
                    PeriodStepperCard(
                        label = strings.selectedWeekRange,
                        value = reportRangeLabel,
                        prevTag = "handover_prev_week",
                        nextTag = "handover_next_week",
                        onPrevious = { selectedDate = DateUtils.shiftDate(selectedDate, -7) },
                        onNext = { selectedDate = DateUtils.shiftDate(selectedDate, 7) }
                    )
                }
                HandoverPeriod.MONTHLY -> {
                    PeriodStepperCard(
                        label = strings.selectedMonthLabel,
                        value = reportRangeLabel,
                        prevTag = "handover_prev_month",
                        nextTag = "handover_next_month",
                        onPrevious = { selectedDate = "${DateUtils.shiftMonth(selectedMonth, -1)}-01" },
                        onNext = { selectedDate = "${DateUtils.shiftMonth(selectedMonth, 1)}-01" }
                    )
                }
            }
        }

        // Ultra-compact Closing Report Card (3x2 grid + inline header history pill)
        item {
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(colors = listOf(NavyDeep, NavyPrimary, RoyalBlue))
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = reportTitle,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = reportRangeLabel,
                                    color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { showAuditDialog = true }
                                    .testTag("handover_history_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.History,
                                        contentDescription = strings.handoverHistory,
                                        modifier = Modifier.size(14.dp),
                                        tint = Color.White
                                    )
                                    Text(
                                        text = DateUtils.formatNumber(periodAudits.size, isBn),
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Row 1: Amounts (3 columns)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ClosingStatMini(
                                label = strings.totalCollected,
                                value = DateUtils.formatMoney(totalCollected, isBn),
                                color = NavyPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.totalHandedOver,
                                value = DateUtils.formatMoney(handedOverAmount, isBn),
                                color = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.totalHandoverPending,
                                value = DateUtils.formatMoney(pendingAmount, isBn),
                                color = WarningOrange,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        // Row 2: Bill counts (3 columns)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ClosingStatMini(
                                label = strings.totalBillsCollected,
                                value = "${DateUtils.formatNumber(totalCount, isBn)} ${strings.billsUnit}",
                                color = RoyalBlue,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.handedOverBillsCount,
                                value = "${DateUtils.formatNumber(handedOverBills.size, isBn)} ${strings.billsUnit}",
                                color = SuccessGreen,
                                modifier = Modifier.weight(1f)
                            )
                            ClosingStatMini(
                                label = strings.pendingBillsCount,
                                value = "${DateUtils.formatNumber(pendingBills.size, isBn)} ${strings.billsUnit}",
                                color = WarningOrange,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // Bills List with Persistent Tick Mark Checkboxes
        if (displayedBills.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Filled.AssignmentTurnedIn,
                    message = if (periodBills.isEmpty()) emptyMessage else strings.noFilteredBills
                )
            }
        } else {
            items(displayedBills, key = { it.id }) { bill ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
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
                            onCheckedChange = { checked ->
                                if (checked) {
                                    onToggleHandover(bill, true)
                                } else {
                                    billToUncheck = bill
                                }
                            },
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
                                text = if (selectedPeriod == HandoverPeriod.DAILY) {
                                    bill.address
                                } else {
                                    "${bill.address} • ${DateUtils.formatDisplayDate(bill.collectionDate, isBn)}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            // Independent payment status note (unrelated to Office Handover)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (bill.isPaymentGiven) SuccessGreenBg else DangerRedBg,
                                modifier = Modifier.testTag("payment_status_badge_${bill.id}")
                            ) {
                                Text(
                                    text = if (bill.isPaymentGiven) strings.paymentCompletedBadge else strings.paymentRequiredBadge,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (bill.isPaymentGiven) SuccessGreen else DangerRed,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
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

        // Clarification note at the bottom (Pending handover ≠ customer due)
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

        item { DeveloperFooter() }
    }

    billToUncheck?.let { target ->
        AlertDialog(
            onDismissRequest = { billToUncheck = null },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = strings.uncheckHandoverTitle,
                    fontWeight = FontWeight.Bold,
                    color = WarningOrange
                )
            },
            text = {
                Text(
                    text = if (isBn) {
                        "আপনি কি ${target.customerId} (${target.customerName})-এর ${DateUtils.formatMoney(target.billAmount, true)} টাকার অফিস জমা টিক মার্ক তুলে নিতে চান?"
                    } else {
                        "Do you want to remove the office handover tick mark for ${target.customerId} (${target.customerName}) - ${DateUtils.formatMoney(target.billAmount, false)}?"
                    },
                    color = TextDarkNavy
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onToggleHandover(target, false)
                        billToUncheck = null
                    },
                    modifier = Modifier.testTag("confirm_uncheck_handover_button")
                ) {
                    Text(
                        text = strings.uncheckHandoverConfirm,
                        color = DangerRed,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { billToUncheck = null }) {
                    Text(strings.cancel, color = TextSecondary)
                }
            }
        )
    }

    if (showAuditDialog) {
        AlertDialog(
            onDismissRequest = { showAuditDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.handoverHistory, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                if (periodAudits.isEmpty()) {
                    Text(strings.noAuditLogs, color = TextMuted)
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        periodAudits.take(15).forEach { audit ->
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
private fun PeriodStepperCard(
    label: String,
    value: String,
    prevTag: String,
    nextTag: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SurfaceWhite,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag(prevTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous",
                    tint = NavyPrimary
                )
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        color = TextDarkNavy
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag(nextTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next",
                    tint = NavyPrimary
                )
            }
        }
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
        shape = RoundedCornerShape(8.dp),
        color = Color(0xFFF8FAFC),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Bold,
                    color = color
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
