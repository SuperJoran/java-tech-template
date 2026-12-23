-- Storefront module: owns schema "storefront", the read side (CQRS). Read models only, fed by the events of the
-- catalog (ProductCreated) and the orders module (StockChanged, OrderPlaced) and therefore eventually consistent.
-- No foreign keys: the rows mirror other modules' data, and events of different publishers can arrive in any order.
CREATE SCHEMA IF NOT EXISTS storefront;

-- Products with their current stock. version is the orders module's stock version of the last applied event
-- (0 = the initial stock from ProductCreated); only a StockChanged with a higher version is applied, so stale and
-- duplicate events are ignored.
CREATE TABLE storefront.product
(
    id          UUID           NOT NULL,
    name        VARCHAR(100)   NOT NULL,
    description VARCHAR(1000),
    price       NUMERIC(12, 2) NOT NULL,
    stock       INTEGER        NOT NULL,
    version     BIGINT         NOT NULL,
    CONSTRAINT pk_product PRIMARY KEY (id)
);

-- Placed orders (ListOrders, newest first). The primary key makes a redelivered OrderPlaced a no-op.
CREATE TABLE storefront.purchase_order
(
    id           UUID                     NOT NULL,
    product_id   UUID                     NOT NULL,
    product_name VARCHAR(100)             NOT NULL,
    quantity     INTEGER                  NOT NULL,
    total        NUMERIC(14, 2)           NOT NULL,
    placed_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_purchase_order PRIMARY KEY (id)
);

CREATE INDEX ix_purchase_order_placed_at ON storefront.purchase_order (placed_at DESC);
