package com.example.orng.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.ui.theme.LocalOrngTokens
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

// --- Pure helpers ---

data class BlockShape(
    val id: String,
    val cells: List<Pair<Int, Int>>,
    val colorIdx: Int
)

val blockBlastCatalog: List<BlockShape> = listOf(
    BlockShape("dot", listOf(0 to 0), 0),
    BlockShape("domino_h", listOf(0 to 0, 0 to 1), 1),
    BlockShape("domino_v", listOf(0 to 0, 1 to 0), 2),
    BlockShape("diag_2", listOf(0 to 0, 1 to 1), 3),
    BlockShape("tri_h", listOf(0 to 0, 0 to 1, 0 to 2), 3),
    BlockShape("tri_v", listOf(0 to 0, 1 to 0, 2 to 0), 4),
    BlockShape("sq_2x2", listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), 5),
    BlockShape("l_small", listOf(0 to 0, 1 to 0, 1 to 1), 0),
    BlockShape("j_small", listOf(0 to 1, 1 to 0, 1 to 1), 1),
    BlockShape("l_big", listOf(0 to 0, 1 to 0, 2 to 0, 2 to 1), 5),
    BlockShape("j_big", listOf(0 to 1, 1 to 1, 2 to 0, 2 to 1), 4),
    BlockShape("t_4", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), 2),
    BlockShape("s_4", listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1), 0),
    BlockShape("z_4", listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), 1),
    BlockShape("line_4h", listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), 3),
    BlockShape("line_4v", listOf(0 to 0, 1 to 0, 2 to 0, 3 to 0), 4),
    BlockShape("rect_2x3", listOf(0 to 0, 0 to 1, 0 to 2, 1 to 0, 1 to 1, 1 to 2), 2),
    BlockShape(
        "sq_3x3",
        listOf(
            0 to 0, 0 to 1, 0 to 2,
            1 to 0, 1 to 1, 1 to 2,
            2 to 0, 2 to 1, 2 to 2
        ),
        5
    )
)

fun generateBlockBlastWaveBoard(existing: List<List<Int>>? = null): List<List<Int>> {
    val grid = existing?.map { it.toMutableList() }?.toMutableList()
        ?: MutableList(8) { MutableList(8) { 0 } }

    val targetRows = (0 until 8).shuffled().take(3)
    targetRows.forEach { r ->
        val gapStart = Random.nextInt(1, 6)
        val gapLen = Random.nextInt(1, 3)
        val rowColor = Random.nextInt(1, 7)
        for (c in 0 until 8) {
            if (c !in gapStart until (gapStart + gapLen) && grid[r][c] == 0) {
                grid[r][c] = if (Random.nextFloat() < 0.72f) rowColor else Random.nextInt(1, 7)
            }
        }
    }

    repeat(3) {
        val rr = Random.nextInt(0, 7)
        val cc = Random.nextInt(0, 7)
        val col = Random.nextInt(1, 7)
        if (grid[rr][cc] == 0) grid[rr][cc] = col
        if (grid[rr][cc + 1] == 0 && Random.nextBoolean()) grid[rr][cc + 1] = col
    }

    for (r in 0 until 8) {
        if (grid[r].all { it != 0 }) grid[r][Random.nextInt(8)] = 0
    }
    for (c in 0 until 8) {
        if ((0 until 8).all { r -> grid[r][c] != 0 }) grid[Random.nextInt(8)][c] = 0
    }
    return grid.map { it.toList() }
}

fun generateSmartBlockBlastTray(board: List<List<Int>>): List<BlockShape?> {
    val placeable = blockBlastCatalog.filter { shape ->
        (0 until 8).any { r -> (0 until 8).any { c -> canPlaceBlockBlast(board, shape, r, c) } }
    }
    if (placeable.isEmpty()) return List(3) { blockBlastCatalog.random() }
    val easyFits = placeable.filter { it.cells.size <= 4 }.ifEmpty { placeable }
    return listOf(
        easyFits.random(),
        placeable.random(),
        if (Random.nextFloat() < 0.80f) placeable.random() else blockBlastCatalog.random()
    )
}

fun canPlaceBlockBlast(
    board: List<List<Int>>,
    shape: BlockShape,
    anchorR: Int,
    anchorC: Int
): Boolean {
    val rows = board.size
    val cols = board.firstOrNull()?.size ?: 0
    return shape.cells.all { (dr, dc) ->
        val r = anchorR + dr
        val c = anchorC + dc
        r in 0 until rows && c in 0 until cols && board[r][c] == 0
    }
}

fun applyBlockBlastPlacement(
    board: List<List<Int>>,
    shape: BlockShape,
    anchorR: Int,
    anchorC: Int
): Pair<List<List<Int>>, Int> {
    if (!canPlaceBlockBlast(board, shape, anchorR, anchorC)) return board to 0
    val rows = board.size
    val cols = board.firstOrNull()?.size ?: 0
    val mutable = board.map { it.toMutableList() }.toMutableList()
    shape.cells.forEach { (dr, dc) ->
        mutable[anchorR + dr][anchorC + dc] = shape.colorIdx + 1
    }
    val fullRows = (0 until rows).filter { r -> (0 until cols).all { c -> mutable[r][c] != 0 } }
    val fullCols = (0 until cols).filter { c -> (0 until rows).all { r -> mutable[r][c] != 0 } }
    fullRows.forEach { r ->
        for (c in 0 until cols) mutable[r][c] = 0
    }
    fullCols.forEach { c ->
        for (r in 0 until rows) mutable[r][c] = 0
    }
    return mutable.map { it.toList() } to (fullRows.size + fullCols.size)
}

fun anyBlockBlastMovePossible(board: List<List<Int>>, tray: List<BlockShape?>): Boolean {
    val rows = board.size
    val cols = board.firstOrNull()?.size ?: 0
    return tray.filterNotNull().any { shape ->
        (0 until rows).any { r ->
            (0 until cols).any { c -> canPlaceBlockBlast(board, shape, r, c) }
        }
    }
}

fun rotateTetrisCells(cells: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
    if (cells.isEmpty()) return cells
    val rotated = cells.map { (r, c) -> c to -r }
    val minR = rotated.minOf { it.first }
    val minC = rotated.minOf { it.second }
    return rotated.map { (r, c) -> (r - minR) to (c - minC) }
}

fun canPlaceTetrisPiece(
    board: List<List<Int>>,
    cells: List<Pair<Int, Int>>,
    row: Int,
    col: Int
): Boolean {
    val rows = board.size
    val cols = board.firstOrNull()?.size ?: 0
    return cells.all { (dr, dc) ->
        val r = row + dr
        val c = col + dc
        r in 0 until rows && c in 0 until cols && board[r][c] == 0
    }
}

fun clearTetrisFullRows(board: List<List<Int>>): Pair<List<List<Int>>, Int> {
    val cols = board.firstOrNull()?.size ?: 10
    val remaining = board.filter { row -> row.any { it == 0 } }
    val cleared = board.size - remaining.size
    if (cleared == 0) return board to 0
    val emptyRows = List(cleared) { List(cols) { 0 } }
    return (emptyRows + remaining) to cleared
}

private data class ExtraSparkParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val color: Color,
    val sizeDp: Float = 6f
)

