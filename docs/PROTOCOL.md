# What already exists, and what the server would need

Notes for the MonMMO team, from reading the strings of the current Android client (no code was
modified). Names are as they appear in the client; field lists are partial.

## Already in the client

| Area | Packets / types seen |
|---|---|
| Session & window | `GtlOpenSessionPacket(entryKindId…)`, `GtlWindow(open…)`, `GtlWindowPushPacket(open…)`, `GtlResult(code…)`, `GtlResultPacket(code…)` |
| Pokémon listings | `GtlBrowseRequestPacket(page…)`, `GtlListingSearchPacket(searchId…)`, **`GtlSearchFilterPacket(filterState…)`**, `GtlListingPagePacket(page…)`, `GtlListingsPagePacket(page…)`, `GtlListingRecord(listingId…)`, `GtlPage(page…)` |
| Item market | `GtlItemQuery(page…)`, `GtlItemCatalog(page…)`, `GtlItemCatalogEntry(itemId…)`, `GtlItemMarket(book…)`, `GtlItemMarketPacket(itemType…)`, **`GtlItemOrderBook(itemId…)`**, **`GtlItemDepth(unitPrice…)`**, `GtlMarketEntry(price…)` |
| Price history | **`GtlPriceHistoryPacket(itemType…)`**, **`GtlPriceHistoryPoint(timestampSeconds…)`**, `GtlItemHistory(itemId…)`, `GtlItemHistoryPoint(timestampSeconds…)` |
| Actions | `GtlCreateListingPacket(categoryIndex…)`, `GtlListingActionPacket(entryKindId…)`, `GtlListingCancelPacket(listingId…)`, `GtlPurchasePacket(entryKindId…)`, `GtlConfirmPurchasePacket(listingEntityId…)` |
| Rules / messages | "No trading, no GTL. This character stays a Nuzlocke character." (and Soullink), "normalized GTL query is too long", "the Global Trade Link is not available in this run" |

So the order book, price history and a filter state already exist: much of the item market and
search work may be UI plus extending `filterState`.

## Data each feature needs

### Pokémon listing record
Fields the table, quick card and filters need per listing:

```json
{
  "listingId": 123,
  "species": 25, "nickname": "Zap", "level": 18, "gender": "M", "shiny": false,
  "nature": "Lax", "ability": "Static", "hiddenAbility": false,
  "ivs": [31, 20, 14, 28, 9, 31],
  "evs": [0, 12, 0, 30, 0, 44],
  "moves": ["Thunderbolt", "Quick Attack", "Thunder Wave", "Iron Tail"],
  "heldItemId": 236, "ot": "JRos", "hpCurrent": 47, "hpMax": 47,
  "originRegion": "Kanto",
  "price": 12500, "endsAtEpoch": 1796140000
}
```

Probably not sent in listings today (please check): `evs` and `moves` (quick card, EV and move
filters), `hiddenAbility` (hidden-ability filter) and `originRegion` (region tag and filter; it can
be derived from the met location the client already models as `metLocation`).

### Search filter (`filterState`)
All fields optional; absent = no filter. Server applies them with AND.

```json
{
  "text": "pika",
  "sort": "newest | price_asc | iv_total_desc",
  "move": "thunderbolt",
  "nature": "Timid",
  "ability": "Static",
  "hiddenAbility": "any | only | none",
  "eggGroup": "Field",
  "gender": "any | M | F | N",
  "shinyOnly": true,
  "hideFemaleOnlySpecies": true,
  "heldItem": "any | has | none",
  "ivMin": [0, 28, 0, 0, 0, 28],
  "ivMax": [31, 31, 31, 31, 31, 31],
  "perfectIvsMin": 2,
  "ivTotalMin": 150,
  "evMin": [0, 0, 0, 0, 0, 0],
  "levelMin": 1, "levelMax": 100,
  "priceMin": 0, "priceMax": 10000,
  "originRegion": "Johto",
  "page": 1, "pageSize": 20
}
```

Suggested server limits: page size ≤ 50, `move` text ≤ 24 chars (the client already caps query length).
Response should include the total count so the client can show "Show N results" and pages.

### Per-species market stats (price check, Sell tab)
`{ "species": 25, "listedNow": 3, "lowestPrice": 9800, "avgPrice7d": 10000 }`

### Item market
Per item in the list: `bestPrice`, `stock`, `change1h`, `change24h`, `change7d` (percent).
Per selected item: the existing order book (`GtlItemOrderBook` / `GtlItemDepth`) and 30 days of
`GtlPriceHistoryPoint`.

### Templates (optional)
Saved per account: `{ "name": "Atk 28+ & Spe 28+", "filter": { …filterState… } }`.

## Assets
Use the bake's own icons: `ui/icons/mon/<dex>` for Pokémon and `ui/icons/item/<id>` for items.
No new art is required; the mockup's coloured initials are placeholders only.
