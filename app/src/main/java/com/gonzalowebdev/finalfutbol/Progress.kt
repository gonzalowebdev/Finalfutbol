package com.gonzalowebdev.finalfutbol

import android.content.Context

/** Nivel de jugador, XP, rachas y logros (se guardan en el teléfono). */
object Progress {
    class Ach(val id: String, val title: String, val desc: String, val goal: Int, val stat: String)
    class Gain(val xp: Int, val levelUp: Int?, val unlocked: List<Ach>)

    private const val ACH_XP = 50

    val ACHS = listOf(
        Ach("first", "PRIMER GOL", "Acertá tu primer jugador", 1, "total"),
        Ach("t10", "ENTRANDO EN CALOR", "10 aciertos en total", 10, "total"),
        Ach("t50", "CRACK", "50 aciertos en total", 50, "total"),
        Ach("t200", "LEYENDA VIVA", "200 aciertos en total", 200, "total"),
        Ach("s5", "EN RACHA", "5 aciertos seguidos", 5, "streak"),
        Ach("s10", "IMPARABLE", "10 aciertos seguidos", 10, "streak"),
        Ach("s20", "INTOCABLE", "20 aciertos seguidos", 20, "streak"),
        Ach("p25", "OJO DE ÁGUILA", "25 aciertos en ¿Quién es?", 25, Scores.PHOTO),
        Ach("c25", "HISTORIADOR", "25 aciertos en Trayectoria", 25, Scores.CAREER),
        Ach("x1", "OLFATO", "Ganá una partida de Contexto", 1, "ctx"),
        Ach("x10", "SABUESO", "Ganá Contexto en 10 intentos o menos", 1, "ctxfast"),
        Ach("h10", "A TODO O NADA", "10 aciertos en dificultad difícil", 10, "hard"),
        Ach("a10", "PASIÓN ARGENTINA", "10 aciertos con alcance argentino", 10, "ar"),
        Ach("o15", "MEMORIA DE ELEFANTE", "Nombrá 15 jugadores en un 1 X 1", 15, "obo_best"),
        Ach("ofull", "PLANTEL COMPLETO", "Acertá el 90% de un plantel sin errores", 1, "obo_full"),
        Ach("py3", "DETECTIVE", "Ganá 3 partidas de Teammates", 3, "pyr_win"),
        Ach("pyf", "RAYOS X", "Adiviná un Teammates en las primeras 2 pistas", 1, "pyr_fast"),
        Ach("far1", "CAPITÁN", "Completá un once despedida con 11 compañeros", 1, "far_full"),
        Ach("d10", "DOBLE VIDA", "Acertá 10 pares en una partida de Doble casaca", 10, "dbl_best"),
        Ach("fr2", "TÁCTICO", "Completá 2 formaciones seguidas en 4 3 3", 2, "frm_best"),
        Ach("fr5", "ENTRENADOR", "Completá 5 formaciones seguidas en 4 3 3", 5, "frm_best")
    )

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("final_futbol_progress", Context.MODE_PRIVATE)

    fun stat(ctx: Context, key: String): Int = prefs(ctx).getInt("stat_$key", 0)
    private fun setStat(ctx: Context, key: String, v: Int) { prefs(ctx).edit().putInt("stat_$key", v).apply() }
    private fun inc(ctx: Context, key: String) = setStat(ctx, key, stat(ctx, key) + 1)

    fun xp(ctx: Context): Int = prefs(ctx).getInt("xp", 0)
    fun levelFor(xp: Int): Int {
        var l = 1
        while (xp >= 50 * (l + 1) * l) l++
        return l
    }
    fun levelStart(level: Int): Int = 50 * level * (level - 1)
    fun level(ctx: Context): Int = levelFor(xp(ctx))

    fun title(level: Int): String = when {
        level >= 20 -> "ÍDOLO"
        level >= 16 -> "LEYENDA"
        level >= 12 -> "FIGURA"
        level >= 8 -> "CRACK"
        level >= 5 -> "TITULAR"
        level >= 3 -> "JUVENIL"
        else -> "PROMESA"
    }

    /** La dificultad difícil se desbloquea en el nivel 3. */
    fun maxDifficulty(ctx: Context): Int = if (level(ctx) >= 3) 3 else 2

    fun multiplier(streak: Int): Double = when {
        streak >= 10 -> 3.0
        streak >= 6 -> 2.0
        streak >= 3 -> 1.5
        else -> 1.0
    }

    fun unlockedIds(ctx: Context): Set<String> =
        (prefs(ctx).getString("ach", "") ?: "").split(",").filter { it.isNotEmpty() }.toSet()

    @Synchronized
    fun onCorrect(ctx: Context, mode: String, difficulty: Int, scope: String, streak: Int, pts: Int): Gain {
        inc(ctx, "total")
        inc(ctx, mode)
        if (difficulty == 3) inc(ctx, "hard")
        if (scope == "ar") inc(ctx, "ar")
        if (streak > stat(ctx, "streak")) setStat(ctx, "streak", streak)
        return grant(ctx, pts)
    }

    @Synchronized
    fun onContextoWin(ctx: Context, attempts: Int): Gain {
        inc(ctx, "ctx")
        if (attempts <= 10) inc(ctx, "ctxfast")
        return grant(ctx, (150 - attempts * 4).coerceIn(40, 150))
    }

    @Synchronized
    fun onOneByOne(ctx: Context, hits: Int, total: Int, wrong: Int): Gain {
        inc(ctx, "obo")
        if (hits > stat(ctx, "obo_best")) setStat(ctx, "obo_best", hits)
        val full = total > 0 && hits * 10 >= total * 9 && wrong == 0
        if (full) inc(ctx, "obo_full")
        return grant(ctx, hits * 6 + (if (full) 50 else 0))
    }

    @Synchronized
    fun onPyramid(ctx: Context, clues: Int, won: Boolean): Gain {
        inc(ctx, "pyr_play")
        if (won) {
            inc(ctx, "pyr_win")
            if (clues <= 2) inc(ctx, "pyr_fast")
        }
        return grant(ctx, if (won) (8 - clues) * 8 else 5)
    }

    @Synchronized
    fun onFarewell(ctx: Context, filled: Int, points: Int): Gain {
        inc(ctx, "far_play")
        if (filled >= 11) inc(ctx, "far_full")
        return grant(ctx, points)
    }

    @Synchronized
    fun onDouble(ctx: Context, correct: Int, points: Int): Gain {
        inc(ctx, "dbl_play")
        if (correct > stat(ctx, "dbl_best")) setStat(ctx, "dbl_best", correct)
        return grant(ctx, points)
    }

    @Synchronized
    fun onFormation(ctx: Context, completed: Int, points: Int): Gain {
        inc(ctx, "frm_play")
        if (completed > stat(ctx, "frm_best")) setStat(ctx, "frm_best", completed)
        return grant(ctx, points)
    }

    private fun grant(ctx: Context, base: Int): Gain {
        val before = xp(ctx)
        var gained = base
        val have = unlockedIds(ctx).toMutableSet()
        val fresh = ArrayList<Ach>()
        ACHS.forEach {
            if (it.id !in have && stat(ctx, it.stat) >= it.goal) {
                have.add(it.id)
                fresh.add(it)
                gained += ACH_XP
            }
        }
        val after = before + gained
        prefs(ctx).edit().putInt("xp", after).putString("ach", have.joinToString(",")).apply()
        val lb = levelFor(before)
        val la = levelFor(after)
        return Gain(gained, if (la > lb) la else null, fresh)
    }
}
