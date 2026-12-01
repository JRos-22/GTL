// Acceptance tests for the reference filter and market helpers (kotlin.test).
// Sample listings are the same ones the mockup uses.
package proposal.gtl

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GtlFilterTest {
    private fun mon(
        id: Long, name: String, ivs: List<Int>, nature: String = "Hardy", level: Int = 10, gender: Char = 'M',
        ability: String = "Static", hidden: Boolean = false, moves: List<String> = emptyList(), evs: List<Int> = List(6) { 0 },
        egg: List<String> = listOf("Field"), femaleOnly: Boolean = false, item: Int? = null, region: Region = Region.Kanto,
        price: Long = 1000, shiny: Boolean = false,
    ) = Listing(id, 0, name, null, "OT", level, gender, shiny, nature, ability, hidden, ivs.toIntArray(), evs.toIntArray(),
        moves, egg, femaleOnly, item, region, price, id)

    private val gyarados = mon(9, "Gyarados", listOf(28, 31, 22, 4, 25, 30), "Adamant", 41, ability = "Moxie", hidden = true,
        moves = listOf("Waterfall", "Dragon Dance", "Ice Fang", "Earthquake"), evs = listOf(4, 252, 0, 0, 0, 252), egg = listOf("Water 2", "Dragon"), item = 234, region = Region.Johto, price = 24000)
    private val pikachu = mon(8, "Pikachu", listOf(31, 20, 14, 28, 9, 31), "Lax", 18,
        moves = listOf("Thunderbolt", "Quick Attack", "Thunder Wave", "Iron Tail"), egg = listOf("Field", "Fairy"), item = 236, price = 12500)
    private val totodile = mon(7, "Totodile", listOf(28, 31, 25, 6, 22, 27), "Adamant", 12, egg = listOf("Monster", "Water 1"), region = Region.Johto, price = 9800)
    private val mankey = mon(5, "Mankey", listOf(30, 31, 18, 2, 20, 31), "Jolly", 24, price = 6200)
    private val bidoof = mon(2, "Bidoof", listOf(31, 31, 4, 10, 12, 11), "Hasty", 3, region = Region.Sinnoh, price = 100)
    private val nidoranF = mon(3, "Nidoran F", listOf(20, 14, 18, 9, 22, 7), "Gentle", 24, gender = 'F', femaleOnly = true, egg = listOf("Monster", "Field"))
    private val all = listOf(gyarados, pikachu, totodile, mankey, bidoof, nidoranF)

    private fun names(f: GtlFilter) = search(all.asSequence(), f).items.map { it.speciesName }.toSet()

    @Test fun defaultsFilterNothing() = assertEquals(all.size, search(all.asSequence(), GtlFilter()).total)

    @Test fun atk28AndSpe28() {   // SPEC §1.3 acceptance example
        val f = GtlFilter(ivMin = intArrayOf(0, 28, 0, 0, 0, 28))
        assertEquals(setOf("Gyarados", "Mankey"), names(f))   // Totodile has Spe 27, Bidoof Spe 11
    }

    @Test fun ivMaxExcludesHigher() = assertEquals(setOf("Nidoran F"), names(GtlFilter(ivMax = intArrayOf(20, 20, 31, 31, 31, 31))))
    @Test fun moveSubstring() = assertEquals(setOf("Pikachu"), names(GtlFilter(move = "thunder")))
    @Test fun nature() = assertEquals(setOf("Mankey"), names(GtlFilter(nature = "Jolly")))
    @Test fun hiddenAbilityOnly() = assertEquals(setOf("Gyarados"), names(GtlFilter(hiddenAbility = HiddenAbility.ONLY)))
    @Test fun eggGroup() = assertEquals(setOf("Totodile", "Nidoran F"), names(GtlFilter(eggGroup = "Monster")))
    @Test fun perfectIvs() = assertEquals(setOf("Pikachu", "Mankey", "Bidoof"), names(GtlFilter(perfectIvsMin = 2)))
    @Test fun evMin() = assertEquals(setOf("Gyarados"), names(GtlFilter(evMin = intArrayOf(0, 200, 0, 0, 0, 0))))
    @Test fun hideFemaleOnly() = assertTrue("Nidoran F" !in names(GtlFilter(hideFemaleOnlySpecies = true)))
    @Test fun heldItem() = assertEquals(setOf("Gyarados", "Pikachu"), names(GtlFilter(heldItem = HeldItemFilter.HAS)))
    @Test fun region() = assertEquals(setOf("Gyarados", "Totodile"), names(GtlFilter(originRegion = Region.Johto)))
    @Test fun levelAndPrice() = assertEquals(setOf("Pikachu", "Totodile"), names(GtlFilter(levelMin = 10, levelMax = 20, priceMax = 13000)))

    @Test fun sortLowestPrice() {
        val page = search(all.asSequence(), GtlFilter(sort = Sort.PRICE_ASC))
        assertEquals("Bidoof", page.items.first().speciesName)
    }

    @Test fun normalizeClampsHostileInput() {
        val f = GtlFilter(ivMin = intArrayOf(99, -5, 0, 0, 0, 0), pageSize = 10_000, levelMin = 80, levelMax = 10, move = "x".repeat(500)).normalized()
        assertEquals(31, f.ivMin[0]); assertEquals(0, f.ivMin[1])
        assertEquals(GtlFilter.MAX_PAGE_SIZE, f.pageSize)
        assertEquals(10, f.levelMin); assertEquals(80, f.levelMax)
        assertEquals(GtlFilter.MAX_MOVE, f.move.length)
    }

    @Test fun pagingReportsTotal() {
        val page = search(all.asSequence(), GtlFilter(pageSize = 2, page = 2))
        assertEquals(all.size, page.total); assertEquals(2, page.items.size)
    }
}

class GtlMarketTest {
    @Test fun feeMatchesTodaysScreen() = assertEquals(25L, listingFee(1000))          // ¥1,000 -> receive ¥975
    @Test fun priceCheckBands() {
        assertEquals(PriceCheck.GOOD_DEAL, priceCheck(8000, 10000))
        assertEquals(PriceCheck.FAIR, priceCheck(10000, 10000))
        assertEquals(PriceCheck.ABOVE_AVERAGE, priceCheck(12500, 10000))
        assertEquals(PriceCheck.NO_DATA, priceCheck(100, null))
    }
    @Test fun fillCheapestFirstAndLimitToStock() {
        val book = listOf(Offer(1580, 13), Offer(1570, 5), Offer(1590, 9))
        val f = fillCheapestFirst(book, 7)
        assertEquals(7, f.bought); assertEquals(5 * 1570L + 2 * 1580L, f.total)
        assertEquals(27, fillCheapestFirst(book, 100).bought)                      // limited to what is listed
    }
    @Test fun percentChange() {
        val h = listOf(0L to 100L, 3600L to 110L, 7200L to 121L)
        assertEquals(10.0, percentChange(h, 7200L, 3600L)!!, 1e-9)
    }
}
