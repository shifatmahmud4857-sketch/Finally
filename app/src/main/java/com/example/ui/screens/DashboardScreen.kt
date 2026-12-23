package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.DashboardMetrics
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.MetricStatCard
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBg
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.RoyalBlueBright
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TealAccent
import com.example.ui.theme.TealAccentBg
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningOrangeBg
import com.example.util.DateUtils
import com.example.util.LocalStrings

@Composable
fun DashboardScreen(
    metrics: DashboardMetrics,
    onNewBillClick: () -> Unit,
    onOfficeHandoverClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali

    val monthlyProgress = if (metrics.thisMonthTotalCollection > 0) {
        (metrics.thisMonthHandedOverAmount.toFloat() / metrics.thisMonthTotalCollection.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Hero Blue Gradient Collection Card (Metrics #1 & #2)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(NavyDeep, NavyPrimary, RoyalBlueBright)
                    )
                )
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = strings.todayTotalCollection,
                            color = Color.White.copy(alpha = 0.82f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = DateUtils.formatMoney(metrics.todayTotalCollection, isBn),
                            color = Color.White,
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 32.sp
                            )
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AccountBalanceWallet,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }

                // Today date pill + Monthly collection summary row
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = strings.thisMonthCollection,
                                color = Color.White.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = DateUtils.formatMoney(metrics.thisMonthTotalCollection, isBn),
                                color = Color.White,
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color.White.copy(alpha = 0.22f)
                        ) {
                            Text(
                                text = DateUtils.formatDisplayDate(DateUtils.todayIso(), isBn),
                                color = Color.White,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                // Two Main Quick Action Buttons on Dashboard
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onNewBillClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = NavyPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_new_bill_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.newBillBtn,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                    Button(
                        onClick = onOfficeHandoverClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White.copy(alpha = 0.22f),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("dashboard_office_handover_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AssignmentTurnedIn,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.officeHandoverBtn,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Row 1: Card 1 (Total saved customers) & Card 2 (Today's new bills paid)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricStatCard(
                title = strings.totalSavedCustomers,
                value = "${DateUtils.formatNumber(metrics.totalCustomersCount, isBn)} ${strings.customersUnit}",
                icon = Icons.Filled.Groups,
                accentColor = RoyalBlue,
                accentBg = SkyBlueSoft,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_card_1_total_customers")
            )
            MetricStatCard(
                title = strings.todayNewBillsPaid,
                value = "${DateUtils.formatNumber(metrics.todayPayingCustomersCount, isBn)} ${strings.customersUnit}",
                icon = Icons.Filled.TrendingUp,
                accentColor = TealAccent,
                accentBg = TealAccentBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_card_2_today_new_bills")
            )
        }

        // Row 2: Card 3 (Today's total bill amount) & Card 4 (Today's office handover)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricStatCard(
                title = strings.todayTotalBillAmount,
                value = DateUtils.formatMoney(metrics.todayTotalCollection, isBn),
                icon = Icons.Filled.AccountBalanceWallet,
                accentColor = InfoIndigo,
                accentBg = InfoIndigoBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_card_3_today_total_amount")
            )
            MetricStatCard(
                title = strings.todayOfficeHandoverLabel,
                value = DateUtils.formatMoney(metrics.todayOfficeHandoverAmount, isBn),
                icon = Icons.Filled.CheckCircle,
                accentColor = SuccessGreen,
                accentBg = SuccessGreenBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_card_4_today_office_handover")
            )
        }

        // Row 3: Card 5 (This month's total bill amount) & Card 6 (This month's pending office handover)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricStatCard(
                title = strings.thisMonthTotalBillAmount,
                value = DateUtils.formatMoney(metrics.thisMonthTotalCollection, isBn),
                icon = Icons.Filled.ReceiptLong,
                accentColor = NavyPrimary,
                accentBg = SkyBlueSoft,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_card_5_month_total_amount")
            )
            MetricStatCard(
                title = strings.thisMonthPendingHandoverLabel,
                value = DateUtils.formatMoney(metrics.thisMonthPendingHandoverAmount, isBn),
                icon = Icons.Filled.PendingActions,
                accentColor = WarningOrange,
                accentBg = WarningOrangeBg,
                modifier = Modifier
                    .weight(1f)
                    .testTag("dashboard_card_6_month_pending_handover")
            )
        }

        // Metric #8: Office Handover Summary Card
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.officeHandoverSummary,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = TextDarkNavy
                    )
                    Surface(shape = RoundedCornerShape(12.dp), color = SkyBlueSoft) {
                        Text(
                            text = DateUtils.formatMonthYear(DateUtils.currentMonthIso(), isBn),
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = RoyalBlue,
                                fontWeight = FontWeight.SemiBold
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { monthlyProgress },
                    color = SuccessGreen,
                    trackColor = WarningOrangeBg,
                    strokeCap = StrokeCap.Round,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(8.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = strings.handedOverLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = DateUtils.formatMoney(metrics.thisMonthHandedOverAmount, isBn),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = SuccessGreen,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = strings.pendingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                        Text(
                            text = DateUtils.formatMoney(metrics.thisMonthPendingHandoverAmount, isBn),
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = WarningOrange,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }

        // Extra helpful overview strip: Customers, Monthly Expenses & Active Reminders
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.CalendarMonth,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.totalCustomers,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Text(
                        text = "${DateUtils.formatNumber(metrics.totalCustomersCount, isBn)} ${strings.customersUnit}",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = TextDarkNavy
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Filled.MoneyOff,
                            contentDescription = null,
                            tint = DangerRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.thisMonthExpenses,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                    Text(
                        text = DateUtils.formatMoney(metrics.thisMonthExpenseTotal, isBn),
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = DangerRed
                    )
                }

                OutlinedButton(
                    onClick = onAddExpenseClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("dashboard_add_expense_button")
                ) {
                    Text(
                        text = strings.addExpenseBtn,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = NavyPrimary
                    )
                }
            }
        }

        if (metrics.activeRemindersCount > 0) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SkyBlueSoft,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = if (isBn) {
                            "${DateUtils.formatNumber(metrics.activeRemindersCount, true)} জন গ্রাহকের মাসিক রিমাইন্ডার সক্রিয় আছে"
                        } else {
                            "${metrics.activeRemindersCount} active monthly customer reminders scheduled"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = NavyPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }
        }

        DeveloperFooter()
    }
}
