package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.DocumentPreviewData
import com.example.model.UserRole
import com.example.security.RoleManager
import com.example.ui.components.SegmentedPillBar
import com.example.ui.theme.*
import com.example.viewmodel.SchoolUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthRoleScreen(
    state: SchoolUiState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onVerifyCredentials: (identifier: String, password: String, onError: (String) -> Unit) -> Unit,
    onSignUp: (fullName: String, email: String, mobile: String, password: String, role: UserRole, onError: (String) -> Unit) -> Unit,
    onResetPassword: (identifier: String, newPassword: String, onDone: (Boolean, String) -> Unit) -> Unit,
    onLoginWithRole: (UserRole) -> Unit,
    onPreviewDoc: (DocumentPreviewData) -> Unit,
    onExportPdf: (DocumentPreviewData) -> Unit,
    onPrintDoc: (DocumentPreviewData) -> Unit,
    modifier: Modifier = Modifier
) {
    val school = state.schoolProfile
    var authTab by remember { mutableIntStateOf(0) } // 0 = Sign In, 1 = Sign Up

    // Sign In fields
    var loginIdentifier by remember { mutableStateOf("admin@school.edu.bd") }
    var loginPassword by remember { mutableStateOf("123456") }
    var loginPasswordVisible by remember { mutableStateOf(false) }

    // Sign Up fields
    var signUpName by remember { mutableStateOf("") }
    var signUpEmail by remember { mutableStateOf("") }
    var signUpMobile by remember { mutableStateOf("") }
    var signUpPassword by remember { mutableStateOf("") }
    var signUpRole by remember { mutableStateOf(UserRole.SUPER_ADMIN) }

    var authError by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    var showDemoRolesSheet by remember { mutableStateOf(false) }
    var showPublicResultSheet by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Single Title Editorial Hero Banner
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth().height(176.dp)) {
                    Image(
                        painter = painterResource(id = R.drawable.img_campus_hero),
                        contentDescription = school.nameBn,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF032D22).copy(alpha = 0.45f),
                                        Color(0xFF032D22).copy(alpha = 0.92f)
                                    )
                                )
                            )
                    )
                    IconButton(
                        onClick = onToggleTheme,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "থিম পরিবর্তন",
                            tint = Color(0xFFFEF3C7),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = Color.White,
                            border = BorderStroke(2.dp, AcademicAmberContainer),
                            modifier = Modifier.size(58.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_school_crest),
                                contentDescription = school.nameBn,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(4.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = school.nameBn,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "অ্যাডমিন ও শিক্ষক পোর্টাল",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFFD1FAE5)
                            )
                        }
                    }
                }
            }

            // Focused Sign In / Sign Up Card with Single Primary CTA
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 1.dp,
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SegmentedPillBar(
                        options = listOf("সাইন ইন", "সাইন আপ"),
                        selectedIndex = authTab,
                        onSelect = { authTab = it; authError = null }
                    )

                    AnimatedContent(targetState = authTab, label = "auth_tab_switch") { tab ->
                        if (tab == 0) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                OutlinedTextField(
                                    value = loginIdentifier,
                                    onValueChange = { loginIdentifier = it; authError = null },
                                    label = { Text("ইমেইল বা মোবাইল নম্বর") },
                                    placeholder = { Text("admin@school.edu.bd") },
                                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_identifier_input")
                                )

                                OutlinedTextField(
                                    value = loginPassword,
                                    onValueChange = { loginPassword = it; authError = null },
                                    label = { Text(stringResource(R.string.auth_password_label)) },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                    trailingIcon = {
                                        IconButton(onClick = { loginPasswordVisible = !loginPasswordVisible }) {
                                            Icon(
                                                imageVector = if (loginPasswordVisible) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                                contentDescription = null
                                            )
                                        }
                                    },
                                    visualTransformation = if (loginPasswordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("login_password_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(onClick = { showRecoveryDialog = true }) {
                                        Text(stringResource(R.string.auth_forgot_password))
                                    }
                                }

                                if (authError != null) {
                                    Surface(color = StatusAbsentBg, shape = RoundedCornerShape(12.dp)) {
                                        Text(
                                            text = authError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusAbsentRed,
                                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        onVerifyCredentials(loginIdentifier, loginPassword) { err ->
                                            authError = err
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("login_submit_button")
                                ) {
                                    Text("প্রবেশ করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                OutlinedTextField(
                                    value = signUpName,
                                    onValueChange = { signUpName = it; authError = null },
                                    label = { Text("পূর্ণ নাম") },
                                    leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = signUpEmail,
                                    onValueChange = { signUpEmail = it; authError = null },
                                    label = { Text("ইমেইল ঠিকানা (Gmail/School Email)") },
                                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                OutlinedTextField(
                                    value = signUpMobile,
                                    onValueChange = { signUpMobile = it; authError = null },
                                    label = { Text("মোবাইল নম্বর") },
                                    leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    listOf(UserRole.SUPER_ADMIN, UserRole.PRINCIPAL, UserRole.OFFICE, UserRole.ACCOUNTANT, UserRole.TEACHER).forEach { r ->
                                        FilterChip(
                                            selected = signUpRole == r,
                                            onClick = { signUpRole = r },
                                            label = { Text(r.titleBn) }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = signUpPassword,
                                    onValueChange = { signUpPassword = it; authError = null },
                                    label = { Text("পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর)") },
                                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                                    visualTransformation = PasswordVisualTransformation(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )

                                if (authError != null) {
                                    Surface(color = StatusAbsentBg, shape = RoundedCornerShape(12.dp)) {
                                        Text(
                                            text = authError!!,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = StatusAbsentRed,
                                            modifier = Modifier.fillMaxWidth().padding(10.dp)
                                        )
                                    }
                                }

                                Button(
                                    onClick = {
                                        onSignUp(signUpName, signUpEmail, signUpMobile, signUpPassword, signUpRole) { err ->
                                            authError = err
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().height(54.dp)
                                ) {
                                    Text("অ্যাকাউন্ট তৈরি করুন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            // Quiet Secondary Links
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 540.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showPublicResultSheet = true }) {
                    Icon(Icons.Outlined.EmojiEvents, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("পাবলিক রেজাল্ট দেখুন")
                }
                TextButton(onClick = { showDemoRolesSheet = true }) {
                    Icon(Icons.Outlined.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("ডেমো রোল প্রিভিউ")
                }
            }
        }
    }

    if (showDemoRolesSheet) {
        ModalBottomSheet(onDismissRequest = { showDemoRolesSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("১-ট্যাপ রোল প্রিভিউ (RBAC)", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                UserRole.entries.forEach { role ->
                    Surface(
                        onClick = {
                            showDemoRolesSheet = false
                            onLoginWithRole(role)
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        modifier = Modifier.testTag("role_card_${role.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${role.titleBn} • ${RoleManager.roleConstantFor(role)}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${role.staffNameBn} • ${role.subtitleBn}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }

    if (showPublicResultSheet) {
        ModalBottomSheet(onDismissRequest = { showPublicResultSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PublicResultPortalContent(
                    state = state,
                    allowUnpublishedPreview = false,
                    onPreviewDoc = onPreviewDoc,
                    onExportPdf = onExportPdf,
                    onPrintDoc = onPrintDoc
                )
            }
        }
    }

    if (showRecoveryDialog) {
        var recoveryId by remember { mutableStateOf(loginIdentifier) }
        var otpCode by remember { mutableStateOf("") }
        var newPass by remember { mutableStateOf("") }
        var otpSent by remember { mutableStateOf(false) }
        var statusMsg by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            icon = { Icon(Icons.Outlined.LockReset, contentDescription = null) },
            title = { Text(stringResource(R.string.auth_recovery_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (!otpSent) "নিবন্ধিত ইমেইল বা মোবাইল নম্বর দিন — যাচাইয়ের পর নতুন পাসওয়ার্ড সেট করুন।"
                        else "যাচাই কোড (নমুনা: 4829) ও নতুন পাসওয়ার্ড দিন:",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = recoveryId,
                        onValueChange = { recoveryId = it },
                        label = { Text("ইমেইল বা মোবাইল নম্বর") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (otpSent) {
                        OutlinedTextField(
                            value = otpCode,
                            onValueChange = { otpCode = it },
                            label = { Text("OTP কোড (4829)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newPass,
                            onValueChange = { newPass = it },
                            label = { Text("নতুন পাসওয়ার্ড (কমপক্ষে ৪ অক্ষর)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (statusMsg != null) {
                        Text(statusMsg!!, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            },
            confirmButton = {
                if (!otpSent) {
                    Button(onClick = {
                        otpSent = true
                        statusMsg = "যাচাই কোড 4829 প্রস্তুত করা হয়েছে"
                    }) { Text(stringResource(R.string.auth_send_otp)) }
                } else {
                    Button(onClick = {
                        if (otpCode.trim() == "4829" && newPass.length >= 4) {
                            onResetPassword(recoveryId, newPass) { ok, msg ->
                                statusMsg = msg
                                if (ok) {
                                    loginPassword = newPass
                                    showRecoveryDialog = false
                                }
                            }
                        } else {
                            statusMsg = "সঠিক OTP (4829) এবং কমপক্ষে ৪ অক্ষরের পাসওয়ার্ড দিন"
                        }
                    }) { Text("পাসওয়ার্ড পরিবর্তন") }
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) { Text(stringResource(R.string.auth_cancel)) }
            }
        )
    }
}
