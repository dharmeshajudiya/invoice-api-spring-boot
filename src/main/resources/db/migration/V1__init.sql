-- Customers and products: the master data invoices are built from.
-- Conventions: plural table names, bigint identity keys, timestamptz (UTC) audit columns,
-- an optimistic-locking "version" column, and named constraints so errors are traceable.

CREATE TABLE customers
(
    id                  BIGINT GENERATED ALWAYS AS IDENTITY,
    name                VARCHAR(200) NOT NULL,
    email               VARCHAR(320) NOT NULL,
    tax_id              VARCHAR(50),
    billing_line1       VARCHAR(200) NOT NULL,
    billing_line2       VARCHAR(200),
    billing_city        VARCHAR(100) NOT NULL,
    billing_postal_code VARCHAR(20),
    billing_region      VARCHAR(100),
    billing_country     VARCHAR(2)   NOT NULL,
    currency            VARCHAR(3)   NOT NULL,
    version             BIGINT       NOT NULL DEFAULT 0,
    created_at          TIMESTAMPTZ  NOT NULL,
    updated_at          TIMESTAMPTZ  NOT NULL,

    CONSTRAINT pk_customers PRIMARY KEY (id),
    CONSTRAINT ck_customers_billing_country CHECK (billing_country ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_customers_currency CHECK (currency ~ '^[A-Z]{3}$')
);

COMMENT ON COLUMN customers.billing_country IS 'ISO 3166-1 alpha-2 country code';
COMMENT ON COLUMN customers.currency IS 'ISO 4217 code; default currency for new invoices';

CREATE TABLE products
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY,
    sku        VARCHAR(64)    NOT NULL,
    name       VARCHAR(200)   NOT NULL,
    unit_price NUMERIC(19, 2) NOT NULL,
    tax_rate   NUMERIC(5, 2)  NOT NULL,
    version    BIGINT         NOT NULL DEFAULT 0,
    created_at TIMESTAMPTZ    NOT NULL,
    updated_at TIMESTAMPTZ    NOT NULL,

    CONSTRAINT pk_products PRIMARY KEY (id),
    CONSTRAINT uk_products_sku UNIQUE (sku),
    CONSTRAINT ck_products_unit_price CHECK (unit_price >= 0),
    CONSTRAINT ck_products_tax_rate CHECK (tax_rate >= 0 AND tax_rate <= 100)
);

COMMENT ON COLUMN products.unit_price IS 'Net price per unit, scale 2';
COMMENT ON COLUMN products.tax_rate IS 'Tax rate as a percentage, e.g. 21.00';
