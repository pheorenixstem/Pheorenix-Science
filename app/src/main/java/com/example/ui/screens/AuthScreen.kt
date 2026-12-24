package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.ui.auth.ActiveAuthProvider
import com.example.ui.auth.AuthProviderButtonStack
import com.example.ui.auth.FederatedAuthProvider
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.checkPendingOAuthResult
import com.example.ui.auth.onGoogleSignInClicked
import com.example.ui.auth.onOAuthProviderSignInClicked
import com.example.ui.components.SelectablePill
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.SupernovaRose

private enum class AuthTab { LOGIN, SIGN_UP }

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueAsGuest: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var activeTab by remember { mutableStateOf(AuthTab.LOGIN) }
    var activeProvider by remember { mutableStateOf<ActiveAuthProvider?>(null) }
    var isCheckingSession by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        checkPendingOAuthResult(
            onAuthSuccess = {
                isCheckingSession = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isCheckingSession = false
                errorMessage = msg
            },
            onNoPending = {
                attemptAutoSignIn(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = {
                        isCheckingSession = false
                        onAuthSuccess()
                    },
                    onUnauthenticated = {
                        isCheckingSession = false
                    },
                    scope = scope,
                )
            },
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Observatory Hero Artwork
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_observatory),
                    contentDescription = "Deep space observatory illustration",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color.Transparent,
                                    Color(0xBB070B14),
                                    Color(0xF2070B14),
                                )
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "PHYSICA OBSERVATORY",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = if (activeTab == AuthTab.LOGIN) "Welcome Back" else "Create Free Account",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                    Text(
                        text = "Laws of physics, cosmic phenomena, 3D labs & AI tutors.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD6E2F5),
                    )
                }
            }

            // Segmented Switcher: Log In / Create Free Account
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SelectablePill(
                    label = "Log In",
                    selected = activeTab == AuthTab.LOGIN,
                    onClick = {
                        activeTab = AuthTab.LOGIN
                        errorMessage = null
                    },
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_tab_login"),
                )
                SelectablePill(
                    label = "Free Sign Up",
                    selected = activeTab == AuthTab.SIGN_UP,
                    onClick = {
                        activeTab = AuthTab.SIGN_UP
                        errorMessage = null
                    },
                    accentColor = AuroraEmerald,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("auth_tab_signup"),
                )
            }

            // Free Account / Sign-In Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(
                    1.dp,
                    if (activeTab == AuthTab.SIGN_UP) AuroraEmerald.copy(alpha = 0.45f) else ObservatoryOutline,
                ),
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (activeTab == AuthTab.LOGIN) {
                                    "Sign in to your account"
                                } else {
                                    "Start your free Physica account"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (activeTab == AuthTab.LOGIN) {
                                    "Access your saved profile, bookmarks & custom AI bots."
                                } else {
                                    "No credit card required · Instant cloud setup"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (activeTab == AuthTab.SIGN_UP) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = AuroraEmerald.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "FREE",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = AuroraEmerald,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    }

                    // Free Account Perks
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PerkRow(
                            icon = Icons.Rounded.CloudDone,
                            text = "Personal cloud profile with focus area & bio",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                        PerkRow(
                            icon = Icons.Rounded.Bookmark,
                            text = "Save favorite physics laws & cosmic phenomena",
                            tint = AuroraEmerald,
                        )
                        PerkRow(
                            icon = Icons.Rounded.Translate,
                            text = "Instant multilingual explanations & custom bot voices",
                            tint = QuantumViolet,
                        )
                        PerkRow(
                            icon = Icons.Rounded.AutoAwesome,
                            text = "Interactive 3D simulations & DeepSeek solver mode",
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }

                    if (errorMessage != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, SupernovaRose.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_error_banner"),
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = SupernovaRose,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = errorMessage.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SupernovaRose,
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    AuthProviderButtonStack(
                        activeProvider = activeProvider,
                        isCheckingSession = isCheckingSession,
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
                        onGuestClick = onContinueAsGuest,
                        googleTestTag = "google_sign_in_button",
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AuroraEmerald,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Guest mode runs locally · Sign in anytime to sync bookmarks",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Text(
                text = "Google Sign-In is ready to use. Microsoft and Meta require enabling their providers in Firebase Console (Authentication → Sign-in method).",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp),
            )
        }
    }
}

@Composable
private fun PerkRow(
    icon: ImageVector,
    text: String,
    tint: Color,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = tint.copy(alpha = 0.14f),
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
}
