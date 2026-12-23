package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.onGoogleSignInClicked
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.theme.DeltaEmerald
import com.example.ui.theme.TacticalBg
import com.example.ui.theme.TacticalBgDeep
import com.example.ui.theme.TacticalBorder
import com.example.ui.theme.TacticalOrange
import com.example.ui.theme.TacticalSurface

@Composable
fun AuthScreen(
    currentLanguage: AppLanguage,
    isFirebaseReady: Boolean = true,
    onToggleLanguage: () -> Unit,
    onAuthSuccess: () -> Unit,
    onPlayOffline: () -> Unit = {}
) {
    val strings = LocalStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(TacticalBgDeep)
    ) {
        // Hero background key art
        Image(
            painter = painterResource(id = R.drawable.img_hero_banner),
            contentDescription = "AGENT 71 Delta Island",
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to TacticalBgDeep.copy(alpha = 0.55f),
                        0.45f to TacticalBg.copy(alpha = 0.65f),
                        1f to TacticalBgDeep.copy(alpha = 0.96f)
                    )
                )
        )

        // Language toggle in safe top-right corner
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                onClick = onToggleLanguage,
                shape = RoundedCornerShape(24.dp),
                color = TacticalSurface.copy(alpha = 0.88f),
                modifier = Modifier
                    .border(1.dp, DeltaEmerald.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
                    .testTag("auth_language_toggle")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.Language,
                        contentDescription = "Language",
                        tint = DeltaEmerald,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (currentLanguage == AppLanguage.EN) "বাংলা" else "EN",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Adaptive landscape/portrait Sign-In layout
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp)
        ) {
            val isLandscape = maxWidth >= 560.dp && maxWidth > maxHeight

            val brandingBlock: @Composable (Modifier) -> Unit = { mod ->
                Column(
                    modifier = mod,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_icon_fg),
                        contentDescription = "AGENT 71 Emblem",
                        modifier = Modifier
                            .size(if (isLandscape) 86.dp else 92.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .border(2.dp, TacticalOrange.copy(alpha = 0.8f), RoundedCornerShape(22.dp))
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.displayLarge.copy(letterSpacing = 4.sp),
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.tagline,
                        style = MaterialTheme.typography.titleMedium,
                        color = DeltaEmerald,
                        textAlign = TextAlign.Center
                    )
                }
            }

            val cardBlock: @Composable (Modifier) -> Unit = { mod ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = TacticalSurface.copy(alpha = 0.92f),
                    modifier = mod.border(1.dp, TacticalBorder, RoundedCornerShape(20.dp))
                ) {
                Column(
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = strings.signInDesc,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(14.dp))

                    if (errorMessage != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(10.dp),
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Button(
                        onClick = {
                            if (!isFirebaseReady) {
                                errorMessage = if (currentLanguage == AppLanguage.BN) {
                                    "এই APK-তে Gmail ক্লাউড সেভ কনফিগ (google-services.json) নেই। GitHub বিল্ডে app/google-services.json ও debug.keystore.base64 যুক্ত করুন, অথবা নিচে অফলাইন প্র্যাকটিস খেলুন।"
                                } else {
                                    "Gmail Cloud Save config (google-services.json) is missing in this APK. Include app/google-services.json and debug.keystore.base64 when building, or try Offline Practice below."
                                }
                                return@Button
                            }
                            val cm = credentialManager ?: run {
                                errorMessage = if (currentLanguage == AppLanguage.BN) {
                                    "এই ডিভাইসে Google/Gmail সাইন-ইন সার্ভিস চালু নেই।"
                                } else {
                                    "Google/Gmail Sign-In service unavailable on this device."
                                }
                                return@Button
                            }
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = cm,
                                scope = scope,
                                isBangla = currentLanguage == AppLanguage.BN,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = TacticalOrange,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(vertical = 12.dp, horizontal = 20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = Color.White,
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.signingIn,
                                style = MaterialTheme.typography.labelLarge
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.Email,
                                contentDescription = "Gmail",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = strings.signInGoogle,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }

                    if (!isFirebaseReady) {
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onPlayOffline,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, TacticalBorder),
                            contentPadding = PaddingValues(vertical = 10.dp, horizontal = 16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("offline_practice_button")
                        ) {
                            Text(
                                text = if (currentLanguage == AppLanguage.BN) "অফলাইন প্র্যাকটিস (শুধু এই ফোনে সেভ)"
                                else "Offline Practice (Local Save Only)",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.VerifiedUser,
                            contentDescription = null,
                            tint = DeltaEmerald,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = strings.authPrivacyNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = DeltaEmerald,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                }
            }

            if (isLandscape) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(28.dp)
                ) {
                    brandingBlock(Modifier.weight(0.46f))
                    cardBlock(Modifier.weight(0.54f).widthIn(max = 440.dp))
                }
            } else {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .widthIn(max = 460.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    brandingBlock(Modifier)
                    Spacer(Modifier.height(22.dp))
                    cardBlock(Modifier.fillMaxWidth())
                }
            }
        }
    }
}
