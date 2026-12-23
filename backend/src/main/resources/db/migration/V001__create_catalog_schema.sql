-- Catalog module: owns schema "catalog", the write side of the product master data. The catalog does not keep track
-- of the stock: the initial stock only travels in ProductCreated to the orders module, which owns it from then on.
-- version is the JPA optimistic-locking version.
CREATE SCHEMA IF NOT EXISTS catalog;

CREATE TABLE catalog.product
(
    id          UUID           NOT NULL,
    name        VARCHAR(100)   NOT NULL,
    description VARCHAR(1000),
    price       NUMERIC(12, 2) NOT NULL,
    version     BIGINT         NOT NULL,
    CONSTRAINT pk_product PRIMARY KEY (id)
);
