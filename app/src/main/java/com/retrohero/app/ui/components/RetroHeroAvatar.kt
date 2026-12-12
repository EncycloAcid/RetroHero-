package com.retrohero.app.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

/** What the RetroHero mascot is doing. */
enum class HeroPose { STAND, REACH, RUN_A, RUN_B }

// The mascot is drawn from these pixel maps, 16 x 18. Letters pick colours from [heroPalette].
private val heroHead = listOf(
    "......KKKK......",
    "....KKWWWWKK....",
    "...KWWWWWWWWK...",
    "..KWWWWWWWWWWK..",
    "..KWKKKKKKKKWK..",
    "..KWKVVVVVVKWK..",
    "..KWKVLVVVVKWK..",
    "..KWKKKKKKKKWK..",
    "...KWWWWWWWWK...",
    "....KKKKKKKK....",
)
private val heroBody = listOf(
    "...OKWWWWWWKO...",
    "..OKGWWKKWWGKO..",
    "..OKGWKKKKWGKO..",
    "..OKGWWKKWWGKO..",
    "..OOKWWWWWWKOO..",
    "...OKKKKKKKKO...",
)
private val heroLegs = mapOf(
    HeroPose.STAND to listOf("....KWWKKWWK....", "....KKK..KKK...."),
    HeroPose.REACH to listOf("....KWWKKWWK....", "....KKK..KKK...."),
    HeroPose.RUN_A to listOf("...KWWK..KWWK...", "..KKK......KKK.."),
    HeroPose.RUN_B to listOf(".....KWWWWK.....", ".....KKKKKK....."),
)

private fun heroRows(pose: HeroPose): List<String> {
    val rows = (heroHead + heroBody + heroLegs.getValue(pose)).toMutableList()
    if (pose == HeroPose.REACH) {
        // Both arms thrown up beside the helmet: a white arm with a dark outline on each side.
        fun put(row: Int, col: Int, ch: Char) {
            val r = rows[row].toCharArray(); r[col] = ch; r[15 - col] = ch; rows[row] = String(r)
        }
        put(3, 0, 'K')
        for (row in 4..11) { put(row, 0, 'K'); put(row, 1, 'W') }
        put(3, 1, 'K')
        put(12, 0, '.'); put(12, 1, 'K')
    }
    return rows
}

private fun heroPalette(accent: Color): Map<Char, Color> = mapOf(
    'K' to Color(0xFF15161C),
    'W' to Color(0xFFF4F4F6),
    'G' to Color(0xFFC6C9D3),
    'O' to Color(0xFFFF5A1F),
    'V' to accent,
    'L' to Color.White,
)

/** Draws the mascot in [pose], filling the canvas while keeping its pixels square. */
fun DrawScope.drawRetroHero(pose: HeroPose, accent: Color = Color(0xFF39D0FF)) {
    val rows = heroRows(pose)
    val px = floor(min(size.width / 16f, size.height / rows.size)).coerceAtLeast(1f)
    val ox = (size.width - px * 16f) / 2f
    val oy = (size.height - px * rows.size) / 2f
    val palette = heroPalette(accent)
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val c = palette[ch] ?: return@forEachIndexed
            drawRect(c, Offset(ox + x * px, oy + y * px), Size(px + 0.5f, px + 0.5f))
        }
    }
}

/** The RetroHero mascot as a standalone picture. */
@Composable
fun RetroHeroAvatar(pose: HeroPose, modifier: Modifier = Modifier, size: Dp = 48.dp, accent: Color = MaterialTheme.colorScheme.primary) {
    Canvas(modifier.size(size, size * 18f / 16f)) { drawRetroHero(pose, accent) }
}

/**
 * Pull-down indicator for the library: the RetroHero mascot drops in as you pull, throws its arms
 * up once you've pulled far enough, then runs while your ROM folders are searched, with the
 * folder being searched and how many games it has found so far.
 */
@Composable
fun BoxScope.RetroHeroPullIndicator(
    state: PullToRefreshState,
    isRefreshing: Boolean,
    folder: String,
    found: () -> Int,
    modifier: Modifier = Modifier,
) {
    val cs = MaterialTheme.colorScheme
    val reducedMotion = LocalReducedMotion.current
    val pull = state.distanceFraction
    val shown = if (isRefreshing) 1f else pull.coerceIn(0f, 1f)
    if (shown <= 0.01f && !isRefreshing) return

    val infinite = rememberInfiniteTransition(label = "heroRun")
    val runPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(360, easing = LinearEasing), RepeatMode.Restart),
        label = "heroRunPhase",
    )
    val pose = when {
        isRefreshing && !reducedMotion -> if (runPhase < 0.5f) HeroPose.RUN_A else HeroPose.RUN_B
        isRefreshing -> HeroPose.STAND
        pull >= 1f -> HeroPose.REACH
        else -> HeroPose.STAND
    }
    val bob = if (isRefreshing && !reducedMotion) -kotlin.math.abs(sin(runPhase * 2f * Math.PI.toFloat())) * 3f else 0f
    val caption = when {
        isRefreshing -> {
            val n = found()
            val where = folder.ifBlank { "your ROM folders" }
            if (n > 0) "Searching $where · $n found" else "Searching $where…"
        }
        pull >= 1f -> "Let go to search your ROM folders"
        else -> "Pull to search your ROM folders"
    }

    Column(
        modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .padding(top = 6.dp)
            .graphicsLayer {
                // Slides down with the pull, and settles just below the top while searching.
                translationY = (shown - 1f) * 64.dp.toPx()
                alpha = shown
            }
            .semantics { contentDescription = caption },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(Modifier.graphicsLayer { translationY = bob.dp.toPx() }) {
            // A little dust trail behind him while he runs.
            if (isRefreshing && !reducedMotion) {
                Canvas(Modifier.size(56.dp, 48.dp)) {
                    val px = 3.dp.toPx()
                    for (i in 0 until 3) {
                        val t = (runPhase + i / 3f) % 1f
                        drawRect(
                            cs.onSurfaceVariant.copy(alpha = (1f - t) * 0.5f),
                            Offset(size.width * 0.12f - t * 14.dp.toPx(), size.height - px * (1.5f + i)),
                            Size(px, px),
                        )
                    }
                }
            }
            RetroHeroAvatar(pose = pose, size = 40.dp, accent = cs.primary, modifier = Modifier.align(Alignment.Center))
        }
        Box(
            Modifier
                .clip(CircleShape)
                .background(cs.surfaceContainerHigh.copy(alpha = 0.94f))
                .border(1.dp, cs.outlineVariant.copy(alpha = 0.5f), CircleShape)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .alpha(if (pull > 0.25f || isRefreshing) 1f else pull * 4f),
        ) {
            Text(
                text = caption,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(Modifier.height(2.dp))
    }
}
