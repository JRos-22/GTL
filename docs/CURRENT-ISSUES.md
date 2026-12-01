# Current GTL – observed issues

Captured on Android (landscape, 2340×1080), opening the GTL from *Market → GTL* in Saffron.
These are what a player sees today; the [spec](SPEC.md) addresses each one.

## Pokémon tab

![Current Pokémon tab](img/current-pokemon-tab.png)

1. **Only one listing is visible at a time.** With 7 listings the table shows a single row and the
   player steps through them with `<` / `>` ("2-2 of 7").
2. **Text overlaps the row.** The pager line "Page 1 / 1 · 7 total" is drawn on top of the listing's
   own second line ("Lv.24").
3. **Tab labels are cut off:** "Sell Poke..", "My Listin..".
4. **IVs only as a total** ("90/186") plus a count of perfect IVs ("1x31"); the six values are not
   visible from the list.
5. **Search is limited** to species, nickname or OT; *Advanced* adds few criteria compared with
   what breeders and team builders need (individual IVs, nature, ability, moves, egg group…).
6. **The window uses about half of the screen** on a phone in landscape, leaving the rest unused.

## Item market

![Current item market](img/current-item-market.png)

7. **The market comes up empty** for a whole-market query: "No items match the whole-market discovery
   query", while the panel on the right asks to "Choose an item for its order book and sale history".
8. **The empty-state text is clipped** on the left edge of the panel ("No it|ems match…").

## Sell tab

![Current sell tab](img/current-sell-tab.png)

9. **Overlapping lines in the offer panel:** "Pikachu Lv.18 Lax" and "IV total 120/186 | 0 perfect"
   are drawn over "Current offers for Pikachu (this page)".
10. **The footer collides:** the help text "Choose a Pokemon, compare current offers, then review your
    price" runs into "You receive if sold".
11. **The escrow note is cut off** below the window ("Escrow until sold or cancelled: return b…").
12. **IV totals are truncated** in the list ("120/1..", "135/1..").