@Composable
private fun ExtraGamePill(
    text: String,
    bgColor: Color,
    textColor: Color = Color(0xFF111111)
) {
    val tokens = LocalOrngTokens.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(1.8.dp, Color(0xFF111111), RoundedCornerShape(8.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = tokens.monoFont,
                fontWeight = FontWeight.Black,
                fontSize = 10.sp
            ),
            color = textColor,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BlastBannerPop(
    text: String?,
    accentColor: Color = Color(0xFFCCFF00),
    modifier: Modifier = Modifier
) {
    val tokens = LocalOrngTokens.current
    AnimatedVisibility(
        visible = text != null,
        enter = scaleIn(spring(dampingRatio = 0.45f)) + fadeIn(),
        exit = scaleOut() + fadeOut(),
        modifier = modifier
    ) {
        Box(modifier = Modifier.padding(end = 3.dp, bottom = 3.dp)) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .offset(x = 3.dp, y = 3.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF111111))
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor)
                    .border(2.6.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                Text(
                    text = text.orEmpty(),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = tokens.displayFont,
                        fontWeight = FontWeight.Black
                    ),
                    color = Color(0xFF111111),
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// =========================================================================
// 6. BLOCK BLAST 8x8 — SHATTER PARTICLES + MICRO-SHAKE + 18 SHAPES + NONSTOP WAVES
// =========================================================================

@Composable
fun BlockBlastGame(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val fingerLiftPx = with(density) { 86.dp.toPx() }

    val jewelColors = remember {
        listOf(
            Color(0xFF00E5FF),
            Color(0xFFFF4D9E),
            Color(0xFFCCFF00),
            Color(0xFFFFD84D),
            Color(0xFFB388FF),
            Color(0xFFFF7A3D)
        )
    }

    var board by remember { mutableStateOf(generateBlockBlastWaveBoard()) }
    var tray by remember { mutableStateOf(generateSmartBlockBlastTray(board)) }
    var selectedSlot by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var wave by remember { mutableIntStateOf(1) }
    var bestCombo by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var clearedLinesTotal by remember { mutableIntStateOf(0) }
    var blastBanner by remember { mutableStateOf<String?>(null) }
    var statusText by remember { mutableStateOf("Wave 1 · Drag blocks onto the 8×8 grid") }
    var gameOver by remember { mutableStateOf(false) }

    var containerBounds by remember { mutableStateOf(Rect.Zero) }
    var boardBounds by remember { mutableStateOf(Rect.Zero) }
    var slotBounds by remember { mutableStateOf(List(3) { Rect.Zero }) }
    var draggingSlot by remember { mutableIntStateOf(-1) }
    var dragFingerRoot by remember { mutableStateOf(Offset.Zero) }

    val particles = remember { mutableListOf<ExtraSparkParticle>() }
    var particleFrameTick by remember { mutableLongStateOf(0L) }
    val shakeOffsetX = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                if (particles.isNotEmpty()) {
                    val it = particles.listIterator()
                    while (it.hasNext()) {
                        val p = it.next()
                        p.x += p.vx * dt
                        p.y += p.vy * dt
                        p.vy += 1.65f * dt
                        p.life -= dt * 2.2f
                        if (p.life <= 0f) it.remove()
                    }
                    particleFrameTick++
                }
            }
        }
    }

    LaunchedEffect(blastBanner) {
        if (blastBanner != null) {
            delay(1150L)
            blastBanner = null
        }
    }

    fun triggerBoardShake(intensity: Float) {
        scope.launch {
            shakeOffsetX.snapTo(intensity)
            shakeOffsetX.animateTo(-intensity * 0.7f, tween(45))
            shakeOffsetX.animateTo(intensity * 0.4f, tween(45))
            shakeOffsetX.animateTo(0f, tween(60))
        }
    }

    fun spawnBlastParticles(rowsCleared: List<Int>, colsCleared: List<Int>, accent: Color) {
        rowsCleared.forEach { r ->
            for (c in 0 until 8) {
                repeat(3) {
                    particles.add(
                        ExtraSparkParticle(
                            x = (c + 0.5f) / 8f,
                            y = (r + 0.5f) / 8f,
                            vx = (Random.nextFloat() - 0.5f) * 0.9f,
                            vy = -Random.nextFloat() * 0.75f - 0.1f,
                            life = 1f,
                            color = if (Random.nextBoolean()) accent else Color(0xFFCCFF00),
                            sizeDp = Random.nextFloat() * 4f + 4.5f
                        )
                    )
                }
            }
        }
        colsCleared.forEach { c ->
            for (r in 0 until 8) {
                repeat(3) {
                    particles.add(
                        ExtraSparkParticle(
                            x = (c + 0.5f) / 8f,
                            y = (r + 0.5f) / 8f,
                            vx = (Random.nextFloat() - 0.5f) * 0.9f,
                            vy = -Random.nextFloat() * 0.75f - 0.1f,
                            life = 1f,
                            color = if (Random.nextBoolean()) accent else Color(0xFFFFD84D),
                            sizeDp = Random.nextFloat() * 4f + 4.5f
                        )
                    )
                }
            }
        }
        particleFrameTick++
    }

    fun computeHoverAnchor(slotIdx: Int, fingerRoot: Offset): Pair<Int, Int>? {
        val shape = tray.getOrNull(slotIdx) ?: return null
        if (boardBounds.width <= 1f || boardBounds.height <= 1f) return null
        val cellW = boardBounds.width / 8f
        val cellH = boardBounds.height / 8f
        val maxR = (shape.cells.maxOfOrNull { it.first } ?: 0) + 1
        val maxC = (shape.cells.maxOfOrNull { it.second } ?: 0) + 1
        val pieceCenterRoot = Offset(fingerRoot.x, fingerRoot.y - fingerLiftPx)
        val topLeftX = pieceCenterRoot.x - (maxC * cellW) / 2f
        val topLeftY = pieceCenterRoot.y - (maxR * cellH) / 2f
        val c = ((topLeftX - boardBounds.left) / cellW).roundToInt()
        val r = ((topLeftY - boardBounds.top) / cellH).roundToInt()
        return if (canPlaceBlockBlast(board, shape, r, c)) r to c else null
    }

    fun placeShapeAt(slotIdx: Int, anchorR: Int, anchorC: Int) {
        val shape = tray.getOrNull(slotIdx) ?: return
        if (!canPlaceBlockBlast(board, shape, anchorR, anchorC)) {
            statusText = "No space there — try another open pocket!"
            return
        }

        // Detect which rows/cols will blast for particle bursts
        val temp = board.map { it.toMutableList() }
        shape.cells.forEach { (dr, dc) -> temp[anchorR + dr][anchorC + dc] = shape.colorIdx + 1 }
        val fullRows = (0 until 8).filter { r -> (0 until 8).all { c -> temp[r][c] != 0 } }
        val fullCols = (0 until 8).filter { c -> (0 until 8).all { r -> temp[r][c] != 0 } }

        val (clearedBoard, cleared) = applyBlockBlastPlacement(board, shape, anchorR, anchorC)
        var workingBoard = clearedBoard

        view.performHapticFeedback(if (cleared > 0) HapticFeedbackConstants.LONG_PRESS else HapticFeedbackConstants.KEYBOARD_TAP)
        combo = if (cleared > 0) combo + 1 else 0
        if (combo > bestCombo) bestCombo = combo
        clearedLinesTotal += cleared
        val pts = shape.cells.size * 10 + (cleared * cleared * 110) + (combo * 45)
        score += pts

        if (cleared > 0) {
            spawnBlastParticles(fullRows, fullCols, jewelColors[shape.colorIdx % jewelColors.size])
            triggerBoardShake(if (cleared >= 2) 10f else 5f)
        }

        val nextTray = tray.toMutableList()
        nextTray[slotIdx] = null
        val trayWasEmptied = nextTray.all { it == null }

        val remainingFilled = workingBoard.sumOf { row -> row.count { it != 0 } }
        if (remainingFilled == 0) {
            wave++
            score += 500
            val candidateWave = generateBlockBlastWaveBoard()
            workingBoard = candidateWave
            blastBanner = "ALL CLEAR! +500 · WAVE $wave"
            statusText = "Board cleared! Fresh Wave $wave blocks dropped!"
            triggerBoardShake(14f)
        } else if (cleared > 0 && remainingFilled <= 6) {
            val candidateWave = generateBlockBlastWaveBoard(workingBoard)
            // Only drop new wave blocks if remaining tray pieces (or fresh tray) can still fit!
            val canFitAfterWave = trayWasEmptied || anyBlockBlastMovePossible(candidateWave, nextTray)
            if (canFitAfterWave) {
                wave++
                workingBoard = candidateWave
                blastBanner = "WAVE $wave DROP! +$pts"
                statusText = "Cleared $cleared line(s)! Fresh blocks spawned!"
            } else {
                blastBanner = "LINE CLEAR! +$pts"
                statusText = "Cleared $cleared line(s)! Combo ${combo}x (+$pts pts)"
            }
        } else if (cleared > 0) {
            blastBanner = when {
                cleared >= 3 -> "BOUNZE! BLAST x$cleared"
                cleared == 2 -> "DOUBLE BLAST! +$pts"
                combo >= 2 -> "COMBO ${combo}x! +$pts"
                else -> "LINE CLEAR! +$pts"
            }
            statusText = "Cleared $cleared line(s)! Combo ${combo}x (+$pts pts)"
        } else {
            statusText = "Snapped! +${shape.cells.size * 10} pts"
        }

        board = workingBoard

        if (trayWasEmptied) {
            tray = generateSmartBlockBlastTray(workingBoard)
            selectedSlot = 0
        } else {
            tray = nextTray
            selectedSlot = nextTray.indexOfFirst { it != null }.coerceAtLeast(0)
        }
        if (!anyBlockBlastMovePossible(board, tray)) {
            gameOver = true
            val grade = when {
                score >= 1600 -> "S"
                score >= 900 -> "A"
                score >= 400 -> "B"
                else -> "C"
            }
            onFinish(score, (clearedLinesTotal / 10f).coerceIn(0.4f, 1f), grade, 0)
        }
    }

    fun resetGame() {
        val freshBoard = generateBlockBlastWaveBoard()
        board = freshBoard
        tray = generateSmartBlockBlastTray(freshBoard)
        selectedSlot = 0
        draggingSlot = -1
        score = 0
        wave = 1
        combo = 0
        bestCombo = 0
        clearedLinesTotal = 0
        blastBanner = null
        particles.clear()
        statusText = "Wave 1 — drag blocks onto the 8x8 board to blast lines!"
        gameOver = false
    }

    val hoverAnchor = if (draggingSlot in 0..2) computeHoverAnchor(draggingSlot, dragFingerRoot) else null
    val draggingShape = if (draggingSlot in 0..2) tray.getOrNull(draggingSlot) else null

    val previewBlastRows = remember(board, draggingShape, hoverAnchor) {
        if (draggingShape == null || hoverAnchor == null) emptySet()
        else {
            val ghostCells = draggingShape.cells.map { (dr, dc) -> (hoverAnchor.first + dr) to (hoverAnchor.second + dc) }.toSet()
            (0 until 8).filter { r ->
                (0 until 8).all { c -> board[r][c] != 0 || (r to c) in ghostCells }
            }.toSet()
        }
    }
    val previewBlastCols = remember(board, draggingShape, hoverAnchor) {
        if (draggingShape == null || hoverAnchor == null) emptySet()
        else {
            val ghostCells = draggingShape.cells.map { (dr, dc) -> (hoverAnchor.first + dr) to (hoverAnchor.second + dc) }.toSet()
            (0 until 8).filter { c ->
                (0 until 8).all { r -> board[r][c] != 0 || (r to c) in ghostCells }
            }.toSet()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .onGloballyPositioned { containerBounds = it.boundsInRoot() }
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ExtraGamePill("PTS $score", Color(0xFFFFD84D))
                    ExtraGamePill("W$wave", Color(0xFFCCFF00))
                    ExtraGamePill("L$clearedLinesTotal", Color(0xFF00E5FF))
                    if (combo > 0) ExtraGamePill("${combo}x", Color(0xFFFF4D9E))
                }
                BrutalMechanicalButton(
                    onClick = ::resetGame,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                }
            }

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Bold),
                color = tokens.palette.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            if (gameOver) {
                OrngCard(containerColor = Color(0xFFFFD84D)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "NO MOVES LEFT!",
                            style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111),
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            "SCORE $score · WAVE $wave · LINES $clearedLinesTotal · BEST ${bestCombo}x",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                            color = Color(0xFF111111)
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            BrutalMechanicalButton(
                                onClick = ::resetGame,
                                containerColor = Color(0xFF111111),
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                            }
                            BrutalMechanicalButton(
                                onClick = onExit,
                                containerColor = Color.White,
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(vertical = 12.dp)
                            ) {
                                Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationX = shakeOffsetX.value }
                        .padding(end = 4.dp, bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF1A1C2C))
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                            .padding(7.dp)
                            .testTag("block_blast_grid")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { boardBounds = it.boundsInRoot() },
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            val ghostSet = remember(draggingShape, hoverAnchor) {
                                if (draggingShape != null && hoverAnchor != null) {
                                    draggingShape.cells.map { (dr, dc) -> (hoverAnchor.first + dr) to (hoverAnchor.second + dc) }.toSet()
                                } else emptySet()
                            }
                            for (r in 0 until 8) {
                                Row(
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    for (c in 0 until 8) {
                                        val cellVal = board[r][c]
                                        val isGhost = (r to c) in ghostSet
                                        val willBlast = r in previewBlastRows || c in previewBlastCols
                                        val ghostCol = draggingShape?.let { jewelColors[it.colorIdx % jewelColors.size] } ?: Color(0xFFCCFF00)
                                        val fill = when {
                                            willBlast && (cellVal > 0 || isGhost) -> Color(0xFFFFF59D)
                                            isGhost -> ghostCol.copy(alpha = 0.65f)
                                            cellVal > 0 -> jewelColors[(cellVal - 1) % jewelColors.size]
                                            (r + c) % 2 == 0 -> Color(0xFF262A40)
                                            else -> Color(0xFF202438)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .fillMaxSize()
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(fill)
                                                .border(
                                                    width = if (cellVal > 0 || isGhost || willBlast) 1.8.dp else 1.dp,
                                                    color = when {
                                                        willBlast -> Color(0xFFFFD84D)
                                                        isGhost -> Color.White
                                                        cellVal > 0 -> Color(0xFF111111)
                                                        else -> Color(0xFF343A59)
                                                    },
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable { placeShapeAt(selectedSlot, r, c) }
                                        ) {
                                            if (cellVal > 0 || isGhost) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .background(Color.White.copy(alpha = 0.34f))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Shatter particles overlay
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val t = particleFrameTick
                            if (t < 0L) return@Canvas
                            particles.forEach { sp ->
                                val sz = (sp.sizeDp.dp.toPx() * sp.life).coerceAtLeast(2f)
                                drawRoundRect(
                                    color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                    topLeft = Offset(sp.x * size.width - sz / 2f, sp.y * size.height - sz / 2f),
                                    size = Size(sz, sz),
                                    cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                                )
                            }
                        }

                        BlastBannerPop(
                            text = blastBanner,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    tray.forEachIndexed { idx, shape ->
                        val isSel = selectedSlot == idx && shape != null
                        val isDraggingThis = draggingSlot == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(94.dp)
                                .onGloballyPositioned { coords ->
                                    val updated = slotBounds.toMutableList()
                                    updated[idx] = coords.boundsInRoot()
                                    slotBounds = updated
                                }
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    when {
                                        isDraggingThis -> tokens.palette.surface2.copy(alpha = 0.5f)
                                        isSel -> Color(0xFFFFF3B0)
                                        else -> tokens.palette.surface
                                    }
                                )
                                .border(
                                    width = if (isSel) 2.6.dp else 2.dp,
                                    color = Color(0xFF111111),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .pointerInput(shape, idx) {
                                    if (shape == null) return@pointerInput
                                    detectDragGestures(
                                        onDragStart = { localOffset ->
                                            selectedSlot = idx
                                            draggingSlot = idx
                                            val slotOrigin = slotBounds.getOrNull(idx)?.topLeft ?: Offset.Zero
                                            dragFingerRoot = slotOrigin + localOffset
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragFingerRoot += dragAmount
                                        },
                                        onDragEnd = {
                                            val anchor = computeHoverAnchor(idx, dragFingerRoot)
                                            draggingSlot = -1
                                            if (anchor != null) {
                                                placeShapeAt(idx, anchor.first, anchor.second)
                                            }
                                        },
                                        onDragCancel = {
                                            draggingSlot = -1
                                        }
                                    )
                                }
                                .clickable(enabled = shape != null) { selectedSlot = idx }
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (shape == null) {
                                Text(
                                    "PLACED",
                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                                    color = tokens.palette.inkMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            } else if (!isDraggingThis) {
                                val maxR = (shape.cells.maxOfOrNull { it.first } ?: 0) + 1
                                val maxC = (shape.cells.maxOfOrNull { it.second } ?: 0) + 1
                                val pieceColor = jewelColors[shape.colorIdx % jewelColors.size]
                                Canvas(modifier = Modifier.size(64.dp)) {
                                    val dim = maxOf(maxR, maxC, 2)
                                    val cellPx = size.minDimension / dim
                                    val offX = (size.width - maxC * cellPx) / 2f
                                    val offY = (size.height - maxR * cellPx) / 2f
                                    shape.cells.forEach { (dr, dc) ->
                                        val x = offX + dc * cellPx
                                        val y = offY + dr * cellPx
                                        drawRoundRect(
                                            color = pieceColor,
                                            topLeft = Offset(x + 2f, y + 2f),
                                            size = Size(cellPx - 4f, cellPx - 4f),
                                            cornerRadius = CornerRadius(6f, 6f)
                                        )
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.35f),
                                            topLeft = Offset(x + 4f, y + 3.5f),
                                            size = Size((cellPx - 8f).coerceAtLeast(2f), 4f),
                                            cornerRadius = CornerRadius(3f, 3f)
                                        )
                                        drawRoundRect(
                                            color = Color(0xFF111111),
                                            topLeft = Offset(x + 2f, y + 2f),
                                            size = Size(cellPx - 4f, cellPx - 4f),
                                            cornerRadius = CornerRadius(6f, 6f),
                                            style = Stroke(2.2f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (draggingShape != null && boardBounds.width > 1f) {
            val cellPx = boardBounds.width / 8f
            val maxR = (draggingShape.cells.maxOfOrNull { it.first } ?: 0) + 1
            val maxC = (draggingShape.cells.maxOfOrNull { it.second } ?: 0) + 1
            val pieceColor = jewelColors[draggingShape.colorIdx % jewelColors.size]
            val localCenter = dragFingerRoot - containerBounds.topLeft - Offset(0f, fingerLiftPx)
            Canvas(
                modifier = Modifier
                    .matchParentSize()
                    .zIndex(20f)
            ) {
                val startX = localCenter.x - (maxC * cellPx) / 2f
                val startY = localCenter.y - (maxR * cellPx) / 2f
                draggingShape.cells.forEach { (dr, dc) ->
                    val x = startX + dc * cellPx
                    val y = startY + dr * cellPx
                    drawRoundRect(
                        color = Color(0x88000000),
                        topLeft = Offset(x + 5f, y + 6f),
                        size = Size(cellPx - 4f, cellPx - 4f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = pieceColor,
                        topLeft = Offset(x + 2f, y + 2f),
                        size = Size(cellPx - 4f, cellPx - 4f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.42f),
                        topLeft = Offset(x + 5f, y + 4f),
                        size = Size((cellPx - 10f).coerceAtLeast(2f), 5.5f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRoundRect(
                        color = Color(0xFF111111),
                        topLeft = Offset(x + 2f, y + 2f),
                        size = Size(cellPx - 4f, cellPx - 4f),
                        cornerRadius = CornerRadius(8f, 8f),
                        style = Stroke(2.6f)
                    )
                }
            }
        }
    }
}

// =========================================================================
// 7. PASTEL TETRIS (10x18 — ZERO CONTROLLERS · PURE SILKY TOUCH + 500MS LOCK DELAY)
// =========================================================================

private data class TetrisPiece(val id: Int, val cells: List<Pair<Int, Int>>, val colorIdx: Int)

private val tetrisTetrominoes = listOf(
    TetrisPiece(0, listOf(0 to 0, 0 to 1, 0 to 2, 0 to 3), 0), // I
    TetrisPiece(1, listOf(0 to 0, 0 to 1, 1 to 0, 1 to 1), 1), // O
    TetrisPiece(2, listOf(0 to 0, 0 to 1, 0 to 2, 1 to 1), 2), // T
    TetrisPiece(3, listOf(0 to 1, 0 to 2, 1 to 0, 1 to 1), 3), // S
    TetrisPiece(4, listOf(0 to 0, 0 to 1, 1 to 1, 1 to 2), 4), // Z
    TetrisPiece(5, listOf(0 to 0, 1 to 0, 1 to 1, 1 to 2), 5), // J
    TetrisPiece(6, listOf(0 to 2, 1 to 0, 1 to 1, 1 to 2), 0)  // L
)

@Composable
fun PastelTetrisGame(
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val blockColors = remember {
        listOf(
            Color(0xFF00E5FF),
            Color(0xFFFFD84D),
            Color(0xFFC7B8FF),
            Color(0xFFCCFF00),
            Color(0xFFFF4D9E),
            Color(0xFFFF9F68)
        )
    }

    // 7-Bag Fair Randomizer (always guarantees all 7 tetrominoes before repeating)
    val bagQueue = remember { mutableListOf<TetrisPiece>() }
    fun drawFromBag(): TetrisPiece {
        if (bagQueue.isEmpty()) {
            bagQueue.addAll(tetrisTetrominoes.shuffled())
        }
        return bagQueue.removeAt(0)
    }

    var board by remember { mutableStateOf(List(18) { List(10) { 0 } }) }
    var currentPiece by remember { mutableStateOf(drawFromBag()) }
    var nextPiece by remember { mutableStateOf(drawFromBag()) }
    var secondNextPiece by remember { mutableStateOf(drawFromBag()) }
    var heldPiece by remember { mutableStateOf<TetrisPiece?>(null) }
    var canHoldThisTurn by remember { mutableStateOf(true) }

    var pieceRow by remember { mutableIntStateOf(0) }
    var pieceCol by remember { mutableIntStateOf(3) }
    var isGrounded by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var lines by remember { mutableIntStateOf(0) }
    var backToBack by remember { mutableIntStateOf(0) }
    var comboCount by remember { mutableIntStateOf(0) }
    var clearBanner by remember { mutableStateOf<String?>(null) }
    var paused by remember { mutableStateOf(false) }
    var gameOver by remember { mutableStateOf(false) }

    val particles = remember { mutableListOf<ExtraSparkParticle>() }
    var particleTick by remember { mutableLongStateOf(0L) }
    val boardShakeY = remember { Animatable(0f) }

    val level = (lines / 6) + 1

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = now
                if (particles.isNotEmpty()) {
                    val it = particles.listIterator()
                    while (it.hasNext()) {
                        val p = it.next()
                        p.x += p.vx * dt
                        p.y += p.vy * dt
                        p.vy += 1.9f * dt
                        p.life -= dt * 2.3f
                        if (p.life <= 0f) it.remove()
                    }
                    particleTick++
                }
            }
        }
    }

    LaunchedEffect(clearBanner) {
        if (clearBanner != null) {
            delay(1050L)
            clearBanner = null
        }
    }

    fun bounceImpact(px: Float) {
        scope.launch {
            boardShakeY.snapTo(px)
            boardShakeY.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 550f))
        }
    }

    fun spawnRowClearParticles(clearedRows: List<Int>, accent: Color) {
        clearedRows.forEach { r ->
            for (c in 0 until 10) {
                repeat(3) {
                    particles.add(
                        ExtraSparkParticle(
                            x = (c + 0.5f) / 10f,
                            y = (r + 0.5f) / 18f,
                            vx = (Random.nextFloat() - 0.5f) * 1.1f,
                            vy = -Random.nextFloat() * 0.85f - 0.15f,
                            life = 1f,
                            color = if (Random.nextBoolean()) accent else Color(0xFFCCFF00),
                            sizeDp = Random.nextFloat() * 3.5f + 4f
                        )
                    )
                }
            }
        }
        particleTick++
    }

    fun spawnNext(nextBoard: List<List<Int>>) {
        val candidate = nextPiece
        nextPiece = secondNextPiece
        secondNextPiece = drawFromBag()
        currentPiece = candidate
        pieceRow = 0
        pieceCol = 3
        isGrounded = false
        canHoldThisTurn = true
        if (!canPlaceTetrisPiece(nextBoard, candidate.cells, 0, 3)) {
            gameOver = true
            val grade = when {
                score >= 1600 -> "S"
                score >= 850 -> "A"
                score >= 350 -> "B"
                else -> "C"
            }
            onFinish(score, (lines / 14f).coerceIn(0.4f, 1f), grade, 0)
        }
    }

    fun lockCurrentPiece() {
        val mutable = board.map { it.toMutableList() }.toMutableList()
        currentPiece.cells.forEach { (dr, dc) ->
            val r = pieceRow + dr
            val c = pieceCol + dc
            if (r in 0 until 18 && c in 0 until 10) {
                mutable[r][c] = currentPiece.colorIdx + 1
            }
        }
        val lockedBoard = mutable.map { it.toList() }
        val fullRowIndices = (0 until 18).filter { r -> lockedBoard[r].all { it != 0 } }
        val (clearedBoard, cleared) = clearTetrisFullRows(lockedBoard)
        board = clearedBoard

        if (cleared > 0) {
            view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
            lines += cleared
            comboCount++
            val b2bMult = if (cleared == 4 && backToBack > 0) 1.5f else 1f
            if (cleared == 4) backToBack++ else backToBack = 0
            val basePts = when (cleared) {
                1 -> 100
                2 -> 300
                3 -> 550
                else -> 950
            }
            val gained = ((basePts * level * b2bMult).roundToInt()) + comboCount * 40
            score += gained
            spawnRowClearParticles(fullRowIndices, blockColors[currentPiece.colorIdx % blockColors.size])
            bounceImpact(if (cleared >= 3) 10f else 5f)
            clearBanner = when {
                cleared >= 4 && backToBack > 1 -> "B2B TETRIS! +$gained"
                cleared >= 4 -> "BOUNZE TETRIS! +$gained"
                cleared == 3 -> "TRIPLE CLEAR! +$gained"
                cleared == 2 -> "DOUBLE CLEAR! +$gained"
                comboCount >= 2 -> "COMBO ${comboCount}x! +$gained"
                else -> "LINE CLEAR! +$gained"
            }
        } else {
            comboCount = 0
            score += 12
        }
        spawnNext(clearedBoard)
    }

    fun moveHorizontal(dx: Int): Boolean {
        if (gameOver || paused) return false
        if (canPlaceTetrisPiece(board, currentPiece.cells, pieceRow, pieceCol + dx)) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
            pieceCol += dx
            isGrounded = !canPlaceTetrisPiece(board, currentPiece.cells, pieceRow + 1, pieceCol)
            return true
        }
        return false
    }

    fun stepDown(): Boolean {
        if (gameOver || paused) return false
        return if (canPlaceTetrisPiece(board, currentPiece.cells, pieceRow + 1, pieceCol)) {
            pieceRow++
            isGrounded = !canPlaceTetrisPiece(board, currentPiece.cells, pieceRow + 1, pieceCol)
            true
        } else {
            isGrounded = true
            false
        }
    }

    fun hardDrop() {
        if (gameOver || paused) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        var dropDist = 0
        while (canPlaceTetrisPiece(board, currentPiece.cells, pieceRow + 1, pieceCol)) {
            pieceRow++
            dropDist++
        }
        score += dropDist * 2
        bounceImpact(6f)
        lockCurrentPiece()
    }

    fun rotateWithWallKick() {
        if (gameOver || paused) return
        val rotated = rotateTetrisCells(currentPiece.cells)
        val kicks = listOf(
            0 to 0, 0 to -1, 0 to 1, 0 to -2, 0 to 2,
            -1 to 0, -1 to -1, -1 to 1, -2 to 0
        )
        for ((dr, dc) in kicks) {
            if (canPlaceTetrisPiece(board, rotated, pieceRow + dr, pieceCol + dc)) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                currentPiece = currentPiece.copy(cells = rotated)
                pieceRow += dr
                pieceCol += dc
                isGrounded = !canPlaceTetrisPiece(board, currentPiece.cells, pieceRow + 1, pieceCol)
                return
            }
        }
    }

    fun swapHoldPiece() {
        if (gameOver || paused || !canHoldThisTurn) return
        val candidatePiece = heldPiece ?: nextPiece
        if (!canPlaceTetrisPiece(board, candidatePiece.cells, 0, 3)) {
            clearBanner = "NO ROOM TO HOLD!"
            return
        }
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        val baseCurrent = tetrisTetrominoes[currentPiece.id]
        val existingHold = heldPiece
        heldPiece = baseCurrent
        canHoldThisTurn = false
        isGrounded = false
        if (existingHold == null) {
            nextPiece = secondNextPiece
            secondNextPiece = drawFromBag()
            currentPiece = candidatePiece
        } else {
            currentPiece = existingHold
        }
        pieceRow = 0
        pieceCol = 3
        clearBanner = "HELD!"
    }

    fun resetGame() {
        bagQueue.clear()
        board = List(18) { List(10) { 0 } }
        currentPiece = drawFromBag()
        nextPiece = drawFromBag()
        secondNextPiece = drawFromBag()
        heldPiece = null
        canHoldThisTurn = true
        pieceRow = 0
        pieceCol = 3
        isGrounded = false
        score = 0
        lines = 0
        backToBack = 0
        comboCount = 0
        clearBanner = null
        particles.clear()
        paused = false
        gameOver = false
    }

    // Smooth gravity loop with piece-identity guarded lock-delay so hard-drop / swaps never lock the NEXT piece!
    LaunchedEffect(paused, gameOver, level) {
        while (!paused && !gameOver) {
            val tickMs = (620L - (level - 1) * 52L).coerceAtLeast(155L)
            delay(tickMs)
            val moved = stepDown()
            if (!moved) {
                val pieceBeforeDelay = currentPiece
                val rowBeforeDelay = pieceRow
                val colBeforeDelay = pieceCol
                delay(520L)
                if (!paused && !gameOver &&
                    currentPiece === pieceBeforeDelay &&
                    pieceRow == rowBeforeDelay &&
                    pieceCol == colBeforeDelay &&
                    !canPlaceTetrisPiece(board, currentPiece.cells, pieceRow + 1, pieceCol)
                ) {
                    lockCurrentPiece()
                }
            }
        }
    }

    var ghostRow = pieceRow
    while (canPlaceTetrisPiece(board, currentPiece.cells, ghostRow + 1, pieceCol)) {
        ghostRow++
    }

    val activeColMin = (currentPiece.cells.minOfOrNull { it.second } ?: 0) + pieceCol
    val activeColMax = (currentPiece.cells.maxOfOrNull { it.second } ?: 0) + pieceCol

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // Compact Top HUD Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ExtraGamePill("PTS $score", Color(0xFFFFD84D))
                ExtraGamePill("L$level · ${lines}LN", Color(0xFF00E5FF))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                BrutalMechanicalButton(
                    onClick = { paused = !paused },
                    containerColor = Color(0xFFFF9DE2),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text(if (paused) "RESUME" else "PAUSE", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
                BrutalMechanicalButton(
                    onClick = ::resetGame,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 5.dp)
                ) {
                    Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                }
            }
        }

        if (gameOver) {
            OrngCard(containerColor = Color(0xFFC7B8FF)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("STACK OVERFLOW!", style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                    Text("SCORE $score · LINES $lines · LEVEL $level", style = MaterialTheme.typography.labelLarge.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = ::resetGame,
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        } else {
            // Full-Height Pure-Touch Playfield + Side Hold/Next Rail (Zero On-Screen Controllers!)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                // Main 10x18 Pure-Touch Board
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .aspectRatio(10f / 17.5f)
                        .graphicsLayer { translationY = boardShakeY.value }
                        .padding(end = 4.dp, bottom = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .offset(x = 4.dp, y = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF111111))
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF12131C))
                            .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                            // Instant 0ms single-tap rotate (zero double-tap delay!)
                            .pointerInput(Unit) {
                                detectTapGestures(onTap = { rotateWithWallKick() })
                            }
                            // Pure Precision Drag Engine:
                            // - Smooth 1:1 horizontal column slide
                            // - Slow drag down = soft drop
                            // - Brisk flick down = hard drop (velocity-gated)
                            // - Swipe up = HOLD swap
                            .pointerInput(Unit) {
                                var startCol = 0
                                var totalDragX = 0f
                                var totalDragY = 0f
                                var softDropAccum = 0f
                                var lastEventMs = 0L
                                var peakVelY = 0f
                                var gestureLockedAxis = 0 // 0=none, 1=horizontal, 2=vertical
                                var actionCompleted = false

                                detectDragGestures(
                                    onDragStart = {
                                        startCol = pieceCol
                                        totalDragX = 0f
                                        totalDragY = 0f
                                        softDropAccum = 0f
                                        peakVelY = 0f
                                        gestureLockedAxis = 0
                                        actionCompleted = false
                                        lastEventMs = System.currentTimeMillis()
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        if (paused || gameOver || actionCompleted) return@detectDragGestures

                                        val nowMs = System.currentTimeMillis()
                                        val dtMs = (nowMs - lastEventMs).coerceAtLeast(8L)
                                        lastEventMs = nowMs
                                        val instVelY = amount.y / dtMs.toFloat() // px per ms
                                        if (instVelY > peakVelY) peakVelY = instVelY

                                        totalDragX += amount.x
                                        totalDragY += amount.y

                                        val cellPx = (size.width / 10f).coerceAtLeast(18f)

                                        // Determine dominant gesture axis cleanly
                                        if (gestureLockedAxis == 0) {
                                            if (abs(totalDragX) > cellPx * 0.42f && abs(totalDragX) >= abs(totalDragY) * 1.15f) {
                                                gestureLockedAxis = 1
                                            } else if (abs(totalDragY) > cellPx * 0.65f && abs(totalDragY) > abs(totalDragX) * 1.35f) {
                                                gestureLockedAxis = 2
                                            }
                                        }

                                        if (gestureLockedAxis == 1 || abs(totalDragX) > abs(totalDragY) * 1.1f) {
                                            // 1:1 finger-to-column tracking
                                            val desiredColDelta = (totalDragX / (cellPx * 0.92f)).roundToInt()
                                            val targetCol = startCol + desiredColDelta
                                            while (pieceCol < targetCol) {
                                                if (!moveHorizontal(1)) break
                                            }
                                            while (pieceCol > targetCol) {
                                                if (!moveHorizontal(-1)) break
                                            }
                                        }

                                        if (gestureLockedAxis == 2) {
                                            if (totalDragY < -cellPx * 1.6f) {
                                                // Deliberate swipe UP -> Hold / Swap Piece
                                                actionCompleted = true
                                                swapHoldPiece()
                                            } else if (totalDragY > 0f) {
                                                // Controlled soft drop
                                                softDropAccum += amount.y
                                                while (softDropAccum >= cellPx * 0.85f) {
                                                    if (stepDown()) score += 1
                                                    softDropAccum -= cellPx * 0.85f
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (!paused && !gameOver && !actionCompleted && gestureLockedAxis == 2) {
                                            // Only trigger Hard Drop on a deliberate brisk downward flick
                                            val cellPx = (size.width / 10f).coerceAtLeast(18f)
                                            if (totalDragY > cellPx * 2.2f && peakVelY > 1.45f) {
                                                hardDrop()
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        val pt = particleTick
                        if (pt < 0L) return@Canvas

                        val cellW = size.width / 10f
                        val cellH = size.height / 18f

                        // Vertical column alignment beam behind active piece for pinpoint accuracy
                        val beamLeft = activeColMin.coerceIn(0, 9) * cellW
                        val beamWidth = ((activeColMax - activeColMin + 1).coerceIn(1, 4)) * cellW
                        drawRect(
                            color = blockColors[currentPiece.colorIdx % blockColors.size].copy(alpha = 0.09f),
                            topLeft = Offset(beamLeft, 0f),
                            size = Size(beamWidth, size.height)
                        )

                        for (r in 1 until 18) {
                            drawLine(Color(0x18FFFFFF), Offset(0f, r * cellH), Offset(size.width, r * cellH), 1f)
                        }
                        for (c in 1 until 10) {
                            drawLine(Color(0x18FFFFFF), Offset(c * cellW, 0f), Offset(c * cellW, size.height), 1f)
                        }

                        // Locked board cells with Neo-Brutalist top shine
                        for (r in 0 until 18) {
                            for (c in 0 until 10) {
                                val v = board[r][c]
                                if (v > 0) {
                                    val col = blockColors[(v - 1) % blockColors.size]
                                    val x = c * cellW + 1.5f
                                    val y = r * cellH + 1.5f
                                    val w = cellW - 3f
                                    val h = cellH - 3f
                                    drawRoundRect(col, Offset(x, y), Size(w, h), CornerRadius(5f, 5f))
                                    drawRoundRect(Color.White.copy(alpha = 0.34f), Offset(x + 2f, y + 1.5f), Size((w - 4f).coerceAtLeast(2f), 3.5f), CornerRadius(2f, 2f))
                                    drawRoundRect(Color(0xFF111111), Offset(x, y), Size(w, h), CornerRadius(5f, 5f), style = Stroke(1.8f))
                                }
                            }
                        }

                        // Ghost drop preview
                        val activeColor = blockColors[currentPiece.colorIdx % blockColors.size]
                        currentPiece.cells.forEach { (dr, dc) ->
                            val r = ghostRow + dr
                            val c = pieceCol + dc
                            if (r in 0 until 18 && c in 0 until 10) {
                                drawRoundRect(
                                    color = activeColor.copy(alpha = 0.16f),
                                    topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                                    size = Size(cellW - 4f, cellH - 4f),
                                    cornerRadius = CornerRadius(5f, 5f)
                                )
                                drawRoundRect(
                                    color = activeColor.copy(alpha = 0.58f),
                                    topLeft = Offset(c * cellW + 2f, r * cellH + 2f),
                                    size = Size(cellW - 4f, cellH - 4f),
                                    cornerRadius = CornerRadius(5f, 5f),
                                    style = Stroke(2f)
                                )
                            }
                        }

                        // Active falling piece (flashes white outline during 520ms lock-delay grace)
                        currentPiece.cells.forEach { (dr, dc) ->
                            val r = pieceRow + dr
                            val c = pieceCol + dc
                            if (r in 0 until 18 && c in 0 until 10) {
                                val x = c * cellW + 1.5f
                                val y = r * cellH + 1.5f
                                val w = cellW - 3f
                                val h = cellH - 3f
                                drawRoundRect(activeColor, Offset(x, y), Size(w, h), CornerRadius(5f, 5f))
                                drawRoundRect(Color.White.copy(alpha = 0.45f), Offset(x + 2f, y + 1.5f), Size((w - 4f).coerceAtLeast(2f), 4f), CornerRadius(2f, 2f))
                                drawRoundRect(
                                    color = if (isGrounded) Color.White else Color(0xFF111111),
                                    topLeft = Offset(x, y),
                                    size = Size(w, h),
                                    cornerRadius = CornerRadius(5f, 5f),
                                    style = Stroke(if (isGrounded) 2.4f else 2f)
                                )
                            }
                        }

                        // Line-clear shatter sparks
                        particles.forEach { sp ->
                            val sz = (sp.sizeDp.dp.toPx() * sp.life).coerceAtLeast(2f)
                            drawRoundRect(
                                color = sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)),
                                topLeft = Offset(sp.x * size.width - sz / 2f, sp.y * size.height - sz / 2f),
                                size = Size(sz, sz),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }

                    BlastBannerPop(
                        text = clearBanner,
                        accentColor = Color(0xFFCCFF00),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                // Clean Side Rail: HOLD + NEXT 1 + NEXT 2 Preview Cards (Zero D-Pad / Controller Buttons!)
                Column(
                    modifier = Modifier.width(80.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TetrisPreviewBox(
                        title = "HOLD",
                        accent = Color(0xFFFF9DE2),
                        piece = heldPiece,
                        blockColors = blockColors,
                        dimmed = !canHoldThisTurn,
                        onClick = { swapHoldPiece() }
                    )
                    TetrisPreviewBox(
                        title = "NEXT",
                        accent = Color(0xFFCCFF00),
                        piece = nextPiece,
                        blockColors = blockColors
                    )
                    TetrisPreviewBox(
                        title = "QUEUE",
                        accent = Color(0xFF7CD4FF),
                        piece = secondNextPiece,
                        blockColors = blockColors
                    )
                }
            }

            Text(
                text = "TAP ROTATE · SLIDE L/R · DRAG DOWN SOFT · FLICK DOWN SLAM · SWIPE UP HOLD",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun TetrisPreviewBox(
    title: String,
    accent: Color,
    piece: TetrisPiece?,
    blockColors: List<Color>,
    dimmed: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val tokens = LocalOrngTokens.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (dimmed) Color(0xFF222430) else Color(0xFF14151E))
            .border(2.2.dp, Color(0xFF111111), RoundedCornerShape(12.dp))
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 8.5.sp),
            color = accent,
            maxLines = 1,
            softWrap = false
        )
        Canvas(modifier = Modifier.size(48.dp)) {
            if (piece != null) {
                val maxR = (piece.cells.maxOfOrNull { it.first } ?: 0) + 1
                val maxC = (piece.cells.maxOfOrNull { it.second } ?: 0) + 1
                val dim = maxOf(maxR, maxC, 3)
                val cPx = size.minDimension / dim
                val offX = (size.width - maxC * cPx) / 2f
                val offY = (size.height - maxR * cPx) / 2f
                val col = blockColors[piece.colorIdx % blockColors.size].copy(alpha = if (dimmed) 0.45f else 1f)
                piece.cells.forEach { (dr, dc) ->
                    val x = offX + dc * cPx
                    val y = offY + dr * cPx
                    drawRoundRect(col, Offset(x + 1f, y + 1f), Size(cPx - 2f, cPx - 2f), CornerRadius(3.5f, 3.5f))
                    drawRoundRect(Color(0xFF111111), Offset(x + 1f, y + 1f), Size(cPx - 2f, cPx - 2f), CornerRadius(3.5f, 3.5f), style = Stroke(1.4f))
                }
            }
        }
    }
}

// =========================================================================
// 8. BEAT BRICK BREAKER (60/120 FPS + Multi-Wave Formations + Fireball & Powerups)
// =========================================================================

@Composable
fun BeatBrickBreakerGame(
    bpm: Int,
    onFinish: (score: Int, accuracy: Float, grade: String, coins: Int) -> Unit,
    onExit: () -> Unit
) {
    val tokens = LocalOrngTokens.current
    val view = LocalView.current
    val brickColors = remember {
        listOf(
            Color(0xFFCCFF00),
            Color(0xFFFF4D9E),
            Color(0xFF00E5FF),
            Color(0xFFFFD84D),
            Color(0xFFC7B8FF)
        )
    }

    data class BrickCell(val row: Int, val col: Int, var hp: Int, val colorIdx: Int)
    data class BallState(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        val trail: MutableList<Offset> = mutableListOf()
    )
    data class DropPower(var x: Float, var y: Float, val kind: String)

    val rows = 6
    val cols = 6

    fun buildWaveBricks(waveNum: Int): MutableList<BrickCell> {
        val list = mutableListOf<BrickCell>()
        val pattern = (waveNum - 1) % 4
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val include = when (pattern) {
                    0 -> r < 5 // Classic 5-row wall
                    1 -> abs(c - 2.5f) + abs(r - 2.5f) <= 3.6f // Neon Diamond
                    2 -> (r + c) % 2 == 0 || r == 0 || r == 4 // Checkerboard Fortress
                    else -> c == 0 || c == 5 || r == 0 || r == 2 || r == 4 // Twin Towers
                }
                if (include) {
                    val armor = if (r == 0 || (waveNum >= 2 && (r + c) % 5 == 0)) 2 else 1
                    list.add(BrickCell(r, c, hp = armor, colorIdx = (r + c + waveNum) % 5))
                }
            }
        }
        return list
    }

    var wave by remember { mutableIntStateOf(1) }
    val bricks = remember { buildWaveBricks(1) }
    val balls = remember { mutableListOf(BallState(0.5f, 0.72f, 0.48f, -0.70f)) }
    val powerups = remember { mutableListOf<DropPower>() }
    val sparks = remember { mutableListOf<ExtraSparkParticle>() }

    var paddleX by remember { mutableFloatStateOf(0.5f) }
    var paddleBounce by remember { mutableFloatStateOf(0f) }
    var wideSecLeft by remember { mutableFloatStateOf(0f) }
    var fireballSecLeft by remember { mutableFloatStateOf(0f) }
    var slowSecLeft by remember { mutableFloatStateOf(0f) }
    var shieldActive by remember { mutableStateOf(false) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var bannerText by remember { mutableStateOf<String?>(null) }
    var paused by remember { mutableStateOf(false) }
    var ended by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }

    val baseSpeedScale = (bpm / 112f).coerceIn(0.88f, 1.24f)

    LaunchedEffect(bannerText) {
        if (bannerText != null) {
            delay(1000L)
            bannerText = null
        }
    }

    fun resetBrickGame() {
        wave = 1
        bricks.clear()
        bricks.addAll(buildWaveBricks(1))
        balls.clear()
        balls.add(BallState(0.5f, 0.72f, 0.48f, -0.70f))
        powerups.clear()
        sparks.clear()
        paddleX = 0.5f
        paddleBounce = 0f
        wideSecLeft = 0f
        fireballSecLeft = 0f
        slowSecLeft = 0f
        shieldActive = false
        score = 0
        combo = 0
        lives = 3
        bannerText = null
        paused = false
        ended = false
        frameTick++
    }

    LaunchedEffect(ended, paused, bpm, wave) {
        var lastNanos = 0L
        while (!ended && !paused) {
            withFrameNanos { now ->
                val dt = if (lastNanos == 0L) 0.016f else ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.04f)
                lastNanos = now

                if (wideSecLeft > 0f) wideSecLeft = (wideSecLeft - dt).coerceAtLeast(0f)
                if (fireballSecLeft > 0f) fireballSecLeft = (fireballSecLeft - dt).coerceAtLeast(0f)
                if (slowSecLeft > 0f) slowSecLeft = (slowSecLeft - dt).coerceAtLeast(0f)
                if (paddleBounce > 0f) paddleBounce = (paddleBounce - dt * 5f).coerceAtLeast(0f)

                val sIt = sparks.listIterator()
                while (sIt.hasNext()) {
                    val sp = sIt.next()
                    sp.x += sp.vx * dt
                    sp.y += sp.vy * dt
                    sp.vy += 1.6f * dt
                    sp.life -= dt * 2.4f
                    if (sp.life <= 0f) sIt.remove()
                }

                val speedScale = baseSpeedScale * (if (slowSecLeft > 0f) 0.72f else 1f) * (1f + (wave - 1) * 0.06f).coerceAtMost(1.35f)
                val paddleHalfW = if (wideSecLeft > 0f) 0.21f else 0.15f
                val paddleY = 0.89f

                val pIt = powerups.listIterator()
                while (pIt.hasNext()) {
                    val p = pIt.next()
                    p.y += dt * 0.46f
                    if (p.y in (paddleY - 0.055f)..(paddleY + 0.055f) && abs(p.x - paddleX) <= paddleHalfW + 0.05f) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                        when (p.kind) {
                            "WIDE" -> { wideSecLeft = 10f; bannerText = "WIDE PADDLE!" }
                            "SHIELD" -> { shieldActive = true; bannerText = "SHIELD ON!" }
                            "FIRE" -> { fireballSecLeft = 7f; bannerText = "FIREBALL!" }
                            "SLOW" -> { slowSecLeft = 7f; bannerText = "SLOW MOTION!" }
                            else -> if (balls.size < 4 && balls.isNotEmpty()) {
                                val b0 = balls.first()
                                balls.add(BallState(b0.x, b0.y, -b0.vx, b0.vy))
                                bannerText = "MULTI-BALL!"
                            }
                        }
                        score += 60
                        pIt.remove()
                    } else if (p.y > 1.06f) {
                        pIt.remove()
                    }
                }

                val toRemoveBalls = mutableListOf<BallState>()
                for (b in balls) {
                    b.trail.add(Offset(b.x, b.y))
                    if (b.trail.size > 7) b.trail.removeAt(0)

                    b.x += b.vx * speedScale * dt
                    b.y += b.vy * speedScale * dt

                    if (b.x <= 0.032f) {
                        b.x = 0.032f; b.vx = abs(b.vx)
                    } else if (b.x >= 0.968f) {
                        b.x = 0.968f; b.vx = -abs(b.vx)
                    }
                    if (b.y <= 0.032f) {
                        b.y = 0.032f; b.vy = abs(b.vy)
                    }

                    if (b.vy > 0f && b.y in (paddleY - 0.045f)..(paddleY + 0.045f) && abs(b.x - paddleX) <= paddleHalfW + 0.038f) {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val rel = ((b.x - paddleX) / paddleHalfW).coerceIn(-1f, 1f)
                        b.vx = rel * 0.78f
                        b.vy = -abs(b.vy).coerceAtLeast(0.68f)
                        b.y = paddleY - 0.048f
                        paddleBounce = 1f
                        combo = 0
                    } else if (b.y >= 0.985f) {
                        if (shieldActive) {
                            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            shieldActive = false
                            b.vy = -abs(b.vy)
                            b.y = 0.94f
                        } else {
                            toRemoveBalls.add(b)
                        }
                    }

                    val brickW = 1f / cols
                    val brickH = 0.075f
                    val topOffset = 0.065f
                    val hitIdx = bricks.indexOfFirst { br ->
                        val bx0 = br.col * brickW + 0.008f
                        val bx1 = (br.col + 1) * brickW - 0.008f
                        val by0 = topOffset + br.row * brickH + 0.006f
                        val by1 = topOffset + (br.row + 1) * brickH - 0.006f
                        b.x in bx0..bx1 && b.y in by0..by1
                    }
                    if (hitIdx >= 0) {
                        val br = bricks[hitIdx]
                        val isFire = fireballSecLeft > 0f
                        br.hp -= if (isFire) 2 else 1
                        if (!isFire) {
                            val bxCenter = (br.col + 0.5f) * brickW
                            val byCenter = topOffset + (br.row + 0.5f) * brickH
                            val dxNorm = abs(b.x - bxCenter) / (brickW * 0.5f)
                            val dyNorm = abs(b.y - byCenter) / (brickH * 0.5f)
                            if (dxNorm > dyNorm) b.vx = -b.vx else b.vy = -b.vy
                        }
                        combo++
                        score += 35 + combo * 10
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val brickCol = if (isFire) Color(0xFFFF6B35) else brickColors[br.colorIdx % brickColors.size]
                        val spawnX = (br.col + 0.5f) * brickW
                        val spawnY = topOffset + (br.row + 0.5f) * brickH
                        repeat(if (br.hp <= 0) 7 else 3) {
                            sparks.add(
                                ExtraSparkParticle(
                                    x = spawnX,
                                    y = spawnY,
                                    vx = (Random.nextFloat() - 0.5f) * 0.85f,
                                    vy = (Random.nextFloat() - 0.7f) * 0.70f,
                                    life = 1f,
                                    color = brickCol,
                                    sizeDp = Random.nextFloat() * 3f + 4.5f
                                )
                            )
                        }
                        if (br.hp <= 0) {
                            bricks.removeAt(hitIdx)
                            if (Random.nextFloat() < 0.28f) {
                                val kind = listOf("WIDE", "MULTI", "SHIELD", "FIRE", "SLOW").random()
                                powerups.add(DropPower(spawnX, spawnY, kind))
                            }
                        }
                    }
                }

                if (toRemoveBalls.isNotEmpty()) {
                    balls.removeAll(toRemoveBalls)
                    if (balls.isEmpty()) {
                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                        lives--
                        if (lives > 0) {
                            balls.add(BallState(paddleX, 0.74f, 0.48f, -0.70f))
                        } else {
                            ended = true
                            val grade = when {
                                score >= 1800 -> "S"
                                score >= 950 -> "A"
                                score >= 450 -> "B"
                                else -> "C"
                            }
                            onFinish(score, (wave / 3f).coerceIn(0.4f, 1f), grade, 0)
                        }
                    }
                }

                // Endless Wave Escalation when all bricks are smashed!
                if (bricks.isEmpty() && !ended) {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    val clearedWave = wave
                    wave++
                    score += 300
                    bannerText = "WAVE $clearedWave CLEAR! +300"
                    bricks.addAll(buildWaveBricks(wave))
                    if (balls.size == 1) {
                        balls[0].x = paddleX
                        balls[0].y = 0.74f
                        balls[0].vy = -abs(balls[0].vy)
                    }
                }

                frameTick++
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ExtraGamePill("PTS $score", Color(0xFFFFD84D))
                ExtraGamePill("W$wave · HP $lives", Color(0xFFFF4D9E))
                if (fireballSecLeft > 0f) ExtraGamePill("FIRE", Color(0xFFFF7A3D))
                if (shieldActive) ExtraGamePill("SHIELD", Color(0xFF00E5FF))
                if (wideSecLeft > 0f) ExtraGamePill("WIDE", Color(0xFFCCFF00))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BrutalMechanicalButton(
                    onClick = { paused = !paused },
                    containerColor = Color(0xFFFFD84D),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text(if (paused) "GO" else "II", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                }
                BrutalMechanicalButton(
                    onClick = ::resetBrickGame,
                    containerColor = tokens.palette.surface2,
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 6.dp)
                ) {
                    Text("RESET", style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = tokens.palette.ink, maxLines = 1, softWrap = false)
                }
            }
        }

        if (ended) {
            OrngCard(containerColor = Color(0xFFFF9DE2)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "WAVE $wave COMPLETE!",
                        style = MaterialTheme.typography.titleLarge.copy(fontFamily = tokens.displayFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111),
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "FINAL SCORE: $score",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black),
                        color = Color(0xFF111111)
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        BrutalMechanicalButton(
                            onClick = ::resetBrickGame,
                            containerColor = Color(0xFF111111),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("PLAY AGAIN", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFFCCFF00), maxLines = 1, softWrap = false)
                        }
                        BrutalMechanicalButton(
                            onClick = onExit,
                            containerColor = Color.White,
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(vertical = 12.dp)
                        ) {
                            Text("ARCADE", style = MaterialTheme.typography.labelMedium.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black), color = Color(0xFF111111), maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxWidth().padding(end = 4.dp, bottom = 4.dp)) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .offset(x = 4.dp, y = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF111111))
                )
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(410.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF11131C))
                        .border(2.8.dp, Color(0xFF111111), RoundedCornerShape(16.dp))
                        .pointerInput(Unit) {
                            detectTapGestures { pos ->
                                paddleX = (pos.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                paddleX = (change.position.x / size.width.coerceAtLeast(1)).coerceIn(0.14f, 0.86f)
                            }
                        }
                ) {
                    val tick = frameTick
                    if (tick < 0L) return@Canvas

                    val dotStep = 22.dp.toPx()
                    var dy = dotStep
                    while (dy < size.height) {
                        var dx = dotStep
                        while (dx < size.width) {
                            drawCircle(Color(0x16FFFFFF), radius = 1.2.dp.toPx(), center = Offset(dx, dy))
                            dx += dotStep
                        }
                        dy += dotStep
                    }

                    val brickW = size.width / cols
                    val brickH = size.height * 0.075f
                    val topOff = size.height * 0.065f
                    val padPx = 3.dp.toPx()
                    val brickCorner = 7.dp.toPx()
                    val strokeW = 2.2.dp.toPx()
                    val shadowOff = 3.dp.toPx()

                    if (shieldActive) {
                        drawLine(
                            color = Color(0xFF00E5FF),
                            start = Offset(0f, size.height * 0.965f),
                            end = Offset(size.width, size.height * 0.965f),
                            strokeWidth = 4.dp.toPx()
                        )
                    }

                    bricks.forEach { br ->
                        val x = br.col * brickW + padPx
                        val y = topOff + br.row * brickH + padPx * 0.7f
                        val w = brickW - padPx * 2f
                        val h = brickH - padPx * 1.4f
                        val col = brickColors[br.colorIdx % brickColors.size]
                        drawRoundRect(Color(0xFF000000), Offset(x + shadowOff, y + shadowOff), Size(w, h), CornerRadius(brickCorner, brickCorner))
                        drawRoundRect(col, Offset(x, y), Size(w, h), CornerRadius(brickCorner, brickCorner))
                        drawRoundRect(Color.White.copy(alpha = 0.38f), Offset(x + 4.dp.toPx(), y + 2.5.dp.toPx()), Size((w - 8.dp.toPx()).coerceAtLeast(4f), 3.dp.toPx()), CornerRadius(2.dp.toPx(), 2.dp.toPx()))
                        drawRoundRect(if (br.hp > 1) Color.White else Color(0xFF111111), Offset(x, y), Size(w, h), CornerRadius(brickCorner, brickCorner), style = Stroke(if (br.hp > 1) 2.6.dp.toPx() else strokeW))
                        if (br.hp > 1) {
                            val rivetR = 2.2.dp.toPx()
                            drawCircle(Color(0xFF111111), rivetR, Offset(x + 7.dp.toPx(), y + h / 2f))
                            drawCircle(Color(0xFF111111), rivetR, Offset(x + w - 7.dp.toPx(), y + h / 2f))
                        }
                    }

                    sparks.forEach { sp ->
                        val sz = (sp.sizeDp.dp.toPx() * sp.life).coerceAtLeast(2f)
                        drawRoundRect(sp.color.copy(alpha = sp.life.coerceIn(0f, 1f)), Offset(sp.x * size.width - sz / 2f, sp.y * size.height - sz / 2f), Size(sz, sz), CornerRadius(2f, 2f))
                    }

                    val powerR = 12.dp.toPx()
                    powerups.forEach { p ->
                        val col = when (p.kind) {
                            "WIDE" -> Color(0xFFCCFF00)
                            "SHIELD" -> Color(0xFF00E5FF)
                            "FIRE" -> Color(0xFFFF7A3D)
                            "SLOW" -> Color(0xFFC7B8FF)
                            else -> Color(0xFFFF4D9E)
                        }
                        val cx = p.x * size.width
                        val cy = p.y * size.height
                        drawCircle(Color(0xFF000000), radius = powerR, center = Offset(cx + shadowOff, cy + shadowOff))
                        drawCircle(col, radius = powerR, center = Offset(cx, cy))
                        drawCircle(Color(0xFF111111), radius = powerR, center = Offset(cx, cy), style = Stroke(strokeW))
                        drawCircle(Color.White.copy(alpha = 0.72f), radius = powerR * 0.3f, center = Offset(cx - powerR * 0.25f, cy - powerR * 0.25f))
                    }

                    val isFire = fireballSecLeft > 0f
                    val ballCoreColor = if (isFire) Color(0xFFFF6B35) else Color(0xFFCCFF00)
                    val ballR = 10.5.dp.toPx()
                    balls.forEach { b ->
                        b.trail.forEachIndexed { tIdx, pt ->
                            val frac = (tIdx + 1f) / (b.trail.size + 1f)
                            drawCircle(ballCoreColor.copy(alpha = frac * 0.42f), radius = ballR * (0.45f + frac * 0.55f), center = Offset(pt.x * size.width, pt.y * size.height))
                        }
                        val cx = b.x * size.width
                        val cy = b.y * size.height
                        drawCircle(Color(0xFF000000), radius = ballR, center = Offset(cx + 2.5.dp.toPx(), cy + 2.5.dp.toPx()))
                        drawCircle(ballCoreColor, radius = ballR, center = Offset(cx, cy))
                        drawCircle(Color.White, radius = ballR * 0.58f, center = Offset(cx - ballR * 0.15f, cy - ballR * 0.15f))
                        drawCircle(Color(0xFF111111), radius = ballR, center = Offset(cx, cy), style = Stroke(2.4.dp.toPx()))
                    }

                    val pHalfW = (if (wideSecLeft > 0f) 0.21f else 0.15f) * size.width
                    val px = paddleX * size.width
                    val py = size.height * 0.89f + (paddleBounce * 5.dp.toPx())
                    val paddleH = 20.dp.toPx()
                    val paddleCorner = 10.dp.toPx()
                    val capW = 14.dp.toPx()

                    drawRoundRect(Color(0xFF000000), Offset(px - pHalfW + shadowOff, py - paddleH / 2f + shadowOff), Size(pHalfW * 2f, paddleH), CornerRadius(paddleCorner, paddleCorner))
                    drawRoundRect(Color(0xFFCCFF00), Offset(px - pHalfW, py - paddleH / 2f), Size(pHalfW * 2f, paddleH), CornerRadius(paddleCorner, paddleCorner))
                    drawRoundRect(Color(0xFFFF4D9E), Offset(px - pHalfW, py - paddleH / 2f), Size(capW, paddleH), CornerRadius(paddleCorner, paddleCorner))
                    drawRoundRect(Color(0xFFFF4D9E), Offset(px + pHalfW - capW, py - paddleH / 2f), Size(capW, paddleH), CornerRadius(paddleCorner, paddleCorner))
                    drawRoundRect(Color(0xFF111111), Offset(px - 16.dp.toPx(), py - 3.dp.toPx()), Size(32.dp.toPx(), 6.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                    drawRoundRect(Color(0xFF111111), Offset(px - pHalfW, py - paddleH / 2f), Size(pHalfW * 2f, paddleH), CornerRadius(paddleCorner, paddleCorner), style = Stroke(2.6.dp.toPx()))
                }

                BlastBannerPop(
                    text = bannerText,
                    accentColor = Color(0xFFFFD84D),
                    modifier = Modifier.align(Alignment.Center)
                )
            }
            Text(
                text = "DRAG OR TAP ANYWHERE TO STEER BUMPER · CATCH FIREBALL, MULTI & SHIELD",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = tokens.monoFont, fontWeight = FontWeight.Black, fontSize = 9.sp),
                color = tokens.palette.inkMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
