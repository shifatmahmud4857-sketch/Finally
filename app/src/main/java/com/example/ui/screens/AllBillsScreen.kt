package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BillEntity
import com.example.ui.components.AddressDropdownField
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HandoverStatusBadge
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.PlusJakartaSansFontFamily
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.util.LocalStrings

@Composable
fun AllBillsScreen(
    bills: List<BillEntity>,
    onBillClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali

    var query by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf(strings.allAreas) }
    var dateMode by remember { mutableStateOf("ALL") } // ALL | DATE | MONTH | YEAR
    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var selectedMonth by remember { mutableStateOf(DateUtils.currentMonthIso()) }
    var selectedYear by remember { mutableStateOf(DateUtils.currentYear().toString()) }

    val availableYears = remember(bills) {
        (bills.map { it.collectionYear } + DateUtils.currentYear().toString()).distinct().sortedDescending()
    }

    val filteredBills = remember(bills, query, selectedArea, dateMode, selectedDate, selectedMonth, selectedYear, strings.allAreas) {
        bills.filter { b ->
            val q = query.trim()
            val matchesQuery = q.isEmpty() ||
                b.customerId.contains(q, ignoreCase = true) ||
                b.customerName.contains(q, ignoreCase = true)
            val matchesArea = selectedArea == strings.allAreas || b.address == selectedArea
            val matchesDate = when (dateMode) {
                "DATE" -> b.collectionDate == selectedDate
                "MONTH" -> b.collectionMonth == selectedMonth
                "YEAR" -> b.collectionYear == selectedYear
                else -> true
            }
            matchesQuery && matchesArea && matchesDate
        }
    }

    val totalAmount = remember(filteredBills) { filteredBills.sumOf { it.billAmount } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        placeholder = { Text(strings.searchByIdOrName, color = TextMuted) },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = RoyalBlue) },
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { query = "" }) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear search")
                                }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = BorderSlate
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("all_bills_search_input")
                    )

                    AddressDropdownField(
                        selectedAddress = selectedArea,
                        onAddressSelected = { selectedArea = it },
                        label = strings.address,
                        includeAllOption = true,
                        allOptionLabel = strings.allAreas
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "ALL" to if (isBn) "সব" else "All",
                            "DATE" to strings.filterByDate,
                            "MONTH" to strings.filterByMonth,
                            "YEAR" to strings.filterByYear
                        ).forEach { (mode, label) ->
                            FilterChip(
                                selected = dateMode == mode,
                                onClick = { dateMode = mode },
                                label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = NavyPrimary,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    when (dateMode) {
                        "DATE" -> DatePickerRow(
                            selectedIsoDate = selectedDate,
                            label = strings.filterByDate,
                            onDateSelected = { selectedDate = it }
                        )
                        "MONTH" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { selectedMonth = DateUtils.shiftMonth(selectedMonth, -1) }) {
                                    Text("◀", color = RoyalBlue, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    text = DateUtils.formatMonthYear(selectedMonth, isBn),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = NavyPrimary
                                )
                                TextButton(onClick = { selectedMonth = DateUtils.shiftMonth(selectedMonth, 1) }) {
                                    Text("▶", color = RoyalBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        "YEAR" -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                availableYears.take(4).forEach { yr ->
                                    FilterChip(
                                        selected = selectedYear == yr,
                                        onClick = { selectedYear = yr },
                                        label = { Text(if (isBn) DateUtils.toBengaliDigits(yr) else yr) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = RoyalBlue,
                                            selectedLabelColor = Color.White
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // Summary bar
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SkyBlueSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${strings.totalShown} ${DateUtils.formatNumber(filteredBills.size, isBn)} ${strings.billsUnit}",
                                style = MaterialTheme.typography.labelMedium.copy(color = NavyPrimary)
                            )
                            Text(
                                text = DateUtils.formatMoney(totalAmount, isBn),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NavyPrimary
                                )
                            )
                        }
                    }
                }
            }
        }

        if (filteredBills.isEmpty()) {
            item {
                EmptyStateView(icon = Icons.Filled.ReceiptLong, message = strings.noBillsFound)
            }
        } else {
            items(filteredBills, key = { it.id }) { bill ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onBillClick(bill.id) }
                        .testTag("bill_card_${bill.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(shape = RoundedCornerShape(8.dp), color = NavyPrimary) {
                                    Text(
                                        text = bill.customerId,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                HandoverStatusBadge(isHandedOver = bill.isHandedOver)
                            }
                            Text(
                                text = DateUtils.formatMoney(bill.billAmount, isBn),
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = NavyPrimary
                                )
                            )
                        }

                        Text(
                            text = bill.customerName,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextDarkNavy
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(14.dp))
                                Text(bill.address, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.CalendarToday, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                                    Text(DateUtils.formatDisplayDate(bill.collectionDate, isBn), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Icon(Icons.Filled.AccessTime, contentDescription = null, tint = TextMuted, modifier = Modifier.size(12.dp))
                                    Text(bill.collectionTime, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { DeveloperFooter() }
    }
}
