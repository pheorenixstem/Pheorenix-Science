package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.CosmicPhenomenon
import com.example.data.LanguageOption
import com.example.data.SimType
import com.example.data.TranslationUiState
import com.example.ui.components.FormulaPlate
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.SmallTagBadge
import com.example.ui.components.TranslationResultCard
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.StellarAmberContainer

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CosmosDetailScreen(
    item: CosmicPhenomenon,
    language: LanguageOption,
    translationState: TranslationUiState,
    deepDiveState: TranslationUiState,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onTranslate: (Boolean) -> Unit,
    onDeepDive: () -> Unit,
    onOpenSolver: (String) -> Unit,
    onLaunchSim: (SimType) -> Unit,
    onOpenProblemSolver: (String) -> Unit,
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
) {
    BackHandler(onBack = onBack)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("cosmos_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Text(
                        item.category.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                actions = {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bookmark_cosmos_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Save bookmark",
                            tint = if (isBookmarked) StellarAmber else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    LanguageSelectorPill(
                        language = language,
                        onClick = onOpenLanguageSheet,
                        modifier = Modifier.padding(end = 12.dp),
                    )
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Hero Image Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(22.dp)),
            ) {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(item.imageRes)
                } else {
                    null
                }
                AsyncImage(
                    model = item.imageRes,
                    contentDescription = item.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC070B14)))
                        )
                )
                SmallTagBadge(
                    label = item.scaleLabel,
                    tint = StellarAmber,
                    containerColor = Color(0xCC241502),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                )
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )

            FormulaPlate(
                formula = item.keyEquation,
                accentColor = StellarAmber,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (language.code.lowercase() == "en") onOpenLanguageSheet() else onTranslate(false)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("translate_cosmos_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (language.code.lowercase() == "en") "Translate" else "Translate (${language.nativeName})",
                        maxLines = 1,
                    )
                }

                if (item.relatedSim != null) {
                    OutlinedButton(
                        onClick = { onLaunchSim(item.relatedSim) },
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    ) {
                        Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Lab")
                    }
                }
            }

            TranslationResultCard(
                title = "Translation · ${language.name}",
                state = translationState,
                languageName = language.name,
                onRetry = { onTranslate(true) },
            )

            SectionCard(title = "Theoretical Basis & Physical Origin") {
                Text(
                    text = item.theoreticalCause,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            SectionCard(title = "Causal Physical Mechanism") {
                item.mechanismSteps.forEachIndexed { idx, step ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = StellarAmberContainer,
                            modifier = Modifier.size(26.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = StellarAmber,
                                )
                            }
                        }
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            SectionCard(title = "Empirical & Observational Evidence") {
                Text(
                    text = item.observationalEvidence,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = "Open Theoretical Problems") {
                Text(
                    text = item.openQuestions,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (item.solverId != null) {
                OutlinedButton(
                    onClick = { onOpenSolver(item.solverId) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Calculate with Equation Solver")
                }
            }

            OutlinedButton(
                onClick = {
                    onOpenProblemSolver(
                        "Pose and rigorously solve an advanced astrophysics calculation involving ${item.title} (${item.keyEquation}), detailing all theoretical assumptions, relativistic/quantum corrections, and order-of-magnitude checks."
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("solve_cosmos_deepseek_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.tertiary,
                ),
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Solve Cosmic Problem (DeepSeek)")
            }

            Button(
                onClick = onDeepDive,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Explore Competing Theories & Astrophysics")
            }

            TranslationResultCard(
                title = "Deep Theoretical Analysis (${language.name})",
                state = deepDiveState,
                languageName = language.name,
                onRetry = onDeepDive,
            )
        }
    }
}
