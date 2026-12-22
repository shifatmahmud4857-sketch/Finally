package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.data.ExpenseEntity
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HandoverStatusBadge
import com.example.ui.components.MetricStatCard
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBg
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningOrangeBg
import com.example.util.DateUtils
import com.example.util.LocalStrings

@Composable
fun DailyReportScreen(
    bills: List<BillEntity>,
    expenses: List<ExpenseEntity>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }

    val dayBills = remember(bills, selectedDate) { bills.filter { it.collectionDate == selectedDate } }
    val dayExpenses = remember(expenses, selectedDate) { expenses.filter { it.expenseDate == selectedDate } }

    val totalCollected = dayBills.sumOf { it.billAmount }
    val payingCustomers = dayBills.map { it.customerId }.distinct().size
    val handedOver = dayBills.filter { it.isHandedOver }.sumOf { it.billAmount }
    val pending = dayBills.filter { !it.isHandedOver }.sumOf { it.billAmount }
    val totalExp = dayExpenses.sumOf { it.amount }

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
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalCollected, DateUtils.formatMoney(totalCollected, isBn), Icons.Filled.AccountBalanceWallet, NavyPrimary, SkyBlueSoft, modifier = Modifier.weight(1f))
                MetricStatCard(strings.payingCustomers, "${DateUtils.formatNumber(payingCustomers, isBn)} ${strings.customersUnit}", Icons.Filled.Groups, RoyalBlue, SkyBlueSoft, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalBillsCollected, "${DateUtils.formatNumber(dayBills.size, isBn)} ${strings.billsUnit}", Icons.Filled.ReceiptLong, InfoIndigo, InfoIndigoBg, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalExpenses, DateUtils.formatMoney(totalExp, isBn), Icons.Filled.MoneyOff, DangerRed, DangerRedBg, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalHandedOver, DateUtils.formatMoney(handedOver, isBn), Icons.Filled.CheckCircle, SuccessGreen, SuccessGreenBg, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalHandoverPending, DateUtils.formatMoney(pending, isBn), Icons.Filled.HourglassTop, WarningOrange, WarningOrangeBg, modifier = Modifier.weight(1f))
            }
        }

        if (dayBills.isEmpty()) {
            item { EmptyStateView(Icons.Filled.ReceiptLong, strings.noBillsOnDate) }
        } else {
            items(dayBills, key = { it.id }) { bill ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("${bill.customerId} • ${bill.customerName}", fontWeight = FontWeight.Bold, color = TextDarkNavy)
                            Text("${bill.address} • ${bill.collectionTime}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(DateUtils.formatMoney(bill.billAmount, isBn), fontWeight = FontWeight.Bold, color = NavyPrimary)
                            HandoverStatusBadge(bill.isHandedOver)
                        }
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun MonthlyReportScreen(
    bills: List<BillEntity>,
    expenses: List<ExpenseEntity>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    var selectedYear by remember { mutableIntStateOf(DateUtils.currentYear()) }
    var selectedMonth by remember { mutableStateOf(DateUtils.currentMonthIso()) }

    val monthBills = remember(bills, selectedMonth) { bills.filter { it.collectionMonth == selectedMonth } }
    val monthExpenses = remember(expenses, selectedMonth) { expenses.filter { it.expenseMonth == selectedMonth } }

    val totalCollection = monthBills.sumOf { it.billAmount }
    val totalCustomers = monthBills.map { it.customerId }.distinct().size
    val handedOver = monthBills.filter { it.isHandedOver }.sumOf { it.billAmount }
    val pending = monthBills.filter { !it.isHandedOver }.sumOf { it.billAmount }
    val totalExp = monthExpenses.sumOf { it.amount }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = {
                        selectedMonth = DateUtils.shiftMonth(selectedMonth, -1)
                        selectedYear = DateUtils.extractYear(selectedMonth).toIntOrNull() ?: selectedYear
                    }) { Text("◀", color = RoyalBlue, fontWeight = FontWeight.Bold) }
                    Text(
                        DateUtils.formatMonthYear(selectedMonth, isBn),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = NavyPrimary)
                    )
                    TextButton(onClick = {
                        selectedMonth = DateUtils.shiftMonth(selectedMonth, 1)
                        selectedYear = DateUtils.extractYear(selectedMonth).toIntOrNull() ?: selectedYear
                    }) { Text("▶", color = RoyalBlue, fontWeight = FontWeight.Bold) }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalCollected, DateUtils.formatMoney(totalCollection, isBn), Icons.Filled.AccountBalanceWallet, NavyPrimary, SkyBlueSoft, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalBillsCollected, "${DateUtils.formatNumber(monthBills.size, isBn)} ${strings.billsUnit}", Icons.Filled.ReceiptLong, InfoIndigo, InfoIndigoBg, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.payingCustomers, "${DateUtils.formatNumber(totalCustomers, isBn)} ${strings.customersUnit}", Icons.Filled.Groups, RoyalBlue, SkyBlueSoft, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalExpenses, DateUtils.formatMoney(totalExp, isBn), Icons.Filled.MoneyOff, DangerRed, DangerRedBg, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalHandedOver, DateUtils.formatMoney(handedOver, isBn), Icons.Filled.CheckCircle, SuccessGreen, SuccessGreenBg, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalHandoverPending, DateUtils.formatMoney(pending, isBn), Icons.Filled.HourglassTop, WarningOrange, WarningOrangeBg, modifier = Modifier.weight(1f))
            }
        }

        // 12-month quick summary for selected year
        item {
            Text(
                text = "${strings.monthByMonthBreakdown} (${if (isBn) DateUtils.toBengaliDigits(selectedYear.toString()) else selectedYear})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = NavyPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        items((1..12).toList()) { m ->
            val ym = DateUtils.formatIsoMonth(selectedYear, m)
            val mBills = bills.filter { it.collectionMonth == ym }
            val mTotal = mBills.sumOf { it.billAmount }
            val mHanded = mBills.filter { it.isHandedOver }.sumOf { it.billAmount }
            val mPending = mBills.filter { !it.isHandedOver }.sumOf { it.billAmount }
            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = if (ym == selectedMonth) SkyBlueSoft else SurfaceWhite),
                onClick = { selectedMonth = ym },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(DateUtils.monthName(m, isBn), fontWeight = FontWeight.Bold, color = NavyPrimary)
                        Text(
                            "${DateUtils.formatNumber(mBills.size, isBn)} ${strings.billsUnit} • ${DateUtils.formatNumber(mBills.map { it.customerId }.distinct().size, isBn)} ${strings.customersUnit}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(DateUtils.formatMoney(mTotal, isBn), fontWeight = FontWeight.Bold, color = TextDarkNavy)
                        Text(
                            "${strings.handedOverLabel}: ${DateUtils.formatMoney(mHanded, isBn)} | ${strings.pendingLabel}: ${DateUtils.formatMoney(mPending, isBn)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (mPending > 0) WarningOrange else SuccessGreen
                        )
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }
}

