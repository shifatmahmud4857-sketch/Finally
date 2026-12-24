package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.data.BillEntity
import com.example.ui.components.CustomerIdInputField
import com.example.ui.components.DatePickerRow
import com.example.ui.components.DeveloperFooter
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.util.DateUtils
import com.example.util.LocalStrings
import com.example.util.PdfReportGenerator
import kotlinx.coroutines.launch

@Composable
fun PdfReportsScreen(
    bills: List<BillEntity>,
    username: String,
    onSavePdf: suspend (PdfReportGenerator.ReportContent, Uri) -> Result<Unit>,
    onSharePdf: suspend (PdfReportGenerator.ReportContent) -> Result<Intent>,
    onPrintPdf: suspend (PdfReportGenerator.ReportContent) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedType by remember { mutableStateOf("DAILY") } // DAILY | WEEKLY | MONTHLY | YEARLY | HANDOVER | CUSTOMER
    var selectedDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var selectedMonth by remember { mutableStateOf(DateUtils.currentMonthIso()) }
    var selectedYear by remember { mutableIntStateOf(DateUtils.currentYear()) }
    var customerSuffix by remember { mutableStateOf("") }

    val weekStart = remember(selectedDate) { DateUtils.shiftDate(selectedDate, -6) }

    val reportContent = remember(selectedType, selectedDate, weekStart, selectedMonth, selectedYear, customerSuffix, bills, isBn, username) {
        val targetBills = when (selectedType) {
            "DAILY", "HANDOVER" -> bills.filter { it.collectionDate == selectedDate }
            "WEEKLY" -> bills.filter { it.collectionDate in weekStart..selectedDate }
            "MONTHLY" -> bills.filter { it.collectionMonth == selectedMonth }
            "YEARLY" -> bills.filter { it.collectionYear == selectedYear.toString() }
            "CUSTOMER" -> {
                val id = AppConstants.CUSTOMER_ID_PREFIX + customerSuffix.trim()
                if (customerSuffix.isBlank()) bills else bills.filter { it.customerId.equals(id, ignoreCase = true) }
            }
            else -> bills
        }
        val title = when (selectedType) {
            "DAILY" -> strings.reportDaily
            "WEEKLY" -> strings.reportWeekly
            "MONTHLY" -> strings.reportMonthly
            "YEARLY" -> strings.reportYearly
            "HANDOVER" -> strings.reportOfficeHandover
            else -> strings.reportCustomerHistory
        }
        val subtitle = when (selectedType) {
            "DAILY", "HANDOVER" -> "${strings.collectionDate}: ${DateUtils.formatDisplayDate(selectedDate, isBn)}"
            "WEEKLY" -> "${strings.selectedWeekRange}: ${DateUtils.formatDisplayDate(weekStart, isBn)} – ${DateUtils.formatDisplayDate(selectedDate, isBn)}"
            "MONTHLY" -> "${strings.filterByMonth}: ${DateUtils.formatMonthYear(selectedMonth, isBn)}"
            "YEARLY" -> "${strings.filterByYear}: ${if (isBn) DateUtils.toBengaliDigits(selectedYear.toString()) else selectedYear}"
            else -> "${strings.customerId}: ${AppConstants.CUSTOMER_ID_PREFIX}$customerSuffix"
        }
        val handed = targetBills.filter { it.isHandedOver }.sumOf { it.billAmount }
        val pending = targetBills.filter { !it.isHandedOver }.sumOf { it.billAmount }
        val paidCount = targetBills.count { it.isPaymentGiven }
        val unpaidCount = targetBills.count { !it.isPaymentGiven }
        val summary = listOf(
            strings.totalCollected to DateUtils.formatMoney(targetBills.sumOf { it.billAmount }, isBn),
            strings.totalBillsCollected to "${DateUtils.formatNumber(targetBills.size, isBn)} ${strings.billsUnit}",
            strings.payingCustomers to "${DateUtils.formatNumber(targetBills.map { it.customerId }.distinct().size, isBn)} ${strings.customersUnit}",
            strings.totalHandedOver to DateUtils.formatMoney(handed, isBn),
            strings.totalHandoverPending to DateUtils.formatMoney(pending, isBn),
            strings.paymentCompletedBadge to "${DateUtils.formatNumber(paidCount, isBn)} ${strings.billsUnit}",
            strings.paymentRequiredBadge to "${DateUtils.formatNumber(unpaidCount, isBn)} ${strings.billsUnit}"
        )
        PdfReportGenerator.ReportContent(
            fileName = "BillCollect_${selectedType}_${DateUtils.todayIso()}.pdf",
            title = title,
            subtitle = subtitle,
            summaryPairs = summary,
            bills = targetBills,
            isBengali = isBn,
            username = username
        )
    }

    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onSavePdf(reportContent, uri)
                    .onSuccess { onShowMessage(strings.pdfSavedSuccess) }
                    .onFailure { onShowMessage(it.message ?: "PDF save failed") }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = RoundedCornerShape(16.dp), color = SkyBlueSoft, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(24.dp))
                Text(strings.pdfReportsSubtitle, color = NavyPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(12.dp)) {
                listOf(
                    "DAILY" to strings.reportDaily,
                    "WEEKLY" to strings.reportWeekly,
                    "MONTHLY" to strings.reportMonthly,
                    "YEARLY" to strings.reportYearly,
                    "HANDOVER" to strings.reportOfficeHandover,
                    "CUSTOMER" to strings.reportCustomerHistory
                ).forEach { (key, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = key }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedType == key,
                            onClick = { selectedType = key },
                            colors = RadioButtonDefaults.colors(selectedColor = RoyalBlue)
                        )
                        Text(label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = TextDarkNavy)
                    }
                }
            }
        }

        Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                when (selectedType) {
                    "DAILY", "HANDOVER" -> DatePickerRow(selectedIsoDate = selectedDate, label = strings.collectionDate, onDateSelected = { selectedDate = it })
                    "WEEKLY" -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { selectedDate = DateUtils.shiftDate(selectedDate, -7) }) { Text("◀", color = RoyalBlue) }
                        Text(
                            "${DateUtils.formatDisplayDate(weekStart, isBn)} – ${DateUtils.formatDisplayDate(selectedDate, isBn)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = NavyPrimary
                        )
                        TextButton(onClick = { selectedDate = DateUtils.shiftDate(selectedDate, 7) }) { Text("▶", color = RoyalBlue) }
                    }
                    "MONTHLY" -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { selectedMonth = DateUtils.shiftMonth(selectedMonth, -1) }) { Text("◀", color = RoyalBlue) }
                        Text(DateUtils.formatMonthYear(selectedMonth, isBn), fontWeight = FontWeight.Bold, color = NavyPrimary)
                        TextButton(onClick = { selectedMonth = DateUtils.shiftMonth(selectedMonth, 1) }) { Text("▶", color = RoyalBlue) }
                    }
                    "YEARLY" -> Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = { selectedYear-- }) { Text("◀", color = RoyalBlue) }
                        Text(if (isBn) DateUtils.toBengaliDigits(selectedYear.toString()) else selectedYear.toString(), fontWeight = FontWeight.Bold, color = NavyPrimary)
                        TextButton(onClick = { selectedYear++ }) { Text("▶", color = RoyalBlue) }
                    }
                    "CUSTOMER" -> CustomerIdInputField(
                        suffix = customerSuffix,
                        onSuffixChange = { customerSuffix = it },
                        label = strings.customerId,
                        hint = strings.customerIdSuffixHint
                    )
                }

                // Preview summary
                Text(strings.reportPreviewSummary, fontWeight = FontWeight.Bold, color = NavyPrimary)
                Text(
                    "${reportContent.bills.size} ${strings.billsUnit} • ${DateUtils.formatMoney(reportContent.bills.sumOf { it.billAmount }, isBn)}",
                    style = MaterialTheme.typography.titleMedium.copy(color = RoyalBlue, fontWeight = FontWeight.Bold)
                )
                Text(reportContent.subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                val previewPaid = reportContent.bills.count { it.isPaymentGiven }
                val previewUnpaid = reportContent.bills.count { !it.isPaymentGiven }
                Text(
                    "${strings.paymentCompletedBadge}: ${DateUtils.formatNumber(previewPaid, isBn)}  •  ${strings.paymentRequiredBadge}: ${DateUtils.formatNumber(previewUnpaid, isBn)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = TextDarkNavy
                )

                Button(
                    onClick = { savePdfLauncher.launch(reportContent.fileName) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_pdf_button")
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.savePdf, color = Color.White, fontWeight = FontWeight.Bold)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                onSharePdf(reportContent)
                                    .onSuccess { intent -> context.startActivity(Intent.createChooser(intent, strings.sharePdf)) }
                                    .onFailure { onShowMessage(it.message ?: "Share failed") }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("share_pdf_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.sharePdf, color = NavyPrimary, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                onPrintPdf(reportContent)
                                    .onFailure { onShowMessage(it.message ?: "Print failed") }
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("print_pdf_button")
                    ) {
                        Icon(Icons.Filled.Print, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.printPdf, color = NavyPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        DeveloperFooter()
    }
}
