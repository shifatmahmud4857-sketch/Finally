package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.BillEntity
import com.example.ui.components.AddressDropdownField
import com.example.ui.components.BillAmountDropdownField
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.HandoverStatusBadge
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.util.LocalStrings
import kotlinx.coroutines.launch

@Composable
fun BillDetailsScreen(
    billId: Long,
    onLoadBill: suspend (Long) -> BillEntity?,
    onToggleHandover: (BillEntity, Boolean) -> Unit,
    onUpdateBill: suspend (Long, String, String, Int, String) -> Result<Unit>,
    onDeleteBill: suspend (Long) -> Result<Unit>,
    onDeletedBack: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val scope = rememberCoroutineScope()

    var bill by remember { mutableStateOf<BillEntity?>(null) }
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(billId) {
        bill = onLoadBill(billId)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        val current = bill
        if (current == null) {
            EmptyStateView(icon = Icons.Filled.ReceiptLong, message = strings.noBillsFound)
        } else {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = current.customerId,
                            style = MaterialTheme.typography.headlineSmall.copy(
                                fontWeight = FontWeight.Bold,
                                color = NavyPrimary
                            )
                        )
                        HandoverStatusBadge(isHandedOver = current.isHandedOver)
                    }

                    Text(
                        text = DateUtils.formatMoney(current.billAmount, isBn),
                        style = MaterialTheme.typography.displaySmall.copy(
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    )

                    HorizontalDivider(color = BorderSlate)

                    DetailRow(strings.customerName, current.customerName)
                    DetailRow(strings.address, current.address)
                    DetailRow(strings.collectionDate, DateUtils.formatDisplayDate(current.collectionDate, isBn))
                    DetailRow(strings.collectionTime, current.collectionTime)
                    DetailRow(
                        strings.handoverStatus,
                        if (current.isHandedOver) strings.statusHandedOver else strings.statusNotHandedOver
                    )

                    HorizontalDivider(color = BorderSlate)

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.statusHandedOver,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = TextDarkNavy
                        )
                        Switch(
                            checked = current.isHandedOver,
                            onCheckedChange = { checked ->
                                onToggleHandover(current, checked)
                                bill = current.copy(isHandedOver = checked)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = SuccessGreen)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { showEditDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.edit, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { showDeleteDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            Icon(Icons.Filled.Delete, contentDescription = null, tint = DangerRed, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.delete, color = DangerRed, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        DeveloperFooter()
    }

    val current = bill
    if (showEditDialog && current != null) {
        var name by remember { mutableStateOf(current.customerName) }
        var area by remember { mutableStateOf(current.address) }
        var opt by remember {
            mutableStateOf(
                if (current.billAmount in AppConstants.PRESET_BILL_AMOUNTS) current.billAmount.toString()
                else "CUSTOM"
            )
        }
        var custom by remember {
            mutableStateOf(
                if (current.billAmount in AppConstants.PRESET_BILL_AMOUNTS) "" else current.billAmount.toString()
            )
        }
        var date by remember { mutableStateOf(current.collectionDate) }

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.editBill, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        singleLine = true,
                        label = { Text(strings.customerName) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    AddressDropdownField(
                        selectedAddress = area,
                        onAddressSelected = { area = it },
                        label = strings.address
                    )
                    BillAmountDropdownField(
                        selectedAmountOption = opt,
                        customAmountText = custom,
                        onOptionSelected = { opt = it },
                        onCustomAmountChange = { custom = it }
                    )
                    DatePickerRow(
                        selectedIsoDate = date,
                        label = strings.collectionDate,
                        onDateSelected = { date = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = if (opt == "CUSTOM") custom.toIntOrNull() ?: 0 else opt.toIntOrNull() ?: 0
                        if (name.isNotBlank() && amt > 0) {
                            scope.launch {
                                onUpdateBill(current.id, name, area, amt, date).onSuccess {
                                    bill = onLoadBill(current.id)
                                    onShowMessage(strings.save)
                                }
                                showEditDialog = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) {
                    Text(strings.save, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }

    if (showDeleteDialog && current != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.confirmDelete, fontWeight = FontWeight.Bold, color = DangerRed) },
            text = { Text(strings.deleteRecordWarning, color = TextDarkNavy) },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            onDeleteBill(current.id).onSuccess {
                                showDeleteDialog = false
                                onDeletedBack()
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) {
                    Text(strings.delete, color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(strings.cancel, color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = TextDarkNavy
        )
    }
}
