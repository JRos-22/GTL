# MonMMO – Global Trade Link redesign proposal

A player-made proposal for a new **Global Trade Link (GTL)** in MonMMO: easier to browse, much better
search, a real item market, and a few touches that only make sense in MonMMO.

**Try it:** open [`mockup/index.html`](mockup/index.html) in any browser (download the repo, double-click
the file). It is a clickable prototype with sample data; nothing in it talks to a server.

| Document | For |
|---|---|
| [`docs/CURRENT-ISSUES.md`](docs/CURRENT-ISSUES.md) | What is wrong with today's GTL, with screenshots |
| [`docs/SPEC.md`](docs/SPEC.md) | Every screen, filter and rule of the proposal, with acceptance criteria |
| [`docs/PROTOCOL.md`](docs/PROTOCOL.md) | What the client already has, and the server data each feature needs |
| [`mockup/`](mockup/) | The interactive prototype |

## Why

Today's GTL works, but it is hard to use: it shows **one listing at a time**, several labels overlap or
are cut off, the item market comes up empty, and you can only search by species, nickname or OT plus
an IV total. Players who breed or build teams need to search by individual IVs, nature, ability and moves.

## What the proposal adds

**Pokémon listings**
- A full-width table: icon, name, gender, level, nature, the **six IVs as separate coloured cells**
  (31 / 25–30 / 0 stand out), IV total, region of origin, price, time left, Buy.
- Sort by newest, lowest price or best IVs; free-text search by species, nickname or OT.
- **Advanced search** with saveable templates:
  move known, nature, ability, hidden ability, egg group, gender, shiny, hide female-only species,
  held item, per-stat IV **minimum and maximum**, "at least N perfect IVs", IV total,
  per-stat EV minimum, level range, price range, region of origin.
- Tap the **icon** for a quick card: types, OT, HP, ability, nature, held item, IVs, EVs, moves.
- Tap the **nature** to see what it does (e.g. *Timid: +10% Speed, −10% Attack*).
- A **price check** on every listing: good deal / fair / above the 7-day average for that species.
- Purchase confirmation with balance before and after, and the warnings MonMMO already has
  (a traded Pokémon that will not obey with your badges; Nuzlocke / Soullink characters can't trade).

**Item market**
- Best price, stock and **1 h / 24 h / 7 d price change** per item, filterable by category.
- Per item: a 30-day **price chart**, the **order book** (price levels and quantity), a quantity
  picker that fills from the cheapest offers, and the total before buying.

**Selling, listings and history**
- Sell from party or PC with the market for that species beside it (listed now, lowest, 7-day
  average), the listing fee and what you receive.
- My listings: active, sold (with **Claim**), expired (return to PC).
- Trade log of everything bought, sold, listed and claimed.

**MonMMO touches** (not copied from any other game)
- The panel takes the **accent colour of the region** you are in (Kanto, Johto, Hoenn, Sinnoh, Unova).
- Every Pokémon shows its **region of origin**, and you can filter by it.
- The in-game clock and season sit in the header, and listings about to end are flagged.

## About the art

The prototype uses coloured initials instead of Pokémon and item icons on purpose: those icons come
from the ROMs, so they are not published here. In the game the GTL would use the icons the bake
already produces (`baked/ui/icons/mon`, `baked/ui/icons/item`).

## Status

This is a proposal only. It changes nothing in the game and needs the MonMMO team to implement it
on both the client and the server. Feedback and questions are welcome in the issues.
