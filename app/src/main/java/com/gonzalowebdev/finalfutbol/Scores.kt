package com.gonzalowebdev.finalfutbol

import android.content.Context

/** Mejores partidas por modalidad (se guardan en el teléfono). */
object Scores {
    const val PHOTO = "photo"
    const val CAREER = "career"
    const val CONTEXTO = "contexto"
    const val ONEBYONE = "onebyone"
    const val PYRAMID = "pyramid"
    const val FAREWELL = "farewell"
    const val DOUBLE = "double"
    const val FORMATION = "formation"
    private const val MAX = 5

    class Entry(val ts: Long, val score: Int, val level: Int)

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("final_futbol_scores", Context.MODE_PRIVATE)

    fun unit(mode: String) = when (mode) { CONTEXTO -> "INTENTOS"; ONEBYONE -> "ACIERTOS"; else -> "PTS" }

    @Synchronized
    fun list(ctx: Context, mode: String): List<Entry> {
        val raw = prefs(ctx).getString(mode, "") ?: ""
        return raw.split(";").filter { it.isNotEmpty() }.mapNotNull { s ->
            val p = s.split("|")
            try {
                if (p.size < 3) null else Entry(p[0].toLong(), p[1].toInt(), p[2].toInt())
            } catch (e: NumberFormatException) {
                null
            }
        }
    }

    /** Guarda o actualiza la partida `runId`. En Contexto gana quien menos intentos usa. */
    @Synchronized
    fun submit(ctx: Context, mode: String, runId: Long, score: Int, level: Int) {
        if (score <= 0) return
        val all = list(ctx, mode).filter { it.ts != runId } + Entry(runId, score, level)
        val sorted = if (mode == CONTEXTO) all.sortedBy { it.score } else all.sortedByDescending { it.score }
        val raw = sorted.take(MAX).joinToString(";") { "${it.ts}|${it.score}|${it.level}" }
        prefs(ctx).edit().putString(mode, raw).apply()
    }

    fun best(ctx: Context, mode: String): Int? = list(ctx, mode).firstOrNull()?.score

    @Synchronized
    fun clear(ctx: Context) { prefs(ctx).edit().clear().apply() }
}
