package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.CustomerEntity
import com.example.data.SaveBillResult
import com.example.ui.components.AddressDropdownField
import com.example.ui.components.BillAmountDropdownField
import com.example.ui.components.CustomerIdInputField
import com.example.ui.components.DangerAlertBanner
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.SuccessAlertBanner
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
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
import com.example.ui.theme.WarningOrangeBg
import com.example.util.DateUtils
import com.example.util.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * STRICT REQUIREMENT (Sections 7 & 21):
 * No old bill history is shown on the New Bill Collection page.
 * It is exclusively for collecting a new monthly bill.
 */
@Composable
fun NewBillScreen(
    customers: List<CustomerEntity> = emptyList(),
    onLookupCustomer: suspend (String) -> CustomerEntity?,
    onCollectBill: suspend (
        idSuffix: String,
        name: String,
        address: String,
        billAmount: Int,
        collectionDateIso: String,
        allowSameMonthOverride: Boolean,
        isPaymentGiven: Boolean
    ) -> SaveBillResult,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val customerIdFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    var idSuffix by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var selectedAddress by remember { mutableStateOf(AppConstants.FIXED_AREAS.first()) }
    var amountOption by remember { mutableStateOf("500") }
    var customAmountText by remember { mutableStateOf("") }
    var collectionDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var isPaymentGiven by remember { mutableStateOf(false) }

    var loadedCustomer by remember { mutableStateOf<CustomerEntity?>(null) }
    var nameSearchActive by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf<String?>(null) }
    var showSameMonthDialog by remember { mutableStateOf(false) }

    fun applyCustomerDetails(customer: CustomerEntity, updateId: Boolean, updateName: Boolean) {
        loadedCustomer = customer
        if (updateId) {
            idSuffix = customer.customerId.removePrefix(AppConstants.CUSTOMER_ID_PREFIX)
        }
        if (updateName) {
            customerName = customer.name
        }
        selectedAddress = customer.address
        if (customer.monthlyBillAmount in AppConstants.PRESET_BILL_AMOUNTS) {
            amountOption = customer.monthlyBillAmount.toString()
            customAmountText = ""
        } else {
            amountOption = "CUSTOM"
            customAmountText = customer.monthlyBillAmount.toString()
        }
        errorMsg = null
    }

    // Automatically look up saved customer details when Customer ID changes
    LaunchedEffect(idSuffix) {
        if (idSuffix.isBlank()) {
            loadedCustomer = null
            return@LaunchedEffect
        }
        val found = onLookupCustomer(idSuffix)
        loadedCustomer = found
        if (found != null) {
            nameSearchActive = false
            applyCustomerDetails(found, updateId = false, updateName = true)
        }
    }

    // Match saved active customers by typed name, sorted sequentially by Customer ID
    val matchingCustomers = remember(customers, customerName) {
        val query = customerName.trim()
        if (query.isEmpty()) {
            emptyList()
        } else {
            customers
                .filter { !it.isDeleted && it.name.contains(query, ignoreCase = true) }
                .sortedWith(
                    compareBy<CustomerEntity>(
                        {
                            it.customerId
                                .removePrefix(AppConstants.CUSTOMER_ID_PREFIX)
                                .toIntOrNull() ?: Int.MAX_VALUE
                        },
                        { it.customerId }
                    )
                )
        }
    }

    // Auto-fill customer ID and details when typing a unique exact full name match
    LaunchedEffect(matchingCustomers, nameSearchActive, customerName) {
        if (!nameSearchActive) return@LaunchedEffect
        val query = customerName.trim()
        if (query.isEmpty()) return@LaunchedEffect
        if (matchingCustomers.size == 1 &&
            matchingCustomers.first().name.trim().equals(query, ignoreCase = true) &&
            (idSuffix.isBlank() || loadedCustomer != null)
        ) {
            nameSearchActive = false
            applyCustomerDetails(
                customer = matchingCustomers.first(),
                updateId = true,
                updateName = false
            )
        }
    }

    fun resolvedAmount(): Int {
        return if (amountOption == "CUSTOM") {
            customAmountText.toIntOrNull() ?: 0
        } else {
            amountOption.toIntOrNull() ?: 0
        }
    }

    fun clearForm() {
        idSuffix = ""
        customerName = ""
        selectedAddress = AppConstants.FIXED_AREAS.first()
        amountOption = "500"
        customAmountText = ""
        collectionDate = DateUtils.todayIso()
        isPaymentGiven = false
        loadedCustomer = null
        nameSearchActive = false
        errorMsg = null
    }

    fun submit(allowSameMonthOverride: Boolean) {
        val amount = resolvedAmount()
        if (idSuffix.isBlank() || customerName.isBlank() || selectedAddress.isBlank() || amount <= 0) {
            errorMsg = strings.fillRequiredFields
            successMsg = null
            return
        }
        scope.launch {
            errorMsg = null
            when (val res = onCollectBill(
                idSuffix,
                customerName,
                selectedAddress,
                amount,
                collectionDate,
                allowSameMonthOverride,
                isPaymentGiven
            )) {
                is SaveBillResult.Success -> {
                    val reminderDisplay = DateUtils.formatDisplayDate(res.reminderDate, strings.isBengali)
                    val msg = "${strings.billSavedSuccess} (${strings.reminderScheduledFor} $reminderDisplay)"
                    successMsg = msg
                    onShowMessage(msg)
                    clearForm()
                    scrollState.animateScrollTo(0)
                    delay(80)
                    customerIdFocusRequester.requestFocus()
                    keyboardController?.show()
                }
                is SaveBillResult.DuplicateBill -> {
                    if (res.reason == "SAME_DATE") {
                        errorMsg = strings.duplicateSameDateError
                    } else {
                        showSameMonthDialog = true
                    }
                }
                is SaveBillResult.Error -> {
                    errorMsg = res.message
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Intro banner card
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = SkyBlueSoft,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.NotificationsActive,
                    contentDescription = null,
                    tint = RoyalBlue,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = strings.newBillSubtitle,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = NavyPrimary,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${strings.reminderScheduledFor} ${
                            DateUtils.formatDisplayDate(
                                DateUtils.computeReminderDate(collectionDate),
                                strings.isBengali
                            )
                        }",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalBlue
                    )
                }
            }
        }

        // Main Form Card
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // 1. Customer ID with locked "DI-" prefix
                CustomerIdInputField(
                    suffix = idSuffix,
                    onSuffixChange = {
                        idSuffix = it
                        successMsg = null
                    },
                    label = strings.customerId,
                    hint = strings.customerIdSuffixHint,
                    inputFocusRequester = customerIdFocusRequester
                )

                // Auto-fill status indicator
                if (idSuffix.isNotBlank()) {
                    val found = loadedCustomer
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (found != null) SuccessGreenBg else SkyBlueSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = if (found != null) Icons.Filled.CheckCircle else Icons.Filled.PersonAdd,
                                contentDescription = null,
                                tint = if (found != null) SuccessGreen else RoyalBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (found != null) strings.existingCustomerLoaded else strings.newCustomerWillBeSaved,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = if (found != null) SuccessGreen else NavyPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                        }
                    }
                }

                // 2. Customer Name (with automatic lookup from saved customers)
                OutlinedTextField(
                    value = customerName,
                    onValueChange = {
                        customerName = it
                        nameSearchActive = it.isNotBlank()
                        errorMsg = null
                    },
                    singleLine = true,
                    label = { Text(strings.customerName) },
                    leadingIcon = {
                        Icon(Icons.Filled.Person, contentDescription = null, tint = RoyalBlue)
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RoyalBlue,
                        unfocusedBorderColor = BorderSlate,
                        focusedContainerColor = SurfaceWhite,
                        unfocusedContainerColor = SurfaceWhite
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_name_input")
                )

                // Sequential match list showing Customer ID, Name, and Address
                if (nameSearchActive && customerName.isNotBlank() && matchingCustomers.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, BorderSlate, RoundedCornerShape(14.dp))
                            .background(SurfaceWhite)
                            .testTag("customer_name_suggestions_list")
                    ) {
                        Surface(
                            color = SkyBlueSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.matchingCustomersHint,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                        matchingCustomers.forEachIndexed { index, match ->
                            if (index > 0) {
                                HorizontalDivider(color = BorderSlate)
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        nameSearchActive = false
                                        successMsg = null
                                        applyCustomerDetails(
                                            customer = match,
                                            updateId = true,
                                            updateName = true
                                        )
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("customer_name_match_${match.customerId}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = NavyPrimary
                                ) {
                                    Text(
                                        text = match.customerId,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = PlusJakartaSansFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = match.name,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = TextDarkNavy,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.LocationOn,
                                            contentDescription = null,
                                            tint = TextMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = match.address,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                color = TextSecondary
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

                // 3. Address Dropdown (Exact 9 fixed areas)
                AddressDropdownField(
                    selectedAddress = selectedAddress,
                    onAddressSelected = { selectedAddress = it },
                    label = strings.address
                )

                // 4. Monthly Bill Amount Dropdown (600..1000 + Custom)
                BillAmountDropdownField(
                    selectedAmountOption = amountOption,
                    customAmountText = customAmountText,
                    onOptionSelected = {
                        amountOption = it
                        errorMsg = null
                    },
                    onCustomAmountChange = {
                        customAmountText = it
                        errorMsg = null
                    }
                )

                // 5. Collection Date Picker
                DatePickerRow(
                    selectedIsoDate = collectionDate,
                    label = strings.collectionDate,
                    onDateSelected = {
                        collectionDate = it
                        errorMsg = null
                    }
                )

                // 6. Payment Status Radio Buttons (Yes / No)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, BorderSlate, RoundedCornerShape(14.dp))
                        .background(SurfaceWhite)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.paymentGivenQuestion,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = TextDarkNavy,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (isPaymentGiven) SuccessGreenBg else BackgroundIce)
                                .border(
                                    width = 1.dp,
                                    color = if (isPaymentGiven) SuccessGreen else BorderSlate,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { isPaymentGiven = true }
                                .padding(end = 8.dp)
                                .testTag("payment_given_yes"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isPaymentGiven,
                                onClick = { isPaymentGiven = true },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = SuccessGreen,
                                    unselectedColor = TextMuted
                                )
                            )
                            Text(
                                text = strings.paymentYes,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (isPaymentGiven) SuccessGreen else TextDarkNavy,
                                    fontWeight = if (isPaymentGiven) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (!isPaymentGiven) WarningOrangeBg else BackgroundIce)
                                .border(
                                    width = 1.dp,
                                    color = if (!isPaymentGiven) WarningOrange else BorderSlate,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { isPaymentGiven = false }
                                .padding(end = 8.dp)
                                .testTag("payment_given_no"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = !isPaymentGiven,
                                onClick = { isPaymentGiven = false },
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = WarningOrange,
                                    unselectedColor = TextMuted
                                )
                            )
                            Text(
                                text = strings.paymentNo,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (!isPaymentGiven) WarningOrange else TextDarkNavy,
                                    fontWeight = if (!isPaymentGiven) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }

                errorMsg?.let { DangerAlertBanner(text = it) }
                successMsg?.let { SuccessAlertBanner(text = it) }

                // 6. Action Buttons
                Button(
                    onClick = { submit(allowSameMonthOverride = false) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("confirm_bill_collection_button")
                ) {
                    Icon(Icons.Filled.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.confirmCollection,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }

                OutlinedButton(
                    onClick = { clearForm() },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("clear_bill_form_button")
                ) {
                    Icon(Icons.Filled.Clear, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = strings.clearForm, color = TextDarkNavy)
                }
            }
        }

        DeveloperFooter()
    }

    if (showSameMonthDialog) {
        AlertDialog(
            onDismissRequest = { showSameMonthDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.duplicateSameMonthTitle, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = { Text(strings.duplicateSameMonthMsg, color = TextDarkNavy) },
            confirmButton = {
                Button(
                    onClick = {
                        showSameMonthDialog = false
                        submit(allowSameMonthOverride = true)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue)
                ) {
                    Text(strings.proceedAnyway, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSameMonthDialog = false }) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }
}
