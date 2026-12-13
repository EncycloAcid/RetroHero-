package com.retrohero.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.retrohero.app.data.ConsoleEdition
import com.retrohero.app.data.ConsoleEditions
import com.retrohero.app.data.EditionRarity
import com.retrohero.app.data.Game
import com.retrohero.app.data.PhysicalMediaSpec
import com.retrohero.app.data.PlayStat
import com.retrohero.app.ui.components.ConsoleHardwareSpec
import com.retrohero.app.ui.components.ConsolePreview
import com.retrohero.app.ui.components.LocalToolbarInset
import com.retrohero.app.ui.components.M3Console3dInspectorDialog
import com.retrohero.app.ui.components.allConsoles
import com.retrohero.app.ui.components.consoleName

internal fun rarityColor(r: EditionRarity): Color = when (r) {
    EditionRarity.STOCK -> Color(0xFF9AA0AC)
    EditionRarity.RARE -> Color(0xFF4C8DFF)
    EditionRarity.EPIC -> Color(0xFFB065F0)
    EditionRarity.LEGENDARY -> Color(0xFFF2B53A)
}

internal fun hoursLabel(seconds: Long): String {
    val h = seconds / 3600
    val m = (seconds % 3600) / 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

/** The swatch colour of an edition: its shell, or the console's own body colour for stock. */
private fun swatchOf(e: ConsoleEdition): Color =
    e.shell?.let { Color(it.toInt()) }
        ?: ConsoleHardwareSpec.forSystem(e.console, PhysicalMediaSpec.forSystem(e.console)).bodyMid

/**
 * Every console in the library with its editions. Rarer editions unlock as you play that
 * console's games; the one you pick is the console shown when you insert a game.
 */
@Composable
internal fun M3ConsoleCollectionPage(
    games: List<Game>,
    stats: Map<String, PlayStat>,
    equipped: Map<String, String>,
    onEquip: (console: String, editionId: String?) -> Unit,
    onBack: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val inset = LocalToolbarInset.current
    val seconds = remember(games, stats) { ConsoleEditions.secondsByConsole(games, stats) }
    val consoles = remember(games, seconds) {
        games.map { ConsoleEditions.consoleOf(it.systemId) }.distinct()
            .sortedWith(compareByDescending<String> { seconds[it] ?: 0L }.thenBy { it })
    }
    val allEditions = remember { ConsoleEditions.allConsoles().flatMap { ConsoleEditions.editionsFor(it) }.filter { !it.isStock } }
    val unlockedCount = allEditions.count { ConsoleEditions.isUnlocked(it, seconds[it.console] ?: 0L) }

    LazyColumn(
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = inset + 26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().background(cs.background),
    ) {
        item(key = "cc_top") {
            SubPageHeader(
                eyebrow = "$unlockedCount OF ${allEditions.size} EDITIONS UNLOCKED",
                title = "Console collection",
                onBack = onBack,
            )
        }
        item(key = "cc_intro") {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(cs.surfaceContainerHigh)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    "Play a console's games to unlock its rare editions: the colours and limited runs that really shipped, plus a few RetroHero exclusives. Your pick is the console you see when you insert a game.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = cs.onSurfaceVariant,
                )
                LinearProgressIndicator(
                    progress = { if (allEditions.isEmpty()) 0f else unlockedCount / allEditions.size.toFloat() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditionRarity.entries.filter { it != EditionRarity.STOCK }.forEach { r ->
                        val total = allEditions.count { it.rarity == r }
                        val got = allEditions.count { it.rarity == r && ConsoleEditions.isUnlocked(it, seconds[it.console] ?: 0L) }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(8.dp).clip(CircleShape).background(rarityColor(r)))
                            Text("${r.label} $got/$total", style = MaterialTheme.typography.labelMedium, color = cs.onSurface)
                        }
                    }
                }
            }
        }
        if (consoles.isEmpty()) {
            item(key = "cc_empty") {
                Text("Add some games and your consoles will show up here.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
            }
        }
        items(consoles, key = { "cc_$it" }) { console ->
            ConsoleCard(
                console = console,
                secondsPlayed = seconds[console] ?: 0L,
                equippedId = equipped[console],
                onEquip = { onEquip(console, it) },
            )
        }
    }
}

