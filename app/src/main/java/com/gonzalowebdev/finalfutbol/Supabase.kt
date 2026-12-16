package com.gonzalowebdev.finalfutbol

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object Supabase {
    private const val BASE = "https://uxwwxazirbkvdpfkjkaq.supabase.co"
    // Clave publicable (anon): es pública por diseño, solo permite lectura por RLS
    private const val KEY = "sb_publishable_O7q1sL9aYqD0fsuqdHMgjg_TWYwT1PS"
    private const val UA = "Finalfutbol/1.0 (https://github.com/gonzalowebdev/Finalfutbol)"

    // Caché de escudos en memoria: los clubes se repiten entre rondas
    private val logoCache = object : LruCache<String, Bitmap>(10 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    /** Llama a una función de Postgres y devuelve JSONObject, JSONArray o String. */
    fun rpc(name: String, body: JSONObject = JSONObject()): Any {
        val conn = URL("$BASE/rest/v1/rpc/$name").openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("apikey", KEY)
        if (KEY.startsWith("eyJ")) conn.setRequestProperty("Authorization", "Bearer $KEY")
        conn.setRequestProperty("Content-Type", "application/json")
        conn.setRequestProperty("User-Agent", UA)
        conn.connectTimeout = 8000
        conn.readTimeout = 15000
        conn.doOutput = true
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val stream = if (code < 400) conn.inputStream else conn.errorStream
            val text = stream.bufferedReader().use { it.readText() }.trim()
            if (code >= 400) throw Exception("Supabase $code: ${text.take(160)}")
            return when {
                text.startsWith("{") -> JSONObject(text)
                text.startsWith("[") -> JSONArray(text)
                else -> text.trim('"')
            }
        } finally {
            conn.disconnect()
        }
    }

    fun bitmap(url: String): Bitmap {
        val conn = URL(url).openConnection() as HttpURLConnection
        conn.setRequestProperty("User-Agent", UA)
        conn.connectTimeout = 6000
        conn.readTimeout = 10000
        try {
            return conn.inputStream.use { BitmapFactory.decodeStream(it) } ?: throw Exception("Imagen inválida")
        } finally {
            conn.disconnect()
        }
    }

    /** Escudo con caché en memoria. */
    fun logo(url: String): Bitmap {
        logoCache.get(url)?.let { return it }
        val b = bitmap(url)
        logoCache.put(url, b)
        return b
    }
}
