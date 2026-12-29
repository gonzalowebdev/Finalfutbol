package com.gonzalowebdev.finalfutbol

import android.content.Context
import org.json.JSONObject

/** Dificultad, tipo de jugadores y alcance elegidos en el menú (se guardan en el teléfono). */
object Settings {
    private const val PREFS = "final_futbol"
    val POOLS = listOf("active", "legend", "all")
    val SCOPES = listOf("world", "ar")

    private fun prefs(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun level(ctx: Context): Int = prefs(ctx).getInt("level", 2).coerceIn(1, 3).coerceAtMost(Progress.maxDifficulty(ctx))
    fun setLevel(ctx: Context, v: Int) { prefs(ctx).edit().putInt("level", v).apply() }

    fun pool(ctx: Context): String {
        val p = prefs(ctx).getString("pool", "active") ?: "active"
        return if (p in POOLS) p else "active"
    }
    fun setPool(ctx: Context, v: String) { prefs(ctx).edit().putString("pool", v).apply() }

    fun scope(ctx: Context): String {
        val s = prefs(ctx).getString("scope", "world") ?: "world"
        return if (s in SCOPES) s else "world"
    }
    fun setScope(ctx: Context, v: String) { prefs(ctx).edit().putString("scope", v).apply() }

    fun palette(ctx: Context): Int = prefs(ctx).getInt("palette", 0)
    fun setPalette(ctx: Context, v: Int) { prefs(ctx).edit().putInt("palette", v).apply() }

    fun sound(ctx: Context): Boolean = prefs(ctx).getBoolean("sound", true)
    fun setSound(ctx: Context, v: Boolean) { prefs(ctx).edit().putBoolean("sound", v).apply() }

    fun lastMode(ctx: Context): String {
        val m = prefs(ctx).getString("last_mode", "photo") ?: "photo"
        return if (m in listOf("photo", "career", "contexto", "onebyone", "pyramid", "farewell", "double", "formation", "database")) m else "photo"
    }
    fun setLastMode(ctx: Context, v: String) { prefs(ctx).edit().putString("last_mode", v).apply() }

    fun levelName(level: Int) = when (level) { 1 -> "FÁCIL"; 3 -> "DIFÍCIL"; else -> "MEDIO" }
    fun poolName(pool: String) = when (pool) { "legend" -> "LEYENDAS"; "all" -> "TODOS"; else -> "ACTUALES" }
    fun scopeName(scope: String) = if (scope == "ar") "ARGENTINO" else "MUNDO"
    fun points(ctx: Context): Int = when (level(ctx)) { 1 -> 10; 3 -> 20; else -> 15 }
    fun summary(ctx: Context) = levelName(level(ctx)) + " · " + poolName(pool(ctx)) + " · " + scopeName(scope(ctx))

    fun body(ctx: Context): JSONObject =
        JSONObject().put("p_level", level(ctx)).put("p_pool", pool(ctx)).put("p_scope", scope(ctx))
}
