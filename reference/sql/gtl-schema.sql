-- Reference schema for filtered GTL search (PostgreSQL flavour; adapt types to the real database).
-- Denormalises onto the listing row everything the filters use, so searches stay index-friendly.

CREATE TABLE gtl_listing (
    listing_id          BIGINT PRIMARY KEY,
    status              TEXT NOT NULL DEFAULT 'ACTIVE',   -- ACTIVE, SOLD, EXPIRED, CANCELLED, CLAIMED
    seller_id           BIGINT NOT NULL,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT now(),
    ends_at             TIMESTAMPTZ NOT NULL,
    price               BIGINT NOT NULL CHECK (price >= 0),

    species             INT NOT NULL,
    species_name        TEXT NOT NULL,
    nickname            TEXT,
    ot                  TEXT NOT NULL,
    level               SMALLINT NOT NULL CHECK (level BETWEEN 1 AND 100),
    gender              CHAR(1) NOT NULL CHECK (gender IN ('M', 'F', 'N')),
    shiny               BOOLEAN NOT NULL DEFAULT FALSE,
    nature              TEXT NOT NULL,
    ability             TEXT NOT NULL,
    hidden_ability      BOOLEAN NOT NULL DEFAULT FALSE,
    female_only_species BOOLEAN NOT NULL DEFAULT FALSE,
    held_item_id        INT,
    origin_region       TEXT CHECK (origin_region IN ('Kanto', 'Johto', 'Hoenn', 'Sinnoh', 'Unova')),

    iv_hp  SMALLINT NOT NULL, iv_atk SMALLINT NOT NULL, iv_def SMALLINT NOT NULL,
    iv_spa SMALLINT NOT NULL, iv_spd SMALLINT NOT NULL, iv_spe SMALLINT NOT NULL,
    iv_total    SMALLINT GENERATED ALWAYS AS (iv_hp + iv_atk + iv_def + iv_spa + iv_spd + iv_spe) STORED,
    perfect_ivs SMALLINT GENERATED ALWAYS AS (
        (iv_hp = 31)::int + (iv_atk = 31)::int + (iv_def = 31)::int + (iv_spa = 31)::int + (iv_spd = 31)::int + (iv_spe = 31)::int) STORED,

    ev_hp  SMALLINT NOT NULL DEFAULT 0, ev_atk SMALLINT NOT NULL DEFAULT 0, ev_def SMALLINT NOT NULL DEFAULT 0,
    ev_spa SMALLINT NOT NULL DEFAULT 0, ev_spd SMALLINT NOT NULL DEFAULT 0, ev_spe SMALLINT NOT NULL DEFAULT 0
);

CREATE TABLE gtl_listing_move (
    listing_id BIGINT NOT NULL REFERENCES gtl_listing(listing_id) ON DELETE CASCADE,
    slot       SMALLINT NOT NULL CHECK (slot BETWEEN 1 AND 4),
    move_name  TEXT NOT NULL,
    PRIMARY KEY (listing_id, slot)
);

-- Static data: egg groups per species (two rows for species with two groups).
CREATE TABLE species_egg_group (
    species   INT NOT NULL,
    egg_group TEXT NOT NULL,
    PRIMARY KEY (species, egg_group)
);

-- Indexes for the common filters and sorts (active listings only).
CREATE INDEX gtl_active_created  ON gtl_listing (created_at DESC)  WHERE status = 'ACTIVE';
CREATE INDEX gtl_active_price    ON gtl_listing (price)            WHERE status = 'ACTIVE';
CREATE INDEX gtl_active_ivtotal  ON gtl_listing (iv_total DESC)    WHERE status = 'ACTIVE';
CREATE INDEX gtl_active_species  ON gtl_listing (species, price)   WHERE status = 'ACTIVE';
CREATE INDEX gtl_active_nature   ON gtl_listing (nature)           WHERE status = 'ACTIVE';
CREATE INDEX gtl_active_perfect  ON gtl_listing (perfect_ivs)      WHERE status = 'ACTIVE';
CREATE INDEX gtl_move_name       ON gtl_listing_move (lower(move_name) text_pattern_ops);

-- Completed sales feed the 7-day averages (price check, Sell tab).
CREATE TABLE gtl_sale (
    sale_id    BIGSERIAL PRIMARY KEY,
    listing_id BIGINT NOT NULL,
    species    INT NOT NULL,
    price      BIGINT NOT NULL,
    sold_at    TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX gtl_sale_species_time ON gtl_sale (species, sold_at DESC);

-- Per-species market stats, refreshed every few minutes (schema/species-market.schema.json).
CREATE MATERIALIZED VIEW gtl_species_market AS
SELECT s.species,
       (SELECT count(*) FROM gtl_listing l WHERE l.species = s.species AND l.status = 'ACTIVE') AS listed_now,
       (SELECT min(price) FROM gtl_listing l WHERE l.species = s.species AND l.status = 'ACTIVE') AS lowest_price,
       round(avg(s.price)) AS avg_price_7d,
       now() AS updated_at
FROM gtl_sale s
WHERE s.sold_at > now() - interval '7 days'
GROUP BY s.species;
-- REFRESH MATERIALIZED VIEW gtl_species_market;  -- e.g. every 5 minutes
