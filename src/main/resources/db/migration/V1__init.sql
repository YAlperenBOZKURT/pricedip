-- PriceDip initial schema.
-- Schema is owned by Flyway; the app runs with ddl-auto=validate.

CREATE TABLE products (
    id              BIGSERIAL PRIMARY KEY,
    url             TEXT        NOT NULL,
    url_hash        VARCHAR(64) NOT NULL UNIQUE, -- sha256(url), dedup key
    domain          TEXT        NOT NULL,
    title           TEXT,
    currency        VARCHAR(8),
    target_price    NUMERIC(12, 2),
    status          VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    is_in_stock     BOOLEAN,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_checked_at TIMESTAMPTZ,

    CONSTRAINT chk_products_status
        CHECK (status IN ('ACTIVE', 'NEEDS_HINT', 'EXTRACTION_FAILED', 'PAUSED'))
);

CREATE INDEX idx_products_domain ON products (domain);
CREATE INDEX idx_products_status_last_checked ON products (status, last_checked_at);

-- One row per successful price check: the heart of the project.
CREATE TABLE price_history (
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    price      NUMERIC(12, 2) NOT NULL,
    in_stock   BOOLEAN        NOT NULL,
    checked_at TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX idx_price_history_product_checked
    ON price_history (product_id, checked_at);

-- Learned per-domain extraction rules (user-verified CSS selectors).
CREATE TABLE selector_rules (
    id             BIGSERIAL PRIMARY KEY,
    domain         TEXT        NOT NULL UNIQUE,
    css_selector   TEXT        NOT NULL,
    price_regex    TEXT,
    source         VARCHAR(10) NOT NULL DEFAULT 'USER',
    verified_count INT         NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT chk_selector_rules_source CHECK (source IN ('AUTO', 'USER'))
);

CREATE TABLE alerts (
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT         NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    type       VARCHAR(20)    NOT NULL,
    price      NUMERIC(12, 2) NOT NULL,
    sent_at    TIMESTAMPTZ    NOT NULL DEFAULT now(),
    channel    VARCHAR(20)    NOT NULL,

    CONSTRAINT chk_alerts_type
        CHECK (type IN ('REAL_LOW', 'TARGET_HIT', 'BACK_IN_STOCK'))
);

CREATE INDEX idx_alerts_product ON alerts (product_id, sent_at);
