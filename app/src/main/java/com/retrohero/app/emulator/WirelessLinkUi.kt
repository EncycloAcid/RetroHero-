package com.retrohero.app.emulator

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CellTower
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Rings that spread out from a tower icon, like the DS's "searching for players" screen. */
@Composable
fun WirelessRadar(active: Boolean, icon: ImageVector, modifier: Modifier = Modifier) {
    val cs = MaterialTheme.colorScheme
    val t = rememberInfiniteTransition(label = "radar")
    val p by t.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing), RepeatMode.Restart), label = "p")
    Box(modifier.size(112.dp), contentAlignment = Alignment.Center) {
        if (active) {
            Canvas(Modifier.size(112.dp)) {
                val c = Offset(size.width / 2, size.height / 2)
                for (i in 0 until 3) {
                    val f = (p + i / 3f) % 1f
                    drawCircle(
                        color = cs.primary.copy(alpha = (1f - f) * 0.55f),
                        radius = size.minDimension / 2 * (0.3f + 0.7f * f),
                        center = c,
                        style = Stroke(width = 3.dp.toPx()),
                    )
                }
            }
        }
        Box(
            Modifier.size(52.dp).clip(CircleShape).background(cs.primaryContainer),
            contentAlignment = Alignment.Center,
        ) { Icon(icon, null, tint = cs.onPrimaryContainer, modifier = Modifier.size(26.dp)) }
    }
}

/**
 * The in-game Wireless page. [needsCore] is the emulator this game must run on to link (or null
 * when it already does); [onSwitchCore] restarts the game on it.
 */
@Composable
fun WirelessPanel(
    family: LinkFamily,
    state: LinkState,
    rooms: List<LinkRoom>,
    needsCore: Boolean,
    onSwitchCore: () -> Unit,
    onHost: () -> Unit,
    onSearch: () -> Unit,
    onJoin: (LinkRoom) -> Unit,
    onJoinCode: (String) -> Unit,
    onLeave: () -> Unit,
    onBackToGame: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        if (needsCore) {
            InfoCard(
                icon = Icons.Rounded.SwapHoriz,
                title = "Wireless runs on ${family.coreName}",
                body = "${family.label} linking uses the ${family.coreName} emulator. This game restarts on it " +
                    "from your last in-game save, so save in the game first.",
            )
            Button(onClick = onSwitchCore, modifier = Modifier.fillMaxWidth()) { Text("Restart on ${family.coreName}") }
            return@Column
        }
        when (state) {
            LinkState.Idle, is LinkState.Failed -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    WirelessRadar(active = false, icon = Icons.Rounded.CellTower)
                    Text(
                        "Link with a friend nearby for trades and battles. Both phones need RetroHero and the " +
                            "same Wi-Fi, or one phone on the other's hotspot.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                }
                if (state is LinkState.Failed) {
                    Surface(color = cs.errorContainer, contentColor = cs.onErrorContainer, shape = RoundedCornerShape(16.dp)) {
                        Text(state.message, Modifier.padding(14.dp).fillMaxWidth(), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                BigChoice(Icons.Rounded.CellTower, "Open a room", "Your friend joins you", onHost)
                BigChoice(Icons.Rounded.Search, "Join a friend", "Find rooms nearby", onSearch)
            }
            is LinkState.Hosting -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    WirelessRadar(active = true, icon = Icons.Rounded.CellTower)
                    Text("Waiting for a friend…", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "On the other phone: Wireless → Join a friend. You can keep playing while you wait.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    state.address?.let {
                        Spacer(Modifier.height(10.dp))
                        Text("Room code if it doesn't show up", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                        Text(it, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onLeave, modifier = Modifier.weight(1f)) { Text("Close room") }
                    Button(onClick = onBackToGame, modifier = Modifier.weight(1f)) { Text("Keep playing") }
                }
            }
            LinkState.Searching -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    WirelessRadar(active = true, icon = Icons.Rounded.Search)
                    Text(
                        if (rooms.isEmpty()) "Looking for rooms nearby…" else "Rooms nearby",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                rooms.forEach { room ->
                    val match = room.family == family.id
                    RoomCard(room, match) { if (match) onJoin(room) }
                }
                var code by remember { mutableStateOf("") }
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.take(24) },
                    label = { Text("Or type your friend's room code") },
                    placeholder = { Text("192.168.1.23:41234") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onLeave, modifier = Modifier.weight(1f)) { Text("Cancel") }
                    Button(
                        onClick = { onJoinCode(code) },
                        enabled = LinkProtocol.parseAddress(code) != null,
                        modifier = Modifier.weight(1f),
                    ) { Text("Join code") }
                }
            }
            is LinkState.Connecting -> {
                Column(Modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(12.dp))
                    Text("Linking with ${state.player}…", style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(onClick = onLeave, modifier = Modifier.fillMaxWidth()) { Text("Cancel") }
            }
            is LinkState.Linked -> {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = cs.primary, modifier = Modifier.size(56.dp))
                    Spacer(Modifier.height(6.dp))
                    Text("Linked with ${state.player}", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    if (state.game.isNotBlank()) {
                        Text(state.game, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, textAlign = TextAlign.Center)
                    }
                }
                InfoCard(
                    icon = Icons.Rounded.SportsEsports,
                    title = "Now go to the game's link room",
                    body = "In Pokémon, that's the Cable Club or the Union Room upstairs in a Pokémon Center. " +
                        "Fast-forward, rewind and loading save states are off while linked so both games stay in step.",
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onLeave, modifier = Modifier.weight(1f)) { Text("Disconnect", maxLines = 1) }
                    Button(onClick = onBackToGame, modifier = Modifier.weight(1f)) { Text("Back to game") }
                }
            }
        }
    }
}

@Composable
private fun BigChoice(icon: ImageVector, title: String, subtitle: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = cs.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).background(cs.secondaryContainer), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = cs.onSecondaryContainer)
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun RoomCard(room: LinkRoom, compatible: Boolean, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        enabled = compatible,
        shape = RoundedCornerShape(20.dp),
        color = if (compatible) cs.primaryContainer else cs.surfaceContainer,
        contentColor = if (compatible) cs.onPrimaryContainer else cs.onSurfaceVariant,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.CellTower, null)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(room.player, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    if (compatible) room.game.ifBlank { "Room open" }
                    else "${LinkFamily.byId(room.family)?.label ?: "Other"} room · ${room.game}",
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (compatible) Text("Join", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun InfoCard(icon: ImageVector, title: String, body: String) {
    val cs = MaterialTheme.colorScheme
    Surface(shape = RoundedCornerShape(20.dp), color = cs.surfaceContainerHigh, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp)) {
            Icon(icon, null, tint = cs.primary)
            Spacer(Modifier.width(12.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Spacer(Modifier.height(2.dp))
                Text(body, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
    }
}

/** Small pill over the game while a room is open or the link is up. */
@Composable
fun WirelessHudPill(state: LinkState, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val (label, color) = when (state) {
        is LinkState.Hosting -> "Room open · waiting for a friend" to Color(0xFF90CAF9)
        is LinkState.Connecting -> "Linking with ${state.player}…" to Color(0xFFFFD54F)
        is LinkState.Linked -> "Linked · ${state.player}" to Color(0xFF8CFFAF)
        else -> return
    }
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(Color(0xD912151E))
            .border(1.dp, Color(0x4DFFFFFF), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(if (state is LinkState.Linked) Icons.Rounded.Link else Icons.Rounded.CellTower, null, tint = color, modifier = Modifier.size(13.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
    }
}
