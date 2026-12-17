package kz.cartuning.tv

import org.json.JSONArray
import org.json.JSONObject

/**
 * A user-defined collection of installed applications.
 * Package names are stored rather than labels so names follow app updates.
 */
data class LauncherGroup(
    val id: String,
    val title: String,
    val packageNames: List<String>
)

/**
 * A configurable row on the TV home screen.
 * [order] is persisted explicitly so rows keep their position after restart.
 */
data class LauncherShelf(
    val id: String,
    val title: String,
    val packageNames: List<String>,
    val visible: Boolean = true,
    val order: Int = 0
)

/**
 * Small SharedPreferences-backed persistence layer for home-screen customization.
 * No additional dependency is required; Android's org.json is used for serialization.
 */
object LauncherCustomizationStore {
    private const val GROUPS_KEY = "custom_launcher_groups"
    private const val SHELVES_KEY = "custom_launcher_shelves"

    fun loadGroups(preferences: android.content.SharedPreferences): List<LauncherGroup> =
        readArray(preferences.getString(GROUPS_KEY, null)).mapNotNull { item ->
            runCatching {
                LauncherGroup(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    packageNames = item.optJSONArray("packages").toStringList()
                )
            }.getOrNull()
        }

    fun saveGroups(
        preferences: android.content.SharedPreferences,
        groups: List<LauncherGroup>
    ) {
        val array = JSONArray()
        groups.forEach { group ->
            array.put(
                JSONObject()
                    .put("id", group.id)
                    .put("title", group.title)
                    .put("packages", group.packageNames.toJsonArray())
            )
        }
        preferences.edit().putString(GROUPS_KEY, array.toString()).apply()
    }

    fun hasSavedShelves(preferences: android.content.SharedPreferences): Boolean =
        preferences.contains(SHELVES_KEY)

    fun loadShelves(preferences: android.content.SharedPreferences): List<LauncherShelf> =
        readArray(preferences.getString(SHELVES_KEY, null)).mapNotNull { item ->
            runCatching {
                LauncherShelf(
                    id = item.getString("id"),
                    title = item.getString("title"),
                    packageNames = item.optJSONArray("packages").toStringList(),
                    visible = item.optBoolean("visible", true),
                    order = item.optInt("order", 0)
                )
            }.getOrNull()
        }.sortedBy { it.order }

    fun saveShelves(
        preferences: android.content.SharedPreferences,
        shelves: List<LauncherShelf>
    ) {
        val array = JSONArray()
        shelves.forEachIndexed { index, shelf ->
            array.put(
                JSONObject()
                    .put("id", shelf.id)
                    .put("title", shelf.title)
                    .put("packages", shelf.packageNames.toJsonArray())
                    .put("visible", shelf.visible)
                    .put("order", index)
            )
        }
        preferences.edit().putString(SHELVES_KEY, array.toString()).apply()
    }

    private fun readArray(raw: String?): List<JSONObject> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let(::add)
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (index in 0 until length()) {
                optString(index).takeIf { it.isNotBlank() }?.let(::add)
            }
        }.distinct()
    }

    private fun List<String>.toJsonArray(): JSONArray =
        JSONArray().also { array -> forEach(array::put) }
}
