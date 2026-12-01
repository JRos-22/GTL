# GTL redesign – functional specification

The [mockup](../mockup/index.html) is the visual reference. This document is the source of truth for
behaviour. "Must" items are needed for the feature to make sense; "Should" items are strongly
recommended; "Could" items are nice to have.

## 0. Layout

- **Must** open full screen (minus the existing HUD) on a phone in landscape. Target design size:
  1280×640 logical px, scaling with the screen.
- **Must** have five tabs with labels that never truncate: **Pokémon · Item market · Sell ·
  My listings · Trade log**. Header shows the GTL title, the current region, the in-game clock and
  season, and the player's balance.
- **Must**: no text may overlap other text or leave the window at any supported resolution
  (see [CURRENT-ISSUES.md](CURRENT-ISSUES.md) items 2, 8–12).
- **Should** tint accents (active tab, primary buttons) with the colour of the region the player is in:
  Kanto `#E5735E`, Johto `#D9B46A`, Hoenn `#4FB3A9`, Sinnoh `#8FA3E8`, Unova `#B7BCC6`.
- **Must** keep touch targets ≥ 44 px and keep text contrast ≥ 4.5:1.

## 1. Pokémon listings

### 1.1 Table
Each row: icon (from `baked/ui/icons/mon`), name or nickname with species underneath, gender symbol,
shiny badge, level, nature, **six IV cells** (HP Atk Def SpA SpD Spe), IV total, region of origin,
price, price-check badge, time left, **Buy**.

- **Must** show at least 7 rows at once (current behaviour of one row per page is the main problem
  to fix), with vertical scrolling inside the page.
- **Must** page the results with a bar under the table, never on top of a row:
  **‹ Previous · 1 2 3 … 12 · Next ›** and "Showing 21–40 of 237".
  - Page size 20 by default; **Should** offer 10 / 20 / 50.
  - Previous is disabled on page 1 and Next on the last page; page numbers come from the `total`
    the server returns (`ceil(total / pageSize)`).
  - Changing any filter, the sort or the search text goes back to page 1.
  - If a page comes back empty because listings sold meanwhile, go to the new last page.
  - Buying, cancelling or claiming refreshes the current page, not page 1.
- **Must** colour IV cells so they are distinguishable by lightness, not hue alone:
  31 = gold, 25–30 = teal, 0 = red, others neutral.
- **Should** show "Ends in N h" in a warning colour when a listing has < 6 hours left.
- Summary line: number of results, shiny count, lowest price, average price (for the current results).

### 1.2 Sorting and search
- **Must** sort by: Newest, Lowest price, Best IVs (IV total, descending).
- **Must** search text across species, nickname and OT (case-insensitive, substring).

### 1.3 Advanced search
All filters combine with **AND**. A filter at its default value does not filter.

| Filter | Control | Matches when |
|---|---|---|
| Knows the move | text | any of the Pokémon's 4 moves contains the text (case-insensitive) |
| Nature | list of all 25 natures, each showing its effect | nature equals the choice |
| Ability | list | ability equals the choice |
| Hidden ability | Any / Hidden only / Not hidden | ability is / is not the species' hidden ability |
| Egg group | list | either of the species' egg groups equals the choice |
| Gender | Any / Male / Female / Genderless | gender equals the choice |
| Shiny only | toggle | Pokémon is shiny |
| Hide female-only species | toggle | species is not female-only (for breeders) |
| Held item | Any / Has item / No item | |
| IV minimum, per stat | number 0–31 with − / + | IV ≥ value (0 = ignore) |
| IV maximum, per stat | number 0–31 | IV ≤ value (31 = ignore) |
| Perfect IVs, at least | stepper 0–6 | number of IVs equal to 31 ≥ value |
| IV total, at least | number 0–186 | sum of IVs ≥ value |
| EV minimum, per stat | number 0–252 | EV ≥ value |
| Level from / to | numbers 1–100 | inclusive range |
| Price from / to | numbers | inclusive range |
| Region of origin | All / Kanto / Johto / Hoenn / Sinnoh / Unova | region the Pokémon was caught in |

- **Must** show the live result count on the confirm button ("Show 12 results").
- **Must** have **Clear all**.
- **Should** let players save the current filters as a named **template** and re-apply it in one tap
  (stored per account). Example templates: "Atk 28+ & Spe 28+", "2+ perfect IVs".

Acceptance example: with Atk min 28 and Spe min 28 and everything else default, a Pokémon with
Atk 31 / Spe 30 is shown; one with Atk 31 / Spe 27 is not.

### 1.4 Quick info and nature help
- **Must**: tapping a listing's icon opens a card with level, name, types, OT, HP, ability, nature,
  held item, IVs (coloured), EVs with total out of 510, and the four moves, plus a Buy button.
- **Must**: tapping the nature shows its effect, e.g. "Timid · +10% Speed · −10% Attack";
  neutral natures say so.
- **Should**: selecting a row fills a side panel with IV bars, item, OT, where it was caught and the
  price comparison against the 7-day average for that species.

### 1.5 Price check
For each listing compare price with the species' 7-day average sale price:
≤ 85 % → "Good deal", ≥ 120 % → "Above average", otherwise "Fair price".
(Thresholds are suggestions.)

### 1.6 Purchase confirmation
- **Must** show price, balance now and balance after; disable "Buy" when the balance is too low.
- **Must** show the obedience warning when the level is above what the player's badges allow, and
  the Nuzlocke / Soullink notice the client already has ("No trading, no GTL…").
- On success: deduct the balance, remove the listing, add a Trade log entry.

## 2. Item market
- **Must** list items with best (lowest) price, stock, and change over **1 h, 24 h and 7 days**,
  shown as ▲ / ▼ plus a colour that also differs in lightness.
- **Must** filter by category: All, Medicine, Battle item, Poké Ball, Held item, TM, Berry
  (the categories the current "Sell items" screen already uses).
- **Must**, for the selected item: 30-day price chart with low / average / high, the order book
  (price level → quantity listed), a quantity picker, the total that fills from the cheapest
  offers first, and the balance after.
- **Must** keep the current rule shown today: "If the number of items listed changes, your purchase
  will be limited to the amount listed with the average price above."

## 3. Sell
- **Must** pick from party or PC (current "Source: ALL") with search.
- **Must** show, for the chosen species: how many are listed now, the lowest price and the 7-day average.
- **Must** show the unit price input, the listing fee, what the player receives if sold, and the
  listing duration and what happens if it does not sell.
- **Should** show the price-check badge for the price being typed.

## 4. My listings
- **Must** list the player's listings with price, status (Active, Sold, Expired, Claimed) and time left.
- **Must** offer the right action per status: Cancel (active), **Claim** (sold, money waiting),
  Return to PC (expired). Show a badge on the tab when something can be claimed.

## 5. Trade log
- **Must** record bought, sold, listed and claimed events with time, description and amount
  (+ received / − paid or fee).

## Out of scope
Anything that changes trading rules, fees or anti-cheat. The proposal only changes how existing
GTL data is searched and presented, plus the extra data listed in [PROTOCOL.md](PROTOCOL.md).
