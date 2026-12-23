package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.AppConstants
import com.example.ui.components.DangerAlertBanner
import com.example.ui.components.DeveloperFooter
import com.example.ui.components.PatternLockPad
import com.example.ui.theme.BackgroundIce
import com.example.ui.theme.BorderSlate
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.RoyalBlue
import com.example.ui.theme.SkyBlueSoft
import com.example.ui.theme.SurfaceWhite
import com.example.ui.theme.TextDarkNavy
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.example.util.LocalStrings
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LoginScreen(
    isDefaultCredentials: Boolean,
    initialUsername: String = "",
    initialPassword: String = "",
    initialRemember: Boolean = false,
    hasPatternLock: Boolean = false,
    showPatternPath: Boolean = true,
    onToggleLanguage: () -> Unit,
    onLogin: suspend (String, String, Boolean) -> Boolean,
    onLoginWithPattern: suspend (String) -> Boolean = { false },
    onSetupPatternWithPassword: suspend (String, String) -> Boolean = { _, _ -> false }
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()

    var usePatternLogin by remember { mutableStateOf(false) }
    var username by remember(initialUsername, initialRemember) {
        mutableStateOf(if (initialRemember) initialUsername else "")
    }
    var password by remember(initialPassword, initialRemember) {
        mutableStateOf(if (initialRemember) initialPassword else "")
    }
    var rememberMe by remember(initialRemember) { mutableStateOf(initialRemember) }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Pattern login / first-time setup states
    var patternResetKey by remember { mutableStateOf(0) }
    var patternError by remember { mutableStateOf(false) }
    var patternSuccess by remember { mutableStateOf(false) }
    var setupPassword by remember { mutableStateOf("") }
    var firstDrawnPattern by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundIce)
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.navigationBars),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Hero Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(235.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_login_header_1797966477467),
                contentDescription = "Bill Collect banner",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                NavyDeep.copy(alpha = 0.55f),
                                NavyPrimary.copy(alpha = 0.85f)
                            )
                        )
                    )
            )
            // Language switch top-right
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.2f),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(16.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .clickable(onClick = onToggleLanguage)
                    .testTag("login_language_button")
            ) {
                Text(
                    text = if (strings.isBengali) "BN / EN" else "EN / BN",
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }

            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(top = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.5.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Wifi,
                        contentDescription = "Bill Collect logo",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.appName,
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 26.sp
                    )
                )
                Text(
                    text = strings.tagline,
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        // Login Card
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .padding(horizontal = 20.dp)
                .padding(top = 20.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column {
                    Text(
                        text = strings.loginTitle,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = NavyPrimary
                    )
                    Text(
                        text = strings.loginSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )
                }

                // Login method switcher: Password | Pattern Lock
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BackgroundIce,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val tabs = listOf(
                            Triple(false, strings.loginWithPassword, "login_tab_password"),
                            Triple(true, strings.loginWithPattern, "login_tab_pattern")
                        )
                        tabs.forEach { (isPattern, label, tag) ->
                            val selected = usePatternLogin == isPattern
                            Surface(
                                shape = RoundedCornerShape(9.dp),
                                color = if (selected) NavyPrimary else Color.Transparent,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .clickable {
                                        usePatternLogin = isPattern
                                        errorMsg = null
                                        patternError = false
                                        patternSuccess = false
                                        firstDrawnPattern = null
                                        patternResetKey++
                                    }
                                    .testTag(tag)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = label,
                                        color = if (selected) Color.White else TextSecondary,
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    )
                                }
                            }
                        }
                    }
                }

                if (!usePatternLogin) {
                    if (isDefaultCredentials) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SkyBlueSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.defaultCredsHint,
                                color = NavyPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    OutlinedTextField(
                        value = username,
                        onValueChange = {
                            username = it
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text(strings.username) },
                        leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null, tint = RoyalBlue) },
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = BorderSlate
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_username_input")
                    )

                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text(strings.password) },
                        leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyalBlue) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle password visibility",
                                    tint = TextSecondary
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RoyalBlue,
                            unfocusedBorderColor = BorderSlate
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("login_password_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { rememberMe = !rememberMe }
                            .padding(vertical = 2.dp)
                            .testTag("login_remember_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = rememberMe,
                            onCheckedChange = { rememberMe = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = RoyalBlue,
                                uncheckedColor = TextMuted
                            ),
                            modifier = Modifier.testTag("login_remember_checkbox")
                        )
                        Text(
                            text = strings.rememberCredentials,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = TextDarkNavy,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    errorMsg?.let { DangerAlertBanner(text = it) }

                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onLogin(username, password, rememberMe)
                                if (!ok) errorMsg = strings.invalidCredentials
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("login_submit_button")
                    ) {
                        Text(
                            text = strings.loginButton,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White
                        )
                    }
                } else {
                    if (hasPatternLock) {
                        Text(
                            text = strings.drawPatternToLogin,
                            style = MaterialTheme.typography.bodySmall.copy(color = TextSecondary),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            PatternLockPad(
                                isError = patternError,
                                isSuccess = patternSuccess,
                                showPattern = showPatternPath,
                                resetKey = patternResetKey,
                                onPatternStart = {
                                    patternError = false
                                    errorMsg = null
                                },
                                onPatternComplete = { drawn ->
                                    scope.launch {
                                        val ok = onLoginWithPattern(drawn)
                                        if (ok) {
                                            patternSuccess = true
                                        } else {
                                            patternError = true
                                            errorMsg = strings.wrongPattern
                                            delay(550)
                                            patternResetKey++
                                        }
                                    }
                                }
                            )
                        }
                        errorMsg?.let { DangerAlertBanner(text = it) }
                    } else {
                        // First-time Pattern Lock setup secured by existing account password
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SkyBlueSoft,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = strings.patternNotSetHint,
                                color = NavyPrimary,
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        OutlinedTextField(
                            value = setupPassword,
                            onValueChange = {
                                setupPassword = it
                                errorMsg = null
                            },
                            singleLine = true,
                            label = { Text(strings.currentPassword) },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null, tint = RoyalBlue) },
                            visualTransformation = PasswordVisualTransformation(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("login_pattern_setup_password")
                        )
                        Text(
                            text = if (firstDrawnPattern == null) strings.drawNewPattern else strings.confirmNewPattern,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = NavyPrimary,
                                fontWeight = FontWeight.SemiBold
                            ),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            PatternLockPad(
                                isError = patternError,
                                isSuccess = patternSuccess,
                                resetKey = patternResetKey,
                                onPatternStart = {
                                    patternError = false
                                    errorMsg = null
                                },
                                onPatternComplete = { drawn ->
                                    val dotCount = drawn.split("-").size
                                    if (dotCount < 4) {
                                        patternError = true
                                        errorMsg = strings.patternMinDots
                                        scope.launch {
                                            delay(500)
                                            patternResetKey++
                                        }
                                        return@PatternLockPad
                                    }
                                    if (firstDrawnPattern == null) {
                                        firstDrawnPattern = drawn
                                        patternSuccess = true
                                        scope.launch {
                                            delay(350)
                                            patternSuccess = false
                                            patternResetKey++
                                        }
                                    } else if (firstDrawnPattern == drawn) {
                                        if (setupPassword.isEmpty()) {
                                            patternError = true
                                            errorMsg = strings.wrongPassword
                                            firstDrawnPattern = null
                                            scope.launch {
                                                delay(500)
                                                patternResetKey++
                                            }
                                            return@PatternLockPad
                                        }
                                        scope.launch {
                                            val saved = onSetupPatternWithPassword(setupPassword, drawn)
                                            if (saved) {
                                                patternSuccess = true
                                                onLoginWithPattern(drawn)
                                            } else {
                                                patternError = true
                                                errorMsg = strings.wrongPassword
                                                firstDrawnPattern = null
                                                delay(500)
                                                patternResetKey++
                                            }
                                        }
                                    } else {
                                        patternError = true
                                        errorMsg = strings.patternMismatch
                                        firstDrawnPattern = null
                                        scope.launch {
                                            delay(500)
                                            patternResetKey++
                                        }
                                    }
                                }
                            )
                        }
                        if (firstDrawnPattern != null) {
                            TextButton(
                                onClick = {
                                    firstDrawnPattern = null
                                    patternError = false
                                    patternSuccess = false
                                    patternResetKey++
                                },
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            ) {
                                Text(strings.retryPattern, color = RoyalBlue)
                            }
                        }
                        errorMsg?.let { DangerAlertBanner(text = it) }
                    }
                }

                Text(
                    text = AppConstants.DEVELOPER_LOCATION,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))
        DeveloperFooter()
    }
}

