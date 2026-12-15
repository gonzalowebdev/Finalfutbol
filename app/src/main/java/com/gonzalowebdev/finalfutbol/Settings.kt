package com.gonzalowebdev.finalfutbol

import android.content.Context
import org.json.JSONObject

/** Dificultad y tipo de jugadores elegidos en el menú (se guardan en el teléfono). */
object Settings {
    private const val PREFS = "final_futbol"
    val POOLS = listOf("active", "legend", "all")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun level(ctx: Context): Int = prefs(ctx).getInt("level", 2).coerceIn(1, 3)
    fun setLevel(ctx: Context, v: Int) { prefs(ctx).edit().putInt("level", v).apply() }

    fun pool(ctx: Context): String {
        val p = prefs(ctx).getString("pool", "active") ?: "active"
        return if (p in POOLS) p else "active"
    }
    fun setPool(ctx: Context, v: String) { prefs(ctx).edit().putString("pool", v).apply() }

    fun levelName(level: Int) = when (level) { 1 -> "FÁCIL"; 3 -> "DIFÍCIL"; else -> "MEDIO" }
    fun poolName(pool: String) = when (pool) { "legend" -> "LEYENDAS"; "all" -> "TODOS"; else -> "ACTUALES" }
    fun points(ctx: Context): Int = when (level(ctx)) { 1 -> 10; 3 -> 20; else -> 15 }
    fun summary(ctx: Context) = levelName(level(ctx)) + " · " + poolName(pool(ctx))

    fun body(ctx: Context): JSONObject =
        JSONObject().put("p_level", level(ctx)).put("p_pool", pool(ctx))
}
