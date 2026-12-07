package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BuildCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ManageAccounts
import androidx.compose.material.icons.filled.Shop
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStudySemanticColors
import com.example.ui.theme.LocalStudyTextMerge
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import java.security.MessageDigest

private const val EXPECTED_FIREBASE_SHA1 =
    "7B:4C:C2:2B:A1:FE:ED:E5:04:2B:50:50:3E:FF:2E:4F:43:89:05:A3"

@Immutable
private data class SignInDeviceDiagnostics(
    val packageName: String,
    val installedSha1: String?,
    val playServicesOk: Boolean,
    val playServicesStatusLabel: String,
) {
    val sha1MatchesExpected: Boolean?
        get() = installedSha1?.equals(EXPECTED_FIREBASE_SHA1, ignoreCase = true)
}

@Composable
fun SignInTroubleshootingDialog(
    open: Boolean,
    onDismiss: () -> Unit,
    lastErrorMessage: String? = null,
) {
    if (!open) return

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val semantic = LocalStudySemanticColors.current
    val textMerge = LocalStudyTextMerge.current

    val diagnostics = remember(context) { collectSignInDiagnostics(context) }
    var copiedSha1 by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.testTag("signin_troubleshooting_dialog"),
        icon = {
            Icon(
                imageVector = Icons.Filled.BuildCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        title = {
            Text(
                text = "লগইন সমস্যা সমাধান (Troubleshooting)",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState()),
            ) {
                if (!lastErrorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "সর্বশেষ ত্রুটি: $lastErrorMessage",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            textAlign = textMerge.bodyTextAlign,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }

                // Live Device & App Diagnostics Summary
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(12.dp),
                    ) {
                        Text(
                            text = "ডিভাইস ও অ্যাপ ডায়াগনস্টিকস",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = "প্যাকেজ: ${diagnostics.packageName}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        // Play Services live badge
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (diagnostics.playServicesOk) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = if (diagnostics.playServicesOk) semantic.verifiedFg else MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Google Play Services: ${diagnostics.playServicesStatusLabel}",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                color = if (diagnostics.playServicesOk) semantic.verifiedFg else MaterialTheme.colorScheme.error,
                            )
                        }

                        // Installed APK SHA-1 check
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            val matchState = diagnostics.sha1MatchesExpected
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = if (matchState == true) Icons.Filled.CheckCircle else Icons.Filled.WarningAmber,
                                    contentDescription = null,
                                    tint = when (matchState) {
                                        true -> semantic.verifiedFg
                                        false -> MaterialTheme.colorScheme.error
                                        null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = when (matchState) {
                                        true -> "ইনস্টলকৃত APK SHA-1 Firebase কনফিগের সাথে মিলছে ✓"
                                        false -> "ইনস্টলকৃত APK SHA-1 Firebase কনফিগের সাথে মিলছে না ⚠️"
                                        null -> "APK SHA-1 পাওয়া যায়নি"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = when (matchState) {
                                        true -> semantic.verifiedFg
                                        false -> MaterialTheme.colorScheme.error
                                        null -> MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }

                            if (!diagnostics.installedSha1.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(8.dp),
                                    ) {
                                        Text(
                                            text = "এই APK-এর SHA-1:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = diagnostics.installedSha1,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        TextButton(
                                            onClick = {
                                                clipboard.setText(AnnotatedString(diagnostics.installedSha1))
                                                copiedSha1 = true
                                            },
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .testTag("copy_sha1_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.ContentCopy,
                                                contentDescription = null,
                                                modifier = Modifier.size(14.dp),
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(if (copiedSha1) "SHA-1 কপি হয়েছে ✓" else "SHA-1 কপি করুন")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Step-by-step instructions
                TroubleshootingStepCard(
                    stepNumber = "১",
                    title = "রিলিজ কীস্টোর / APK-এর SHA-1 বের করুন",
                    body = "নিজস্ব রিলিজ কীস্টোর দিয়ে বিল্ড করলে টার্মিনালে নিচের কমান্ড চালিয়ে SHA-1 দেখুন অথবা উপরের 'এই APK-এর SHA-1' কপি করুন। Play Store-এ আপলোড করা থাকলে Play Console → Setup → App integrity → App signing থেকে App signing key-এর SHA-1 নিন।\n\nকমান্ড:\nkeytool -list -v -keystore release.jks -alias <key-alias>",
                    bodyAlign = textMerge.bodyTextAlign,
                )

                TroubleshootingStepCard(
                    stepNumber = "২",
                    title = "Firebase Console-এ SHA-1 মিলিয়ে দেখুন",
                    body = "Firebase Console → প্রজেক্ট সেটিংস (⚙️) → Your apps → '${diagnostics.packageName}'-এ যান। নিচে 'SHA certificate fingerprints' তালিকায় আপনার রিলিজ SHA-1 ও SHA-256 আছে কিনা দেখুন। না থাকলে 'Add fingerprint'-এ যোগ করে নতুন google-services.json ডাউনলোড ও অ্যাপ পুনরায় বিল্ড করুন।",
                    bodyAlign = textMerge.bodyTextAlign,
                )

                TroubleshootingStepCard(
                    stepNumber = "৩",
                    title = "Google Play Services যাচাই ও আপডেট করুন",
                    body = "ডিভাইসে পুরোনো বা নিষ্ক্রিয় Google Play Services থাকলে Credential Manager ক্রেডেনশিয়াল খুঁজে পায় না। Play Store থেকে Google Play Services আপডেট আছে কিনা দেখুন এবং প্রয়োজনে অ্যাপের ক্যাশ পরিষ্কার করে আবার চেষ্টা করুন।",
                    bodyAlign = textMerge.bodyTextAlign,
                    actionLabel = "Play Services দেখুন",
                    actionIcon = Icons.Filled.Shop,
                    actionTestTag = "open_play_services_button",
                    onActionClick = { openPlayServicesInStore(context) },
                )

                TroubleshootingStepCard(
                    stepNumber = "৪",
                    title = "ফোনের Google অ্যাকাউন্ট ও Credential সেবা দেখুন",
                    body = "ফোনের Settings → Google / Passwords & accounts-এ অন্তত একটি সক্রিয় Google অ্যাকাউন্ট সিঙ্ক করা আছে কিনা নিশ্চিত করুন এবং 'Google' যেন Preferred credential / autofill service হিসেবে চালু থাকে। একই ডিভাইসে পুরোনো ভিন্ন কীস্টোরে সাইন করা APK থাকলে আগে সেটি আনইনস্টল করুন।",
                    bodyAlign = textMerge.bodyTextAlign,
                    actionLabel = "অ্যাকাউন্ট সেটিংস খুলুন",
                    actionIcon = Icons.Filled.ManageAccounts,
                    actionTestTag = "open_account_settings_button",
                    onActionClick = { openAccountSettings(context) },
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_troubleshooting_button"),
            ) {
                Text("বুঝেছি")
            }
        },
    )
}

@Composable
private fun TroubleshootingStepCard(
    stepNumber: String,
    title: String,
    body: String,
    bodyAlign: androidx.compose.ui.text.style.TextAlign,
    actionLabel: String? = null,
    actionIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    actionTestTag: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                ) {
                    Text(
                        text = "ধাপ $stepNumber",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = bodyAlign,
            )
            if (actionLabel != null && onActionClick != null) {
                OutlinedButton(
                    onClick = onActionClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .then(if (actionTestTag != null) Modifier.testTag(actionTestTag) else Modifier),
                ) {
                    if (actionIcon != null) {
                        Icon(
                            imageVector = actionIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(actionLabel)
                }
            }
        }
    }
}

private fun collectSignInDiagnostics(context: Context): SignInDeviceDiagnostics {
    val pkg = context.packageName
    val sha1 = readInstalledSigningSha1(context, pkg)
    val availability = GoogleApiAvailability.getInstance()
    val statusCode = runCatching { availability.isGooglePlayServicesAvailable(context) }
        .getOrDefault(ConnectionResult.SERVICE_INVALID)
    val gmsVersion = runCatching {
        @Suppress("DEPRECATION")
        context.packageManager.getPackageInfo("com.google.android.gms", 0).versionName
    }.getOrNull()

    val statusLabel = when (statusCode) {
        ConnectionResult.SUCCESS ->
            if (!gmsVersion.isNullOrBlank()) "সচল (v$gmsVersion)" else "সচল ও আপডেটেড"
        ConnectionResult.SERVICE_VERSION_UPDATE_REQUIRED ->
            "আপডেট প্রয়োজন (${gmsVersion ?: "পুরোনো সংস্করণ"})"
        ConnectionResult.SERVICE_MISSING ->
            "ডিভাইসে Play Services পাওয়া যায়নি"
        ConnectionResult.SERVICE_DISABLED ->
            "Play Services নিষ্ক্রিয় করা আছে"
        ConnectionResult.SERVICE_UPDATING ->
            "Play Services আপডেট হচ্ছে..."
        else ->
            "সমস্যা (${runCatching { availability.getErrorString(statusCode) }.getOrDefault("কোড $statusCode")})"
    }

    return SignInDeviceDiagnostics(
        packageName = pkg,
        installedSha1 = sha1,
        playServicesOk = statusCode == ConnectionResult.SUCCESS,
        playServicesStatusLabel = statusLabel,
    )
}

@Suppress("DEPRECATION")
private fun readInstalledSigningSha1(context: Context, packageName: String): String? = runCatching {
    val pm = context.packageManager
    val certBytes: ByteArray? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        val signingInfo = info.signingInfo
        val signer = when {
            signingInfo == null -> null
            signingInfo.hasMultipleSigners() -> signingInfo.apkContentsSigners.firstOrNull()
            else -> signingInfo.signingCertificateHistory.firstOrNull()
        }
        signer?.toByteArray()
    } else {
        val info = pm.getPackageInfo(packageName, PackageManager.GET_SIGNATURES)
        info.signatures?.firstOrNull()?.toByteArray()
    }
    if (certBytes == null) return@runCatching null
    val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
    digest.joinToString(":") { b -> "%02X".format(b) }
}.getOrNull()

private fun openPlayServicesInStore(context: Context) {
    val marketIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("market://details?id=com.google.android.gms"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val webIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=com.google.android.gms"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(marketIntent) }
        .onFailure { runCatching { context.startActivity(webIntent) } }
}

private fun openAccountSettings(context: Context) {
    val syncIntent = Intent(Settings.ACTION_SYNC_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val fallbackIntent = Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(syncIntent) }
        .onFailure { runCatching { context.startActivity(fallbackIntent) } }
}
