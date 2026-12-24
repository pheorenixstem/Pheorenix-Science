package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.calc.MathExpressionParser
import com.example.data.FormulaSolverCatalog
import com.example.data.FormulaSolverItem
import com.example.ui.CalcHistoryItem
import com.example.ui.components.FormulaPlate
import com.example.ui.components.SelectablePill
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.ObservatorySurfaceHighest
import com.example.ui.theme.StellarAmber

@Composable
fun CalculatorScreen(
    expression: String,
    useDegrees: Boolean,
    history: List<CalcHistoryItem>,
    initialSolverId: String?,
    onExpressionChange: (String) -> Unit,
    onToggleDegrees: () -> Unit,
    onEvaluateCommit: (String) -> Result<String>,
    onClearHistory: () -> Unit,
    onClearInitialSolver: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var solverMode by remember(initialSolverId) { mutableStateOf(initialSolverId != null) }
    var activeSolver by remember(initialSolverId) {
        mutableStateOf(FormulaSolverCatalog.findById(initialSolverId) ?: FormulaSolverCatalog.solvers.first())
    }

    LaunchedEffect(initialSolverId) {
        if (initialSolverId != null) {
            solverMode = true
            FormulaSolverCatalog.findById(initialSolverId)?.let { activeSolver = it }
            onClearInitialSolver()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Header + Mode toggle
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "SCIENTIFIC ENGINE",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "Calculator",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SelectablePill(
                    label = "Expression",
                    selected = !solverMode,
                    onClick = { solverMode = false },
                    modifier = Modifier.weight(1f),
                )
                SelectablePill(
                    label = "Formula Solver",
                    selected = solverMode,
                    onClick = { solverMode = true },
                    accentColor = StellarAmber,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (!solverMode) {
            ExpressionCalculatorSection(
                expression = expression,
                useDegrees = useDegrees,
                history = history,
                onExpressionChange = onExpressionChange,
                onToggleDegrees = onToggleDegrees,
                onEvaluateCommit = onEvaluateCommit,
                onClearHistory = onClearHistory,
            )
        } else {
            FormulaSolverSection(
                activeSolver = activeSolver,
                onSelectSolver = { activeSolver = it },
            )
        }
    }
}

@Composable
private fun ExpressionCalculatorSection(
    expression: String,
    useDegrees: Boolean,
    history: List<CalcHistoryItem>,
    onExpressionChange: (String) -> Unit,
    onToggleDegrees: () -> Unit,
    onEvaluateCommit: (String) -> Result<String>,
    onClearHistory: () -> Unit,
) {
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val livePreview by remember(expression, useDegrees) {
        derivedStateOf {
            if (expression.isBlank()) ""
            else runCatching {
                MathExpressionParser.formatResult(
                    MathExpressionParser.evaluate(expression, useDegrees)
                )
            }.getOrDefault("")
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Readout Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        onClick = onToggleDegrees,
                        modifier = Modifier.heightIn(min = 48.dp),
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = if (useDegrees) "DEG" else "RAD",
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    IconButton(
                        onClick = {
                            if (expression.isNotEmpty()) {
                                onExpressionChange(expression.dropLast(1))
                                errorMsg = null
                            }
                        },
                        modifier = Modifier.testTag("calc_backspace"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Backspace, contentDescription = "Backspace")
                    }
                }

                OutlinedTextField(
                    value = expression,
                    onValueChange = {
                        onExpressionChange(it)
                        errorMsg = null
                    },
                    textStyle = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        textAlign = TextAlign.End,
                    ),
                    placeholder = { Text("Enter equation e.g. 1*c^2") },
                    singleLine = false,
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_expression_input"),
                )

                Text(
                    text = errorMsg ?: if (livePreview.isNotEmpty()) "= $livePreview" else " ",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (errorMsg != null) MaterialTheme.colorScheme.error else AuroraEmerald,
                    textAlign = TextAlign.End,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calc_result_text"),
                )
            }
        }

        // Physics constants quick bar
        Text(
            text = "CONSTANTS (tap to insert)",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val constChips = listOf(
                "c" to "c (light)",
                "G" to "G (grav)",
                "h" to "h (Planck)",
                "hbar" to "ħ",
                "kB" to "kB",
                "NA" to "NA",
                "qe" to "qₑ",
                "me" to "mₑ",
                "mp" to "mₚ",
                "eps0" to "ε₀",
                "mu0" to "μ₀",
                "sigma" to "σ",
                "R" to "R",
            )
            items(constChips) { (token, label) ->
                Surface(
                    onClick = {
                        onExpressionChange(expression + token)
                        errorMsg = null
                    },
                    modifier = Modifier.heightIn(min = 48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.4f)),
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 12.dp),
                    ) {
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFamily,
                            color = StellarAmber,
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                }
            }
        }

        // Scientific Keypad
        val rows = listOf(
            listOf("sin(", "cos(", "tan(", "ln(", "log("),
            listOf("sqrt(", "^", "π", "e", "!"),
            listOf("(", ")", "7", "8", "9"),
            listOf("E", "÷", "4", "5", "6"),
            listOf("C", "×", "1", "2", "3"),
            listOf("−", "+", "0", ".", "="),
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    row.forEach { key ->
                        val isEquals = key == "="
                        val isClear = key == "C"
                        val isOp = key in setOf("÷", "×", "−", "+", "^")
                        val bg = when {
                            isEquals -> MaterialTheme.colorScheme.primary
                            isClear -> MaterialTheme.colorScheme.errorContainer
                            isOp -> MaterialTheme.colorScheme.primaryContainer
                            else -> ObservatorySurfaceHighest
                        }
                        val fg = when {
                            isEquals -> MaterialTheme.colorScheme.onPrimary
                            isClear -> MaterialTheme.colorScheme.error
                            isOp -> MaterialTheme.colorScheme.primary
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    when (key) {
                                        "C" -> {
                                            onExpressionChange("")
                                            errorMsg = null
                                        }
                                        "=" -> {
                                            onEvaluateCommit(expression)
                                                .onSuccess { res ->
                                                    onExpressionChange(res.replace("×10^", "E").replace("−", "-"))
                                                    errorMsg = null
                                                }
                                                .onFailure { e ->
                                                    errorMsg = e.localizedMessage ?: "Invalid equation"
                                                }
                                        }
                                        "÷" -> onExpressionChange("$expression/")
                                        "×" -> onExpressionChange("$expression*")
                                        "−" -> onExpressionChange("$expression-")
                                        else -> onExpressionChange(expression + key)
                                    }
                                }
                                .testTag("calc_key_${key.replace("(", "")}"),
                            shape = RoundedCornerShape(14.dp),
                            color = bg,
                            border = if (isEquals) null else BorderStroke(1.dp, ObservatoryOutline.copy(alpha = 0.6f)),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    fontFamily = JetBrainsMonoFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = fg,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }
            }
        }

        // Calculation History
        if (history.isNotEmpty()) {
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "HISTORY",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                IconButton(onClick = onClearHistory) {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = "Clear history",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            history.forEach { item ->
                Surface(
                    onClick = { onExpressionChange(item.expression) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, ObservatoryOutline),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = item.expression,
                            fontFamily = JetBrainsMonoFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "= ${item.result}",
                            fontFamily = JetBrainsMonoFamily,
                            fontWeight = FontWeight.SemiBold,
                            color = AuroraEmerald,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FormulaSolverSection(
    activeSolver: FormulaSolverItem,
    onSelectSolver: (FormulaSolverItem) -> Unit,
) {
    val inputValues = remember(activeSolver.id) {
        mutableStateMapOf<String, String>().apply {
            activeSolver.inputs.forEach { put(it.key, it.defaultValue) }
        }
    }
    var solvedResult by remember(activeSolver.id) { mutableStateOf<String?>(null) }
    var solvedSteps by remember(activeSolver.id) { mutableStateOf<String?>(null) }
    var solveError by remember(activeSolver.id) { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(FormulaSolverCatalog.solvers, key = { it.id }) { solver ->
                SelectablePill(
                    label = solver.title,
                    selected = solver.id == activeSolver.id,
                    onClick = { onSelectSolver(solver) },
                    accentColor = StellarAmber,
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            FormulaPlate(
                formula = activeSolver.formulaDisplay,
                accentColor = StellarAmber,
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, ObservatoryOutline),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    activeSolver.inputs.forEach { field ->
                        OutlinedTextField(
                            value = inputValues[field.key].orEmpty(),
                            onValueChange = { inputValues[field.key] = it },
                            label = { Text("${field.symbol} — ${field.label}") },
                            suffix = {
                                Text(
                                    field.unit,
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("solver_input_${field.key}"),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StellarAmber,
                                unfocusedBorderColor = ObservatoryOutline,
                            ),
                        )
                    }

                    Button(
                        onClick = {
                            runCatching {
                                val parsed = activeSolver.inputs.associate { def ->
                                    val txt = inputValues[def.key].orEmpty().trim()
                                    val value = MathExpressionParser.evaluate(txt, true)
                                    def.key to value
                                }
                                activeSolver.solve(parsed)
                            }.onSuccess { (num, steps) ->
                                solvedResult = "${activeSolver.resultSymbol} = ${MathExpressionParser.formatResult(num)} ${activeSolver.resultUnit}"
                                solvedSteps = steps
                                solveError = null
                            }.onFailure { e ->
                                solveError = e.localizedMessage ?: "Check numeric inputs"
                                solvedResult = null
                                solvedSteps = null
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("solver_compute_button"),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Text("Solve ${activeSolver.resultSymbol}")
                    }
                }
            }

            if (solveError != null || solvedResult != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(
                        1.dp,
                        if (solveError != null) MaterialTheme.colorScheme.error else AuroraEmerald,
                    ),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (solveError != null) "INPUT ERROR" else "SOLUTION",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (solveError != null) MaterialTheme.colorScheme.error else AuroraEmerald,
                        )
                        Text(
                            text = solveError ?: solvedResult.orEmpty(),
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (solveError != null) MaterialTheme.colorScheme.error else AuroraEmerald,
                        )
                        if (solvedSteps != null) {
                            HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.5f))
                            Text(
                                text = solvedSteps.orEmpty(),
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}
