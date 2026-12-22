package com.example.ui.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoneyOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.AddCard
import androidx.compose.material.icons.outlined.AssignmentTurnedIn
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AppConstants
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.util.LocalStrings

object Routes {
    const val DASHBOARD = "dashboard"
    const val NEW_BILL = "new_bill"
    const val ALL_BILLS = "all_bills"
    const val BILL_DETAILS = "bill_details/{billId}"
    const val DAILY_REPORT = "daily_report"
    const val MONTHLY_REPORT = "monthly_report"
    const val CUSTOMER_HISTORY = "customer_history"
    const val YEARLY_HISTORY = "yearly_history"
    const val OFFICE_HANDOVER = "office_handover"
    const val PDF_REPORTS = "pdf_reports"
    const val EXPENSES = "expenses"
    const val SETTINGS = "settings"
    const val EDIT_DELETE_HISTORY = "edit_delete_history"

    fun billDetails(billId: Long) = "bill_details/$billId"
}

data class DrawerItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun BillCollectDrawerContent(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val strings = LocalStrings.current

    val items = listOf(
        DrawerItem(Routes.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard),
        DrawerItem(Routes.NEW_BILL, strings.navNewBill, Icons.Filled.AddCard),
        DrawerItem(Routes.ALL_BILLS, strings.navAllBills, Icons.Filled.ReceiptLong),
        DrawerItem(Routes.DAILY_REPORT, strings.navDailyReport, Icons.Filled.Today),
        DrawerItem(Routes.MONTHLY_REPORT, strings.navMonthlyReport, Icons.Filled.CalendarMonth),
        DrawerItem(Routes.CUSTOMER_HISTORY, strings.navCustomerHistory, Icons.Filled.History),
        DrawerItem(Routes.YEARLY_HISTORY, strings.navYearlyHistory, Icons.Filled.BarChart),
        DrawerItem(Routes.OFFICE_HANDOVER, strings.navOfficeHandover, Icons.Filled.AssignmentTurnedIn),
        DrawerItem(Routes.PDF_REPORTS, strings.navPdfReports, Icons.Filled.PictureAsPdf),
        DrawerItem(Routes.EXPENSES, strings.navExpenses, Icons.Filled.MoneyOff),
        DrawerItem(Routes.SETTINGS, strings.navSettings, Icons.Filled.Settings)
    )

    ModalDrawerSheet(
        drawerContainerColor = SurfaceWhite,
        modifier = Modifier.width(292.dp).fillMaxHeight()
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            // Navy Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(colors = listOf(NavyDeep, NavyPrimary, RoyalBlue))
                    )
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(horizontal = 20.dp, vertical = 22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Wifi, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
                    }
                    Text(
                        text = strings.appName,
                        color = Color.White,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = strings.tagline,
                        color = Color.White.copy(alpha = 0.8f),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            // Menu items
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                items.forEach { item ->
                    val selected = currentRoute == item.route
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) SkyBlueSoft else Color.Transparent,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onNavigate(item.route) }
                            .testTag("drawer_item_${item.route}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = if (selected) RoyalBlue else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Text(
                                text = item.label,
                                color = if (selected) NavyPrimary else TextDarkNavy,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderSlate)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(strings.developerBy, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Text(AppConstants.DEVELOPER_NAME, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, color = NavyPrimary))
                Text("${strings.contact} ${AppConstants.DEVELOPER_CONTACT}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
    }
}

@Composable
fun BillCollectBottomBar(
    currentRoute: String,
    onNavigate: (String) -> Unit
) {
    val strings = LocalStrings.current

    data class NavTab(
        val route: String,
        val label: String,
        val selectedIcon: ImageVector,
        val unselectedIcon: ImageVector
    )

    val tabs = listOf(
        NavTab(Routes.DASHBOARD, strings.navDashboard, Icons.Filled.Dashboard, Icons.Outlined.Dashboard),
        NavTab(Routes.NEW_BILL, strings.navNewBill, Icons.Filled.AddCard, Icons.Outlined.AddCard),
        NavTab(Routes.OFFICE_HANDOVER, strings.navOfficeHandover, Icons.Filled.AssignmentTurnedIn, Icons.Outlined.AssignmentTurnedIn),
        NavTab(Routes.ALL_BILLS, strings.navAllBills, Icons.Filled.ReceiptLong, Icons.Outlined.ReceiptLong)
    )

    NavigationBar(
        containerColor = SurfaceWhite,
        tonalElevation = 6.dp,
        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
    ) {
        tabs.forEach { tab ->
            val selected = currentRoute == tab.route
            NavigationBarItem(
                selected = selected,
                onClick = { onNavigate(tab.route) },
                icon = {
                    Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label
                    )
                },
                label = {
                    Text(
                        text = tab.label,
                        maxLines = 1,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = NavyPrimary,
                    selectedTextColor = NavyPrimary,
                    indicatorColor = SkyBlueSoft,
                    unselectedIconColor = TextMuted,
                    unselectedTextColor = TextMuted
                ),
                modifier = Modifier.testTag("bottom_nav_${tab.route}")
            )
        }
    }
}
