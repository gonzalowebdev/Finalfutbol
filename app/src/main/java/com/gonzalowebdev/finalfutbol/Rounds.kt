package com.gonzalowebdev.finalfutbol

import android.content.Context
import android.graphics.Bitmap
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.Callable
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class Opt(val name: String, val pos: String?)
class PhotoRound(val name: String, val pos: String?, val wrong: List<Opt>, val photo: Bitmap)
class CareerClub(val name: String, val logo: Bitmap?)
class CareerRound(val name: String, val pos: String?, val wrong: List<Opt>, val clubs: List<CareerClub>)

/** Arma una ronda completa (datos + imágenes) lista para mostrar. */
object Rounds {
    private val logoPool = Executors.newFixedThreadPool(6)

    private fun pos(o: JSONObject): String? = if (o.isNull("pos")) null else o.getString("pos")

    private fun opts(arr: JSONArray): List<Opt> =
        (0 until arr.length()).map { val o = arr.getJSONObject(it); Opt(o.getString("name"), pos(o)) }

    fun photo(ctx: Context): PhotoRound {
        var last: Exception? = null
        repeat(3) {
            try {
                val r = Supabase.rpc("quiz_photo_round", Settings.body(ctx)) as JSONObject
                val bmp = Supabase.bitmap(r.getString("image_url"))
                return PhotoRound(r.getString("name"), pos(r), opts(r.getJSONArray("wrong")), bmp)
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: Exception("No se pudo cargar la ronda")
    }

    fun career(ctx: Context): CareerRound {
        val r = Supabase.rpc("quiz_career_round", Settings.body(ctx)) as JSONObject
        val arr = r.getJSONArray("clubs")
        val items = (0 until arr.length()).map { arr.getJSONObject(it) }
        // Los escudos se bajan en paralelo; si alguno tarda o falla, se muestra el nombre del club
        val futures = items.map { c ->
            val logo = if (c.isNull("logo_url")) null else c.getString("logo_url")
            logoPool.submit(Callable<Bitmap?> { if (logo == null) null else try { Supabase.logo(logo) } catch (e: Exception) { null } })
        }
        val clubs = items.mapIndexed { i, c ->
            val bmp = try { futures[i].get(9, TimeUnit.SECONDS) } catch (e: Exception) { null }
            CareerClub(c.getString("name"), bmp)
        }
        return CareerRound(r.getString("name"), pos(r), opts(r.getJSONArray("wrong")), clubs)
    }
}