@Composable
fun YearlyHistoryScreen(
    bills: List<BillEntity>,
    expenses: List<ExpenseEntity>,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val availableYears = remember(bills, expenses) {
        val current = DateUtils.currentYear()
        (bills.mapNotNull { it.collectionYear.toIntOrNull() } +
            expenses.mapNotNull { it.expenseYear.toIntOrNull() } +
            listOf(current, current - 1)).distinct().sortedDescending()
    }
    var selectedYear by remember { mutableIntStateOf(DateUtils.currentYear()) }
    val yearStr = selectedYear.toString()

    val yearBills = remember(bills, yearStr) { bills.filter { it.collectionYear == yearStr } }
    val yearExpenses = remember(expenses, yearStr) { expenses.filter { it.expenseYear == yearStr } }
    val monthlyTotals = remember(yearBills, selectedYear) {
        (1..12).map { m ->
            val ym = DateUtils.formatIsoMonth(selectedYear, m)
            yearBills.filter { it.collectionMonth == ym }.sumOf { it.billAmount }
        }
    }
    val maxVal = (monthlyTotals.maxOrNull() ?: 1).coerceAtLeast(1)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                availableYears.take(5).forEach { yr ->
                    FilterChip(
                        selected = selectedYear == yr,
                        onClick = { selectedYear = yr },
                        label = { Text(if (isBn) DateUtils.toBengaliDigits(yr.toString()) else yr.toString()) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = NavyPrimary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalCollected, DateUtils.formatMoney(yearBills.sumOf { it.billAmount }, isBn), Icons.Filled.AccountBalanceWallet, NavyPrimary, SkyBlueSoft, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalBillsCollected, "${DateUtils.formatNumber(yearBills.size, isBn)} ${strings.billsUnit}", Icons.Filled.CalendarMonth, RoyalBlue, SkyBlueSoft, modifier = Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MetricStatCard(strings.totalHandedOver, DateUtils.formatMoney(yearBills.filter { it.isHandedOver }.sumOf { it.billAmount }, isBn), Icons.Filled.CheckCircle, SuccessGreen, SuccessGreenBg, modifier = Modifier.weight(1f))
                MetricStatCard(strings.totalHandoverPending, DateUtils.formatMoney(yearBills.filter { !it.isHandedOver }.sumOf { it.billAmount }, isBn), Icons.Filled.HourglassTop, WarningOrange, WarningOrangeBg, modifier = Modifier.weight(1f))
            }
        }
        item {
            val expTotal = yearExpenses.sumOf { it.amount }
            val net = yearBills.sumOf { it.billAmount } - expTotal
            Surface(shape = RoundedCornerShape(16.dp), color = SurfaceWhite, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(strings.totalExpenses, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(DateUtils.formatMoney(expTotal, isBn), fontWeight = FontWeight.Bold, color = DangerRed)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(strings.netAfterExpenses, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(DateUtils.formatMoney(net, isBn), fontWeight = FontWeight.Bold, color = NavyPrimary)
                    }
                }
            }
        }

        // Visual Monthly Bar Chart (Compose Canvas)
        item {
            Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.monthByMonthBreakdown, fontWeight = FontWeight.Bold, color = NavyPrimary)
                    Canvas(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                        val barCount = 12
                        val spacing = 8.dp.toPx()
                        val barWidth = ((size.width - spacing * (barCount - 1)) / barCount).coerceAtLeast(4f)
                        monthlyTotals.forEachIndexed { idx, value ->
                            val frac = value.toFloat() / maxVal.toFloat()
                            val barHeight = (frac * (size.height - 8f)).coerceAtLeast(if (value > 0) 6f else 2f)
                            val left = idx * (barWidth + spacing)
                            val top = size.height - barHeight
                            drawRoundRect(
                                color = if (value > 0) RoyalBlue else Color(0xFFE2E8F0),
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = CornerRadius(6f, 6f)
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        (1..12).forEach { m ->
                            Text(
                                text = DateUtils.monthShortName(m, isBn).take(2),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        items((1..12).toList()) { m ->
            val ym = DateUtils.formatIsoMonth(selectedYear, m)
            val mTotal = monthlyTotals[m - 1]
            val mBills = yearBills.filter { it.collectionMonth == ym }
            Surface(shape = RoundedCornerShape(12.dp), color = SurfaceWhite, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(DateUtils.monthName(m, isBn), fontWeight = FontWeight.SemiBold, color = TextDarkNavy)
                    Text("${DateUtils.formatNumber(mBills.size, isBn)} ${strings.billsUnit}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(DateUtils.formatMoney(mTotal, isBn), fontWeight = FontWeight.Bold, color = NavyPrimary)
                }
            }
        }
        item { DeveloperFooter() }
    }
}
