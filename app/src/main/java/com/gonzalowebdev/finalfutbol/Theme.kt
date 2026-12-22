package com.gonzalowebdev.finalfutbol

import android.content.Context
import android.graphics.Color

/** Paletas de la app. Para sumar una más basta con agregarla a `palettes`. */
object Theme {
    class Palette(
        val name: String,
        val dark: Boolean,
        val bg: Int, val badge: Int, val ink: Int, val sub: Int, val navy: Int,
        val line: Int, val crest: Int,
        val caption: Int, val okText: Int, val badText: Int, val okFill: Int, val badFill: Int,
        val headBg: Int, val headLabel: Int, val headLine: Int, val headTitle: Int,
        val sunBg: Int, val sunLine: Int, val sunA: Int, val sunB: Int,
        val xpFill: Int, val xpFillText: Int,
        val selBg: Int, val selText: Int, val selSub: Int,
        val best: Int, val scopeBg: Int, val scopeText: Int,
        val tileFill: IntArray, val tileStroke: IntArray
    )

    private fun c(s: String) = Color.parseColor(s)

    val palettes: List<Palette> = listOf(
        Palette(
            name = "ROJO Y CREMA", dark = false,
            bg = c("#EF4B2F"), badge = c("#F6EDD0"), ink = c("#1E1E1E"), sub = c("#3B3B3B"), navy = c("#1B2A5B"),
            line = c("#1E1E1E"), crest = c("#1B2A5B"),
            caption = c("#5E5A4C"), okText = c("#1E7A3A"), badText = c("#B3261E"), okFill = c("#9ADBA0"), badFill = c("#F4A59B"),
            headBg = c("#F6EDD0"), headLabel = c("#1B2A5B"), headLine = c("#1B2A5B"), headTitle = c("#EF4B2F"),
            sunBg = c("#EF4B2F"), sunLine = c("#1B2A5B"), sunA = c("#EF4B2F"), sunB = c("#F6EDD0"),
            xpFill = c("#F7C340"), xpFillText = c("#1E1E1E"),
            selBg = c("#F7C340"), selText = c("#1E1E1E"), selSub = c("#1E1E1E"),
            best = c("#1B2A5B"), scopeBg = c("#F7C340"), scopeText = c("#1E1E1E"),
            tileFill = intArrayOf(c("#1B2A5B"), c("#1F73C9"), c("#EF4B2F"), c("#F7C340"), c("#1B2A5B"), c("#EF4B2F"), c("#1F73C9")),
            tileStroke = intArrayOf(c("#F6EDD0"), c("#F6EDD0"), c("#F6EDD0"), c("#1B2A5B"), c("#F6EDD0"), c("#F6EDD0"), c("#F6EDD0"))
        ),
        Palette(
            name = "AMARILLO Y AZUL", dark = false,
            bg = c("#FFC844"), badge = c("#FFF6DC"), ink = c("#1E1E1E"), sub = c("#3B3B3B"), navy = c("#1B2A5B"),
            line = c("#1E1E1E"), crest = c("#1B2A5B"),
            caption = c("#5E5A4C"), okText = c("#1E7A3A"), badText = c("#B3261E"), okFill = c("#9ADBA0"), badFill = c("#F4A59B"),
            headBg = c("#1A66B5"), headLabel = c("#FFF6DC"), headLine = c("#FFF6DC"), headTitle = c("#FFC844"),
            sunBg = c("#FFC844"), sunLine = c("#1E1E1E"), sunA = c("#FFC844"), sunB = c("#1A66B5"),
            xpFill = c("#1A66B5"), xpFillText = c("#FFF6DC"),
            selBg = c("#1A66B5"), selText = c("#FFF6DC"), selSub = c("#FFF6DC"),
            best = c("#1A66B5"), scopeBg = c("#1A66B5"), scopeText = c("#FFF6DC"),
            tileFill = intArrayOf(c("#FFC844"), c("#1A66B5"), c("#1B2A5B"), c("#FFC844"), c("#1A66B5"), c("#1B2A5B"), c("#1A66B5")),
            tileStroke = intArrayOf(c("#1B2A5B"), c("#FFF6DC"), c("#FFF6DC"), c("#1B2A5B"), c("#FFF6DC"), c("#FFF6DC"), c("#FFF6DC"))
        ),
        Palette(
            name = "MODO OSCURO", dark = true,
            bg = c("#20232B"), badge = c("#2E333D"), ink = c("#F4ECD2"), sub = c("#C4BDA6"), navy = c("#F7C340"),
            line = c("#0A0A0C"), crest = c("#EF4B2F"),
            caption = c("#A9A38D"), okText = c("#6FD98A"), badText = c("#FF8A7A"), okFill = c("#2F7D45"), badFill = c("#9B3A31"),
            headBg = c("#2E333D"), headLabel = c("#F4ECD2"), headLine = c("#F4ECD2"), headTitle = c("#F7C340"),
            sunBg = c("#F7C340"), sunLine = c("#0A0A0C"), sunA = c("#F7C340"), sunB = c("#EF4B2F"),
            xpFill = c("#F7C340"), xpFillText = c("#1E1E1E"),
            selBg = c("#F7C340"), selText = c("#1E1E1E"), selSub = c("#1E1E1E"),
            best = c("#F7C340"), scopeBg = c("#F7C340"), scopeText = c("#1E1E1E"),
            tileFill = intArrayOf(c("#EF4B2F"), c("#3A86E0"), c("#F7C340"), c("#EF4B2F"), c("#3A86E0"), c("#F7C340"), c("#3A86E0")),
            tileStroke = intArrayOf(c("#FFF6DC"), c("#FFF6DC"), c("#1E1E1E"), c("#FFF6DC"), c("#FFF6DC"), c("#1E1E1E"), c("#FFF6DC"))
        )
    )

    var index = 0
        private set

    val p: Palette get() = palettes[index]

    fun load(ctx: Context) {
        index = Settings.palette(ctx).coerceIn(0, palettes.size - 1)
    }
}
