package com.retrohero.app.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import com.retrohero.app.ui.components.RetroHeroPullIndicator
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.RoundedPolygon
import com.retrohero.app.data.Game
import com.retrohero.app.data.GameDossier
import com.retrohero.app.data.GameSystem
import com.retrohero.app.data.PlayStat
import com.retrohero.app.data.PlayTime
import com.retrohero.app.data.Systems
import com.retrohero.app.ui.components.LocalToolbarInset
import com.retrohero.app.ui.components.M3ConnectedButtonGroup
import com.retrohero.app.ui.components.M3ConsoleImage
import com.retrohero.app.ui.components.M3ExpressiveSpring
import com.retrohero.app.ui.components.M3GameCover
import com.retrohero.app.ui.components.M3PhysicalCaseShowcase
import com.retrohero.app.ui.components.M3ShapeBadge
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.HorizontalDivider
import com.retrohero.app.ui.components.M3BookshelfSection
import com.retrohero.app.ui.components.m3SegmentedShape
import com.retrohero.app.ui.components.m3StaggeredEntrance
import com.retrohero.app.ui.theme.polygon
import com.retrohero.app.ui.theme.tag

private val M3LibraryFilters = listOf("All", "Playing", "Favorites", "Cleared")
private val M3LibrarySorts = listOf("A–Z", "Most played", "Console")

