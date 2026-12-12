package com.retrohero.app.data

import java.util.Locale

/** How hard an edition is to earn. */
enum class EditionRarity(val label: String) { STOCK("Stock"), RARE("Rare"), EPIC("Epic"), LEGENDARY("Legendary") }

/**
 * One colourway of a console, unlocked by playing that console's games for [unlockHours].
 *
 * [shell] is the colour the console's body is repainted with (ARGB); null keeps the stock
 * colours. [translucent] editions show the circuit board through a see-through shell.
 * [exclusive] marks colourways RetroHero made up, as opposed to editions that really shipped.
 */
data class ConsoleEdition(
    val id: String,
    val console: String,
    val name: String,
    val note: String,
    val rarity: EditionRarity,
    val unlockHours: Float,
    val shell: Long? = null,
    val translucent: Boolean = false,
    val exclusive: Boolean = false,
) {
    val unlockSeconds: Long get() = (unlockHours * 3600f).toLong()
    val isStock: Boolean get() = rarity == EditionRarity.STOCK
}

object ConsoleEditions {
    /** Several system ids share one console (Mega Drive is a Genesis, PS1 is a PlayStation…). */
    fun consoleOf(systemId: String): String = when (val id = systemId.lowercase(Locale.US)) {
        "md", "megadrive" -> "genesis"
        "ps1" -> "psx"
        "gamecube" -> "gc"
        "dreamcast" -> "dc"
        "tg16", "pcengine", "supergrafx", "pcecd" -> "pce"
        "atari5200" -> "atari2600"
        "sg1000" -> "sms"
        else -> id
    }

    private fun stock(console: String, name: String, note: String) =
        ConsoleEdition("$console.stock", console, name, note, EditionRarity.STOCK, 0f)

    private fun ed(
        console: String,
        key: String,
        name: String,
        note: String,
        rarity: EditionRarity,
        hours: Float,
        shell: Long,
        translucent: Boolean = false,
        exclusive: Boolean = false,
    ) = ConsoleEdition("$console.$key", console, name, note, rarity, hours, shell, translucent, exclusive)

    private val R = EditionRarity.RARE
    private val E = EditionRarity.EPIC
    private val L = EditionRarity.LEGENDARY

