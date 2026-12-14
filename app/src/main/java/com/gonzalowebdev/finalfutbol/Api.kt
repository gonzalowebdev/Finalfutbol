package com.gonzalowebdev.finalfutbol

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer

object Api {
    private const val BASE = "https://v3.football.api-sports.io"
    private val teamIds = listOf(33, 40, 50, 42, 49, 47, 541, 529, 530, 157, 85, 496, 489, 505, 451, 435)

    data class Player(val id: Int, val name: String, val photo: String, val position: String, val age: Int)
    data class Club(val id: Int, val name: String, val logo: String, val firstSeason: Int)
    data class Profile(
        val id: Int, val name: String, val age: Int, val nationality: String,
        val position: String, val height: Int, val photo: String
    )

    private val squads = HashMap<Int, List<Player>>()
    private val clubCache = HashMap<Int, List<Club>>()

    private fun get(path: String): JSONObject {
        val conn = URL(BASE + path).openConnection() as HttpURLConnection
        conn.setRequestProperty("x-apisports-key", BuildConfig.API_KEY)
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        try {
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val errors = json.optJSONObject("errors")
            if (errors != null && errors.length() > 0) {
                throw Exception(errors.keys().asSequence().map { errors.getString(it) }.joinToString())
            }
            return json
        } finally {
            conn.disconnect()
        }
    }

    private fun squad(teamId: Int): List<Player> {
        squads[teamId]?.let { return it }
        val response = get("/players/squads?team=$teamId").getJSONArray("response")
        if (response.length() == 0) throw Exception("Respuesta vacía de la API")
        val arr = response.getJSONObject(0).getJSONArray("players")
        val list = (0 until arr.length()).map { arr.getJSONObject(it) }
            .filter { it.optString("photo").isNotEmpty() && it.optString("name").isNotEmpty() }
            .map {
                Player(
                    it.getInt("id"), it.getString("name"), it.getString("photo"),
                    it.optString("position"), it.optInt("age", 0)
                )
            }
        squads[teamId] = list
        return list
    }

    /** Jugador al azar + el plantel del que salió (para sacar opciones falsas). */
    fun randomPlayer(): Pair<Player, List<Player>> {
        var squad = squad(teamIds.random())
        var tries = 0
        while (squad.size < 3 && tries < 5) {
            squad = squad(teamIds.random()); tries++
        }
        if (squad.size < 3) throw Exception("Plantel insuficiente")
        return Pair(squad.random(), squad)
    }

    /** Clubes del jugador en orden cronológico (sin selecciones juveniles). */
    fun clubs(playerId: Int): List<Club> {
        clubCache[playerId]?.let { return it }
        val arr = get("/players/teams?player=$playerId").getJSONArray("response")
        val youth = Regex("\\bU\\d{2}\\b")
        val list = (0 until arr.length()).map { arr.getJSONObject(it) }.mapNotNull { o ->
            val t = o.getJSONObject("team")
            val name = t.optString("name")
            if (youth.containsMatchIn(name)) return@mapNotNull null
            val seasons = o.optJSONArray("seasons")
            val first = if (seasons != null && seasons.length() > 0)
                (0 until seasons.length()).minOf { seasons.getInt(it) } else 9999
            Club(t.getInt("id"), name, t.optString("logo"), first)
        }.distinctBy { it.id }.sortedBy { it.firstSeason }
        clubCache[playerId] = list
        return list
    }

    private fun parseProfiles(json: JSONObject): List<Profile> {
        val arr = json.getJSONArray("response")
        return (0 until arr.length()).map { arr.getJSONObject(it).getJSONObject("player") }.map { p ->
            Profile(
                p.getInt("id"), p.optString("name"), p.optInt("age", 0),
                p.optString("nationality"), p.optString("position"),
                Regex("\\d+").find(p.optString("height"))?.value?.toInt() ?: 0,
                p.optString("photo")
            )
        }
    }

    fun search(query: String): List<Profile> {
        val q = Normalizer.normalize(query, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
            .replace(Regex("[^A-Za-z0-9 ]"), "")
            .trim()
        if (q.length < 3) throw Exception("Escribí al menos 3 letras")
        return parseProfiles(get("/players/profiles?search=" + URLEncoder.encode(q, "UTF-8")))
    }

    fun profile(id: Int): Profile =
        parseProfiles(get("/players/profiles?player=$id")).firstOrNull()
            ?: throw Exception("Jugador no encontrado")

    fun bitmap(url: String): Bitmap {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.connectTimeout = 10000
        conn.readTimeout = 15000
        try {
            return conn.inputStream.use { BitmapFactory.decodeStream(it) } ?: throw Exception("Imagen inválida")
        } finally {
            conn.disconnect()
        }
    }
}
