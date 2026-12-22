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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.BillEntity
import com.example.data.CustomerEntity
import com.example.data.NotificationScheduleEntity
import com.example.data.SaveCustomerResult
import com.example.ui.components.AddressDropdownField
import com.example.ui.components.BillAmountDropdownField
import com.example.ui.components.CustomerIdInputField
import com.example.ui.components.DangerAlertBanner
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HandoverStatusBadge
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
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
import kotlinx.coroutines.launch

@Composable
fun CustomerHistoryScreen(
    customers: List<CustomerEntity>,
    bills: List<BillEntity>,
    schedules: List<NotificationScheduleEntity>,
    onAddCustomer: suspend (String, String, String, Int) -> SaveCustomerResult,
    onUpdateCustomer: suspend (String, String, String, Int) -> Result<Unit>,
    onDeleteCustomer: suspend (String) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val scope = rememberCoroutineScope()

    var searchSuffix by remember { mutableStateOf("") }
    var selectedCustomerId by remember { mutableStateOf<String?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var editingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var deletingCustomer by remember { mutableStateOf<CustomerEntity?>(null) }

    val matchingCustomers = remember(customers, searchSuffix) {
        if (searchSuffix.isBlank()) customers
        else customers.filter {
            it.customerId.contains(searchSuffix, ignoreCase = true) ||
                it.name.contains(searchSuffix, ignoreCase = true)
        }
    }

    val activeCustomer = remember(customers, selectedCustomerId, matchingCustomers, searchSuffix) {
        customers.find { it.customerId == selectedCustomerId }
            ?: if (searchSuffix.isNotBlank() && matchingCustomers.size == 1) matchingCustomers.first()
            else null
    }

    val customerBills = remember(bills, activeCustomer) {
        activeCustomer?.let { c -> bills.filter { it.customerId == c.customerId } } ?: emptyList()
    }
    val customerSchedule = remember(schedules, activeCustomer) {
        activeCustomer?.let { c -> schedules.find { it.customerId == c.customerId } }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    CustomerIdInputField(
                        suffix = searchSuffix,
                        onSuffixChange = {
                            searchSuffix = it
                            selectedCustomerId = null
                        },
                        label = strings.searchCustomerId,
                        hint = strings.customerIdSuffixHint
                    )

                    Button(
                        onClick = { showAddDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("add_customer_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.addCustomer, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Selected Customer Detail & Full History
        if (activeCustomer != null) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(8.dp), color = NavyPrimary) {
                                Text(
                                    text = activeCustomer.customerId,
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                            Row {
                                IconButton(onClick = { editingCustomer = activeCustomer }) {
                                    Icon(Icons.Filled.Edit, contentDescription = strings.editCustomer, tint = RoyalBlue)
                                }
                                IconButton(onClick = { deletingCustomer = activeCustomer }) {
                                    Icon(Icons.Filled.Delete, contentDescription = strings.deleteCustomer, tint = DangerRed)
                                }
                            }
                        }

                        Text(
                            text = activeCustomer.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = TextDarkNavy
                        )

                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                            Text(activeCustomer.address, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(12.dp), color = SkyBlueSoft, modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(strings.billAmount, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        DateUtils.formatMoney(activeCustomer.monthlyBillAmount, isBn),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = NavyPrimary)
                                    )
                                }
                            }
                            Surface(shape = RoundedCornerShape(12.dp), color = SkyBlueSoft, modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(strings.totalPaid, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Text(
                                        DateUtils.formatMoney(customerBills.sumOf { it.billAmount }, isBn),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = NavyPrimary)
                                    )
                                }
                            }
                        }

                        if (customerSchedule != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.NotificationsActive, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${strings.nextReminderDate}: ${DateUtils.formatDisplayDate(customerSchedule.reminderDate, isBn)}",
                                    style = MaterialTheme.typography.labelMedium.copy(color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                                )
                            }
                        }

                        TextButton(onClick = { selectedCustomerId = null }) {
                            Text(strings.close, color = TextMuted)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${strings.previousBillHistory} (${DateUtils.formatNumber(customerBills.size, isBn)})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = NavyPrimary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (customerBills.isEmpty()) {
                item {
                    EmptyStateView(icon = Icons.Filled.PersonSearch, message = strings.noBillsFound)
                }
            } else {
                items(customerBills, key = { it.id }) { bill ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = DateUtils.formatMonthYear(bill.collectionMonth, isBn),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextDarkNavy
                                )
                                Text(
                                    text = "${DateUtils.formatDisplayDate(bill.collectionDate, isBn)} • ${bill.collectionTime}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DateUtils.formatMoney(bill.billAmount, isBn),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = NavyPrimary)
                                )
                                HandoverStatusBadge(isHandedOver = bill.isHandedOver)
                            }
                        }
                    }
                }
            }
        } else {
            if (matchingCustomers.isEmpty()) {
                item {
                    EmptyStateView(icon = Icons.Filled.PersonSearch, message = strings.noCustomersFound)
                }
            } else {
                items(matchingCustomers, key = { it.customerId }) { customer ->
                    val count = bills.count { it.customerId == customer.customerId }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedCustomerId = customer.customerId }
                            .testTag("customer_card_${customer.customerId}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = NavyPrimary) {
                                Text(
                                    text = customer.customerId,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = PlusJakartaSansFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = customer.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = TextDarkNavy
                                )
                                Text(
                                    text = customer.address,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = DateUtils.formatMoney(customer.monthlyBillAmount, isBn),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold, color = RoyalBlue)
                                )
                                Text(
                                    text = "${DateUtils.formatNumber(count, isBn)} ${strings.billsUnit}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        item { DeveloperFooter() }
    }

    // Add New Customer Dialog
    if (showAddDialog) {
        var newSuffix by remember { mutableStateOf("") }
        var newName by remember { mutableStateOf("") }
        var newArea by remember { mutableStateOf(AppConstants.FIXED_AREAS.first()) }
        var opt by remember { mutableStateOf("600") }
        var custom by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.addCustomer, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CustomerIdInputField(
                        suffix = newSuffix,
                        onSuffixChange = { newSuffix = it; err = null },
                        label = strings.customerId,
                        hint = strings.customerIdSuffixHint
                    )
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it; err = null },
                        singleLine = true,
                        label = { Text(strings.customerName) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RoyalBlue, unfocusedBorderColor = BorderSlate),
                        modifier = Modifier.fillMaxWidth()
                    )
                    AddressDropdownField(selectedAddress = newArea, onAddressSelected = { newArea = it }, label = strings.address)
                    BillAmountDropdownField(
                        selectedAmountOption = opt,
                        customAmountText = custom,
                        onOptionSelected = { opt = it },
                        onCustomAmountChange = { custom = it }
                    )
                    err?.let { DangerAlertBanner(it) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = if (opt == "CUSTOM") custom.toIntOrNull() ?: 0 else opt.toIntOrNull() ?: 0
                        scope.launch {
                            when (val res = onAddCustomer(newSuffix, newName, newArea, amt)) {
                                SaveCustomerResult.Success -> {
                                    onShowMessage(strings.customerAddedSuccess)
                                    showAddDialog = false
                                }
                                SaveCustomerResult.DuplicateId -> err = strings.duplicateCustomerIdWarning
                                is SaveCustomerResult.Error -> err = res.message
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) {
                    Text(strings.save, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }

    // Edit Customer Dialog
    val editing = editingCustomer
    if (editing != null) {
        var name by remember { mutableStateOf(editing.name) }
        var area by remember { mutableStateOf(editing.address) }
        var opt by remember {
            mutableStateOf(
                if (editing.monthlyBillAmount in AppConstants.PRESET_BILL_AMOUNTS) editing.monthlyBillAmount.toString()
                else "CUSTOM"
            )
        }
        var custom by remember {
            mutableStateOf(
                if (editing.monthlyBillAmount in AppConstants.PRESET_BILL_AMOUNTS) "" else editing.monthlyBillAmount.toString()
            )
        }
        AlertDialog(
            onDismissRequest = { editingCustomer = null },
            containerColor = SurfaceWhite,
            title = { Text("${strings.editCustomer} (${editing.customerId})", fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true, label = { Text(strings.customerName) }, modifier = Modifier.fillMaxWidth())
                    AddressDropdownField(selectedAddress = area, onAddressSelected = { area = it }, label = strings.address)
                    BillAmountDropdownField(selectedAmountOption = opt, customAmountText = custom, onOptionSelected = { opt = it }, onCustomAmountChange = { custom = it })
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = if (opt == "CUSTOM") custom.toIntOrNull() ?: 0 else opt.toIntOrNull() ?: 0
                        if (name.isNotBlank() && amt > 0) {
                            scope.launch {
                                onUpdateCustomer(editing.customerId, name, area, amt)
                                onShowMessage(strings.save)
                                editingCustomer = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) {
                    Text(strings.save, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingCustomer = null }) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }

    // Delete Customer Dialog
    val deleting = deletingCustomer
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deletingCustomer = null },
            containerColor = SurfaceWhite,
            title = { Text(strings.confirmDelete, fontWeight = FontWeight.Bold, color = DangerRed) },
            text = { Text("${deleting.customerId} - ${deleting.name}\n\n${strings.deleteRecordWarning}", color = TextDarkNavy) },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            onDeleteCustomer(deleting.customerId)
                            selectedCustomerId = null
                            deletingCustomer = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text(strings.delete, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCustomer = null }) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }
}
