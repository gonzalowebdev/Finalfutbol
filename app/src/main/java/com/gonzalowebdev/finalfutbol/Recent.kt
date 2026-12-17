package com.gonzalowebdev.finalfutbol

import android.content.Context
import org.json.JSONArray

/** Últimos jugadores vistos por modo, para que no se repitan seguido (se guardan en el teléfono). */
object Recent {
    private const val MAX = 40

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("final_futbol_recent", Context.MODE_PRIVATE)

    @Synchronized
    fun list(ctx: Context, key: String): List<String> =
        (prefs(ctx).getString(key, "") ?: "").split(",").filter { it.isNotEmpty() }

    fun json(ctx: Context, key: String): JSONArray = JSONArray(list(ctx, key))

    @Synchronized
    fun add(ctx: Context, key: String, qid: String) {
        val l = (list(ctx, key) + qid).takeLast(MAX)
        prefs(ctx).edit().putString(key, l.joinToString(",")).apply()
    }
}
