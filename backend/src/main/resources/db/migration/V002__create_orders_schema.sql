-- Orders module: owns schema "orders", with the orders and the stock. No foreign keys across module schemas: the
-- products come from the catalog's ProductCreated event, not from a reference into catalog.product.
CREATE SCHEMA IF NOT EXISTS orders;

-- The products as far as orders is concerned (name and unit price to copy into an order) and their current stock.
-- Added from ProductCreated with the initial stock at version 0; PlaceOrder checks and lowers the stock under a row
-- lock and increments version (JPA optimistic-locking version), which is sent along with StockChanged.
CREATE TABLE orders.product_stock
(
    id      UUID           NOT NULL,
    name    VARCHAR(100)   NOT NULL,
    price   NUMERIC(12, 2) NOT NULL,
    stock   INTEGER        NOT NULL,
    version BIGINT         NOT NULL,
    CONSTRAINT pk_product_stock PRIMARY KEY (id),
    CONSTRAINT ck_product_stock_stock_not_negative CHECK (stock >= 0)
);

-- Product name and unit price are copied at order time, so an order stays as it was placed.
CREATE TABLE orders.purchase_order
(
    id           UUID                     NOT NULL,
    product_id   UUID                     NOT NULL,
    product_name VARCHAR(100)             NOT NULL,
    quantity     INTEGER                  NOT NULL,
    total        NUMERIC(14, 2)           NOT NULL,
    placed_at    TIMESTAMP WITH TIME ZONE NOT NULL,
    CONSTRAINT pk_purchase_order PRIMARY KEY (id),
    CONSTRAINT fk_purchase_order_product_stock FOREIGN KEY (product_id) REFERENCES orders.product_stock (id)
);

CREATE INDEX ix_purchase_order_product_id ON orders.purchase_order (product_id);
