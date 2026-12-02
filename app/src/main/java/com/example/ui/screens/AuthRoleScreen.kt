package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.ManageAccounts
import androidx.compose.material.icons.outlined.PersonAddAlt1
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GppBad
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.auth.AuthGateState
import com.example.security.RoleManager
import com.example.ui.components.AvatarImage
import com.example.viewmodel.SchoolUiState
import com.example.viewmodel.toBn

@Composable
fun AuthRoleScreen(
    state: SchoolUiState,
    authState: AuthGateState,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSendEmailLink: (String) -> Unit,
    onVerifyEmailLink: (email: String, link: String) -> Unit,
    onResetEmailLink: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val school = state.schoolProfile
    var emailInput by rememberSaveable(authState.emailLinkSentTo) {
        mutableStateOf(authState.emailLinkSentTo.orEmpty())
    }
    var pastedLinkInput by rememberSaveable { mutableStateOf("") }
    var selectedRoleTab by rememberSaveable { mutableIntStateOf(0) }
    val isBusy = authState.isSigningIn || authState.isVerifyingAccess

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        val isWideLayout = maxWidth >= 720.dp

        if (isWideLayout) {
            Row(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .weight(0.46f)
                        .fillMaxHeight()
                ) {
                    EditorialHeroCanvas(
                        schoolName = school.nameBn,
                        institutionType = school.institutionType,
                        eiin = school.eiin,
                        address = school.addressBn,
                        academicYear = school.academicYear,
                        logoPath = school.logoPath,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        isWidePane = true,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(0.54f)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.background)
                        .windowInsetsPadding(WindowInsets.statusBars)
                        .navigationBarsPadding()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 36.dp, vertical = 28.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AuthEntranceContent(
                        state = state,
                        authState = authState,
                        emailInput = emailInput,
                        onEmailChange = { emailInput = it },
                        pastedLinkInput = pastedLinkInput,
                        onPastedLinkChange = { pastedLinkInput = it },
                        selectedRoleTab = selectedRoleTab,
                        onSelectRoleTab = { selectedRoleTab = it },
                        isBusy = isBusy,
                        onSendEmailLink = onSendEmailLink,
                        onVerifyEmailLink = onVerifyEmailLink,
                        onResetEmailLink = {
                            pastedLinkInput = ""
                            onResetEmailLink()
                        },
                        onGoogleSignInClick = onGoogleSignInClick,
                        onDismissError = onDismissError,
                        modifier = Modifier.widthIn(max = 500.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    EditorialHeroCanvas(
                        schoolName = school.nameBn,
                        institutionType = school.institutionType,
                        eiin = school.eiin,
                        address = school.addressBn,
                        academicYear = school.academicYear,
                        logoPath = school.logoPath,
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme,
                        isWidePane = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(312.dp)
                    )

                    Surface(
                        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
                        color = MaterialTheme.colorScheme.background,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 274.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp)
                                .padding(top = 56.dp, bottom = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            AuthEntranceContent(
                                state = state,
                                authState = authState,
                                emailInput = emailInput,
                                onEmailChange = { emailInput = it },
                                pastedLinkInput = pastedLinkInput,
                                onPastedLinkChange = { pastedLinkInput = it },
                                selectedRoleTab = selectedRoleTab,
                                onSelectRoleTab = { selectedRoleTab = it },
                                isBusy = isBusy,
                                onSendEmailLink = onSendEmailLink,
                                onVerifyEmailLink = onVerifyEmailLink,
                                onResetEmailLink = {
                                    pastedLinkInput = ""
                                    onResetEmailLink()
                                },
                                onGoogleSignInClick = onGoogleSignInClick,
                                onDismissError = onDismissError,
                                modifier = Modifier.widthIn(max = 540.dp)
                            )
                        }
                    }

                    // Double-Ring Crest Medallion straddling the campus window
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(3.dp, MaterialTheme.colorScheme.background),
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset(y = 228.dp)
                            .size(92.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary),
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        ) {
                            AvatarImage(
                                photoPath = school.logoPath,
                                fallbackResId = R.drawable.img_school_crest,
                                contentDescription = school.nameBn,
                                size = 84.dp,
                                shape = CircleShape,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialHeroCanvas(
    schoolName: String,
    institutionType: String,
    eiin: String,
    address: String,
    academicYear: String,
    logoPath: String?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    isWidePane: Boolean,
    modifier: Modifier = Modifier
) {
    val heroAccent = MaterialTheme.colorScheme.secondaryContainer
    val heroAccentLine = MaterialTheme.colorScheme.secondary
    val heroDeepTint = MaterialTheme.colorScheme.scrim

    Box(modifier = modifier) {
        // Architectural school courtyard artwork
        Image(
            painter = painterResource(id = R.drawable.img_campus_hero),
            contentDescription = schoolName,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Directional vignette scrim preserving sunlit courtyard clarity with WCAG-safe contrast
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to heroDeepTint.copy(alpha = 0.56f),
                        0.28f to heroDeepTint.copy(alpha = 0.14f),
                        0.58f to heroDeepTint.copy(alpha = 0.34f),
                        0.82f to heroDeepTint.copy(alpha = 0.78f),
                        1.0f to heroDeepTint.copy(alpha = 0.92f)
                    )
                )
                .drawBehind {
                    val accentHairline = heroAccentLine.copy(alpha = 0.45f)
                    drawLine(
                        color = accentHairline,
                        start = Offset(0f, size.height - 2.dp.toPx()),
                        end = Offset(size.width, size.height - 2.dp.toPx()),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Utility Row: Portal Badge + Theme Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = heroDeepTint.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, heroAccentLine.copy(alpha = 0.60f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer)
                        )
                        Text(
                            text = stringResource(R.string.app_single_app_badge),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onToggleTheme,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(heroDeepTint.copy(alpha = 0.68f))
                        .testTag("theme_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = "থিম পরিবর্তন",
                        tint = heroAccent,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (isWidePane) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                    horizontalAlignment = Alignment.Start,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.5.dp, MaterialTheme.colorScheme.secondary),
                        shadowElevation = 8.dp,
                        modifier = Modifier.size(86.dp)
                    ) {
                        AvatarImage(
                            photoPath = logoPath,
                            fallbackResId = R.drawable.img_school_crest,
                            contentDescription = schoolName,
                            size = 86.dp,
                            shape = CircleShape,
                            modifier = Modifier.padding(5.dp)
                        )
                    }

                    HeroSchoolHeadline(
                        schoolName = schoolName,
                        institutionType = institutionType,
                        eiin = eiin,
                        address = address,
                        academicYear = academicYear,
                        centered = false
                    )
                }

                Text(
                    text = stringResource(R.string.app_tagline),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f)
                )
            } else {
                // Bottom anchor over the dark scrim, leaving space for the overlapping medallion
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 44.dp)
                ) {
                    HeroSchoolHeadline(
                        schoolName = schoolName,
                        institutionType = institutionType,
                        eiin = eiin,
                        address = address,
                        academicYear = academicYear,
                        centered = true
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroSchoolHeadline(
    schoolName: String,
    institutionType: String,
    eiin: String,
    address: String,
    academicYear: String,
    centered: Boolean
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = schoolName,
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
            fontWeight = FontWeight.Bold,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val metaItems = listOfNotNull(
            institutionType.takeIf { it.isNotBlank() },
            eiin.takeIf { it.isNotBlank() }?.let { "EIIN: $it" },
            "শিক্ষাবর্ষ $academicYear"
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.secondary)
            )
            Text(
                text = metaItems.joinToString("  •  "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.secondaryContainer,
                fontWeight = FontWeight.SemiBold,
                textAlign = if (centered) TextAlign.Center else TextAlign.Start
            )
            Box(
                modifier = Modifier
                    .width(20.dp)
                    .height(2.5.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.secondary)
            )
        }

        if (address.isNotBlank()) {
            Text(
                text = address,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = if (centered) TextAlign.Center else TextAlign.Start,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AuthEntranceContent(
    state: SchoolUiState,
    authState: AuthGateState,
    emailInput: String,
    onEmailChange: (String) -> Unit,
    pastedLinkInput: String,
    onPastedLinkChange: (String) -> Unit,
    selectedRoleTab: Int,
    onSelectRoleTab: (Int) -> Unit,
    isBusy: Boolean,
    onSendEmailLink: (String) -> Unit,
    onVerifyEmailLink: (email: String, link: String) -> Unit,
    onResetEmailLink: () -> Unit,
    onGoogleSignInClick: () -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    val cleanMail = emailInput.trim().lowercase()
    val isEmailSyntaxValid = remember(cleanMail) {
        cleanMail.contains("@") && cleanMail.substringAfter("@").contains(".")
    }

    val matchedStaff = remember(state.cachedUsers, cleanMail) {
        if (cleanMail.isBlank()) null
        else state.cachedUsers.find { it.email.equals(cleanMail, ignoreCase = true) }
    }
    val isBootstrapAdmin = cleanMail in setOf("abirmahmudm11@gmail.com", "astrax27020@gmail.com")
    val isBootstrapTeacher = cleanMail == "jahidul08c@gmail.com"
    val isKnownActive = (matchedStaff != null && matchedStaff.isActive) || isBootstrapAdmin || isBootstrapTeacher
    val isKnownInactive = matchedStaff != null && !matchedStaff.isActive

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Real System Status & Institution Readiness Strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusLedgerChip(
                icon = if (state.isOffline) Icons.Outlined.CloudOff else Icons.Outlined.CloudDone,
                label = if (state.isOffline) "অফলাইন • লোকাল Room" else "অনলাইন • ক্লাউড সিঙ্ক",
                tint = if (state.isOffline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                containerColor = if (state.isOffline) {
                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                },
                modifier = Modifier.weight(1f)
            )
            StatusLedgerChip(
                icon = Icons.Outlined.School,
                label = if (state.syncQueue.isNotEmpty()) {
                    "অপেক্ষমাণ: ${state.syncQueue.size.toBn()}টি"
                } else {
                    "রোল-ভিত্তিক পোর্টাল"
                },
                tint = MaterialTheme.colorScheme.tertiary,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.68f),
                modifier = Modifier.weight(1f)
            )
        }

        // 2. Clean Sign-In Card using Material 3 Dynamic Color Tokens
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "অফিশিয়াল পোর্টাল সাইন-ইন",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.auth_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(R.string.auth_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Auth Error Banner
                    AnimatedVisibility(
                        visible = authState.authError != null,
                        enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        authState.authError?.let { errorMessage ->
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.38f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GppBad,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.padding(top = 2.dp).size(18.dp)
                                    )
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.auth_unauthorized_title),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Text(
                                            text = errorMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                    }
                                    IconButton(
                                        onClick = onDismissError,
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.btn_close),
                                            tint = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Email Input
                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = onEmailChange,
                        label = { Text("ইমেইল ঠিকানা (অ্যাডমিন / শিক্ষক / শিক্ষার্থী)") },
                        placeholder = { Text("name@gmail.com") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Email,
                                contentDescription = null,
                                tint = if (isKnownActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        trailingIcon = {
                            if (emailInput.isNotEmpty() && !isBusy) {
                                IconButton(onClick = { onEmailChange("") }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "মুছুন",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Email,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (isEmailSyntaxValid && !isBusy && !isKnownInactive) {
                                    onSendEmailLink(emailInput)
                                }
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("email_sign_in_input")
                    )

                    // Live Role Recognition Pill
                    AnimatedVisibility(
                        visible = isEmailSyntaxValid && (isKnownActive || isKnownInactive),
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        if (isKnownInactive) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.errorContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Block, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "এই অ্যাকাউন্টটি বর্তমানে নিষ্ক্রিয় করা আছে",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                            }
                        } else if (isKnownActive) {
                            val roleLabel = matchedStaff?.let {
                                "${it.fullNameBn} (${RoleManager.fromRoleConstant(it.roleCode).titleBn})"
                            } ?: if (isBootstrapTeacher) "সহকারী শিক্ষক" else "সুপার অ্যাডমিন"
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.Verified, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "অনুমোদিত: $roleLabel",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Primary Email Link Button
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSendEmailLink(emailInput)
                        },
                        enabled = !isBusy && isEmailSyntaxValid && !isKnownInactive,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("email_sign_in_button")
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.auth_google_signing_in),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.MarkEmailUnread,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.auth_email_signin_cta),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // Email Link Verification Drawer
                    AnimatedVisibility(
                        visible = authState.emailLinkSentTo != null,
                        enter = fadeIn() + expandVertically(spring(stiffness = Spring.StiffnessMediumLow)),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        authState.emailLinkSentTo?.let { targetEmail ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = targetEmail,
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        TextButton(
                                            onClick = onResetEmailLink,
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text("পরিবর্তন", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }

                                    Text(
                                        text = "ইমেইলের সাইন-ইন লিংকে ট্যাপ করলে অ্যাপে সরাসরি প্রবেশ করবে। প্রয়োজনে লিংক কপি করে নিচে পেস্ট করুন:",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )

                                    OutlinedTextField(
                                        value = pastedLinkInput,
                                        onValueChange = onPastedLinkChange,
                                        label = { Text("প্রাপ্ত সাইন-ইন লিংক পেস্ট করুন") },
                                        leadingIcon = { Icon(Icons.Outlined.Link, contentDescription = null) },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("email_link_paste_input")
                                    )

                                    OutlinedButton(
                                        onClick = { onVerifyEmailLink(emailInput, pastedLinkInput) },
                                        enabled = !isBusy && pastedLinkInput.isNotBlank(),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("verify_email_link_button")
                                    ) {
                                        Text(
                                            text = "লিংক যাচাই করে প্রবেশ করুন",
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Hairline Divider
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        Text(
                            text = "অথবা",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                    }

                    // Google Sign-In Button Directly Below
                    OutlinedButton(
                        onClick = onGoogleSignInClick,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.outlineVariant),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(58.dp)
                            .testTag("google_sign_in_button")
                    ) {
                            if (isBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.auth_google_signing_in),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White,
                                            border = BorderStroke(0.6.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                GoogleBrandMonogram(modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                            Text(
                                                text = stringResource(R.string.auth_google_signin_cta),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "এক ট্যাপেই অনুমোদিত জিমেইল যাচাই",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

        // 3. Interactive RBAC Role & Module Explorer (Admin, Teacher, Student)
        RoleCapabilityExplorerCard(
            selectedTab = selectedRoleTab,
            onSelectTab = onSelectRoleTab
        )

        // 4. Institutional Security Footer
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(15.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "অ্যাডমিন, শিক্ষক ও শিক্ষার্থী পোর্টাল • Firebase Auth নিরাপত্তা",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatusLedgerChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(0.8.dp, tint.copy(alpha = 0.28f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private data class RoleModuleTile(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color
)

@Composable
private fun RoleCapabilityExplorerCard(
    selectedTab: Int,
    onSelectTab: (Int) -> Unit
) {
    val roleTabs = listOf(
        Triple("অ্যাডমিন", Icons.Outlined.AdminPanelSettings, "role_preview_tab_admin"),
        Triple("শিক্ষক", Icons.Outlined.HowToReg, "role_preview_tab_teacher"),
        Triple("শিক্ষার্থী", Icons.Outlined.School, "role_preview_tab_student")
    )

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    val modulesByTab = listOf(
        // 0: Admin / Office / Finance
        listOf(
            RoleModuleTile("প্রতিষ্ঠান ড্যাশবোর্ড", "ভর্তি, উপস্থিতি, ফি ও বকেয়ার সারসংক্ষেপ", Icons.Outlined.GridView, primary),
            RoleModuleTile("স্টাফ ও রোল নিয়ন্ত্রণ", "শিক্ষক, কর্মচারী ও শিক্ষার্থী অনুমোদন", Icons.Outlined.ManageAccounts, secondary),
            RoleModuleTile("বেতন ও ফলাফল প্রকাশ", "রসিদ আদায় ও মার্কশিট প্রকাশ", Icons.Outlined.AccountBalanceWallet, tertiary),
            RoleModuleTile("সেটিংস ও রিপোর্ট", "শ্রেণি, ফি কাঠামো ও সিঙ্ক কিউ", Icons.Outlined.Settings, primary)
        ),
        // 1: Teacher
        listOf(
            RoleModuleTile("দৈনিক হাজিরা গ্রহণ", "দ্রুত উপস্থিত/অনুপস্থিত এন্ট্রি", Icons.Outlined.HowToReg, primary),
            RoleModuleTile("বিষয়ভিত্তিক নম্বর", "নম্বর এন্ট্রি ও জিপিএ হিসাব", Icons.Outlined.EditNote, secondary),
            RoleModuleTile("প্রশ্নপত্র জেনারেটর", "অধ্যায়ভিত্তিক প্রশ্ন ও প্রিন্ট", Icons.Outlined.Quiz, tertiary),
            RoleModuleTile("শ্রেণি ও রুটিন", "দৈনিক ক্লাস রুটিন ও শিক্ষার্থী", Icons.Outlined.CalendarMonth, primary)
        ),
        // 2: Student
        listOf(
            RoleModuleTile("শিক্ষার্থী ড্যাশবোর্ড", "উপস্থিতি, ফি ও ফলাফলের সারসংক্ষেপ", Icons.Outlined.GridView, primary),
            RoleModuleTile("প্রকাশিত ফলাফল", "নম্বরপত্র ও গ্রেড PDF ডাউনলোড", Icons.Outlined.FactCheck, secondary),
            RoleModuleTile("ক্লাস রুটিন ও নোটিশ", "দৈনিক পিরিয়ড ও বিদ্যালয় ঘোষণা", Icons.Outlined.CalendarMonth, tertiary),
            RoleModuleTile("প্রোফাইল ও আইডি কার্ড", "ব্যক্তিগত তথ্য ও ডিজিটাল আইডি", Icons.Outlined.Badge, primary)
        )
    )

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "রোল-ভিত্তিক ড্যাশবোর্ড ও মডিউল",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "লগইন করার পর আপনার রোল অনুযায়ী নির্ধারিত ড্যাশবোর্ড খুলবে",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Segmented Role Selector
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                roleTabs.forEachIndexed { index, (label, icon, tag) ->
                    val selected = selectedTab == index
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable { onSelectTab(index) }
                            .testTag(tag)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 6.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Animated 2x2 Architectural Tile Grid
            AnimatedContent(
                targetState = selectedTab,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "role_modules_transition"
            ) { tabIndex ->
                val tiles = modulesByTab.getOrElse(tabIndex) { modulesByTab.first() }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    tiles.chunked(2).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = tile.tint.copy(alpha = 0.12f),
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = tile.icon,
                                                    contentDescription = null,
                                                    tint = tile.tint,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = tile.title,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoogleBrandMonogram(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.22f
        val inset = strokeWidth / 2f
        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -2f,
            sweepAngle = 60f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 56f,
            sweepAngle = 94f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 148f,
            sweepAngle = 64f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = 210f,
            sweepAngle = 105f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(size.width * 0.50f, size.height * 0.50f),
            end = Offset(size.width - inset * 0.15f, size.height * 0.50f),
            strokeWidth = strokeWidth,
            cap = StrokeCap.Butt
        )
    }
}
