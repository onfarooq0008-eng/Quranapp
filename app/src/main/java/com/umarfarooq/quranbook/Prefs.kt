package com.umarfarooq.quranbook

import android.content.Context

/** Translation: 0 = off, 1 = English, 2 = Urdu. */
class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("quran_book", Context.MODE_PRIVATE)

    var translation: Int
        get() = sp.getInt("tr", 1)
        set(v) = sp.edit().putInt("tr", v).apply()
    var fontSize: Float
        get() = sp.getFloat("size", 28f)
        set(v) = sp.edit().putFloat("size", v).apply()
    var theme: Int
        get() = sp.getInt("theme", 0)
        set(v) = sp.edit().putInt("theme", v).apply()
    var lastSurah: Int
        get() = sp.getInt("last_s", 1)
        set(v) = sp.edit().putInt("last_s", v).apply()
    var lastAyah: Int
        get() = sp.getInt("last_a", 1)
        set(v) = sp.edit().putInt("last_a", v).apply()
    var bookmarks: Set<String>
        get() = sp.getStringSet("bm", emptySet()) ?: emptySet()
        set(v) = sp.edit().putStringSet("bm", v.toSet()).apply()
}
