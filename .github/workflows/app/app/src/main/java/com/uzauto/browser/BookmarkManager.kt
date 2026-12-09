package com.uzauto.browser

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class Bookmark(val title: String, val url: String)

object BookmarkManager {
    private const val PREFS_NAME = "uzauto_bookmarks_prefs"
    private const val KEY_BOOKMARKS = "bookmarks_json"

    private val defaultBookmarks = listOf(
        Bookmark("YouTube", "https://www.youtube.com"),
        Bookmark("Google", "https://www.google.com"),
        Bookmark("Kun.uz", "https://kun.uz"),
        Bookmark("Mover.uz", "https://mover.uz")
    )

    fun getBookmarks(context: Context): MutableList<Bookmark> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_BOOKMARKS, null) ?: return defaultBookmarks.toMutableList()
        val list = mutableListOf<Bookmark>()
        return try {
            val array = JSONArray(raw)
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                list.add(Bookmark(obj.getString("title"), obj.getString("url")))
            }
            if (list.isEmpty()) defaultBookmarks.toMutableList() else list
        } catch (e: Exception) {
            defaultBookmarks.toMutableList()
        }
    }

    fun addBookmark(context: Context, title: String, url: String) {
        val formattedUrl = if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
        val cleanTitle = title.ifBlank { formattedUrl.removePrefix("https://").removePrefix("http://").substringBefore("/") }
        val current = getBookmarks(context)
        current.removeAll { it.url.equals(formattedUrl, ignoreCase = true) }
        current.add(0, Bookmark(cleanTitle, formattedUrl))
        saveAll(context, current)
    }

    fun removeBookmark(context: Context, url: String) {
        val current = getBookmarks(context)
        current.removeAll { it.url == url }
        saveAll(context, current)
    }

    private fun saveAll(context: Context, list: List<Bookmark>) {
        val array = JSONArray()
        for (item in list) {
            val obj = JSONObject()
            obj.put("title", item.title)
            obj.put("url", item.url)
            array.put(obj)
        }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_BOOKMARKS, array.toString()).apply()
    }
}