private enum class LockAuthMode {
    PIN,
    PASSWORD,
    PATTERN
}

@Composable
fun LockScreen(
    hasPatternLock: Boolean = false,
    showPatternPath: Boolean = true,
    onUnlockWithPin: suspend (String) -> Boolean,
    onUnlockWithPassword: suspend (String) -> Boolean,
    onUnlockWithPattern: suspend (String) -> Boolean = { false },
    onLogout: () -> Unit
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()

    var authMode by remember(hasPatternLock) {
        mutableStateOf(if (hasPatternLock) LockAuthMode.PATTERN else LockAuthMode.PIN)
    }
    var pinInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var patternError by remember { mutableStateOf(false) }
    var patternSuccess by remember { mutableStateOf(false) }
    var patternResetKey by remember { mutableStateOf(0) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyDeep, NavyPrimary, RoyalBlue)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "App locked",
                    tint = Color.White,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = strings.appLocked,
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = when (authMode) {
                    LockAuthMode.PIN -> strings.enterPinToUnlock
                    LockAuthMode.PASSWORD -> strings.enterPasswordToUnlock
                    LockAuthMode.PATTERN -> strings.drawPatternToUnlock
                },
                color = Color.White.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )
        }

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth()
                .padding(vertical = 20.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                if (authMode == LockAuthMode.PIN) {
                    // 4-dot PIN display
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        repeat(4) { idx ->
                            val filled = idx < pinInput.length
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (filled) RoyalBlue else BorderSlate)
                            )
                        }
                    }

                    errorMsg?.let { DangerAlertBanner(text = it) }

                    // Numeric PIN pad
                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9"),
                        listOf("C", "0", "DEL")
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { row ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                row.forEach { key ->
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (key == "C" || key == "DEL") SkyBlueSoft else Color(0xFFF1F5F9),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                errorMsg = null
                                                when (key) {
                                                    "C" -> pinInput = ""
                                                    "DEL" -> if (pinInput.isNotEmpty()) pinInput = pinInput.dropLast(1)
                                                    else -> if (pinInput.length < 4) {
                                                        val next = pinInput + key
                                                        pinInput = next
                                                        if (next.length == 4) {
                                                            scope.launch {
                                                                val ok = onUnlockWithPin(next)
                                                                if (!ok) {
                                                                    errorMsg = strings.wrongPin
                                                                    pinInput = ""
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("pin_key_$key")
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            if (key == "DEL") {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = NavyPrimary
                                                )
                                            } else {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.titleLarge.copy(
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (key == "C") RoyalBlue else TextDarkNavy
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (authMode == LockAuthMode.PATTERN) {
                    PatternLockPad(
                        isError = patternError,
                        isSuccess = patternSuccess,
                        showPattern = showPatternPath,
                        resetKey = patternResetKey,
                        onPatternStart = {
                            patternError = false
                            errorMsg = null
                        },
                        onPatternComplete = { drawn ->
                            scope.launch {
                                val ok = onUnlockWithPattern(drawn)
                                if (ok) {
                                    patternSuccess = true
                                } else {
                                    patternError = true
                                    errorMsg = strings.wrongPattern
                                    delay(550)
                                    patternResetKey++
                                }
                            }
                        }
                    )
                    errorMsg?.let { DangerAlertBanner(text = it) }
                } else {
                    OutlinedTextField(
                        value = passwordInput,
                        onValueChange = {
                            passwordInput = it
                            errorMsg = null
                        },
                        singleLine = true,
                        label = { Text(strings.password) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                    contentDescription = "Toggle visibility"
                                )
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMsg?.let { DangerAlertBanner(text = it) }
                    Button(
                        onClick = {
                            scope.launch {
                                val ok = onUnlockWithPassword(passwordInput)
                                if (!ok) errorMsg = strings.wrongPassword
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text(strings.unlockButton, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                // Mode switcher row (PIN / Password / Pattern)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (hasPatternLock && authMode != LockAuthMode.PATTERN) {
                        TextButton(onClick = {
                            authMode = LockAuthMode.PATTERN
                            errorMsg = null
                            patternError = false
                            patternResetKey++
                        }) {
                            Text(strings.usePatternInstead, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (authMode != LockAuthMode.PIN) {
                        TextButton(onClick = {
                            authMode = LockAuthMode.PIN
                            errorMsg = null
                            pinInput = ""
                        }) {
                            Text(strings.usePinInstead, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    if (authMode != LockAuthMode.PASSWORD) {
                        TextButton(onClick = {
                            authMode = LockAuthMode.PASSWORD
                            errorMsg = null
                        }) {
                            Text(strings.usePasswordInstead, color = RoyalBlue, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                TextButton(onClick = onLogout) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Logout,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(strings.logout, color = TextSecondary)
                }
            }
        }

        Text(
            text = "${strings.developerBy} ${AppConstants.DEVELOPER_NAME} • ${AppConstants.DEVELOPER_CONTACT}",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center
        )
    }
}
