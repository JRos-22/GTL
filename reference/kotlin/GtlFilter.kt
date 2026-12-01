// Reference implementation of the GTL search filter (filterState v2).
// Self-contained, no dependencies: copy the logic into the real server and adapt the types.
// Matches docs/SPEC.md §1.3 and schema/gtl-filter.schema.json.
package proposal.gtl

enum class Sort { NEWEST, PRICE_ASC, IV_TOTAL_DESC }
enum class HiddenAbility { ANY, ONLY, NONE }
enum class GenderFilter { ANY, M, F, N }
enum class HeldItemFilter { ANY, HAS, NONE }
enum class Region { Kanto, Johto, Hoenn, Sinnoh, Unova }

/** What the server knows about one active listing (only the fields search and display need). */
data class Listing(
    val listingId: Long,
    val species: Int,
    val speciesName: String,
    val nickname: String?,
    val ot: String,
    val level: Int,
    val gender: Char,                 // 'M', 'F' or 'N'
    val shiny: Boolean,
    val nature: String,
    val ability: String,
    val hiddenAbility: Boolean,
    val ivs: IntArray,                // HP, Atk, Def, SpA, SpD, Spe
    val evs: IntArray,
    val moves: List<String>,
    val eggGroups: List<String>,
    val femaleOnlySpecies: Boolean,
    val heldItemId: Int?,
    val originRegion: Region?,
    val price: Long,
    val createdAtEpoch: Long,
) {
    val ivTotal: Int get() = ivs.sum()
    val perfectIvs: Int get() = ivs.count { it == 31 }
}

data class GtlFilter(
    val text: String = "",
    val sort: Sort = Sort.NEWEST,
    val move: String = "",
    val nature: String? = null,
    val ability: String? = null,
    val hiddenAbility: HiddenAbility = HiddenAbility.ANY,
    val eggGroup: String? = null,
    val gender: GenderFilter = GenderFilter.ANY,
    val shinyOnly: Boolean = false,
    val hideFemaleOnlySpecies: Boolean = false,
    val heldItem: HeldItemFilter = HeldItemFilter.ANY,
    val ivMin: IntArray = IntArray(6) { 0 },
    val ivMax: IntArray = IntArray(6) { 31 },
    val perfectIvsMin: Int = 0,
    val ivTotalMin: Int = 0,
    val evMin: IntArray = IntArray(6) { 0 },
    val levelMin: Int = 1,
    val levelMax: Int = 100,
    val priceMin: Long? = null,
    val priceMax: Long? = null,
    val originRegion: Region? = null,
    val page: Int = 1,
    val pageSize: Int = 20,
) {
    /**
     * Server-side validation: clamp every number and cap text so a hostile or buggy client cannot
     * send out-of-range values. Never trust the client's filter as-is.
     */
    fun normalized(): GtlFilter {
        fun six(a: IntArray, max: Int, fill: Int) = IntArray(6) { i -> (a.getOrNull(i) ?: fill).coerceIn(0, max) }
        val lvMin = levelMin.coerceIn(1, 100)
        val lvMax = levelMax.coerceIn(1, 100)
        return copy(
            text = text.trim().take(MAX_TEXT),
            move = move.trim().take(MAX_MOVE),
            nature = nature?.takeIf { it in NATURES },
            ivMin = six(ivMin, 31, 0),
            ivMax = six(ivMax, 31, 31),
            perfectIvsMin = perfectIvsMin.coerceIn(0, 6),
            ivTotalMin = ivTotalMin.coerceIn(0, 186),
            evMin = six(evMin, 252, 0),
            levelMin = minOf(lvMin, lvMax),
            levelMax = maxOf(lvMin, lvMax),
            priceMin = priceMin?.coerceAtLeast(0),
            priceMax = priceMax?.coerceAtLeast(0),
            page = page.coerceAtLeast(1),
            pageSize = pageSize.coerceIn(1, MAX_PAGE_SIZE),
        )
    }

    /** True when the listing passes every filter (AND). Defaults never exclude anything. */
    fun matches(l: Listing): Boolean {
        if (text.isNotEmpty()) {
            val q = text.lowercase()
            val hay = listOfNotNull(l.speciesName, l.nickname, l.ot).joinToString(" ").lowercase()
            if (q !in hay) return false
        }
        if (move.isNotEmpty() && l.moves.none { it.lowercase().contains(move.lowercase()) }) return false
        if (nature != null && l.nature != nature) return false
        if (ability != null && l.ability != ability) return false
        when (hiddenAbility) {
            HiddenAbility.ONLY -> if (!l.hiddenAbility) return false
            HiddenAbility.NONE -> if (l.hiddenAbility) return false
            HiddenAbility.ANY -> {}
        }
        if (eggGroup != null && eggGroup !in l.eggGroups) return false
        if (gender != GenderFilter.ANY && l.gender != gender.name[0]) return false
        if (shinyOnly && !l.shiny) return false
        if (hideFemaleOnlySpecies && l.femaleOnlySpecies) return false
        when (heldItem) {
            HeldItemFilter.HAS -> if (l.heldItemId == null) return false
            HeldItemFilter.NONE -> if (l.heldItemId != null) return false
            HeldItemFilter.ANY -> {}
        }
        for (i in 0 until 6) {
            if (l.ivs[i] < ivMin[i] || l.ivs[i] > ivMax[i]) return false
            if (l.evs[i] < evMin[i]) return false
        }
        if (l.perfectIvs < perfectIvsMin) return false
        if (l.ivTotal < ivTotalMin) return false
        if (l.level < levelMin || l.level > levelMax) return false
        if (priceMin != null && l.price < priceMin) return false
        if (priceMax != null && l.price > priceMax) return false
        if (originRegion != null && l.originRegion != originRegion) return false
        return true
    }

    fun comparator(): Comparator<Listing> = when (sort) {
        Sort.NEWEST -> compareByDescending<Listing> { it.createdAtEpoch }.thenBy { it.listingId }
        Sort.PRICE_ASC -> compareBy<Listing> { it.price }.thenByDescending { it.createdAtEpoch }
        Sort.IV_TOTAL_DESC -> compareByDescending<Listing> { it.ivTotal }.thenBy { it.price }
    }

    companion object {
        const val MAX_TEXT = 32
        const val MAX_MOVE = 24
        const val MAX_PAGE_SIZE = 50
        val NATURES = setOf(
            "Adamant", "Bashful", "Bold", "Brave", "Calm", "Careful", "Docile", "Gentle", "Hardy", "Hasty",
            "Impish", "Jolly", "Lax", "Lonely", "Mild", "Modest", "Naive", "Naughty", "Quiet", "Quirky",
            "Rash", "Relaxed", "Sassy", "Serious", "Timid",
        )
    }
}

data class Page<T>(val page: Int, val pageSize: Int, val total: Int, val items: List<T>)

/** In-memory search: fine for a few thousand active listings. For more, use GtlQuery (SQL). */
fun search(all: Sequence<Listing>, raw: GtlFilter): Page<Listing> {
    val f = raw.normalized()
    val matched = all.filter(f::matches).sortedWith(f.comparator()).toList()
    val from = ((f.page - 1) * f.pageSize).coerceAtMost(matched.size)
    val to = (from + f.pageSize).coerceAtMost(matched.size)
    return Page(f.page, f.pageSize, matched.size, matched.subList(from, to))
}
