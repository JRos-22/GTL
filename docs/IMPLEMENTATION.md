# Implementation guide (server + client)

A suggested path for the MonMMO team. It assumes nothing about the server beyond what the client
shows (Kotlin, a `GtlSearchFilterPacket(filterState…)`, paged listings, an order book and price
history). Adapt names and storage to the real code; the [reference code](../reference/) shows the
logic, not a drop-in module.

## Phase 1 – fix today's screen (client only, no protocol change)

Low risk, high value; can ship on its own.

1. Show 7+ listings at once instead of one row per page, with a numbered page bar under the table
   (‹ Previous · 1 2 3 … · Next ›, "Showing 21–40 of 237"); see [SPEC.md §1.1](SPEC.md#11-table).
2. Fix the overlaps listed in [CURRENT-ISSUES.md](CURRENT-ISSUES.md) (pager over row, help text over
   "You receive", escrow note outside the window, clipped empty state, truncated IV totals and tabs).
3. Show the six IVs as separate cells (the client already has them for the detail view).
4. Use the bake's icons: `ui/icons/mon/<dex>`, `ui/icons/item/<id>`.

## Phase 2 – richer search (server + client)

### 2.1 Extend the filter
Replace/extend `filterState` with the fields in
[`schema/gtl-filter.schema.json`](../schema/gtl-filter.schema.json). Every field is optional and a
field at its default does not filter, so **old clients keep working** (they simply don't send the new
fields). Version it (`"v": 2`) so the server can tell.

### 2.2 Validate on the server (never trust the client)
Clamp every number (IVs 0–31, EVs 0–252, level 1–100, perfect 0–6, page size ≤ 50), cap the move
text (the client already has "normalized GTL query is too long"), and reject unknown enum values.
See `GtlFilter.normalized()` in [`reference/kotlin/GtlFilter.kt`](../reference/kotlin/GtlFilter.kt).

### 2.3 Query
Two workable approaches; pick by listing volume:

- **SQL** (recommended once there are many listings): denormalise what filters need onto the listing
  row (six IV columns, IV total, perfect-IV count, six EV columns, nature, ability, hidden flag,
  gender, shiny, level, price, origin region, held item, female-only flag) plus a small join table
  for moves and one for egg groups. See [`reference/sql/gtl-schema.sql`](../reference/sql/gtl-schema.sql)
  and `GtlQuery.kt` for a parameterised query builder (no string concatenation of user input).
- **In memory** (fine for a few thousand active listings): keep active listings in memory and apply
  `GtlFilter.matches(listing)`; sort and page the result.

Return the **total count** with every page so the client can show "Show N results" and page numbers.

### 2.4 Listing payload
Send what the table and quick card need: [`schema/gtl-listing.schema.json`](../schema/gtl-listing.schema.json).
New compared with today (probably): `evs`, `moves`, `hiddenAbility`, `originRegion`.
`originRegion` can be derived once, when the Pokémon is caught, from its met location.

### 2.5 Templates (optional)
Store per account: name + filter JSON, a handful per player (e.g. max 10). Pure convenience; can also
live only on the client.

## Phase 3 – market data

1. **Per-species stats** for the price check and the Sell tab:
   [`schema/species-market.schema.json`](../schema/species-market.schema.json).
   Compute from completed sales (7-day average) and active listings (count, lowest). Cache and
   refresh every few minutes; it does not need to be live.
2. **Item list** with best price, stock and 1 h / 24 h / 7 d change:
   [`schema/item-market.schema.json`](../schema/item-market.schema.json). The change is computed
   from the existing `GtlPriceHistoryPoint` series.
3. **Order book fill**: when buying N units, take the cheapest offers first; keep today's rule that
   the purchase is limited to what is listed at that moment. `fillCheapestFirst()` in
   [`GtlMarket.kt`](../reference/kotlin/GtlMarket.kt).

## Phase 4 – UI polish

Quick card on icon tap, nature tooltip, purchase confirmation with balance after and the existing
obedience and Nuzlocke/Soullink notices, My listings with Claim, Trade log, region accent colour.
All client-side once the data above is available. The [mockup](../mockup/index.html) is the reference.

## Security and abuse notes

- The server stays the only authority on price, balance, ownership and purchase; the client only
  displays. Purchases must re-check the listing still exists at the expected price.
- Rate-limit searches per account (e.g. a few per second) since filtered queries cost more.
- Index the columns used most (price, species, IV total, perfect count, nature, created time).
- Free-text move search: match against a fixed list of move names (exact or prefix) instead of
  arbitrary `LIKE '%…%'` on large tables.

## Testing

The acceptance cases in [SPEC.md](SPEC.md) are written so they can become unit tests. The reference
tests in [`reference/kotlin/GtlFilterTest.kt`](../reference/kotlin/GtlFilterTest.kt) cover them with
the same sample listings the mockup uses.
