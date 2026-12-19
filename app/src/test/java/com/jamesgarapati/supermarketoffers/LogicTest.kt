package com.jamesgarapati.supermarketoffers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

class PlzTest {
    @Test fun acceptsRealPostalCodes() {
        listOf("20095", "10115", "80331", "01067", "99998").forEach { assertTrue(it, Plz.isValid(it)) }
    }

    @Test fun rejectsInvalidInput() {
        listOf("", "2009", "200950", "2009a", " 20095", "00123", "99999", "12 34").forEach {
            assertFalse("'$it'", Plz.isValid(it))
        }
    }
}

class ReminderScheduleTest {
    private val eight = LocalTime.of(8, 0)

    @Test fun fromMidweekGoesToNextMonday() {
        val wed = LocalDateTime.of(2026, 12, 16, 12, 0) // Wednesday
        assertEquals(LocalDateTime.of(2026, 12, 21, 8, 0), ReminderSchedule.next(wed, eight))
    }

    @Test fun mondayBeforeTimeIsSameDay() {
        val mon = LocalDateTime.of(2026, 12, 21, 7, 59)
        assertEquals(LocalDateTime.of(2026, 12, 21, 8, 0), ReminderSchedule.next(mon, eight))
    }

    @Test fun mondayAtOrAfterTimeIsNextWeek() {
        val monAt = LocalDateTime.of(2026, 12, 21, 8, 0)
        assertEquals(LocalDateTime.of(2026, 12, 28, 8, 0), ReminderSchedule.next(monAt, eight))
        val monLater = LocalDateTime.of(2026, 12, 21, 20, 0)
        assertEquals(LocalDateTime.of(2026, 12, 28, 8, 0), ReminderSchedule.next(monLater, eight))
    }

    @Test fun alwaysMondayAndInFuture() {
        var t = LocalDateTime.of(2026, 1, 1, 0, 0)
        repeat(24 * 14) {
            val n = ReminderSchedule.next(t, eight)
            assertEquals(DayOfWeek.MONDAY, n.dayOfWeek)
            assertTrue(n.isAfter(t))
            assertTrue(n.isBefore(t.plusDays(8)))
            t = t.plusHours(1)
        }
    }
}

class ShoppingListCodecTest {
    @Test fun roundTrip() {
        val items = listOf(ShoppingItem("Butter", false), ShoppingItem("Kaffee \"Bellarom\"", true))
        assertEquals(items, ShoppingListCodec.decode(ShoppingListCodec.encode(items)))
    }

    @Test fun emptyAndCorruptInputGiveEmptyList() {
        assertEquals(emptyList<ShoppingItem>(), ShoppingListCodec.decode(null))
        assertEquals(emptyList<ShoppingItem>(), ShoppingListCodec.decode(""))
        assertEquals(emptyList<ShoppingItem>(), ShoppingListCodec.decode("not json"))
        assertEquals(emptyList<ShoppingItem>(), ShoppingListCodec.decode("{\"t\":\"x\"}"))
    }

    @Test fun skipsBadEntriesKeepsGoodOnes() {
        val raw = """[{"t":"Milch","d":true}, 5, {"t":"  "}, {"d":true}, {"t":"Brot"}]"""
        assertEquals(
            listOf(ShoppingItem("Milch", true), ShoppingItem("Brot", false)),
            ShoppingListCodec.decode(raw)
        )
    }

    @Test fun cleanNormalisesInput() {
        assertEquals("Ritter Sport", ShoppingListCodec.clean("  Ritter   Sport \n"))
        assertNull(ShoppingListCodec.clean("   "))
        assertEquals(ShoppingListCodec.MAX_ITEM_LENGTH, ShoppingListCodec.clean("x".repeat(500))!!.length)
    }
}

class SourcesTest {
    @Test fun namesAreUnique() {
        val names = Sources.ALL.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test fun idsAreUnique() {
        val ids = Sources.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test fun urlsAreHttps() {
        Sources.ALL.forEach { assertTrue(it.url, it.url.startsWith("https://")) }
    }

    @Test fun everyCategoryHasAStore() {
        Category.entries.forEach { cat -> assertTrue(cat.name, Sources.ALL.any { it.category == cat }) }
    }
}

class SourceFilterTest {
    private val favTitle = -1

    @Test fun noQueryShowsEveryStoreOnce() {
        val items = SourceFilter.rows(Sources.ALL, "", emptySet(), favTitle).filterIsInstance<SourceRow.Item>()
        assertEquals(Sources.ALL.size, items.size)
    }

    @Test fun favouritesComeFirstAndAreNotDuplicated() {
        val rows = SourceFilter.rows(Sources.ALL, "", setOf("Lidl", "REWE"), favTitle)
        assertEquals(SourceRow.Header(favTitle), rows[0])
        assertEquals(listOf("Lidl", "REWE"), rows.drop(1).take(2).map { (it as SourceRow.Item).source.name })
        assertEquals(1, rows.count { it is SourceRow.Item && it.source.name == "Lidl" })
    }

    @Test fun favouritesMatchById() {
        val renamed = Sources.ALL.map { if (it.name == "Lidl") it.copy(name = "Lidl Deutschland", id = "Lidl") else it }
        val rows = SourceFilter.rows(renamed, "", setOf("Lidl"), favTitle)
        assertEquals("Lidl Deutschland", (rows[1] as SourceRow.Item).source.name)
    }

    @Test fun queryMatchesNameAndRegionCaseInsensitive() {
        fun names(q: String) = SourceFilter.rows(Sources.ALL, q, emptySet(), favTitle)
            .filterIsInstance<SourceRow.Item>().map { it.source.name }
        assertEquals(listOf("Lidl"), names("LIDL"))
        assertTrue(names("bayern").containsAll(listOf("V-Markt", "tegut", "Simmel")))
        assertTrue(names("zzz-no-match").isEmpty())
    }

    @Test fun noEmptySections() {
        val rows = SourceFilter.rows(Sources.ALL, "aldi", emptySet(), favTitle)
        rows.forEachIndexed { i, r ->
            if (r is SourceRow.Header) assertTrue(rows.getOrNull(i + 1) is SourceRow.Item)
        }
    }
}
