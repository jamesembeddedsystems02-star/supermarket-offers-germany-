package com.jamesgarapati.supermarketoffers

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/*
 * Pure, Android-free logic. Kept here so it can be unit-tested on the JVM.
 */

object Plz {
    private val FIVE_DIGITS = Regex("^\\d{5}$")

    /** German postal codes are five digits from 01001 to 99998; none start with "00". */
    fun isValid(input: String): Boolean =
        FIVE_DIGITS.matches(input) && !input.startsWith("00") && input != "99999"
}

object ReminderSchedule {
    /** Next Monday at [time] strictly after [now]. */
    fun next(now: LocalDateTime, time: LocalTime): LocalDateTime {
        val candidate = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).with(time)
        return if (candidate.isAfter(now)) candidate else candidate.plusWeeks(1)
    }
}

data class ShoppingItem(val text: String, val done: Boolean)

object ShoppingListCodec {
    const val MAX_ITEM_LENGTH = 200

    fun encode(items: List<ShoppingItem>): String {
        val arr = JSONArray()
        items.forEach { arr.put(JSONObject().put("t", it.text).put("d", it.done)) }
        return arr.toString()
    }

    /** Never throws: corrupt or partial data yields the items that could be read. */
    fun decode(raw: String?): List<ShoppingItem> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = try {
            JSONArray(raw)
        } catch (e: JSONException) {
            return emptyList()
        }
        val out = ArrayList<ShoppingItem>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val text = o.optString("t").trim()
            if (text.isNotEmpty()) out += ShoppingItem(text.take(MAX_ITEM_LENGTH), o.optBoolean("d"))
        }
        return out
    }

    /** Normalises user input; returns null if there is nothing to add. */
    fun clean(input: String): String? =
        input.trim().replace(Regex("\\s+"), " ").take(MAX_ITEM_LENGTH).ifEmpty { null }
}

/** One row of the store list. */
sealed class SourceRow {
    data class Header(val titleRes: Int) : SourceRow()
    data class Item(val source: Source, val favorite: Boolean) : SourceRow()
}

object SourceFilter {
    /**
     * Favourites first, then each category in order. Rows only for sections with
     * matches; [query] matches store name or region, case-insensitively.
     */
    fun rows(
        sources: List<Source>,
        query: String,
        favorites: Set<String>,
        favoritesTitleRes: Int,
    ): List<SourceRow> {
        val q = query.trim().lowercase(Locale.ROOT)
        val matches = sources.filter {
            q.isEmpty() ||
                it.name.lowercase(Locale.ROOT).contains(q) ||
                (it.region?.lowercase(Locale.ROOT)?.contains(q) ?: false)
        }
        val result = mutableListOf<SourceRow>()
        val favMatches = matches.filter { it.name in favorites }
        if (favMatches.isNotEmpty()) {
            result += SourceRow.Header(favoritesTitleRes)
            favMatches.mapTo(result) { SourceRow.Item(it, true) }
        }
        for (cat in Category.entries) {
            val inCat = matches.filter { it.category == cat && it.name !in favorites }
            if (inCat.isNotEmpty()) {
                result += SourceRow.Header(cat.titleRes)
                inCat.mapTo(result) { SourceRow.Item(it, false) }
            }
        }
        return result
    }
}
