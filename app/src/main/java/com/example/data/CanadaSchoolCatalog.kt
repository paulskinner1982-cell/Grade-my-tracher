package com.example.data

import android.content.Context
import org.json.JSONArray

object CanadaSchoolCatalog {
    @Volatile
    private var cachedSchools: List<School>? = null

    fun load(context: Context): List<School> {
        cachedSchools?.let { return it }
        val parsed = try {
            val json = context.assets.open("canada_schools.json").bufferedReader().use { it.readText() }
            val array = JSONArray(json)
            buildList(array.length()) {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        School(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            city = obj.getString("city"),
                            province = obj.getString("province"),
                            level = obj.getString("level"),
                            language = obj.optString("language", "English"),
                            board = obj.optString("board", ""),
                            visibility = "public",
                            isBundled = true
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
        cachedSchools = parsed
        return parsed
    }
}
