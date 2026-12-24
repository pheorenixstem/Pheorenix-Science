package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.LanguageOption
import com.example.ui.auth.ActiveAuthProvider
import com.example.ui.auth.AuthProviderButtonStack
import com.example.ui.auth.FederatedAuthProvider
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.onOAuthProviderSignInClicked
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.SupernovaRose

@Composable
fun GuestProfileScreen(
    language: LanguageOption,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit,
    onOpenBotCustomizer: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onExitGuest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeProvider by remember { mutableStateOf<ActiveAuthProvider?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
            .padding(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("guest_profile_back_button"),
            ) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "EXPLORING LOCALLY",
                    style = MaterialTheme.typography.labelSmall,
                    color = StellarAmber,
                )
                Text(
                    text = "Guest Profile",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StellarAmber.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.55f)),
            ) {
                Text(
                    text = "GUEST",
                    style = MaterialTheme.typography.labelSmall,
                    color = StellarAmber,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
        }

        // Guest Identity Card
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(StellarAmber.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonOutline,
                        contentDescription = null,
                        tint = StellarAmber,
                        modifier = Modifier.size(30.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = "Guest Explorer",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "All labs, laws, 3D particle fields, calculator & bot customization work locally.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // Upgrade to Free Google Account Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "SAVE PROGRESS WITH A FREE ACCOUNT",
                    style = MaterialTheme.typography.labelMedium,
                    color = AuroraEmerald,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Cloud profile with display name, bio & physics focus area",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Bookmark, contentDescription = null, tint = AuroraEmerald, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Bookmark favorite physics laws & cosmic phenomena",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                if (errorMessage != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, SupernovaRose.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = SupernovaRose, modifier = Modifier.size(16.dp))
                            Text(text = errorMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = SupernovaRose)
                        }
                    }
                }

                AuthProviderButtonStack(
                    activeProvider = activeProvider,
                    isCheckingSession = false,
                    onGoogleClick = {
                        activeProvider = ActiveAuthProvider.GOOGLE
                        errorMessage = null
                        onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {
                                activeProvider = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                activeProvider = null
                                errorMessage = msg
                            },
                            scope = scope,
                            onAuthCancelled = {
                                activeProvider = null
                            },
                        )
                    },
                    onMicrosoftClick = {
                        activeProvider = ActiveAuthProvider.MICROSOFT
                        errorMessage = null
                        onOAuthProviderSignInClicked(
                            context = context,
                            provider = FederatedAuthProvider.MICROSOFT,
                            onAuthSuccess = {
                                activeProvider = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                activeProvider = null
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                activeProvider = null
                            },
                        )
                    },
                    onMetaClick = {
                        activeProvider = ActiveAuthProvider.META
                        errorMessage = null
                        onOAuthProviderSignInClicked(
                            context = context,
                            provider = FederatedAuthProvider.META,
                            onAuthSuccess = {
                                activeProvider = null
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                activeProvider = null
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                activeProvider = null
                            },
                        )
                    },
                    googleTestTag = "guest_sign_in_google_button",
                    microsoftTestTag = "guest_sign_in_microsoft_button",
                    metaTestTag = "guest_sign_in_meta_button",
                )
            }
        }

        // Local Preferences Shortcuts
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, ObservatoryOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable(onClick = onOpenBotCustomizer)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("guest_open_bot_customizer"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = QuantumViolet)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bot Customization & Presets", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Tailor voice, avatar, tone & custom prompts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .clickable(onClick = onOpenLanguageSheet)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .testTag("guest_open_language"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Language, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Translation Language", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "${language.name} (${language.nativeName})",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onExitGuest,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 50.dp)
                .testTag("guest_back_to_signin_button"),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, ObservatoryOutline),
        ) {
            Text("Back to Sign-In Screen")
        }
    }
}