@Composable
private fun ConsoleCard(
    console: String,
    secondsPlayed: Long,
    equippedId: String?,
    onEquip: (String?) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val editions = remember(console) { ConsoleEditions.editionsFor(console) }
    val equipped = editions.firstOrNull { it.id == equippedId } ?: editions.first()
    // Tapping a locked edition previews it without equipping, so you can see what you're playing for.
    var previewId by rememberSaveable(console) { mutableStateOf<String?>(null) }
    var show3dView by rememberSaveable(console) { mutableStateOf(false) }
    val preview = editions.firstOrNull { it.id == previewId } ?: equipped
    val previewLocked = !ConsoleEditions.isUnlocked(preview, secondsPlayed)

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(cs.surfaceContainerHigh)
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Box(
                Modifier
                    .size(150.dp, 112.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF101116))
                    .clickable { show3dView = true },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = preview,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
                    label = "consolePreview",
                ) { e ->
                    ConsolePreview(console, e, Modifier.fillMaxSize().padding(8.dp))
                }
                Row(
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.65f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = cs.primary, modifier = Modifier.size(11.dp))
                    Text("3D", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = Color.White)
                }
                if (previewLocked) {
                    Row(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(12.dp))
                        Text(" Locked", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(consoleName(console), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
                Text("${hoursLabel(secondsPlayed)} played · Tap for 3D", style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                Spacer(Modifier.height(4.dp))
                Text(preview.name, style = MaterialTheme.typography.labelLarge, color = rarityColor(preview.rarity))
                Text(preview.note, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
            }
        }
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(editions, key = { it.id }) { e ->
                val unlocked = ConsoleEditions.isUnlocked(e, secondsPlayed)
                EditionChip(
                    edition = e,
                    unlocked = unlocked,
                    equipped = e.id == equipped.id,
                    focused = e.id == preview.id,
                    secondsPlayed = secondsPlayed,
                    onClick = {
                        previewId = e.id
                        if (unlocked) onEquip(if (e.isStock) null else e.id)
                    },
                )
            }
        }
    }

    if (show3dView) {
        M3Console3dInspectorDialog(
            console = console,
            secondsPlayed = secondsPlayed,
            equippedId = equippedId,
            initialEditionId = preview.id,
            onEquip = onEquip,
            onDismiss = { show3dView = false },
        )
    }
}

@Composable
private fun EditionChip(
    edition: ConsoleEdition,
    unlocked: Boolean,
    equipped: Boolean,
    focused: Boolean,
    secondsPlayed: Long,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val rc = rarityColor(edition.rarity)
    Column(
        Modifier
            .width(132.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (focused) cs.secondaryContainer else cs.surfaceContainer)
            .border(if (equipped) 2.dp else 0.dp, if (equipped) cs.primary else Color.Transparent, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EditionSwatch(edition, unlocked, Modifier.size(28.dp))
            Text(edition.rarity.label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = rc)
        }
        Text(
            edition.name,
            style = MaterialTheme.typography.labelLarge,
            color = if (unlocked) cs.onSurface else cs.onSurfaceVariant,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        when {
            equipped -> Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Check, null, tint = cs.primary, modifier = Modifier.size(14.dp))
                Text(" Equipped", style = MaterialTheme.typography.labelSmall, color = cs.primary)
            }
            unlocked -> Text("Tap to equip", style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            else -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LinearProgressIndicator(
                    progress = { (secondsPlayed / edition.unlockSeconds.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(4.dp),
                    color = rc,
                )
                Text(
                    "${hoursLabel(secondsPlayed)} of ${hoursLabel(edition.unlockSeconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = cs.onSurfaceVariant,
                )
            }
        }
    }
}

/** A round colour sample; striped for translucent editions, with a lock while locked. */
@Composable
internal fun EditionSwatch(edition: ConsoleEdition, unlocked: Boolean, modifier: Modifier = Modifier) {
    val c = swatchOf(edition)
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2f
            drawCircle(c.copy(alpha = if (edition.translucent) 0.55f else 1f), r)
            if (edition.translucent) {
                // Circuit-board lines showing through.
                for (i in -2..2) {
                    drawLine(Color(0xFF2E8B57), Offset(center.x + i * r * 0.35f - r * 0.6f, center.y - r * 0.6f), Offset(center.x + i * r * 0.35f + r * 0.2f, center.y + r * 0.6f), 1.5f)
                }
            }
            drawCircle(Color.White.copy(alpha = 0.35f), r, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
            if (!unlocked) drawCircle(Color.Black.copy(alpha = 0.45f), r)
        }
        if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = Color.White, modifier = Modifier.size(13.dp))
    }
}

/**
 * Announces editions unlocked since last time. A single unlock gets its own card with an Equip
 * button; several at once show the rarest, with how many more there are.
 */
@Composable
internal fun NewEditionDialog(
    unlocked: List<ConsoleEdition>,
    onEquip: (ConsoleEdition) -> Unit,
    onOpenCollection: () -> Unit,
    onDismiss: () -> Unit,
) {
    if (unlocked.isEmpty()) return
    val cs = MaterialTheme.colorScheme
    val star = unlocked.maxWith(compareBy<ConsoleEdition> { it.rarity.ordinal }.thenBy { it.unlockHours })
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(32.dp))
                .background(cs.surfaceContainerHigh)
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                if (unlocked.size == 1) "NEW CONSOLE EDITION" else "${unlocked.size} NEW CONSOLE EDITIONS",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = rarityColor(star.rarity),
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            listOf(rarityColor(star.rarity).copy(alpha = 0.35f), Color(0xFF0E0F14)),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ConsolePreview(star.console, star, Modifier.fillMaxSize().padding(12.dp))
            }
            Text("${consoleName(star.console)} · ${star.name}", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = cs.onSurface)
            Text(
                star.note + if (unlocked.size > 1) " Plus ${unlocked.size - 1} more in your collection." else "",
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHighest)
                        .clickable(onClick = onOpenCollection),
                    contentAlignment = Alignment.Center,
                ) { Text("Collection", style = MaterialTheme.typography.labelLarge, color = cs.onSurface) }
                Box(
                    Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                        .clickable { onEquip(star) },
                    contentAlignment = Alignment.Center,
                ) { Text("Equip", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary) }
            }
        }
    }
}
