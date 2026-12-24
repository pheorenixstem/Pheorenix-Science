package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LanguageOption
import com.example.data.PhysicsEntry
import com.example.data.SimType
import com.example.data.TranslationUiState
import com.example.ui.components.FormulaPlate
import com.example.ui.components.LanguageSelectorPill
import com.example.ui.components.SmallTagBadge
import com.example.ui.components.TranslationResultCard
import com.example.ui.screens.graph.GraphLaunchRequest
import com.example.ui.screens.graph.physicsLawGraphForId
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhysicsDetailScreen(
    entry: PhysicsEntry,
    language: LanguageOption,
    translationState: TranslationUiState,
    deepDiveState: TranslationUiState,
    onBack: () -> Unit,
    onOpenLanguageSheet: () -> Unit,
    onTranslate: (Boolean) -> Unit,
    onDeepDive: () -> Unit,
    onOpenSolver: (String) -> Unit,
    onOpenCalcExpr: (String) -> Unit,
    onLaunchSim: (SimType) -> Unit,
    onOpenProblemSolver: (String) -> Unit,
    onPlotGraph: (GraphLaunchRequest) -> Unit = {},
    isBookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val accent = domainAccentColor(entry.domain)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                        )
                    }
                },
                title = {
                    Text(
                        text = entry.kind.label,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                actions = {
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("bookmark_law_button"),
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Remove bookmark" else "Save bookmark",
                            tint = if (isBookmarked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SmallTagBadge(
                    label = entry.domain.label.uppercase(),
                    tint = accent,
                    containerColor = domainContainerColor(entry.domain),
                )
                SmallTagBadge(
                    label = entry.year,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.displayMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Formulation: ${entry.author} (${entry.year})",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            FormulaPlate(
                formula = entry.formula,
                secondaryFormula = entry.secondaryFormula,
                accentColor = accent,
            )

            // Instant actions row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        if (language.code.lowercase() == "en") {
                            onOpenLanguageSheet()
                        } else {
                            onTranslate(false)
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("translate_entry_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.Translate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (language.code.lowercase() == "en") "Translate" else "Translate (${language.nativeName})",
                        maxLines = 1,
                    )
                }

                if (entry.relatedSim != null) {
                    OutlinedButton(
                        onClick = { onLaunchSim(entry.relatedSim) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("open_3d_sim_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
                    ) {
                        Icon(Icons.Rounded.ViewInAr, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("3D Lab")
                    }
                }
            }

            // Live AI Translation Card
            TranslationResultCard(
                title = "Translation · ${language.name}",
                state = translationState,
                languageName = language.name,
                onRetry = { onTranslate(true) },
            )

            // Formal Statement & Exposition
            SectionCard(title = "Formal Statement & Theoretical Exposition") {
                Text(
                    text = entry.summary,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = entry.explanation,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Symbols, Physical Quantities & SI Units
            SectionCard(title = "Symbols, Physical Quantities & SI Units") {
                entry.variables.forEachIndexed { idx, variable ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        ) {
                            Text(
                                text = variable.symbol,
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = variable.meaning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "Unit: ${variable.unit}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    if (idx < entry.variables.lastIndex) {
                        HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.45f))
                    }
                }
            }

            // Mathematical Derivation & Validity
            SectionCard(title = "Mathematical Derivation & Theoretical Basis") {
                Text(
                    text = entry.derivationNote,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = "Regime of Validity") {
                Text(
                    text = entry.domainOfValidity,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = "Experimental Verification & Physical Realizations") {
                Text(
                    text = entry.realWorldExample,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            // Plot Equation Graph button (if law maps to a plottable curve)
            val graphPreset = physicsLawGraphForId(entry.id)
            if (graphPreset != null) {
                OutlinedButton(
                    onClick = { onPlotGraph(graphPreset) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("plot_law_graph_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = QuantumViolet),
                ) {
                    Icon(Icons.Rounded.ShowChart, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Plot Graph (${graphPreset.expression})")
                }
            }

            // Calculator & AI Deep Dive actions
            if (entry.solverId != null || entry.calculatorExpr != null) {
                OutlinedButton(
                    onClick = {
                        when {
                            entry.solverId != null -> onOpenSolver(entry.solverId)
                            entry.calculatorExpr != null -> onOpenCalcExpr(entry.calculatorExpr)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("solve_in_calc_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                ) {
                    Icon(Icons.Rounded.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Solve Equation in Calculator")
                }
            }

            OutlinedButton(
                onClick = {
                    onOpenProblemSolver(
                        "Pose and solve a challenging, multi-step university-level physics problem applying ${entry.title} (${entry.formula}), including full algebraic derivation and numerical verification."
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("solve_complex_deepseek_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)),
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = MaterialTheme.colorScheme.tertiary,
                ),
            ) {
                Icon(Icons.Rounded.Psychology, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Solve Complex Problem (DeepSeek)")
            }

            Button(
                onClick = onDeepDive,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp)
                    .testTag("ai_deep_dive_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                ),
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Step-by-Step Derivation & Worked Example")
            }

            TranslationResultCard(
                title = "Deep Derivation (${language.name})",
                state = deepDiveState,
                languageName = language.name,
                onRetry = onDeepDive,
            )
        }
    }
}

@Composable
fun SectionCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, ObservatoryOutline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            content()
        }
    }
}