    /** Real editions first, then a RetroHero exclusive or two, cheapest to dearest. */
    private val catalogue: Map<String, List<ConsoleEdition>> = listOf(
        stock("nes", "Control Deck Grey", "The front-loader as it launched in 1985."),
        ed("nes", "famicom", "Famicom Maroon", "The Japanese Family Computer's deep red trim.", R, 2f, 0xFF8E2A2C),
        ed("nes", "twin", "Twin Famicom Black", "Sharp's black Twin Famicom with its disk drive built in.", E, 8f, 0xFF26262B),
        ed("nes", "smoke", "Translucent Smoke", "A see-through shell. RetroHero exclusive.", L, 20f, 0xFF5D6575, translucent = true, exclusive = true),

        stock("snes", "Super Nintendo Grey", "The rounded console sold in Europe and Japan."),
        ed("snes", "jr", "Cream Jr.", "The warm off-white of the late Super Famicom Jr.", R, 2f, 0xFFE6DFCB),
        ed("snes", "black", "Smoke Black", "A blacked-out shell. RetroHero exclusive.", E, 8f, 0xFF34343B, exclusive = true),
        ed("snes", "crystal", "Crystal Clear", "Every chip on show. RetroHero exclusive.", L, 20f, 0xFFDCE5EF, translucent = true, exclusive = true),

        stock("n64", "Charcoal Grey", "The original 1996 shell."),
        ed("n64", "atomic", "Atomic Purple", "The see-through purple Funtastic edition.", R, 1f, 0xFF6A4FB4, translucent = true),
        ed("n64", "jungle", "Jungle Green", "Translucent green, from the Funtastic series.", R, 3f, 0xFF2F8F5B, translucent = true),
        ed("n64", "fire", "Fire Orange", "Translucent orange, from the Funtastic series.", E, 6f, 0xFFE8692B, translucent = true),
        ed("n64", "ice", "Ice Blue", "Translucent pale blue, from the Funtastic series.", E, 10f, 0xFF71B7E6, translucent = true),
        ed("n64", "smoke", "Smoke Black", "Translucent smoky black, from the Funtastic series.", E, 15f, 0xFF3C3C47, translucent = true),
        ed("n64", "gold", "Gold", "The gold-plated limited release.", L, 25f, 0xFFD4AF37),

        stock("gb", "DMG Grey", "The original 1989 brick."),
        ed("gb", "red", "Play It Loud! Red", "From the 1995 Play It Loud! range.", R, 1f, 0xFFD3312F),
        ed("gb", "yellow", "Play It Loud! Yellow", "From the 1995 Play It Loud! range.", R, 3f, 0xFFF1C230),
        ed("gb", "green", "Play It Loud! Green", "From the 1995 Play It Loud! range.", E, 5f, 0xFF45A84B),
        ed("gb", "black", "Play It Loud! Black", "From the 1995 Play It Loud! range.", E, 8f, 0xFF2A2A2F),
        ed("gb", "clear", "Play It Loud! Clear", "The see-through one everybody wanted.", L, 15f, 0xFFE4ECF1, translucent = true),

        stock("gbc", "Grape", "The launch purple."),
        ed("gbc", "berry", "Berry", "Bright magenta.", R, 1f, 0xFFC2185B),
        ed("gbc", "teal", "Teal", "Deep blue-green.", R, 3f, 0xFF1E9C92),
        ed("gbc", "dandelion", "Dandelion", "Sunny yellow.", E, 5f, 0xFFF4BE2A),
        ed("gbc", "kiwi", "Kiwi", "Lime green.", E, 8f, 0xFF97C95F),
        ed("gbc", "atomic", "Atomic Purple", "The see-through purple shell.", L, 12f, 0xFF7B57C4, translucent = true),

        stock("gba", "Indigo", "The 2001 launch colour."),
        ed("gba", "black", "Black", "Plain black.", R, 2f, 0xFF2B2B32),
        ed("gba", "fuchsia", "Fuchsia", "Hot pink.", R, 4f, 0xFFD81B60),
        ed("gba", "orange", "Orange", "The Japan-only orange.", E, 7f, 0xFFF07B26),
        ed("gba", "glacier", "Glacier", "Translucent ice blue.", L, 12f, 0xFF8CC8E8, translucent = true),

        stock("nds", "Polar White", "The DS Lite's launch white."),
        ed("nds", "black", "Jet Black", "Glossy black.", R, 2f, 0xFF25262C),
        ed("nds", "cobalt", "Cobalt & Black", "Blue lid, black base.", R, 4f, 0xFF2E5AAC),
        ed("nds", "rose", "Metallic Rose", "Pale metallic pink.", E, 7f, 0xFFE0A3B5),
        ed("nds", "crimson", "Crimson", "Deep red.", E, 10f, 0xFFB3202B),

        stock("3ds", "Aqua Blue", "The 2011 launch colour."),
        ed("3ds", "black", "Cosmo Black", "The other launch colour.", R, 2f, 0xFF23252D),
        ed("3ds", "red", "Flame Red", "Bright red.", R, 4f, 0xFFD3232D),
        ed("3ds", "pink", "Pearl Pink", "Soft pink.", E, 7f, 0xFFEDB3C8),
        ed("3ds", "white", "Ice White", "Gloss white.", E, 10f, 0xFFEFF1F4),
        ed("3ds", "gold", "Gold Edition", "Gold, like the 25th-anniversary bundle.", L, 20f, 0xFFC9A43A),

        stock("switch", "Neon", "Grey tablet, red and blue Joy-Con."),
        ed("switch", "white", "OLED White", "The white OLED model.", R, 3f, 0xFFEEF0F3),
        ed("switch", "grey", "All Grey", "Grey Joy-Con and a grey tablet.", E, 8f, 0xFF5A5E66),

        stock("genesis", "Genesis Black", "The first 16-bit Sega, 1989."),
        ed("genesis", "blue", "Sega Blue", "In Sonic blue. RetroHero exclusive.", R, 3f, 0xFF1E58C8, exclusive = true),
        ed("genesis", "white", "Arctic White", "RetroHero exclusive.", E, 8f, 0xFFE9EAEE, exclusive = true),
        ed("genesis", "smoke", "Translucent Smoke", "RetroHero exclusive.", L, 20f, 0xFF4E5562, translucent = true, exclusive = true),

        stock("psx", "SCPH-1001 Grey", "The 1995 original."),
        ed("psx", "yaroze", "Net Yaroze Black", "The black hobbyist development kit.", R, 3f, 0xFF27282E),
        ed("psx", "debug", "Debug Blue", "Blue, like Sony's test units for developers.", E, 6f, 0xFF2E4F94),
        ed("psx", "crystal", "Crystal Clear", "RetroHero exclusive.", L, 20f, 0xFFDDE4EC, translucent = true, exclusive = true),

        stock("ps2", "Midnight Black", "The 2000 launch model."),
        ed("ps2", "ocean", "Ocean Blue", "The 2003 limited deep blue.", R, 2f, 0xFF1F4C9E),
        ed("ps2", "silver", "Satin Silver", "The silver limited edition.", R, 5f, 0xFFB9BDC5),
        ed("ps2", "white", "Ceramic White", "White, from the Japanese limited run.", E, 8f, 0xFFEDEDE8),
        ed("ps2", "red", "Crimson Red", "Deep red.", E, 12f, 0xFFA6192E),
        ed("ps2", "aqua", "Aqua Blue Translucent", "The see-through blue PS2.", L, 20f, 0xFF4FA9E6, translucent = true),

        stock("psp", "Piano Black", "The PSP-1000 launch colour."),
        ed("psp", "white", "Ceramic White", "Gloss white.", R, 2f, 0xFFEEEEEA),
        ed("psp", "silver", "Ice Silver", "Satin silver.", R, 4f, 0xFFBFC4CC),
        ed("psp", "red", "Radiant Red", "Gloss red.", E, 7f, 0xFFC4202E),
        ed("psp", "blue", "Vibrant Blue", "Gloss blue.", E, 10f, 0xFF2463C8),

        stock("gc", "Indigo", "The 2001 launch colour."),
        ed("gc", "black", "Jet Black", "Plain black.", R, 1f, 0xFF25252B),
        ed("gc", "spice", "Spice Orange", "The bright orange edition.", R, 3f, 0xFFEE7A1E),
        ed("gc", "platinum", "Platinum", "Silver.", E, 6f, 0xFFC4C7CE),
        ed("gc", "emerald", "Emerald Blue", "The Japan-only teal.", E, 10f, 0xFF1F9C9A),
        ed("gc", "crystal", "Crystal Clear", "RetroHero exclusive.", L, 20f, 0xFFDDE6F1, translucent = true, exclusive = true),

        stock("wii", "White", "The 2006 launch colour."),
        ed("wii", "black", "Black", "Glossy black.", R, 2f, 0xFF25262C),
        ed("wii", "blue", "Blue", "Glossy blue.", E, 6f, 0xFF2A63C4),
        ed("wii", "red", "Red", "The anniversary red.", L, 12f, 0xFFC4202E),

        stock("dc", "White", "The 1999 launch colour."),
        ed("dc", "sports", "Sports Black", "The black Dreamcast Sports edition.", R, 2f, 0xFF27282D),
        ed("dc", "pink", "Pearl Pink", "Pale pink.", E, 6f, 0xFFEFB9C9),
        ed("dc", "red", "Limited Red", "The red Code: Veronica edition.", E, 10f, 0xFFB0202A),
        ed("dc", "crystal", "Crystal Clear", "RetroHero exclusive.", L, 20f, 0xFFDDE6F1, translucent = true, exclusive = true),

        stock("saturn", "US Black", "The North American model."),
        ed("saturn", "grey", "Japan Grey", "The first Japanese model.", R, 2f, 0xFF8C9099),
        ed("saturn", "white", "Japan White", "The later Japanese white model.", E, 6f, 0xFFEAEAE6),
        ed("saturn", "skeleton", "Skeleton", "The see-through smoke Japanese limited edition.", L, 15f, 0xFF5B6270, translucent = true),
    ).groupBy { it.console }

