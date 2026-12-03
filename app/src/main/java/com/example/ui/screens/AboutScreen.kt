package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.ui.components.AvatarImage
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.util.SchoolDateUtil
import com.example.util.SchoolIntentActions
import com.example.viewmodel.SchoolUiState

private const val PRIVACY_POLICY_URL = "https://firebase.google.com/support/privacy"
private const val SUPPORT_EMAIL = "abirmahmudm116@gmail.com"

@Composable
fun AboutScreen(
    state: SchoolUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    var showPrivacyDialog by remember { mutableStateOf(false) }

    val versionLabel = remember {
        "${BuildConfig.VERSION_NAME} (${SchoolDateUtil.toBnDigits(BuildConfig.VERSION_CODE.toString())})"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("about_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "পেছনে"
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.about_title),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = stringResource(R.string.about_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Hero Brand & App Version Card
        Card(
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("about_brand_card")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary,
                                MaterialTheme.colorScheme.tertiary
                            )
                        )
                    )
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color.White,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary),
                            modifier = Modifier.size(66.dp)
                        ) {
                            AvatarImage(
                                photoPath = state.schoolProfile.logoPath,
                                fallbackResId = R.drawable.img_school_crest,
                                contentDescription = state.schoolProfile.nameBn,
                                size = 66.dp,
                                shape = CircleShape,
                                modifier = Modifier.padding(4.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.schoolProfile.nameBn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.app_tagline),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.80f)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("about_version_badge")
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = stringResource(R.string.about_version_label),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = "v$versionLabel",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.15f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = "অ্যাপ্লিকেশন আইডি",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                )
                                Text(
                                    text = BuildConfig.APPLICATION_ID,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Privacy Policy Section
        SectionHeader(title = stringResource(R.string.about_privacy_section))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            runCatching { context.startActivity(intent) }
                        }
                        .padding(8.dp)
                        .testTag("about_privacy_policy_link"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldPrimaryContainer,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.PrivacyTip,
                                contentDescription = stringResource(R.string.about_privacy_policy_cta),
                                tint = EmeraldPrimary
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.about_privacy_policy_cta),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = PRIVACY_POLICY_URL,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            textDecoration = TextDecoration.Underline,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "ব্রাউজারে খুলুন",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                Text(
                    text = "শিক্ষার্থী, শিক্ষক, হাজিরা, বেতন ও পরীক্ষার সকল রেকর্ড বিদ্যালয়ের লোকাল Room ডাটাবেজ এবং অনুমোদিত Firebase Firestore-এ সংরক্ষিত থাকে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                FilledTonalButton(
                    onClick = { showPrivacyDialog = true },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .testTag("about_privacy_summary_button")
                ) {
                    Icon(Icons.Outlined.Policy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("তথ্য সুরক্ষা ও গোপনীয়তা নীতি পড়ুন")
                }
            }
        }

        // Contact Support Section
        SectionHeader(title = stringResource(R.string.about_support_section))
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SupportActionRow(
                    icon = Icons.Outlined.Email,
                    accent = SlateIndigo,
                    title = "টেকনিক্যাল সাপোর্ট ইমেইল",
                    subtitle = SUPPORT_EMAIL,
                    actionLabel = "ইমেইল",
                    testTag = "about_support_email_button",
                    onClick = {
                        val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:$SUPPORT_EMAIL")
                            putExtra(Intent.EXTRA_SUBJECT, "${state.schoolProfile.nameBn} - ${context.getString(R.string.app_name)} সাপোর্ট (v${BuildConfig.VERSION_NAME})")
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(emailIntent) }
                    }
                )

                if (state.schoolProfile.phone.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SupportActionRow(
                        icon = Icons.Outlined.Call,
                        accent = EmeraldPrimary,
                        title = "বিদ্যালয়ের অফিস হেল্পলাইন",
                        subtitle = state.schoolProfile.phone,
                        actionLabel = "কল",
                        testTag = "about_support_call_button",
                        onClick = {
                            SchoolIntentActions.dialNumber(context, state.schoolProfile.phone)
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SupportActionRow(
                        icon = Icons.Rounded.Chat,
                        accent = StatusPresentGreen,
                        title = "অফিস WhatsApp সাপোর্ট",
                        subtitle = state.schoolProfile.phone,
                        actionLabel = "মেসেজ",
                        testTag = "about_support_whatsapp_button",
                        onClick = {
                            SchoolIntentActions.openWhatsApp(
                                context = context,
                                phone = state.schoolProfile.phone,
                                message = "আসসালামু আলাইকুম, ${state.schoolProfile.nameBn} (${context.getString(R.string.app_name)} v${BuildConfig.VERSION_NAME}) সম্পর্কে সহায়তা প্রয়োজন।"
                            )
                        }
                    )
                } else {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    SupportActionRow(
                        icon = Icons.Outlined.Share,
                        accent = EmeraldPrimary,
                        title = "সাপোর্ট তথ্য শেয়ার করুন",
                        subtitle = "অফিস ফোন নম্বর সেটিংস থেকে যুক্ত করলে কল ও WhatsApp সক্রিয় হবে",
                        actionLabel = "শেয়ার",
                        testTag = "about_support_share_button",
                        onClick = {
                            SchoolIntentActions.sharePlainText(
                                context = context,
                                subject = "${state.schoolProfile.nameBn} - সাপোর্ট",
                                text = "${state.schoolProfile.nameBn}\nঅ্যাপ: ${context.getString(R.string.app_name)} v${BuildConfig.VERSION_NAME}\nসাপোর্ট ইমেইল: $SUPPORT_EMAIL"
                            )
                        }
                    )
                }

                if (state.schoolProfile.addressBn.isNotBlank() || state.schoolProfile.principalName.isNotBlank()) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (state.schoolProfile.principalName.isNotBlank()) {
                                Text(
                                    text = "প্রধান শিক্ষক / অধ্যক্ষ: ${state.schoolProfile.principalName}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (state.schoolProfile.addressBn.isNotBlank()) {
                                Text(
                                    text = "ঠিকানা: ${state.schoolProfile.addressBn}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.schoolProfile.eiin.isNotBlank()) {
                                Text(
                                    text = "EIIN: ${state.schoolProfile.eiin} • শিক্ষাবর্ষ ${state.schoolProfile.academicYear}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(48.dp))
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            icon = { Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = EmeraldPrimary) },
            title = { Text("গোপনীয়তা নীতি ও তথ্য নিরাপত্তা") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "১. ব্যবহারকারী যাচাই: শুধুমাত্র প্রতিষ্ঠানের অনুমোদিত Google অ্যাকাউন্ট (অ্যাডমিন, শিক্ষক, শিক্ষার্থী) প্রবেশ করতে পারে।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "২. তথ্য সংরক্ষণ: শিক্ষার্থী, শিক্ষক, হাজিরা, বেতন রসিদ ও ফলাফল অফলাইন Room ডাটাবেজ ও বিদ্যালয়ের নির্ধারিত Firebase Firestore-এ সংরক্ষিত থাকে।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "৩. তৃতীয় পক্ষের বিজ্ঞাপন নেই: এই অ্যাপে কোনো বিজ্ঞাপন বা বাণিজ্যিক ট্র্যাকার ব্যবহার করা হয়নি।",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "৪. পূর্ণ নিয়ন্ত্রণ: অ্যাডমিন সেটিংস থেকে যেকোনো সময় JSON ব্যাকআপ এক্সপোর্ট বা স্টাফ অ্যাক্সেস বন্ধ করতে পারবেন।",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) {
                    Text(stringResource(R.string.btn_close))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showPrivacyDialog = false
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    }
                ) {
                    Text("ওয়েব নীতি দেখুন")
                }
            }
        )
    }
}

@Composable
private fun SupportActionRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    actionLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = accent.copy(alpha = 0.14f),
            modifier = Modifier.size(42.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = title, tint = accent)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Surface(
            shape = RoundedCornerShape(50),
            color = accent.copy(alpha = 0.12f)
        ) {
            Text(
                text = actionLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}
