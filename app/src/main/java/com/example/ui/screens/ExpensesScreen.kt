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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.ExpenseEntity
import com.example.ui.components.DangerAlertBanner
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.components.SuccessAlertBanner
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.util.LocalStrings
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    expenses: List<ExpenseEntity>,
    onAddExpense: suspend (String, String, String, Int) -> Result<Long>,
    onUpdateExpense: suspend (Long, String, String, String, Int) -> Result<Unit>,
    onDeleteExpense: suspend (Long) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val scope = rememberCoroutineScope()
    val categories = if (isBn) AppConstants.EXPENSE_CATEGORIES_BN else AppConstants.EXPENSE_CATEGORIES_EN

    var date by remember { mutableStateOf(DateUtils.todayIso()) }
    var category by remember(isBn) { mutableStateOf(categories.first()) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var description by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var errMsg by remember { mutableStateOf<String?>(null) }
    var okMsg by remember { mutableStateOf<String?>(null) }

    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var deletingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val currentMonth = DateUtils.currentMonthIso()
    val monthTotal = remember(expenses, currentMonth) {
        expenses.filter { it.expenseMonth == currentMonth }.sumOf { it.amount }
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
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.addExpense,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyPrimary
                    )

                    DatePickerRow(
                        selectedIsoDate = date,
                        label = strings.expenseDate,
                        onDateSelected = { date = it }
                    )

                    ExposedDropdownMenuBox(
                        expanded = categoryExpanded,
                        onExpandedChange = { categoryExpanded = !categoryExpanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text(strings.expenseCategory) },
                            trailingIcon = { Icon(Icons.Filled.KeyboardArrowDown, contentDescription = null) },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = RoyalBlue,
                                unfocusedBorderColor = BorderSlate
                            ),
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = categoryExpanded,
                            onDismissRequest = { categoryExpanded = false },
                            containerColor = SurfaceWhite
                        ) {
                            categories.forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat, color = TextDarkNavy) },
                                    onClick = {
                                        category = cat
                                        categoryExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it; errMsg = null },
                        label = { Text(strings.expenseDescription) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = BorderSlate
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("expense_desc_input")
                    )

                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() }.take(7); errMsg = null },
                        singleLine = true,
                        label = { Text(strings.expenseAmount) },
                        prefix = { Text("৳ ", fontWeight = FontWeight.Bold, color = NavyPrimary) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = BorderSlate
                        ),
                        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input")
                    )

                    errMsg?.let { DangerAlertBanner(it) }
                    okMsg?.let { SuccessAlertBanner(it) }

                    Button(
                        onClick = {
                            val amt = amountText.toIntOrNull() ?: 0
                            if (amt <= 0 || description.isBlank()) {
                                errMsg = strings.fillRequiredFields
                                okMsg = null
                                return@Button
                            }
                            scope.launch {
                                onAddExpense(date, category, description, amt).onSuccess {
                                    okMsg = strings.expenseSavedSuccess
                                    onShowMessage(strings.expenseSavedSuccess)
                                    description = ""
                                    amountText = ""
                                    errMsg = null
                                }.onFailure { errMsg = it.message }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("save_expense_button")
                    ) {
                        Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.saveExpense, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = DangerRedBg, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${strings.thisMonthExpenses} (${DateUtils.formatMonthYear(currentMonth, isBn)})",
                        style = MaterialTheme.typography.labelMedium.copy(color = DangerRed, fontWeight = FontWeight.SemiBold)
                    )
                    Text(
                        DateUtils.formatMoney(monthTotal, isBn),
                        style = MaterialTheme.typography.titleMedium.copy(color = DangerRed, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }

        if (expenses.isEmpty()) {
            item { EmptyStateView(Icons.Filled.MoneyOff, strings.noExpensesYet) }
        } else {
            items(expenses, key = { it.id }) { exp ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(exp.category, fontWeight = FontWeight.Bold, color = NavyPrimary)
                            Text(exp.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            Text(
                                DateUtils.formatDisplayDate(exp.expenseDate, isBn),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Text(
                            DateUtils.formatMoney(exp.amount, isBn),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold, color = DangerRed)
                        )
                        IconButton(onClick = { editingExpense = exp }) {
                            Icon(Icons.Filled.Edit, contentDescription = strings.edit, tint = RoyalBlue)
                        }
                        IconButton(onClick = { deletingExpense = exp }) {
                            Icon(Icons.Filled.Delete, contentDescription = strings.delete, tint = DangerRed)
                        }
                    }
                }
            }
        }
        item { DeveloperFooter() }
    }

    val editing = editingExpense
    if (editing != null) {
        var eDate by remember { mutableStateOf(editing.expenseDate) }
        var eCat by remember { mutableStateOf(editing.category) }
        var eDesc by remember { mutableStateOf(editing.description) }
        var eAmt by remember { mutableStateOf(editing.amount.toString()) }
        AlertDialog(
            onDismissRequest = { editingExpense = null },
            containerColor = SurfaceWhite,
            title = { Text(strings.editExpense, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DatePickerRow(selectedIsoDate = eDate, label = strings.expenseDate, onDateSelected = { eDate = it })
                    OutlinedTextField(value = eCat, onValueChange = { eCat = it }, label = { Text(strings.expenseCategory) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = eDesc, onValueChange = { eDesc = it }, label = { Text(strings.expenseDescription) }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(
                        value = eAmt,
                        onValueChange = { eAmt = it.filter { ch -> ch.isDigit() } },
                        label = { Text(strings.expenseAmount) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = eAmt.toIntOrNull() ?: 0
                        if (amt > 0 && eDesc.isNotBlank()) {
                            scope.launch {
                                onUpdateExpense(editing.id, eDate, eCat, eDesc, amt)
                                editingExpense = null
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { editingExpense = null }) { Text(strings.cancel, color = TextMuted) }
            }
        )
    }

    val deleting = deletingExpense
    if (deleting != null) {
        AlertDialog(
            onDismissRequest = { deletingExpense = null },
            containerColor = SurfaceWhite,
            title = { Text(strings.confirmDelete, fontWeight = FontWeight.Bold, color = DangerRed) },
            text = { Text("${deleting.category} - ${deleting.description}\n\n${strings.deleteRecordWarning}") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            onDeleteExpense(deleting.id)
                            deletingExpense = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerRed)
                ) { Text(strings.delete, color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { deletingExpense = null }) { Text(strings.cancel, color = TextMuted) }
            }
        )
    }
}
