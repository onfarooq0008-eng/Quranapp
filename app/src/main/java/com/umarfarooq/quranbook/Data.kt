package com.umarfarooq.quranbook

import android.content.Context
import kotlin.math.max
import org.json.JSONArray

data class Ayah(val n: Int, val ar: String, val tr: String)

data class Surah(
    val id: Int,
    val name: String,
    val translit: String,
    val meaning: String,
    val type: String,
    val ayahs: List<Ayah>,
)

/** One leaf of the book. [surah] is an index into the surah list, [from] until [to] are ayah indexes. */
data class BookPage(val surah: Int, val from: Int, val to: Int, val first: Boolean)

fun trFontSize(arabicSize: Float) = max(14f, arabicSize * 0.55f)

fun arabicDigits(n: Int): String =
    n.toString().map { '\u0660' + (it - '0') }.joinToString("")

object QuranRepo {
    private val cache = HashMap<String, List<Surah>>()

    @Synchronized
    fun load(ctx: Context, file: String): List<Surah> = cache.getOrPut(file) {
        val text = ctx.assets.open(file).bufferedReader(Charsets.UTF_8).use { it.readText() }
        val arr = JSONArray(text)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            val v = o.getJSONArray("verses")
            Surah(
                id = o.getInt("id"),
                name = o.getString("name"),
                translit = o.getString("transliteration"),
                meaning = o.optString("translation"),
                type = o.optString("type"),
                ayahs = List(v.length()) { j ->
                    val a = v.getJSONObject(j)
                    Ayah(a.getInt("id"), a.getString("text"), a.optString("translation"))
                },
            )
        }
    }

    /**
     * Splits every surah into book pages. Each surah starts on a fresh page, like a chapter.
     * Uses a rough height estimate; a page that still overflows simply scrolls.
     */
    fun paginate(data: List<Surah>, showTr: Boolean, size: Float, availableDp: Float = 470f): List<BookPage> {
        val widthDp = 300f
        val trSize = trFontSize(size)
        val out = ArrayList<BookPage>()
        for ((si, s) in data.withIndex()) {
            var from = 0
            var used = 190f // chapter header + bismillah
            for ((ai, a) in s.ayahs.withIndex()) {
                val arH = (a.ar.length * size * 0.42f / widthDp) * size * 1.9f
                val trH = if (showTr) (a.tr.length * trSize * 0.5f / widthDp + 0.3f) * trSize * 1.5f else 0f
                val cost = arH + trH
                if (ai > from && used + cost > availableDp) {
                    out += BookPage(si, from, ai, from == 0)
                    from = ai
                    used = 0f
                }
                used += cost
            }
            out += BookPage(si, from, s.ayahs.size, from == 0)
        }
        return out
    }
}
