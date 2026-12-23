package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Password
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Timer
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.AppConstants
import com.example.data.AppPrefsState
import com.example.data.BackupManager
import com.example.ui.components.DangerAlertBanner
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.PatternLockPad
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.DangerRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.WarningOrangeBg
import com.example.util.DateUtils
import com.example.util.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: AppPrefsState,
    onSetLanguage: (String) -> Unit,
    onChangePassword: suspend (String, String?, String) -> Boolean,
    onChangePin: suspend (String, String) -> Boolean,
    onUpdatePattern: suspend (String, String) -> Boolean,
    onSetPatternEnabled: (Boolean) -> Unit,
    onSetShowPatternPath: (Boolean) -> Unit,
    onClearPattern: suspend (String) -> Boolean,
    onSetAutoLockSeconds: (Int) -> Unit,
    onUpdateNotificationSettings: (Boolean, Int, Int) -> Unit,
    onSendTestNotification: () -> Unit,
    onRescheduleReminders: (String) -> Unit,
    onSaveBackup: suspend (Uri) -> Result<Unit>,
    onShareBackup: suspend () -> Result<Intent>,
    onRestoreBackup: suspend (Uri) -> Result<BackupManager.RestoreSummary>,
    onOpenEditDeleteHistory: () -> Unit,
    onLockNow: () -> Unit,
    onLogout: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val isBn = strings.isBengali
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showChangePinDialog by remember { mutableStateOf(false) }
    var showPatternDialog by remember { mutableStateOf(false) }
    var showAutoLockDialog by remember { mutableStateOf(false) }
    var showAppInfoDialog by remember { mutableStateOf(false) }

    var hasNotifPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
    }

    val saveBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onSaveBackup(uri)
                    .onSuccess { onShowMessage(strings.backupSavedSuccess) }
                    .onFailure { onShowMessage(it.message ?: "Backup failed") }
            }
        }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                onRestoreBackup(uri)
                    .onSuccess { summary ->
                        onShowMessage(
                            "${strings.restoreSuccess} (${summary.customersCount} ${strings.customersUnit}, ${summary.billsCount} ${strings.billsUnit})"
                        )
                    }
                    .onFailure { onShowMessage("${strings.restoreFailed}: ${it.message}") }
            }
        }
    }

    fun formatAutoLock(seconds: Int): String = when (seconds) {
        0 -> strings.never
        30 -> if (isBn) "৩০ সেকেন্ড" else "30 seconds"
        60 -> if (isBn) "১ মিনিট" else "1 minute"
        120 -> if (isBn) "২ মিনিট" else "2 minutes"
        300 -> if (isBn) "৫ মিনিট" else "5 minutes"
        600 -> if (isBn) "১০ মিনিট" else "10 minutes"
        900 -> if (isBn) "১৫ মিনিট" else "15 minutes"
        1800 -> if (isBn) "৩০ মিনিট" else "30 minutes"
        3600 -> if (isBn) "১ ঘণ্টা" else "1 hour"
        else -> "$seconds s"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1-4. Login & Security Card
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(14.dp)) {
                SectionHeader(Icons.Filled.Security, strings.loginAndSecurity)
                SettingsRow(
                    icon = Icons.Filled.Password,
                    title = strings.changePassword,
                    subtitle = prefs.username,
                    onClick = { showChangePasswordDialog = true }
                )
                HorizontalDivider(color = BorderSlate)
                SettingsRow(
                    icon = Icons.Filled.Pin,
                    title = strings.changePin,
                    subtitle = "••••",
                    onClick = { showChangePinDialog = true }
                )
                HorizontalDivider(color = BorderSlate)
                SettingsRow(
                    icon = Icons.Filled.Apps,
                    title = strings.patternLock,
                    subtitle = when {
                        prefs.hasPatternLock -> if (isBn) "সক্রিয় আছে" else "Enabled"
                        prefs.patternHash.isNotEmpty() -> if (isBn) "বন্ধ আছে" else "Disabled"
                        else -> if (isBn) "সেট করা হয়নি" else "Not set"
                    },
                    onClick = { showPatternDialog = true }
                )
                if (prefs.patternHash.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 34.dp, end = 2.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.enablePatternLock,
                            style = MaterialTheme.typography.labelMedium,
                            color = TextDarkNavy
                        )
                        Switch(
                            checked = prefs.patternEnabled,
                            onCheckedChange = onSetPatternEnabled,
                            colors = SwitchDefaults.colors(checkedTrackColor = SuccessGreen),
                            modifier = Modifier.testTag("settings_pattern_switch")
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 34.dp, end = 2.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = strings.showPatternLine,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextDarkNavy
                            )
                            Text(
                                text = strings.showPatternLineSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        Switch(
                            checked = prefs.showPatternPath,
                            onCheckedChange = onSetShowPatternPath,
                            colors = SwitchDefaults.colors(checkedTrackColor = RoyalBlue),
                            modifier = Modifier.testTag("settings_show_pattern_path_switch")
                        )
                    }
                }
                HorizontalDivider(color = BorderSlate)
                SettingsRow(
                    icon = Icons.Filled.Timer,
                    title = strings.autoLockTimer,
                    subtitle = formatAutoLock(prefs.autoLockSeconds),
                    onClick = { showAutoLockDialog = true }
                )
                HorizontalDivider(color = BorderSlate)
                SettingsRow(
                    icon = Icons.Filled.Lock,
                    title = strings.lockNow,
                    onClick = onLockNow
                )
            }
        }

        // 5. Notification Settings
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(Icons.Filled.Notifications, strings.notificationSettings)
                if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    Surface(shape = RoundedCornerShape(12.dp), color = WarningOrangeBg, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.notificationPermissionNeeded,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextDarkNavy,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                Text(strings.grantPermission, color = RoyalBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.enableReminders, color = TextDarkNavy, fontWeight = FontWeight.Medium)
                    Switch(
                        checked = prefs.notificationsEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateNotificationSettings(enabled, prefs.reminderHour, prefs.reminderMinute)
                        },
                        colors = SwitchDefaults.colors(checkedTrackColor = SuccessGreen)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.sendTestNotification, style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                    }
                    OutlinedButton(
                        onClick = { onRescheduleReminders(strings.remindersRescheduled) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.rescheduleReminders, style = MaterialTheme.typography.labelSmall, color = NavyPrimary)
                    }
                }
            }
        }

        // 6. Language Settings
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(Icons.Filled.Language, strings.languageSettings)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { onSetLanguage("bn") },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (prefs.languageCode == "bn") NavyPrimary else SkyBlueSoft,
                            contentColor = if (prefs.languageCode == "bn") Color.White else NavyPrimary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("বাংলা (BN)", fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { onSetLanguage("en") },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (prefs.languageCode == "en") NavyPrimary else SkyBlueSoft,
                            contentColor = if (prefs.languageCode == "en") Color.White else NavyPrimary
                        ),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text("English (EN)", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 7-8. Database Backup & Restore
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader(Icons.Filled.Backup, "${strings.databaseBackup} & ${strings.databaseRestore}")
                Button(
                    onClick = { saveBackupLauncher.launch("BillCollect_Backup_${DateUtils.todayIso()}.json") },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("save_backup_button")
                ) {
                    Icon(Icons.Filled.Backup, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.saveBackupFile, color = Color.White, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            onShareBackup()
                                .onSuccess { intent -> context.startActivity(Intent.createChooser(intent, strings.shareBackupFile)) }
                                .onFailure { onShowMessage(it.message ?: "Share failed") }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.shareBackupFile, color = NavyPrimary, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { restoreBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("restore_backup_button")
                ) {
                    Icon(Icons.Filled.Restore, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(strings.selectBackupToRestore, color = NavyPrimary, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 9-10. Edit & Delete History + App Info
        Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = SurfaceWhite)) {
            Column(modifier = Modifier.padding(14.dp)) {
                SettingsRow(
                    icon = Icons.Filled.History,
                    title = strings.navEditDeleteHistory,
                    onClick = onOpenEditDeleteHistory
                )
                HorizontalDivider(color = BorderSlate)
                SettingsRow(
                    icon = Icons.Filled.Info,
                    title = strings.appInformation,
                    subtitle = "${AppConstants.APP_NAME} v${AppConstants.APP_VERSION}",
                    onClick = { showAppInfoDialog = true }
                )
            }
        }

        // Logout
        OutlinedButton(
            onClick = onLogout,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_logout_button")
        ) {
            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = DangerRed, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(strings.logout, color = DangerRed, fontWeight = FontWeight.Bold)
        }

        DeveloperFooter()
    }

    // Change Password Dialog
    if (showChangePasswordDialog) {
        var cur by remember { mutableStateOf("") }
        var newUser by remember { mutableStateOf("") }
        var newPwd by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePasswordDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.changePassword, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cur, onValueChange = { cur = it; err = null }, label = { Text(strings.currentPassword) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newUser, onValueChange = { newUser = it }, label = { Text(strings.newUsernameOptional) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPwd, onValueChange = { newPwd = it; err = null }, label = { Text(strings.newPassword) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = confirm, onValueChange = { confirm = it; err = null }, label = { Text(strings.confirmPassword) }, visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    err?.let { DangerAlertBanner(it) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPwd.length < 4) { err = strings.fillRequiredFields; return@Button }
                        if (newPwd != confirm) { err = strings.passwordMismatch; return@Button }
                        scope.launch {
                            val ok = onChangePassword(cur, newUser.ifBlank { null }, newPwd)
                            if (ok) {
                                onShowMessage(strings.passwordUpdated)
                                showChangePasswordDialog = false
                            } else err = strings.wrongPassword
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showChangePasswordDialog = false }) { Text(strings.cancel) } }
        )
    }

    // Change PIN Dialog
    if (showChangePinDialog) {
        var cur by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var confirm by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePinDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.changePin, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = cur, onValueChange = { cur = it.filter { c -> c.isDigit() }.take(4); err = null }, label = { Text(strings.currentPin) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = newPin, onValueChange = { newPin = it.filter { c -> c.isDigit() }.take(4); err = null }, label = { Text(strings.newPin) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = confirm, onValueChange = { confirm = it.filter { c -> c.isDigit() }.take(4); err = null }, label = { Text(strings.confirmPin) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword), visualTransformation = PasswordVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    err?.let { DangerAlertBanner(it) }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPin.length != 4) { err = strings.pinMustBe4Digits; return@Button }
                        if (newPin != confirm) { err = strings.passwordMismatch; return@Button }
                        scope.launch {
                            val ok = onChangePin(cur, newPin)
                            if (ok) {
                                onShowMessage(strings.pinUpdated)
                                showChangePinDialog = false
                            } else err = strings.wrongPin
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary)
                ) { Text(strings.save, color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showChangePinDialog = false }) { Text(strings.cancel) } }
        )
    }

    // Set / Change / Remove Pattern Lock Dialog
    if (showPatternDialog) {
        var curPassword by remember { mutableStateOf("") }
        var firstPattern by remember { mutableStateOf<String?>(null) }
        var patternErr by remember { mutableStateOf(false) }
        var patternOk by remember { mutableStateOf(false) }
        var resetKey by remember { mutableStateOf(0) }
        var err by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPatternDialog = false },
            containerColor = SurfaceWhite,
            title = {
                Text(
                    text = if (prefs.patternHash.isEmpty()) strings.setPatternLock else strings.changePatternLock,
                    fontWeight = FontWeight.Bold,
                    color = NavyPrimary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = curPassword,
                        onValueChange = { curPassword = it; err = null },
                        label = { Text(strings.currentPassword) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = if (firstPattern == null) strings.drawNewPattern else strings.confirmNewPattern,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = NavyPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    PatternLockPad(
                        isError = patternErr,
                        isSuccess = patternOk,
                        resetKey = resetKey,
                        onPatternStart = {
                            patternErr = false
                            err = null
                        },
                        onPatternComplete = { drawn ->
                            if (drawn.split("-").size < 4) {
                                patternErr = true
                                err = strings.patternMinDots
                                scope.launch {
                                    delay(500)
                                    resetKey++
                                }
                                return@PatternLockPad
                            }
                            if (firstPattern == null) {
                                firstPattern = drawn
                                patternOk = true
                                scope.launch {
                                    delay(350)
                                    patternOk = false
                                    resetKey++
                                }
                            } else if (firstPattern == drawn) {
                                if (curPassword.isEmpty()) {
                                    patternErr = true
                                    err = strings.wrongPassword
                                    firstPattern = null
                                    scope.launch {
                                        delay(500)
                                        resetKey++
                                    }
                                    return@PatternLockPad
                                }
                                scope.launch {
                                    val saved = onUpdatePattern(curPassword, drawn)
                                    if (saved) {
                                        onShowMessage(strings.patternSavedSuccess)
                                        showPatternDialog = false
                                    } else {
                                        patternErr = true
                                        err = strings.wrongPassword
                                        firstPattern = null
                                        delay(500)
                                        resetKey++
                                    }
                                }
                            } else {
                                patternErr = true
                                err = strings.patternMismatch
                                firstPattern = null
                                scope.launch {
                                    delay(500)
                                    resetKey++
                                }
                            }
                        }
                    )
                    err?.let { DangerAlertBanner(it) }
                    if (prefs.patternHash.isNotEmpty()) {
                        TextButton(onClick = {
                            if (curPassword.isEmpty()) {
                                err = strings.wrongPassword
                                return@TextButton
                            }
                            scope.launch {
                                val ok = onClearPattern(curPassword)
                                if (ok) {
                                    onShowMessage(strings.patternClearedSuccess)
                                    showPatternDialog = false
                                } else {
                                    err = strings.wrongPassword
                                }
                            }
                        }) {
                            Text(strings.clearPatternLock, color = DangerRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                if (firstPattern != null) {
                    TextButton(onClick = {
                        firstPattern = null
                        patternErr = false
                        patternOk = false
                        resetKey++
                    }) { Text(strings.retryPattern, color = RoyalBlue) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showPatternDialog = false }) { Text(strings.cancel) }
            }
        )
    }

    // Auto Lock Timer Dialog
    if (showAutoLockDialog) {
        AlertDialog(
            onDismissRequest = { showAutoLockDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.autoLockTimer, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column {
                    AppConstants.AUTO_LOCK_OPTIONS_SECONDS.forEach { sec ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSetAutoLockSeconds(sec)
                                    showAutoLockDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = prefs.autoLockSeconds == sec,
                                onClick = {
                                    onSetAutoLockSeconds(sec)
                                    showAutoLockDialog = false
                                },
                                colors = RadioButtonDefaults.colors(selectedColor = RoyalBlue)
                            )
                            Text(formatAutoLock(sec), color = TextDarkNavy)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAutoLockDialog = false }) { Text(strings.close) }
            }
        )
    }

    // App Info Dialog
    if (showAppInfoDialog) {
        AlertDialog(
            onDismissRequest = { showAppInfoDialog = false },
            containerColor = SurfaceWhite,
            title = { Text(strings.appInformation, fontWeight = FontWeight.Bold, color = NavyPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(AppConstants.APP_NAME, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold, color = NavyPrimary))
                    Text(AppConstants.APP_TAGLINE, color = RoyalBlue)
                    HorizontalDivider(color = BorderSlate)
                    Text("${strings.versionLabel}: ${AppConstants.APP_VERSION}", color = TextDarkNavy)
                    Text("${strings.developerBy} ${AppConstants.DEVELOPER_NAME}", fontWeight = FontWeight.Bold, color = TextDarkNavy)
                    Text("${strings.contact} ${AppConstants.DEVELOPER_CONTACT}", color = TextDarkNavy)
                    Text("${strings.locationLabel}: ${AppConstants.DEVELOPER_LOCATION}", color = TextMuted)
                }
            },
            confirmButton = {
                TextButton(onClick = { showAppInfoDialog = false }) { Text(strings.ok, color = RoyalBlue, fontWeight = FontWeight.Bold) }
            }
        )
    }
}

@Composable
private fun SectionHeader(icon: ImageVector, title: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(bottom = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(20.dp))
        Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), color = NavyPrimary)
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(22.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), color = TextDarkNavy)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = TextMuted)
    }
}
