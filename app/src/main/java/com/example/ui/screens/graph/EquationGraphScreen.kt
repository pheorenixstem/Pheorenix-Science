package com.example.ui.screens.graph

import android.graphics.Paint
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FitScreen
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SavedGraph
import com.example.ui.components.SelectablePill
import com.example.ui.theme.AuroraEmerald
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObservatoryOutline
import com.example.ui.theme.QuantumViolet
import com.example.ui.theme.StellarAmber
import com.example.ui.theme.SupernovaRose
import kotlin.math.abs
import kotlin.math.ceil

@Composable
fun EquationGraphScreen(
    useDegrees: Boolean,
    onToggleDegrees: () -> Unit,
    launchRequest: GraphLaunchRequest? = null,
    onConsumeLaunchRequest: () -> Unit = {},
    savedGraphs: List<SavedGraph> = emptyList(),
    isGuest: Boolean = false,
    onSaveGraph: (
        title: String,
        equations: List<String>,
        viewport: GraphViewport,
        paramA: Double,
        paramB: Double,
        paramK: Double,
        useDegrees: Boolean,
        onDone: (Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, done -> done(false) },
    onDeleteSavedGraph: (String) -> Unit = {},
    onPromptSignIn: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val focusManager = LocalFocusManager.current
    var showSaveDialog by remember { mutableStateOf(false) }
    var showSavedSheet by remember { mutableStateOf(false) }
    var nextId by remember { mutableIntStateOf(4) }
    var equations by remember {
        mutableStateOf(
            if (launchRequest != null && launchRequest.expression.isNotBlank()) {
                val allExprs = if (launchRequest.extraEquations.isNotEmpty()) {
                    launchRequest.extraEquations.take(5)
                } else {
                    buildList {
                        add(launchRequest.expression)
                        launchRequest.secondaryExpression?.let { add(it) }
                    }
                }
                allExprs.mapIndexed { idx, expr ->
                    PlottedEquation(id = idx + 1, expression = expr, color = GraphPalette[idx % GraphPalette.size])
                }
            } else {
                listOf(
                    PlottedEquation(id = 1, expression = "exp(-0.15*x^2)*cos(4*x)", color = GraphPalette[0]),
                    PlottedEquation(id = 2, expression = "exp(-0.15*x^2)", color = GraphPalette[1]),
                )
            }
        )
    }
    var activeEquationId by remember { mutableIntStateOf(1) }
    var viewport by remember { mutableStateOf(launchRequest?.viewport ?: GraphViewport(-7.0, 7.0, -1.6, 1.6)) }
    var traceMode by remember { mutableStateOf(false) }
    var showRoots by remember { mutableStateOf(true) }
    var showTable by remember { mutableStateOf(false) }
    var traceX by remember { mutableStateOf<Double?>(null) }

    var paramA by remember { mutableDoubleStateOf(launchRequest?.paramA ?: 1.5) }
    var paramB by remember { mutableDoubleStateOf(launchRequest?.paramB ?: 2.0) }
    var paramK by remember { mutableDoubleStateOf(launchRequest?.paramK ?: 0.25) }

    LaunchedEffect(launchRequest?.id) {
        if (launchRequest != null) {
            val allExprs = if (launchRequest.extraEquations.isNotEmpty()) {
                launchRequest.extraEquations.take(5)
            } else {
                buildList {
                    add(launchRequest.expression)
                    launchRequest.secondaryExpression?.let { add(it) }
                }
            }
            val loaded = allExprs.mapIndexed { idx, expr ->
                PlottedEquation(id = idx + 1, expression = expr, color = GraphPalette[idx % GraphPalette.size])
            }
            equations = loaded
            nextId = loaded.size + 1
            activeEquationId = 1
            viewport = launchRequest.viewport
            launchRequest.paramA?.let { paramA = it }
            launchRequest.paramB?.let { paramB = it }
            launchRequest.paramK?.let { paramK = it }
            launchRequest.useDegrees?.let { desired ->
                if (desired != useDegrees) onToggleDegrees()
            }
            traceX = null
            onConsumeLaunchRequest()
        }
    }

    if (showSaveDialog) {
        val eqStrings = equations.map { it.expression.trim() }.filter { it.isNotEmpty() }.take(5)
        SaveGraphDialog(
            equations = eqStrings,
            viewport = viewport,
            useDegrees = useDegrees,
            onSave = { title ->
                onSaveGraph(title, eqStrings, viewport, paramA, paramB, paramK, useDegrees) { ok ->
                    if (ok) {
                        showSaveDialog = false
                        Toast.makeText(context, "Graph saved to cloud", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { showSaveDialog = false },
        )
    }

    if (showSavedSheet) {
        SavedGraphsSheet(
            savedGraphs = savedGraphs,
            onLoad = { g ->
                val loaded = g.equations.take(5).mapIndexed { idx, expr ->
                    PlottedEquation(id = idx + 1, expression = expr, color = GraphPalette[idx % GraphPalette.size])
                }
                if (loaded.isNotEmpty()) {
                    equations = loaded
                    nextId = loaded.size + 1
                    activeEquationId = 1
                    viewport = GraphViewport(g.xMin, g.xMax, g.yMin, g.yMax)
                    paramA = g.paramA
                    paramB = g.paramB
                    paramK = g.paramK
                    if (g.useDegrees != useDegrees) onToggleDegrees()
                    traceX = null
                }
                showSavedSheet = false
            },
            onDelete = onDeleteSavedGraph,
            onDismiss = { showSavedSheet = false },
        )
    }

    val activeParams = remember(equations) { EquationGraphMath.detectParameters(equations) }
    val visibleEquations = remember(equations) { equations.filter { it.visible && it.expression.isNotBlank() } }
    val activeEquation = equations.firstOrNull { it.id == activeEquationId }
        ?: visibleEquations.firstOrNull()
        ?: equations.firstOrNull()

    val traceY = remember(activeEquation, traceX, paramA, paramB, paramK, useDegrees) {
        val eq = activeEquation ?: return@remember null
        val x = traceX ?: return@remember null
        if (eq.expression.isBlank()) null
        else EquationGraphMath.safeEval(eq.expression, x, paramA, paramB, paramK, useDegrees)
    }

    val traceSlope = remember(activeEquation, traceX, viewport, paramA, paramB, paramK, useDegrees) {
        val eq = activeEquation ?: return@remember null
        val x = traceX ?: return@remember null
        if (eq.expression.isBlank()) null
        else EquationGraphMath.numericalDerivative(
            eq.expression, x, viewport.xSpan * 1e-4, paramA, paramB, paramK, useDegrees,
        )
    }

    val roots = remember(activeEquation, showRoots, viewport, paramA, paramB, paramK, useDegrees) {
        val eq = activeEquation ?: return@remember emptyList()
        if (!showRoots || !eq.visible || eq.expression.isBlank()) emptyList()
        else EquationGraphMath.findRoots(eq.expression, viewport, paramA, paramB, paramK, useDegrees)
    }

    val intersections = remember(visibleEquations, showRoots, viewport, paramA, paramB, paramK, useDegrees) {
        if (!showRoots || visibleEquations.size < 2) emptyList()
        else EquationGraphMath.findIntersections(
            expr1 = visibleEquations[0].expression,
            expr2 = visibleEquations[1].expression,
            viewport = viewport,
            paramA = paramA,
            paramB = paramB,
            paramK = paramK,
            useDegrees = useDegrees,
        )
    }

    val yIntercept = remember(activeEquation, showRoots, viewport, paramA, paramB, paramK, useDegrees) {
        val eq = activeEquation ?: return@remember null
        if (!showRoots || !eq.visible || eq.expression.isBlank() || 0.0 !in viewport.xMin..viewport.xMax) null
        else EquationGraphMath.safeEval(eq.expression, 0.0, paramA, paramB, paramK, useDegrees)
            ?.takeIf { it in viewport.yMin..viewport.yMax }
            ?.let { GraphPoint(0.0, it) }
    }

    val axisLabelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(195, 166, 184, 212)
            textSize = 26f
            typeface = android.graphics.Typeface.MONOSPACE
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
    ) {
        // Pinned Interactive Graph Viewport (no scroll conflict with pan/zoom gestures)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(280.dp)
                .clip(RoundedCornerShape(22.dp))
                .testTag("graph_canvas_surface"),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF060A12),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(viewport, traceMode) {
                            detectTapGestures { offset ->
                                val x = viewport.xMin + (offset.x / size.width) * viewport.xSpan
                                traceX = x
                            }
                        }
                        .pointerInput(traceMode) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                if (traceMode) {
                                    val base = traceX ?: viewport.centerX
                                    val dx = (pan.x / size.width) * viewport.xSpan
                                    traceX = (base + dx).coerceIn(viewport.xMin, viewport.xMax)
                                } else {
                                    var updated = viewport.panned(
                                        dx = -(pan.x / size.width) * viewport.xSpan,
                                        dy = (pan.y / size.height) * viewport.ySpan,
                                    )
                                    if (zoom != 1f && zoom > 0f) {
                                        updated = updated.zoomed(1.0 / zoom.toDouble())
                                    }
                                    viewport = updated
                                }
                            }
                        },
                ) {
                    val w = size.width
                    val h = size.height

                    fun toScreenX(x: Double): Float = ((x - viewport.xMin) / viewport.xSpan * w).toFloat()
                    fun toScreenY(y: Double): Float = ((viewport.yMax - y) / viewport.ySpan * h).toFloat()

                    val xStep = EquationGraphMath.niceStep(viewport.xSpan, targetLines = 7)
                    val yStep = EquationGraphMath.niceStep(viewport.ySpan, targetLines = 5)

                    // Grid lines
                    val gridColor = Color(0xFF1A2538)
                    val axisColor = Color(0xFF4A6284)

                    val startX = ceil(viewport.xMin / xStep) * xStep
                    var gx = startX
                    while (gx <= viewport.xMax) {
                        val sx = toScreenX(gx)
                        drawLine(gridColor, Offset(sx, 0f), Offset(sx, h), strokeWidth = 1f)
                        gx += xStep
                    }

                    val startY = ceil(viewport.yMin / yStep) * yStep
                    var gy = startY
                    while (gy <= viewport.yMax) {
                        val sy = toScreenY(gy)
                        drawLine(gridColor, Offset(0f, sy), Offset(w, sy), strokeWidth = 1f)
                        gy += yStep
                    }

                    // Principal Axes
                    val zeroY = toScreenY(0.0).coerceIn(0f, h)
                    val zeroX = toScreenX(0.0).coerceIn(0f, w)
                    if (0.0 in viewport.yMin..viewport.yMax) {
                        drawLine(axisColor, Offset(0f, zeroY), Offset(w, zeroY), strokeWidth = 2.4f)
                    }
                    if (0.0 in viewport.xMin..viewport.xMax) {
                        drawLine(axisColor, Offset(zeroX, 0f), Offset(zeroX, h), strokeWidth = 2.4f)
                    }

                    // Axis tick labels
                    val nativeCanvas = drawContext.canvas.nativeCanvas
                    val xLabelY = (zeroY + 26f).coerceIn(28f, h - 8f)
                    val yLabelX = (zeroX + 8f).coerceIn(8f, w - 72f)
                    gx = startX
                    while (gx <= viewport.xMax) {
                        if (abs(gx) > xStep * 0.15) {
                            val sx = toScreenX(gx)
                            if (sx in 28f..(w - 28f)) {
                                nativeCanvas.drawText(
                                    EquationGraphMath.formatAxisTick(gx),
                                    sx - 16f,
                                    xLabelY,
                                    axisLabelPaint,
                                )
                            }
                        }
                        gx += xStep
                    }
                    gy = startY
                    while (gy <= viewport.yMax) {
                        if (abs(gy) > yStep * 0.15) {
                            val sy = toScreenY(gy)
                            if (sy in 26f..(h - 22f)) {
                                nativeCanvas.drawText(
                                    EquationGraphMath.formatAxisTick(gy),
                                    yLabelX,
                                    sy + 8f,
                                    axisLabelPaint,
                                )
                            }
                        }
                        gy += yStep
                    }

                    // Plot curves with discontinuity / asymptote breaking
                    val sampleCount = (w / 1.8f).toInt().coerceIn(220, 640)
                    val dx = viewport.xSpan / sampleCount
                    equations.filter { it.visible && it.expression.isNotBlank() }.forEach { eq ->
                        val isActive = eq.id == activeEquation?.id
                        val path = Path()
                        var penDown = false
                        var prevY: Double? = null

                        for (i in 0..sampleCount) {
                            val x = viewport.xMin + i * dx
                            val y = EquationGraphMath.safeEval(
                                eq.expression, x, paramA, paramB, paramK, useDegrees,
                            )
                            if (y == null) {
                                penDown = false
                                prevY = null
                                continue
                            }
                            val sy = toScreenY(y)
                            val jumped = prevY != null && abs(y - prevY) > viewport.ySpan * 1.8
                            if (!penDown || jumped || sy < -h * 2f || sy > h * 3f) {
                                if (sy in -h * 2f..h * 3f) {
                                    path.moveTo(toScreenX(x), sy)
                                    penDown = true
                                } else {
                                    penDown = false
                                }
                            } else {
                                path.lineTo(toScreenX(x), sy)
                            }
                            prevY = y
                        }

                        drawPath(
                            path = path,
                            color = eq.color.copy(alpha = if (isActive) 1f else 0.78f),
                            style = Stroke(
                                width = if (isActive) 5.5f else 3.8f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                            ),
                        )
                    }

                    // Key Points: roots & y-intercept of active equation
                    if (showRoots) {
                        roots.forEach { pt ->
                            val sx = toScreenX(pt.x)
                            val sy = toScreenY(0.0)
                            if (sx in 0f..w && sy in 0f..h) {
                                drawCircle(Color(0xFF060A12), radius = 9f, center = Offset(sx, sy))
                                drawCircle(AuroraEmerald, radius = 6f, center = Offset(sx, sy))
                            }
                        }
                        yIntercept?.let { pt ->
                            val sx = toScreenX(0.0)
                            val sy = toScreenY(pt.y)
                            if (sx in 0f..w && sy in 0f..h) {
                                drawCircle(Color(0xFF060A12), radius = 9f, center = Offset(sx, sy))
                                drawCircle(StellarAmber, radius = 6f, center = Offset(sx, sy))
                            }
                        }
                        intersections.forEach { pt ->
                            val sx = toScreenX(pt.x)
                            val sy = toScreenY(pt.y)
                            if (sx in 0f..w && sy in 0f..h) {
                                drawCircle(Color(0xFF060A12), radius = 10f, center = Offset(sx, sy))
                                drawCircle(SupernovaRose, radius = 6.5f, center = Offset(sx, sy))
                            }
                        }
                    }

                    // Trace crosshair dot
                    val tx = traceX
                    val ty = traceY
                    if (tx != null && ty != null && activeEquation != null) {
                        val sx = toScreenX(tx)
                        val sy = toScreenY(ty)
                        if (sx in 0f..w) {
                            drawLine(
                                color = activeEquation.color.copy(alpha = 0.4f),
                                start = Offset(sx, 0f),
                                end = Offset(sx, h),
                                strokeWidth = 2f,
                            )
                        }
                        if (sx in 0f..w && sy in 0f..h) {
                            drawLine(
                                color = activeEquation.color.copy(alpha = 0.35f),
                                start = Offset(0f, sy),
                                end = Offset(w, sy),
                                strokeWidth = 2f,
                            )
                            drawCircle(Color.White, radius = 12f, center = Offset(sx, sy))
                            drawCircle(activeEquation.color, radius = 8f, center = Offset(sx, sy))
                        }
                    }
                }

                // Top-left live bounds / trace readout badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0A1120),
                    border = BorderStroke(1.dp, ObservatoryOutline.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp),
                ) {
                    val tx = traceX
                    val ty = traceY
                    val readout = if (tx != null && ty != null) {
                        val slopeStr = traceSlope?.let { " · f'=${EquationGraphMath.formatCoord(it)}" }.orEmpty()
                        "(${EquationGraphMath.formatCoord(tx)}, ${EquationGraphMath.formatCoord(ty)})$slopeStr"
                    } else {
                        "X:[${EquationGraphMath.formatAxisTick(viewport.xMin)}, ${EquationGraphMath.formatAxisTick(viewport.xMax)}]  " +
                            "Y:[${EquationGraphMath.formatAxisTick(viewport.yMin)}, ${EquationGraphMath.formatAxisTick(viewport.yMax)}]"
                    }
                    Text(
                        text = readout,
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 11.sp,
                        color = if (tx != null && ty != null) activeEquation?.color ?: Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Hint badge bottom-right when trace is active
                if (traceMode) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = QuantumViolet.copy(alpha = 0.25f),
                        border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp),
                    ) {
                        Text(
                            text = "TRACE ON",
                            style = MaterialTheme.typography.labelSmall,
                            color = QuantumViolet,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }

        // Horizontally scrollable toolbar directly under graph (preserves 48dp touch targets on narrow phones)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                onClick = onToggleDegrees,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("graph_deg_rad_toggle"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text(
                        text = if (useDegrees) "DEG" else "RAD",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            SelectablePill(
                label = "Trace",
                selected = traceMode,
                onClick = { traceMode = !traceMode },
                accentColor = QuantumViolet,
                modifier = Modifier.testTag("graph_trace_toggle"),
            )
            SelectablePill(
                label = "Roots",
                selected = showRoots,
                onClick = { showRoots = !showRoots },
                accentColor = AuroraEmerald,
                modifier = Modifier.testTag("graph_roots_toggle"),
            )
            SelectablePill(
                label = "Table",
                selected = showTable,
                onClick = { showTable = !showTable },
                accentColor = StellarAmber,
                modifier = Modifier.testTag("graph_table_toggle"),
            )
            IconButton(
                onClick = {
                    viewport = EquationGraphMath.autoFitY(
                        equations = equations,
                        viewport = viewport,
                        paramA = paramA,
                        paramB = paramB,
                        paramK = paramK,
                        useDegrees = useDegrees,
                    )
                },
                modifier = Modifier.size(48.dp).testTag("graph_fit_y"),
            ) {
                Icon(Icons.Rounded.FitScreen, contentDescription = "Auto-fit Y axis")
            }
            IconButton(
                onClick = { viewport = viewport.zoomed(0.7) },
                modifier = Modifier.size(48.dp).testTag("graph_zoom_in"),
            ) {
                Icon(Icons.Rounded.ZoomIn, contentDescription = "Zoom in")
            }
            IconButton(
                onClick = { viewport = viewport.zoomed(1.4) },
                modifier = Modifier.size(48.dp).testTag("graph_zoom_out"),
            ) {
                Icon(Icons.Rounded.ZoomOut, contentDescription = "Zoom out")
            }
            IconButton(
                onClick = {
                    viewport = GraphViewport(-7.0, 7.0, -5.0, 5.0)
                    traceX = null
                },
                modifier = Modifier.size(48.dp).testTag("graph_reset_view"),
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = "Reset graph view")
            }
            Surface(
                onClick = {
                    if (isGuest) {
                        onPromptSignIn()
                    } else if (equations.any { it.expression.isNotBlank() }) {
                        showSaveDialog = true
                    }
                },
                shape = RoundedCornerShape(12.dp),
                color = AuroraEmerald.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.5f)),
                modifier = Modifier.heightIn(min = 48.dp).testTag("graph_save_cloud_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        Icons.Rounded.BookmarkAdd,
                        contentDescription = "Save graph to cloud",
                        tint = AuroraEmerald,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Save",
                        style = MaterialTheme.typography.labelMedium,
                        color = AuroraEmerald,
                    )
                }
            }
            Surface(
                onClick = {
                    if (isGuest) onPromptSignIn() else showSavedSheet = true
                },
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, QuantumViolet.copy(alpha = 0.45f)),
                modifier = Modifier.heightIn(min = 48.dp).testTag("graph_saved_list_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        Icons.Rounded.CloudDone,
                        contentDescription = "View saved graphs",
                        tint = QuantumViolet,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (savedGraphs.isNotEmpty()) "Saved (${savedGraphs.size})" else "Saved",
                        style = MaterialTheme.typography.labelMedium,
                        color = QuantumViolet,
                    )
                }
            }
        }

        // Scrollable controls: Equation inputs, parameters, presets, quick keys
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Key Points summary pill (y-intercept, roots, intersections)
            if (showRoots && (roots.isNotEmpty() || yIntercept != null || intersections.isNotEmpty())) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, AuroraEmerald.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.MyLocation,
                            contentDescription = null,
                            tint = AuroraEmerald,
                            modifier = Modifier.size(16.dp),
                        )
                        val rootText = if (roots.isNotEmpty()) {
                            "Roots: " + roots.take(4).joinToString(", ") { EquationGraphMath.formatCoord(it.x) }
                        } else ""
                        val yText = yIntercept?.let {
                            "y(0)=${EquationGraphMath.formatCoord(it.y)}"
                        }.orEmpty()
                        val hitText = if (intersections.isNotEmpty()) {
                            "∩: " + intersections.take(3).joinToString(", ") {
                                "(${EquationGraphMath.formatCoord(it.x)}, ${EquationGraphMath.formatCoord(it.y)})"
                            }
                        } else ""
                        Text(
                            text = listOf(yText, rootText, hitText).filter { it.isNotEmpty() }.joinToString("  ·  "),
                            fontFamily = JetBrainsMonoFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Optional Data Table (x vs f1(x), f2(x))
            if (showTable && visibleEquations.isNotEmpty()) {
                val sampleXs = remember(viewport) { EquationGraphMath.sampleTableX(viewport, rows = 7) }
                val eq1 = visibleEquations[0]
                val eq2 = visibleEquations.getOrNull(1)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().testTag("graph_data_table"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Text("x", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                            Text("f1(x)", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = eq1.color, modifier = Modifier.weight(1f))
                            if (eq2 != null) {
                                Text("f2(x)", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.labelSmall, color = eq2.color, modifier = Modifier.weight(1f))
                            }
                        }
                        HorizontalDivider(color = ObservatoryOutline.copy(alpha = 0.55f))
                        sampleXs.forEach { xv ->
                            val y1 = EquationGraphMath.safeEval(eq1.expression, xv, paramA, paramB, paramK, useDegrees)
                            val y2 = eq2?.let { EquationGraphMath.safeEval(it.expression, xv, paramA, paramB, paramK, useDegrees) }
                            Row(modifier = Modifier.fillMaxWidth()) {
                                Text(EquationGraphMath.formatCoord(xv), fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                                Text(y1?.let(EquationGraphMath::formatCoord) ?: "—", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall, color = eq1.color, modifier = Modifier.weight(1f))
                                if (eq2 != null) {
                                    Text(y2?.let(EquationGraphMath::formatCoord) ?: "—", fontFamily = JetBrainsMonoFamily, style = MaterialTheme.typography.bodySmall, color = eq2.color, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // Equation list
            Text(
                text = "EQUATIONS  (supports y =, f(x) =, x, t, a, b, k)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            equations.forEachIndexed { idx, eq ->
                val errorText = remember(eq.expression, paramA, paramB, paramK, useDegrees) {
                    EquationGraphMath.validateEquation(eq.expression, paramA, paramB, paramK, useDegrees)
                }
                val isSelected = eq.id == activeEquation?.id

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) eq.color else ObservatoryOutline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { activeEquationId = eq.id },
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(if (eq.visible) eq.color else eq.color.copy(alpha = 0.25f)),
                            )
                            Text(
                                text = "f${idx + 1}(x) =",
                                fontFamily = JetBrainsMonoFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = eq.color,
                            )
                            OutlinedTextField(
                                value = eq.expression,
                                onValueChange = { updated ->
                                    activeEquationId = eq.id
                                    equations = equations.map {
                                        if (it.id == eq.id) it.copy(expression = updated) else it
                                    }
                                },
                                placeholder = { Text("e.g. a*sin(b*x)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = {
                                        focusManager.clearFocus()
                                        viewport = EquationGraphMath.autoFitY(
                                            equations = equations,
                                            viewport = viewport,
                                            paramA = paramA,
                                            paramB = paramB,
                                            paramK = paramK,
                                            useDegrees = useDegrees,
                                        )
                                    }
                                ),
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFamily,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.Transparent,
                                    unfocusedBorderColor = Color.Transparent,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("graph_equation_input_$idx"),
                            )
                            IconButton(
                                onClick = {
                                    equations = equations.map {
                                        if (it.id == eq.id) it.copy(visible = !it.visible) else it
                                    }
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = if (eq.visible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                    contentDescription = if (eq.visible) "Hide curve" else "Show curve",
                                    tint = if (eq.visible) eq.color else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            if (equations.size > 1) {
                                IconButton(
                                    onClick = {
                                        equations = equations.filterNot { it.id == eq.id }
                                        if (activeEquationId == eq.id) {
                                            activeEquationId = equations.first().id
                                        }
                                    },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Remove equation",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                        }
                        if (errorText != null) {
                            Text(
                                text = errorText,
                                style = MaterialTheme.typography.labelSmall,
                                color = SupernovaRose,
                                modifier = Modifier.padding(start = 18.dp, bottom = 4.dp),
                            )
                        }
                    }
                }
            }

            if (equations.size < GraphPalette.size) {
                OutlinedButton(
                    onClick = {
                        val color = GraphPalette[equations.size % GraphPalette.size]
                        val created = PlottedEquation(id = nextId++, expression = "", color = color)
                        equations = equations + created
                        activeEquationId = created.id
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("graph_add_equation_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ObservatoryOutline),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Equation Overlay")
                }
            }

            // Dynamic parameter sliders (shown when a, b, or k appear in visible equations)
            if (activeParams.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StellarAmber.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "LIVE PARAMETERS",
                            style = MaterialTheme.typography.labelSmall,
                            color = StellarAmber,
                        )
                        if ("a" in activeParams) {
                            ParamSliderRow("a", paramA, -5.0f..5.0f, StellarAmber) { paramA = it.toDouble() }
                        }
                        if ("b" in activeParams) {
                            ParamSliderRow("b", paramB, 0.2f..8.0f, MaterialTheme.colorScheme.primary) { paramB = it.toDouble() }
                        }
                        if ("k" in activeParams) {
                            ParamSliderRow("k", paramK, -0.5f..2.0f, QuantumViolet) { paramK = it.toDouble() }
                        }
                    }
                }
            }

            // Quick math token bar (inserts into active equation)
            val quickTokens = listOf(
                "x", "^", "sin(", "cos(", "tan(", "exp(", "ln(", "log(",
                "sqrt(", "abs(", "π", "a", "b", "k",
            )
            Text(
                text = "QUICK INSERT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(quickTokens) { token ->
                    Surface(
                        onClick = {
                            val target = activeEquation ?: return@Surface
                            equations = equations.map {
                                if (it.id == target.id) it.copy(expression = it.expression + token) else it
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, ObservatoryOutline),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 12.dp),
                        ) {
                            Text(
                                text = token,
                                fontFamily = JetBrainsMonoFamily,
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }

            // Physics & Math Preset Gallery
            Text(
                text = "PRESET CURVES",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LazyRow(
                contentPadding = PaddingValues(end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(GraphPresets) { preset ->
                    Surface(
                        onClick = {
                            var idCounter = 1
                            equations = preset.equations.mapIndexed { i, expr ->
                                PlottedEquation(
                                    id = idCounter++,
                                    expression = expr,
                                    color = GraphPalette[i % GraphPalette.size],
                                )
                            }
                            nextId = idCounter
                            activeEquationId = 1
                            viewport = preset.viewport
                            traceX = null
                            if (preset.useDegrees != useDegrees) {
                                onToggleDegrees()
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("graph_preset_${preset.label.lowercase().replace(" ", "_")}"),
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp),
                        ) {
                            Text(
                                text = preset.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ParamSliderRow(
    name: String,
    value: Double,
    range: ClosedFloatingPointRange<Float>,
    accent: Color,
    onValueChange: (Float) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = "$name = ${EquationGraphMath.formatCoord(value)}",
            fontFamily = JetBrainsMonoFamily,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.width(84.dp),
        )
        Slider(
            value = value.toFloat().coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SaveGraphDialog(
    equations: List<String>,
    viewport: GraphViewport,
    useDegrees: Boolean,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf(equations.firstOrNull().orEmpty().take(48)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save Graph to Cloud") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Graph title") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("save_graph_title_input"),
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xFF060A12),
                    border = BorderStroke(1.dp, ObservatoryOutline),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        equations.forEachIndexed { idx, expr ->
                            Text(
                                text = "y${idx + 1} = $expr",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 11.sp,
                                color = GraphPalette[idx % GraphPalette.size],
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Text(
                            text = "X:[${EquationGraphMath.formatAxisTick(viewport.xMin)}, ${EquationGraphMath.formatAxisTick(viewport.xMax)}] · " +
                                "Y:[${EquationGraphMath.formatAxisTick(viewport.yMin)}, ${EquationGraphMath.formatAxisTick(viewport.yMax)}] · " +
                                if (useDegrees) "DEG" else "RAD",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.trim().ifEmpty { equations.firstOrNull() ?: "Saved Graph" }) },
                enabled = equations.isNotEmpty(),
                modifier = Modifier.testTag("confirm_save_graph_button"),
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SavedGraphsSheet(
    savedGraphs: List<SavedGraph>,
    onLoad: (SavedGraph) -> Unit,
    onDelete: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color(0xFF0A101D),
        modifier = Modifier.testTag("saved_graphs_sheet"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 240.dp, max = 520.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = QuantumViolet, modifier = Modifier.size(20.dp))
                Text(
                    text = "Saved Graphs (${savedGraphs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            if (savedGraphs.isEmpty()) {
                Text(
                    text = "Tap Save in the graph toolbar to store your plotted equations, zoom bounds, and sliders to Firebase Firestore.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(savedGraphs, key = { it.id }) { g ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, ObservatoryOutline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onLoad(g) },
                        ) {
                            Row(
                                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp),
                                ) {
                                    Text(
                                        text = g.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = g.equations.joinToString("  |  "),
                                        fontFamily = JetBrainsMonoFamily,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GraphPalette[0],
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "X:[${EquationGraphMath.formatAxisTick(g.xMin)}, ${EquationGraphMath.formatAxisTick(g.xMax)}] · " +
                                            "Y:[${EquationGraphMath.formatAxisTick(g.yMin)}, ${EquationGraphMath.formatAxisTick(g.yMax)}] · " +
                                            if (g.useDegrees) "DEG" else "RAD",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontSize = 10.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(
                                    onClick = { onDelete(g.id) },
                                    modifier = Modifier.size(48.dp),
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Delete saved graph",
                                        tint = SupernovaRose,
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
