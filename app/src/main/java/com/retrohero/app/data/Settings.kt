package com.retrohero.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

/**
 * User preferences. Note: the emulator runs in its own process, which reads these once at
 * start-up; only the main process writes them.
 */
class Settings(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    private val _romFolders = MutableStateFlow(prefs.getStringSet(KEY_FOLDERS, emptySet())!!.toSet())
    val romFolders: StateFlow<Set<String>> = _romFolders

    private val _recents = MutableStateFlow(loadRecents())
    val recents: StateFlow<List<String>> = _recents

    fun addRomFolder(uri: String) {
        val updated = _romFolders.value + uri
        prefs.edit { putStringSet(KEY_FOLDERS, updated) }
        _romFolders.value = updated
    }

    fun removeRomFolder(uri: String) {
        val updated = _romFolders.value - uri
        prefs.edit { putStringSet(KEY_FOLDERS, updated) }
        _romFolders.value = updated
    }

    private val _dynamicColor = MutableStateFlow(prefs.getBoolean("dynamic_color", true))
    /** Use Material You wallpaper colours (Android 12+). */
    val dynamicColor: StateFlow<Boolean> = _dynamicColor

    fun setDynamicColor(enabled: Boolean) {
        prefs.edit { putBoolean("dynamic_color", enabled) }
        _dynamicColor.value = enabled
    }

    fun coreFor(system: GameSystem): CoreInfo? {
        if (system.cores.isEmpty()) return null
        val id = prefs.getString("core_${system.id}", null)
        return system.cores.firstOrNull { it.id == id } ?: system.cores.first()
    }

    fun setCoreFor(system: GameSystem, core: CoreInfo) = prefs.edit {
        putString("core_${system.id}", core.id)
        remove("ext_emu_${system.id}")
    }

    /** Optional user-selected external standalone emulator id for [system] (e.g. "nethersx2"). */
    fun externalEmulatorFor(system: GameSystem): String? =
        prefs.getString("ext_emu_${system.id}", null)?.takeIf { it.isNotBlank() }

    fun setExternalEmulatorFor(system: GameSystem, emulatorId: String?) = prefs.edit {
        if (emulatorId.isNullOrBlank()) remove("ext_emu_${system.id}")
        else putString("ext_emu_${system.id}", emulatorId)
    }

    /** Folder (a document tree URI) that is searched for BIOS files on every launch. */
    private val _biosFolder = MutableStateFlow(prefs.getString("bios_folder", null))
    val biosFolder: StateFlow<String?> = _biosFolder
    fun setBiosFolder(uri: String?) {
        prefs.edit { if (uri == null) remove("bios_folder") else putString("bios_folder", uri) }
        _biosFolder.value = uri
    }

    /** First-run onboarding has been finished or skipped. */
    var onboardingDone: Boolean
        get() = prefs.getBoolean("onboarding_done", false)
        set(v) = prefs.edit { putBoolean("onboarding_done", v) }

    var overlayOpacity: Float
        get() = prefs.getFloat("overlay_opacity", 0.7f)
        set(v) = prefs.edit { putFloat("overlay_opacity", v) }

    var sharpPixels: Boolean
        get() = prefs.getBoolean("sharp_pixels", true)
        set(v) = prefs.edit { putBoolean("sharp_pixels", v) }

    var haptics: Boolean
        get() = prefs.getBoolean("haptics", true)
        set(v) = prefs.edit { putBoolean("haptics", v) }

    /** Real-time rumble generated from game audio bass transients. */
    var audioHaptics: Boolean
        get() = prefs.getBoolean("audio_haptics", false)
        set(v) = prefs.edit { putBoolean("audio_haptics", v) }

    /** Strength multiplier (0.2..1.0) for audio-driven haptics. */
    var audioHapticsStrength: Float
        get() = prefs.getFloat("audio_haptics_strength", 0.7f)
        set(v) = prefs.edit { putFloat("audio_haptics_strength", v) }

    var autoSave: Boolean
        get() = prefs.getBoolean("auto_save", true)
        set(v) = prefs.edit { putBoolean("auto_save", v) }

    /** Play each console's own start-up sequence from the user's BIOS instead of skipping it. */
    var realBootScreen: Boolean
        get() = prefs.getBoolean("real_boot_screen", false)
        set(v) = prefs.edit { putBoolean("real_boot_screen", v) }

    var fastForwardSpeed: Float
        get() = prefs.getFloat("ff_speed", 3f)
        set(v) = prefs.edit { putFloat("ff_speed", v) }

    /** Zero-latency Run-Ahead frames (0 = off, 1 or 2 frames on supported 2D/retro cores). */
    var runAheadFrames: Int
        get() = prefs.getInt("run_ahead_frames", 0).coerceIn(0, 2)
        set(v) = prefs.edit { putInt("run_ahead_frames", v.coerceIn(0, 2)) }

    // ---- Console editions ----
    private val _equippedEditions = MutableStateFlow(loadEquippedEditions())
    /** The edition picked for each console (console id -> edition id). Missing means stock. */
    val equippedEditions: StateFlow<Map<String, String>> = _equippedEditions

    private fun loadEquippedEditions(): Map<String, String> =
        prefs.all.filterKeys { it.startsWith("edition_") }
            .mapNotNull { (k, v) -> (v as? String)?.let { k.removePrefix("edition_") to it } }
            .toMap()

    fun equipEdition(console: String, editionId: String?) {
        prefs.edit {
            if (editionId == null) remove("edition_$console") else putString("edition_$console", editionId)
        }
        _equippedEditions.value = loadEquippedEditions()
    }

    /** Editions the player has already been told about, so each unlock is announced once. */
    var seenEditions: Set<String>
        get() = prefs.getStringSet("editions_seen", emptySet())!!.toSet()
        set(v) = prefs.edit { putStringSet("editions_seen", v) }

    /** Show live FPS, frame time (ms), and Run-Ahead status pill while playing. */
    var showPerfHud: Boolean
        get() = prefs.getBoolean("show_perf_hud", false)
        set(v) = prefs.edit { putBoolean("show_perf_hud", v) }

    /** Accent colour id from [Looks.accents], or "look:<id>" for an imported look. */
    var accent: String
        get() = prefs.getString("accent", "ember")!!
        set(v) = prefs.edit { putString("accent", v) }

    var darkMode: Boolean
        get() = prefs.getBoolean("dark_mode", true)
        set(v) = prefs.edit { putBoolean("dark_mode", v) }

    /** Touch-pad skin id from [Looks.skins], or "look:<id>" for an imported look. */
    var padSkin: String
        get() = prefs.getString("pad_skin", "console")!!
        set(v) = prefs.edit { putString("pad_skin", v) }

    /** Selected Delta skin identifier for [systemId], or null to use the built-in touch pad. */
    fun deltaSkinFor(systemId: String): String? =
        prefs.getString("delta_skin_$systemId", null)?.takeIf { it.isNotBlank() }

    fun setDeltaSkinFor(systemId: String, identifier: String?) = prefs.edit {
        if (identifier.isNullOrBlank()) remove("delta_skin_$systemId")
        else putString("delta_skin_$systemId", identifier)
    }

    /** Internet link relay address; the build's default until the player changes it ("" = none). */
    var linkRelay: String
        get() = prefs.getString("link_relay", null) ?: com.retrohero.app.BuildConfig.LINK_RELAY
        set(v) = prefs.edit { putString("link_relay", v) }

    /** Source language code (e.g. "ja", "es", "fr") for in-game on-device translation. */
    var translateSourceLang: String
        get() = prefs.getString("translate_source_lang", "ja") ?: "ja"
        set(v) = prefs.edit { putString("translate_source_lang", v) }

    /** Save a checkpoint automatically when a new level or boss fight starts (needs game events). */
    var smartCheckpoints: Boolean
        get() = prefs.getBoolean("smart_checkpoints", true)
        set(v) = prefs.edit { putBoolean("smart_checkpoints", v) }

    private val _reducedMotion = MutableStateFlow(prefs.getBoolean("reduced_motion", false))
    /** Fewer and calmer animations: no tilt, no spinning, instant transitions where possible. */
    val reducedMotion: StateFlow<Boolean> = _reducedMotion
    fun setReducedMotion(on: Boolean) {
        prefs.edit { putBoolean("reduced_motion", on) }
        _reducedMotion.value = on
    }

    private val _tiltEffects = MutableStateFlow(prefs.getBoolean("tilt_effects", true))
    /** Game boxes on the Shelf move when you tilt your phone. */
    val tiltEffects: StateFlow<Boolean> = _tiltEffects
    fun setTiltEffects(on: Boolean) {
        prefs.edit { putBoolean("tilt_effects", on) }
        _tiltEffects.value = on
    }

    private val _showCasesEverywhere = MutableStateFlow(prefs.getBoolean("show_cases_everywhere", false))
    /** Show 3D retail cases on Home hero & cards; when off, 3D cases appear only in Game Info and on the Shelf. */
    val showCasesEverywhere: StateFlow<Boolean> = _showCasesEverywhere
    fun setShowCasesEverywhere(on: Boolean) {
        prefs.edit { putBoolean("show_cases_everywhere", on) }
        _showCasesEverywhere.value = on
    }

    /** The tab you were on, so the app reopens there. */
    var lastTab: String?
        get() = prefs.getString("last_tab", null)
        set(v) = prefs.edit { putString("last_tab", v) }

    /** Also copy in-game screenshots to Pictures/RetroHero. */
    var screenshotsToGallery: Boolean
        get() = prefs.getBoolean("screenshots_to_gallery", false)
        set(v) = prefs.edit { putBoolean("screenshots_to_gallery", v) }

    var stickAsDpad: Boolean
        get() = prefs.getBoolean("stick_as_dpad", true)
        set(v) = prefs.edit { putBoolean("stick_as_dpad", v) }

    private val _shelfStatuses = MutableStateFlow(loadShelfStatuses())
    val shelfStatuses: StateFlow<Map<String, String>> = _shelfStatuses

    private fun loadShelfStatuses(): Map<String, String> {
        val raw = prefs.getString("shelf_statuses_json", null) ?: return emptyMap()
        return runCatching {
            val obj = org.json.JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    put(k, obj.optString(k))
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun setShelfStatus(gameId: String, status: String) {
        val updated = _shelfStatuses.value.toMutableMap().apply { put(gameId, status) }
        val obj = org.json.JSONObject()
        updated.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit { putString("shelf_statuses_json", obj.toString()) }
        _shelfStatuses.value = updated
    }

    private val _favorites = MutableStateFlow(prefs.getStringSet(KEY_FAVORITES, emptySet())!!.toSet())
    /** Pinned games, shown in the home "Speed dial". */
    val favorites: StateFlow<Set<String>> = _favorites

    /** Toggles [gameId] in Favourites; returns true if it is now a favourite. */
    fun toggleFavorite(gameId: String): Boolean {
        val now = gameId !in _favorites.value
        val updated = if (now) _favorites.value + gameId else _favorites.value - gameId
        prefs.edit { putStringSet(KEY_FAVORITES, updated) }
        _favorites.value = updated
        return now
    }

    private val _collections = MutableStateFlow(GameCollection.listFromJson(prefs.getString(KEY_COLLECTIONS, null)))
    /** Your own game lists. */
    val collections: StateFlow<List<GameCollection>> = _collections

    fun setCollections(list: List<GameCollection>) {
        prefs.edit { putString(KEY_COLLECTIONS, GameCollection.listToJson(list)) }
        _collections.value = list
    }

    fun createCollection(name: String, firstGame: String? = null): GameCollection {
        val c = GameCollection.new(name).let { if (firstGame != null) it.copy(gameIds = listOf(firstGame)) else it }
        setCollections(_collections.value + c)
        return c
    }

    fun renameCollection(id: String, name: String) =
        setCollections(_collections.value.map { if (it.id == id) it.copy(name = name.trim()) else it })

    fun deleteCollection(id: String) = setCollections(_collections.value.filter { it.id != id })

    /** Adds or removes [gameId] from collection [id]. */
    fun setInCollection(id: String, gameId: String, inIt: Boolean) = setCollections(
        _collections.value.map { c ->
            when {
                c.id != id -> c
                inIt && gameId !in c.gameIds -> c.copy(gameIds = c.gameIds + gameId)
                !inIt -> c.copy(gameIds = c.gameIds - gameId)
                else -> c
            }
        },
    )

    /** Adds several favourites at once (used by restore). */
    fun addFavorites(ids: Collection<String>) {
        val updated = _favorites.value + ids
        prefs.edit { putStringSet(KEY_FAVORITES, updated) }
        _favorites.value = updated
    }

    /** Simple preferences (not folders, lists or favourites) for backups. */
    fun exportPrefs(): JSONObject {
        val o = JSONObject()
        prefs.all.forEach { (k, v) ->
            if (k in BackupSkip) return@forEach
            when (v) {
                is Boolean, is Int, is Long, is String -> o.put(k, v)
                is Float -> o.put(k, v.toDouble()).also { o.put("$k#f", true) }
            }
        }
        return o
    }

    fun importPrefs(o: JSONObject) {
        prefs.edit {
            o.keys().forEach { k ->
                if (k.endsWith("#f") || k in BackupSkip) return@forEach
                when (val v = o.get(k)) {
                    is Boolean -> putBoolean(k, v)
                    is String -> putString(k, v)
                    is Number -> when {
                        o.optBoolean("$k#f") -> putFloat(k, v.toFloat())
                        v is Long -> putLong(k, v)
                        else -> putInt(k, v.toInt())
                    }
                }
            }
        }
        _dynamicColor.value = prefs.getBoolean("dynamic_color", true)
        _reducedMotion.value = prefs.getBoolean("reduced_motion", false)
        _showCasesEverywhere.value = prefs.getBoolean("show_cases_everywhere", false)
    }

    // ---- RetroAchievements ----
    private val _raProfile = MutableStateFlow(loadRaProfile())
    val raProfile: StateFlow<RaProfile?> = _raProfile

    private val _raHardcore = MutableStateFlow(prefs.getBoolean(KEY_RA_HARDCORE, false))
    val raHardcore: StateFlow<Boolean> = _raHardcore

    private val _raUnofficial = MutableStateFlow(prefs.getBoolean(KEY_RA_UNOFFICIAL, false))
    val raUnofficial: StateFlow<Boolean> = _raUnofficial

    private val _raNotifications = MutableStateFlow(prefs.getBoolean(KEY_RA_NOTIFICATIONS, true))
    val raNotifications: StateFlow<Boolean> = _raNotifications

    private fun loadRaProfile(): RaProfile? {
        val u = prefs.getString(KEY_RA_USER, null)?.takeIf { it.isNotBlank() } ?: return null
        val t = prefs.getString(KEY_RA_TOKEN, null)?.takeIf { it.isNotBlank() } ?: return null
        return RaProfile(
            username = u,
            token = t,
            score = prefs.getInt(KEY_RA_SCORE, 0),
            softcoreScore = prefs.getInt(KEY_RA_SOFTCORE, 0),
        )
    }

    fun saveRaProfile(profile: RaProfile) {
        prefs.edit {
            putString(KEY_RA_USER, profile.username)
            putString(KEY_RA_TOKEN, profile.token)
            putInt(KEY_RA_SCORE, profile.score)
            putInt(KEY_RA_SOFTCORE, profile.softcoreScore)
        }
        _raProfile.value = profile
    }

    fun updateRaScores(score: Int, softcoreScore: Int) {
        val cur = _raProfile.value ?: return
        saveRaProfile(cur.copy(score = score, softcoreScore = softcoreScore))
    }

    fun clearRaProfile() {
        prefs.edit {
            remove(KEY_RA_USER)
            remove(KEY_RA_TOKEN)
            remove(KEY_RA_SCORE)
            remove(KEY_RA_SOFTCORE)
        }
        _raProfile.value = null
    }

    fun setRaHardcore(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_RA_HARDCORE, enabled) }
        _raHardcore.value = enabled
    }

    fun setRaUnofficial(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_RA_UNOFFICIAL, enabled) }
        _raUnofficial.value = enabled
    }

    fun setRaNotifications(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_RA_NOTIFICATIONS, enabled) }
        _raNotifications.value = enabled
    }

    fun markPlayed(gameId: String) {
        val updated = (listOf(gameId) + _recents.value.filter { it != gameId }).take(MAX_RECENTS)
        prefs.edit { putString(KEY_RECENTS, JSONArray(updated).toString()) }
        _recents.value = updated
    }

    private fun loadRecents(): List<String> {
        val json = prefs.getString(KEY_RECENTS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getString(it) }
        }.getOrDefault(emptyList())
    }

    private companion object {
        const val KEY_FOLDERS = "rom_folders"
        const val KEY_RECENTS = "recents"
        const val KEY_FAVORITES = "favorites"
        const val KEY_COLLECTIONS = "collections"
        const val KEY_RA_USER = "ra_username"
        const val KEY_RA_TOKEN = "ra_token"
        const val KEY_RA_SCORE = "ra_score"
        const val KEY_RA_SOFTCORE = "ra_softcore_score"
        const val KEY_RA_HARDCORE = "ra_hardcore"
        const val KEY_RA_UNOFFICIAL = "ra_unofficial"
        const val KEY_RA_NOTIFICATIONS = "ra_notifications"
        const val MAX_RECENTS = 20
        /** Not portable between phones (folder grants / auth tokens), or saved separately in a backup. */
        val BackupSkip = setOf(
            KEY_FOLDERS, KEY_RECENTS, KEY_FAVORITES, KEY_COLLECTIONS, "onboarding_done",
            KEY_RA_USER, KEY_RA_TOKEN, KEY_RA_SCORE, KEY_RA_SOFTCORE,
        )
    }
}