    /** Real-world editions are listed above; every other console gets these. */
    private fun generic(console: String, stockName: String): List<ConsoleEdition> = listOf(
        stock(console, stockName, "As it came out of the box."),
        ed(console, "black", "Smoke Black", "RetroHero exclusive.", R, 3f, 0xFF2B2C33, exclusive = true),
        ed(console, "white", "Arctic White", "RetroHero exclusive.", E, 8f, 0xFFE9EAEE, exclusive = true),
        ed(console, "crystal", "Crystal Clear", "RetroHero exclusive.", L, 20f, 0xFFDCE4EE, translucent = true, exclusive = true),
    )

    fun editionsFor(systemId: String): List<ConsoleEdition> {
        val console = consoleOf(systemId)
        return catalogue[console] ?: generic(console, "Original")
    }

    fun find(editionId: String): ConsoleEdition? {
        val console = editionId.substringBefore('.')
        return editionsFor(console).firstOrNull { it.id == editionId }
    }

    /** Seconds played per console, from each game's play time. */
    fun secondsByConsole(games: List<Game>, stats: Map<String, PlayStat>): Map<String, Long> {
        val out = HashMap<String, Long>()
        for (g in games) {
            val s = stats[g.id]?.seconds ?: continue
            if (s <= 0) continue
            val c = consoleOf(g.systemId)
            out[c] = (out[c] ?: 0L) + s
        }
        return out
    }

    fun isUnlocked(edition: ConsoleEdition, secondsPlayed: Long): Boolean =
        edition.isStock || secondsPlayed >= edition.unlockSeconds

    /** Every edition earned so far, across all consoles that have play time. */
    fun unlockedIds(secondsByConsole: Map<String, Long>): Set<String> =
        secondsByConsole.flatMap { (console, secs) ->
            editionsFor(console).filter { !it.isStock && isUnlocked(it, secs) }.map { it.id }
        }.toSet()
}