@Composable
internal fun M3LibraryPage(
    games: List<Game>,
    favoriteIds: Set<String>,
    stats: Map<String, PlayStat>,
    shelfStatuses: Map<String, String>,
    selectedSystem: String?,
    onSelectSystem: (String?) -> Unit,
    onOpenDetail: (Game) -> Unit,
    onQuickPlay: (Game) -> Unit,
    dossierFor: (Game) -> com.retrohero.app.data.GameDossier? = { null },
    loadDossier: (suspend (Game) -> com.retrohero.app.data.GameDossier)? = null,
    scanning: Boolean = false,
    scanProgress: String = "",
    scanFound: () -> Int = { 0 },
    onRescan: () -> Unit = {},
    /** Power the selected console on with no game, to its own menu. */
    onPowerOn: (GameSystem) -> Unit = {},
) {
    val cs = MaterialTheme.colorScheme
    val inset = LocalToolbarInset.current
    val view = LocalView.current
    var query by rememberSaveable { mutableStateOf("") }
    var filterIdx by rememberSaveable { mutableIntStateOf(0) }
    var sortIdx by rememberSaveable { mutableIntStateOf(0) }
    var viewMode by rememberSaveable { mutableIntStateOf(0) } // 0 = Shelves, 1 = List, 2 = 3D Spines
    var use3dCases by rememberSaveable { mutableStateOf(true) }

    val counts = remember(games) { games.groupingBy { it.systemId }.eachCount() }
    val systems = remember(counts) {
        Systems.all.filter { (counts[it.id] ?: 0) > 0 }.sortedByDescending { counts[it.id] ?: 0 }
    }
    val activeSystemObj = remember(selectedSystem) { selectedSystem?.let { Systems.get(it) } }

    val filtered = remember(games, query, selectedSystem, filterIdx, sortIdx, favoriteIds, shelfStatuses, stats) {
        val base = games.filter { g ->
            val matchSys = selectedSystem == null || g.systemId == selectedSystem
            val matchFilter = when (filterIdx) {
                1 -> shelfStatuses[g.id] == "playing"
                2 -> g.id in favoriteIds
                3 -> shelfStatuses[g.id] == "completed"
                else -> true
            }
            val matchQuery = query.isBlank() ||
                g.title.contains(query, ignoreCase = true) ||
                (g.system?.name?.contains(query, ignoreCase = true) == true) ||
                (g.system?.shortName?.contains(query, ignoreCase = true) == true)
            matchSys && matchFilter && matchQuery
        }
        when (sortIdx) {
            1 -> base.sortedByDescending { stats[it.id]?.seconds ?: 0L }
            2 -> base.sortedWith(compareBy({ it.system?.shortName ?: it.systemId }, { it.title.lowercase() }))
            else -> base.sortedBy { it.title.lowercase() }
        }
    }

    // Pull down to search the ROM folders again; the RetroHero mascot runs while it searches.
    // A quick scan still shows him for a moment so the pull never just flickers.
    val pullState = rememberPullToRefreshState()
    var holdRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(holdRefresh) {
        if (holdRefresh) {
            kotlinx.coroutines.delay(1200)
            holdRefresh = false
        }
    }
    val refreshing = scanning || holdRefresh
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            view.performHapticFeedback(android.view.HapticFeedbackConstants.CONFIRM)
            holdRefresh = true
            onRescan()
        },
        state = pullState,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            RetroHeroPullIndicator(
                state = pullState,
                isRefreshing = refreshing,
                folder = scanProgress,
                found = scanFound,
            )
        },
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = inset + 26.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            // 1. Clean Shelves Display Header + 3D/2D Box Toggle + Sort Pill
            item(key = "m3_lib_header", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier.fillMaxWidth().m3StaggeredEntrance(0, slideDp = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(
                            Modifier
                                .clip(CircleShape)
                                .background(cs.tertiaryContainer)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${systems.size} ${if (systems.size == 1) "console" else "consoles"} · ${filtered.size} shown",
                                style = MaterialTheme.typography.labelSmall,
                                color = cs.onTertiaryContainer,
                            )
                        }
                        Text(
                            text = "Shelves",
                            style = MaterialTheme.typography.displayMedium,
                            color = cs.onBackground,
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (viewMode == 0) {
                            Row(
                                Modifier
                                    .height(38.dp)
                                    .clip(CircleShape)
                                    .background(if (use3dCases) cs.primaryContainer else cs.surfaceContainerHighest)
                                    .semantics { contentDescription = if (use3dCases) "3D retail box art" else "Flat box art" }
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        use3dCases = !use3dCases
                                    }
                                    .padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    Icons.Rounded.ViewInAr,
                                    contentDescription = null,
                                    tint = if (use3dCases) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (use3dCases) "3D" else "2D",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (use3dCases) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }

                        Row(
                            Modifier
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(cs.secondaryContainer)
                                .semantics { contentDescription = "Sort games: ${M3LibrarySorts[sortIdx]}" }
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    sortIdx = (sortIdx + 1) % M3LibrarySorts.size
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(Icons.Rounded.SwapVert, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(17.dp))
                            Text(
                                text = M3LibrarySorts[sortIdx],
                                style = MaterialTheme.typography.labelMedium,
                                color = cs.onSecondaryContainer,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // 2. Official M3 Pill SearchBar (54dp surfaceContainerHighest + animated layout switcher)
            item(key = "m3_lib_search", span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(CircleShape)
                        .background(cs.surfaceContainerHighest)
                        .padding(start = 18.dp, end = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(Icons.Rounded.Search, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(22.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search ${games.size} titles…",
                                style = MaterialTheme.typography.bodyLarge,
                                color = cs.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(color = cs.onSurface),
                            cursorBrush = SolidColor(cs.primary),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(cs.surfaceContainer)
                                .clickable { query = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (viewMode == 2) cs.primaryContainer else cs.surfaceContainer)
                                .semantics { contentDescription = if (viewMode == 2) "Exit 3D shelf view" else "Switch to 3D shelf view" }
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    viewMode = if (viewMode == 2) 0 else 2
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ViewColumn,
                                contentDescription = null,
                                tint = if (viewMode == 2) cs.onPrimaryContainer else cs.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (viewMode != 2) cs.secondaryContainer else cs.surfaceContainer)
                                .semantics { contentDescription = if (viewMode == 1) "Switch to grid view" else "Switch to list view" }
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    viewMode = if (viewMode == 1) 0 else 1
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            AnimatedContent(
                                targetState = viewMode == 1,
                                transitionSpec = {
                                    (scaleIn(spring(dampingRatio = 0.56f, stiffness = 460f), 0.55f) + fadeIn(tween(140))) togetherWith
                                        (scaleOut(tween(110), 0.55f) + fadeOut(tween(100)))
                                },
                                label = "libViewModeIcon",
                            ) { isList ->
                                Icon(
                                    imageVector = if (isList) Icons.Rounded.GridView else Icons.Rounded.ViewAgenda,
                                    contentDescription = null,
                                    tint = if (viewMode != 2) cs.onSecondaryContainer else cs.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }

            // 3. Organic Console Shape Filter Strip
            if (systems.isNotEmpty()) {
                item(key = "m3_lib_consoles", span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().m3StaggeredEntrance(1, slideDp = 14.dp),
                    ) {
                        item(key = "m3_sys_all") {
                            M3ConsoleChip(
                                label = "All",
                                badgeText = "${games.size}",
                                polygon = MaterialShapes.Cookie6Sided,
                                selected = selectedSystem == null,
                                onClick = { onSelectSystem(null) },
                            )
                        }
                        items(systems, key = { "m3_sys_${it.id}" }) { sys ->
                            M3ConsoleChip(
                                label = sys.shortName,
                                badgeText = sys.tag,
                                polygon = sys.polygon,
                                selected = selectedSystem == sys.id,
                                system = sys,
                                onClick = { onSelectSystem(if (selectedSystem == sys.id) null else sys.id) },
                            )
                        }
                    }
                }
            }

            // 4. Dynamic Console Spotlight Banner when filtering a specific hardware platform!
            item(key = "m3_lib_sys_banner", span = { GridItemSpan(maxLineSpan) }) {
                AnimatedVisibility(
                    visible = activeSystemObj != null,
                    enter = expandVertically(spring(dampingRatio = 0.72f, stiffness = 360f)) + fadeIn(tween(200)),
                    exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
                ) {
                    val sys = activeSystemObj ?: return@AnimatedVisibility
                    M3ConsoleSpotlightBanner(
                        system = sys,
                        count = filtered.size,
                        onShuffle = { filtered.randomOrNull()?.let(onQuickPlay) },
                        onClear = { onSelectSystem(null) },
                        onPowerOn = if (com.retrohero.app.data.SystemMenu.planFor(sys.id) != null) {
                            { onPowerOn(sys) }
                        } else null,
                    )
                }
            }

            // 5. M3 Expressive Connected Button Group
            item(key = "m3_lib_filters", span = { GridItemSpan(maxLineSpan) }) {
                M3ConnectedButtonGroup(
                    options = M3LibraryFilters,
                    selectedIndex = filterIdx,
                    onSelect = { filterIdx = it },
                    height = 42.dp,
                    modifier = Modifier.m3StaggeredEntrance(2, slideDp = 14.dp),
                )
            }

            // 6. Feature-First Asymmetric Magazine Grid or Android 16 Segmented List
            if (filtered.isEmpty()) {
                item(key = "m3_lib_empty", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(28.dp))
                            .background(cs.surfaceContainerHigh)
                            .padding(vertical = 36.dp, horizontal = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        M3ShapeBadge(
                            polygon = MaterialShapes.Clover4Leaf,
                            containerColor = cs.secondaryContainer,
                            size = 56.dp,
                        ) {
                            Icon(Icons.Rounded.Apps, null, tint = cs.onSecondaryContainer, modifier = Modifier.size(26.dp))
                        }
                        Text("No matching games", style = MaterialTheme.typography.titleMedium, color = cs.onSurface)
                        Text("Try clearing your search or tap + to add more ROMs.", style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                }
            } else if (viewMode == 2) {
                item(key = "m3_lib_bookshelf", span = { GridItemSpan(maxLineSpan) }) {
                    M3BookshelfSection(
                        games = filtered,
                        stats = stats,
                        onOpenDetail = onOpenDetail,
                        onQuickPlay = onQuickPlay,
                        dossierFor = dossierFor,
                        loadDossier = loadDossier,
                    )
                }
            } else if (viewMode == 1) {
                item(key = "m3_lib_segmented", span = { GridItemSpan(maxLineSpan) }) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        filtered.forEachIndexed { idx, game ->
                            M3SegmentedGameRow(
                                game = game,
                                stat = stats[game.id],
                                index = idx,
                                count = filtered.size,
                                onOpen = { onOpenDetail(game) },
                                onPlay = { onQuickPlay(game) },
                            )
                        }
                    }
                }
            } else {
                // Clean "Shelves" gallery layout: horizontal status rows (Currently Playing, Completed, Favorites, Backlog)
                // displaying tight 4-up rows of pure 3D retail box art (or 2D flat box art via 1-tap header toggle).
                val shelfRows = buildList<Pair<String, List<Game>>> {
                    if (filterIdx != 0) {
                        val label = when (filterIdx) {
                            1 -> "Currently Playing"
                            2 -> "Favorites"
                            3 -> "Completed"
                            else -> "Library"
                        }
                        add(label to filtered)
                    } else {
                        val playingExplicit = filtered.filter { shelfStatuses[it.id] == "playing" }
                        val playing = playingExplicit.ifEmpty {
                            filtered.filter { (stats[it.id]?.seconds ?: 0L) > 0L && shelfStatuses[it.id] != "completed" }
                                .sortedByDescending { stats[it.id]?.lastPlayed ?: 0L }
                                .take(8)
                        }
                        val playingIds = playing.map { it.id }.toSet()
                        val completed = filtered.filter { shelfStatuses[it.id] == "completed" }
                        val completedIds = completed.map { it.id }.toSet()
                        val favs = filtered.filter { it.id in favoriteIds && it.id !in playingIds && it.id !in completedIds }
                        val favIds = favs.map { it.id }.toSet()
                        val backlog = filtered.filter { it.id !in playingIds && it.id !in completedIds && it.id !in favIds }

                        if (playing.isNotEmpty()) add("Currently Playing" to playing)
                        if (completed.isNotEmpty()) add("Completed" to completed)
                        if (favs.isNotEmpty()) add("Favorites" to favs)
                        if (backlog.isNotEmpty()) add("Backlog" to backlog)
                        if (isEmpty() && filtered.isNotEmpty()) add("Library" to filtered)
                    }
                }

                item(key = "m3_shelves_showcase", span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                    ) {
                        shelfRows.forEachIndexed { rowIdx, (sectionTitle, rowGames) ->
                            M3CuratedShelfRow(
                                title = sectionTitle,
                                games = rowGames,
                                use3dCases = use3dCases,
                                dossierFor = dossierFor,
                                loadDossier = loadDossier,
                                onOpen = onOpenDetail,
                                onPlay = onQuickPlay,
                            )
                            if (rowIdx < shelfRows.lastIndex) {
                                HorizontalDivider(
                                    thickness = 0.75.dp,
                                    color = cs.outlineVariant.copy(alpha = 0.28f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun M3CuratedShelfRow(
    title: String,
    games: List<Game>,
    use3dCases: Boolean,
    dossierFor: (Game) -> GameDossier?,
    loadDossier: (suspend (Game) -> GameDossier)?,
    onOpen: (Game) -> Unit,
    onPlay: (Game) -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                ),
                color = cs.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${games.size} ${if (games.size == 1) "game" else "games"}",
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant,
                maxLines = 1,
            )
        }

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(games, key = { "${title}_${it.id}" }) { game ->
                M3ShelfCoverTile(
                    game = game,
                    use3dCase = use3dCases,
                    dossierFor = dossierFor,
                    loadDossier = loadDossier,
                    onOpen = { onOpen(game) },
                    onPlay = { onPlay(game) },
                )
            }
        }
    }
}

@Composable
private fun M3ShelfCoverTile(
    game: Game,
    use3dCase: Boolean,
    dossierFor: (Game) -> GameDossier?,
    loadDossier: (suspend (Game) -> GameDossier)?,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, M3ExpressiveSpring, label = "shelfTileScale")

    Box(
        modifier = Modifier
            .width(86.dp)
            .height(126.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(10.dp))
            .semantics { contentDescription = game.title }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onOpen()
                },
                onLongClick = {
                    view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                    onPlay()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (use3dCase) {
            M3PhysicalCaseShowcase(
                game = game,
                dossierFor = dossierFor,
                loadDossier = loadDossier,
                yawDeg = 22f,
                pitchDeg = -5f,
                stagePaddingDp = 2.dp,
                transparentStage = true,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            M3GameCover(
                game = game,
                showTitle = false,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun M3ConsoleSpotlightBanner(
    system: GameSystem,
    count: Int,
    onShuffle: () -> Unit,
    onClear: () -> Unit,
    onPowerOn: (() -> Unit)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(28.dp)
    val polyShape = system.polygon.toShape()

    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.primaryContainer)
            .padding(16.dp),
    ) {
        // Oversized sculptural console watermark peeking from right side
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 24.dp)
                .size(104.dp)
                .clip(polyShape)
                .background(cs.onPrimaryContainer.copy(alpha = 0.10f)),
        )

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            M3ShapeBadge(polygon = system.polygon, containerColor = cs.primary, size = 56.dp) {
                M3ConsoleImage(
                    system = system,
                    tint = cs.onPrimary,
                    modifier = Modifier.size(38.dp),
                )
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = system.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                    color = cs.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$count ${if (count == 1) "game" else "games"} in library",
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onPrimaryContainer.copy(alpha = 0.78f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (onPowerOn != null) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                            .clickable(onClick = onPowerOn),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.PowerSettingsNew,
                            contentDescription = "Power on ${system.shortName} to its menu",
                            tint = cs.onPrimary,
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
                if (count > 0) {
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(cs.primary)
                            .clickable(onClick = onShuffle),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = "Shuffle ${system.shortName}", tint = cs.onPrimary, modifier = Modifier.size(19.dp))
                    }
                }
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(cs.onPrimaryContainer.copy(alpha = 0.14f))
                        .clickable(onClick = onClear),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Clear console filter", tint = cs.onPrimaryContainer, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
private fun M3LeadEditorialRowCard(
    game: Game,
    stat: PlayStat?,
    isFavorite: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    dossierFor: (Game) -> GameDossier? = { null },
    loadDossier: (suspend (Game) -> GameDossier)? = null,
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, M3ExpressiveSpring, label = "leadScale")
    val cardShape = RoundedCornerShape(30.dp)
    val artShape = RoundedCornerShape(topStart = 22.dp, topEnd = 42.dp, bottomStart = 22.dp, bottomEnd = 22.dp)

    Row(
        Modifier
            .fillMaxWidth()
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(cardShape)
            .background(cs.surfaceContainerHigh)
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onOpen()
            }
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(114.dp)
                .aspectRatio(0.92f)
                .clip(artShape),
        ) {
            M3PhysicalCaseShowcase(
                game = game,
                dossierFor = dossierFor,
                loadDossier = loadDossier,
                yawDeg = 24f,
                pitchDeg = -6f,
                stagePaddingDp = 6.dp,
                modifier = Modifier.fillMaxSize(),
            )
            if (isFavorite) {
                M3ShapeBadge(
                    polygon = MaterialShapes.Heart,
                    containerColor = cs.tertiaryContainer,
                    size = 28.dp,
                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                ) {
                    Icon(Icons.Rounded.Favorite, null, tint = cs.onTertiaryContainer, modifier = Modifier.size(13.dp))
                }
            }
        }

        Column(
            Modifier.weight(1f).padding(end = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(cs.secondaryContainer)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = (game.system?.shortName ?: game.systemId).uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = cs.onSecondaryContainer,
                    )
                }
                if (stat != null && stat.seconds > 0) {
                    Text(
                        text = PlayTime.format(stat.seconds),
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = game.title,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Black),
                color = cs.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                Modifier
                    .height(38.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
                    .clickable(onClick = onPlay)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = cs.onPrimary, modifier = Modifier.size(18.dp))
                Text("Play", style = MaterialTheme.typography.labelLarge, color = cs.onPrimary)
            }
        }
    }
}

@Composable
private fun M3ConsoleChip(
    label: String,
    badgeText: String,
    polygon: RoundedPolygon,
    selected: Boolean,
    system: GameSystem? = null,
    onClick: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, M3ExpressiveSpring, label = "chipScale")
    val badgeRot by animateFloatAsState(
        if (selected) 16f else 0f,
        spring(dampingRatio = 0.48f, stiffness = 420f),
        label = "chipRot",
    )
    val chipBg by animateColorAsState(if (selected) cs.primaryContainer else cs.surfaceContainerHigh, tween(200), label = "chipBg")
    val badgeBg by animateColorAsState(if (selected) cs.primary else cs.secondaryContainer, tween(200), label = "chipBadgeBg")
    val badgeFg by animateColorAsState(if (selected) cs.onPrimary else cs.onSecondaryContainer, tween(180), label = "chipBadgeFg")
    val textFg by animateColorAsState(if (selected) cs.onPrimaryContainer else cs.onSurfaceVariant, tween(180), label = "chipTextFg")

    Row(
        Modifier
            .height(44.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(chipBg)
            .clickable(interactionSource = interaction, indication = null) {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onClick()
            }
            .padding(start = 6.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        M3ShapeBadge(
            polygon = polygon,
            containerColor = badgeBg,
            size = 34.dp,
            modifier = Modifier.graphicsLayer { rotationZ = badgeRot },
        ) {
            if (system != null) {
                M3ConsoleImage(
                    system = system,
                    tint = badgeFg,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = -badgeRot },
                )
            } else {
                Text(
                    text = badgeText.take(4),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.Black,
                        fontSize = if (badgeText.length >= 4) 7.sp else 8.5.sp,
                    ),
                    color = badgeFg,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.graphicsLayer { rotationZ = -badgeRot },
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
            color = textFg,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun M3SegmentedGameRow(
    game: Game,
    stat: PlayStat?,
    index: Int,
    count: Int,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
) {
    val cs = MaterialTheme.colorScheme
    val shape = m3SegmentedShape(index, count)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cs.surfaceContainerHigh)
            .clickable(onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        M3GameCover(
            game = game,
            showTitle = false,
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp)),
        )
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = game.title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val sub = buildString {
                append(game.system?.shortName ?: game.systemId.uppercase())
                if (stat != null && stat.seconds > 0) {
                    append(" · ")
                    append(PlayTime.format(stat.seconds))
                }
            }
            Text(text = sub, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(cs.primaryContainer)
                .clickable(onClick = onPlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${game.title}", tint = cs.onPrimaryContainer, modifier = Modifier.size(22.dp))
        }
    }
}
