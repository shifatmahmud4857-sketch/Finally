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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AuditLogEntity
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.DangerRedBg
import com.example.ui.theme.InfoIndigo
import com.example.ui.theme.InfoIndigoBg
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenBg
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.DateUtils
import com.example.util.LocalStrings
import kotlinx.coroutines.launch

@Composable
fun EditDeleteHistoryScreen(
    auditLogs: List<AuditLogEntity>,
    onRestoreRecord: suspend (AuditLogEntity) -> Result<Unit>,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    val editLogs = remember(auditLogs) { auditLogs.filter { it.actionType == "EDIT" || it.actionType == "RESTORE" } }
    val deleteLogs = remember(auditLogs) { auditLogs.filter { it.actionType == "DELETE" } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
    ) {
        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = SurfaceWhite,
            contentColor = NavyPrimary
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("${strings.editsTab} (${DateUtils.formatNumber(editLogs.size, isBn)})", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("${strings.deletedTab} (${DateUtils.formatNumber(deleteLogs.size, isBn)})", fontWeight = FontWeight.Bold) }
            )
        }

        val itemsList = if (selectedTab == 0) editLogs else deleteLogs
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { Spacer(modifier = Modifier.height(6.dp)) }

            if (itemsList.isEmpty()) {
                item { EmptyStateView(Icons.Filled.History, strings.noAuditLogs) }
            } else {
                items(itemsList, key = { it.id }) { log ->
                    val badgeBg = when (log.actionType) {
                        "DELETE" -> DangerRedBg
                        "RESTORE" -> SuccessGreenBg
                        else -> InfoIndigoBg
                    }
                    val badgeFg = when (log.actionType) {
                        "DELETE" -> DangerRed
                        "RESTORE" -> SuccessGreen
                        else -> InfoIndigo
                    }

                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                        modifier = Modifier.fillMaxWidth()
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
                                Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                                    Text(
                                        text = "${log.entityType} • ${log.actionType}",
                                        color = badgeFg,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                                Text(
                                    text = DateUtils.formatDisplayDateTime(log.timestamp, isBn),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }

                            Text(
                                text = log.summary,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = TextDarkNavy
                            )
                            HorizontalDivider(color = BorderSlate)
                            Text(
                                text = "${strings.oldValue}: ${log.oldValue}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Text(
                                text = "${strings.newValue}: ${log.newValue}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (log.actionType == "DELETE") DangerRed else SuccessGreen
                            )

                            if (log.actionType == "DELETE") {
                                Spacer(modifier = Modifier.height(4.dp))
                                if (log.isRestored) {
                                    Surface(shape = RoundedCornerShape(10.dp), color = SuccessGreenBg) {
                                        Text(
                                            text = strings.restoredBadge,
                                            color = SuccessGreen,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                } else if (log.snapshotJson.isNotBlank()) {
                                    Button(
                                        onClick = {
                                            scope.launch {
                                                onRestoreRecord(log)
                                                    .onSuccess { onShowMessage(strings.recordRestored) }
                                                    .onFailure { onShowMessage(it.message ?: "Restore failed") }
                                            }
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = RoyalBlue),
                                        modifier = Modifier.height(44.dp)
                                    ) {
                                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(strings.restoreRecord, color = Color.White, fontWeight = FontWeight.Bold)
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
}
