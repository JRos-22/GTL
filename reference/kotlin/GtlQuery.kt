// Reference SQL builder for GtlFilter, against reference/sql/gtl-schema.sql.
// Every user value goes in as a bound parameter; only column names (fixed here) are concatenated.
package proposal.gtl

data class SqlQuery(val sql: String, val params: List<Any?>)

object GtlQuery {
    private val IV_COLS = listOf("iv_hp", "iv_atk", "iv_def", "iv_spa", "iv_spd", "iv_spe")
    private val EV_COLS = listOf("ev_hp", "ev_atk", "ev_def", "ev_spa", "ev_spd", "ev_spe")

    /** Builds (page query, count query) for an already-normalized filter. */
    fun build(raw: GtlFilter): Pair<SqlQuery, SqlQuery> {
        val f = raw.normalized()
        val where = mutableListOf("l.status = 'ACTIVE'")
        val p = mutableListOf<Any?>()

        if (f.text.isNotEmpty()) {
            where += "(lower(l.species_name) LIKE ? OR lower(coalesce(l.nickname, '')) LIKE ? OR lower(l.ot) LIKE ?)"
            val like = "%" + escapeLike(f.text.lowercase()) + "%"
            p += like; p += like; p += like
        }
        if (f.move.isNotEmpty()) {
            // Prefix match on a fixed move-name list keeps this indexable.
            where += "EXISTS (SELECT 1 FROM gtl_listing_move m WHERE m.listing_id = l.listing_id AND lower(m.move_name) LIKE ?)"
            p += escapeLike(f.move.lowercase()) + "%"
        }
        f.nature?.let { where += "l.nature = ?"; p += it }
        f.ability?.let { where += "l.ability = ?"; p += it }
        when (f.hiddenAbility) {
            HiddenAbility.ONLY -> where += "l.hidden_ability = TRUE"
            HiddenAbility.NONE -> where += "l.hidden_ability = FALSE"
            HiddenAbility.ANY -> {}
        }
        f.eggGroup?.let {
            where += "EXISTS (SELECT 1 FROM species_egg_group e WHERE e.species = l.species AND e.egg_group = ?)"
            p += it
        }
        if (f.gender != GenderFilter.ANY) { where += "l.gender = ?"; p += f.gender.name }
        if (f.shinyOnly) where += "l.shiny = TRUE"
        if (f.hideFemaleOnlySpecies) where += "l.female_only_species = FALSE"
        when (f.heldItem) {
            HeldItemFilter.HAS -> where += "l.held_item_id IS NOT NULL"
            HeldItemFilter.NONE -> where += "l.held_item_id IS NULL"
            HeldItemFilter.ANY -> {}
        }
        for (i in 0 until 6) {
            if (f.ivMin[i] > 0) { where += "l.${IV_COLS[i]} >= ?"; p += f.ivMin[i] }
            if (f.ivMax[i] < 31) { where += "l.${IV_COLS[i]} <= ?"; p += f.ivMax[i] }
            if (f.evMin[i] > 0) { where += "l.${EV_COLS[i]} >= ?"; p += f.evMin[i] }
        }
        if (f.perfectIvsMin > 0) { where += "l.perfect_ivs >= ?"; p += f.perfectIvsMin }
        if (f.ivTotalMin > 0) { where += "l.iv_total >= ?"; p += f.ivTotalMin }
        if (f.levelMin > 1) { where += "l.level >= ?"; p += f.levelMin }
        if (f.levelMax < 100) { where += "l.level <= ?"; p += f.levelMax }
        f.priceMin?.let { where += "l.price >= ?"; p += it }
        f.priceMax?.let { where += "l.price <= ?"; p += it }
        f.originRegion?.let { where += "l.origin_region = ?"; p += it.name }

        val order = when (f.sort) {
            Sort.NEWEST -> "l.created_at DESC, l.listing_id"
            Sort.PRICE_ASC -> "l.price ASC, l.created_at DESC"
            Sort.IV_TOTAL_DESC -> "l.iv_total DESC, l.price ASC"
        }
        val whereSql = where.joinToString(" AND ")
        val page = SqlQuery(
            "SELECT l.* FROM gtl_listing l WHERE $whereSql ORDER BY $order LIMIT ? OFFSET ?",
            p + listOf(f.pageSize, (f.page - 1) * f.pageSize),
        )
        val count = SqlQuery("SELECT count(*) FROM gtl_listing l WHERE $whereSql", p.toList())
        return page to count
    }

    private fun escapeLike(s: String) = s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_")
}
