package be.superjoran.techstack;

import java.util.ArrayList;
import java.util.List;

import javax.sql.DataSource;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.simple.JdbcClient;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Every module owns its own PostgreSQL schema ({@code catalog}, {@code orders}, {@code storefront}).
 * {@code public} only holds the non-functional infrastructure tables (Flyway's history table and the Spring Modulith event publication
 * registry), no foreign key crosses a schema (= module) boundary, and every constraint and index is named
 * explicitly following the convention in CODING_STANDARDS.md.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class DatabaseSchemaTests {

    /** Schemas whose constraint and index names must follow the convention. */
    private static final List<String> CHECKED_SCHEMAS = List.of("catalog", "orders", "storefront", "public");

    @Autowired
    DataSource dataSource;

    @Test
    void placesEveryTableInItsModuleSchema() {
        var tables = JdbcClient.create(dataSource).sql("""
                        SELECT table_schema || '.' || table_name FROM information_schema.tables
                        WHERE table_schema NOT IN ('pg_catalog', 'information_schema')""")
                .query(String.class)
                .list();

        assertThat(tables).containsExactlyInAnyOrder(
                // product master data (no stock)
                "catalog.product",
                // the products with their stock (owned by orders, added from ProductCreated) and the orders
                "orders.product_stock",
                "orders.purchase_order",
                // read side: products with current stock and orders, fed by ProductCreated/StockChanged/OrderPlaced
                "storefront.product",
                "storefront.purchase_order",
                // public = infrastructure only. One Flyway run (one version sequence) migrates all modules, and
                // the event publication registry is shared by all modules.
                "public.flyway_schema_history",
                "public.event_publication",
                "public.event_publication_archive");
    }

    @Test
    void hasNoForeignKeysAcrossSchemas() {
        var crossSchemaForeignKeys = JdbcClient.create(dataSource).sql("""
                        SELECT c.conname FROM pg_constraint c
                        JOIN pg_class source ON source.oid = c.conrelid
                        JOIN pg_class target ON target.oid = c.confrelid
                        WHERE c.contype = 'f' AND source.relnamespace <> target.relnamespace""")
                .query(String.class)
                .list();

        assertThat(crossSchemaForeignKeys).isEmpty();
    }

    /**
     * {@code pk_<table>}, {@code fk_<table>_<referenced_table>}, {@code uq_<table>_<columns>} and
     * {@code ck_<table>_<rule>}. NOT NULL constraints (contype {@code n}, PostgreSQL 18+) are inline and exempt,
     * just like Flyway's own history table.
     */
    @Test
    void namesEveryConstraintByConvention() {
        var constraints = JdbcClient.create(dataSource).sql("""
                        SELECT n.nspname AS schema_name, t.relname AS table_name, c.conname AS name,
                               c.contype::text AS type, r.relname AS referenced_table
                        FROM pg_constraint c
                        JOIN pg_class t ON t.oid = c.conrelid
                        JOIN pg_namespace n ON n.oid = t.relnamespace
                        LEFT JOIN pg_class r ON r.oid = c.confrelid
                        WHERE n.nspname IN (:schemas)
                          AND c.contype <> 'n'
                          AND NOT (n.nspname = 'public' AND t.relname = 'flyway_schema_history')""")
                .param("schemas", CHECKED_SCHEMAS)
                .query((rs, row) -> new DbObject(rs.getString("schema_name"), rs.getString("table_name"),
                        rs.getString("name"), rs.getString("type"), rs.getString("referenced_table")))
                .list();

        assertThat(constraints).as("constraints found").isNotEmpty();
        List<String> violations = new ArrayList<>();
        for (DbObject constraint : constraints) {
            String table = constraint.table();
            String expected = switch (constraint.type()) {
                case "p" -> "pk_" + table;
                case "f" -> "fk_" + table + "_" + constraint.referencedTable();
                case "u" -> "uq_" + table + "_[a-z0-9_]+";
                case "c" -> "ck_" + table + "_[a-z0-9_]+";
                default -> null;
            };
            if (expected == null || !constraint.name().matches(expected)) {
                violations.add(constraint.describe(expected == null ? "a supported constraint type" : expected));
            }
        }
        assertThat(violations).isEmpty();
    }

    /**
     * Indexes are {@code ix_<table>_<columns>}; indexes backing a primary key or unique constraint carry that
     * constraint's name (checked above).
     */
    @Test
    void namesEveryIndexByConvention() {
        var indexes = JdbcClient.create(dataSource).sql("""
                        SELECT i.schemaname AS schema_name, i.tablename AS table_name, i.indexname AS name,
                               CASE WHEN c.oid IS NULL THEN 'i' ELSE c.contype::text END AS type
                        FROM pg_indexes i
                        LEFT JOIN pg_constraint c
                          ON c.conname = i.indexname
                         AND c.connamespace = (SELECT oid FROM pg_namespace WHERE nspname = i.schemaname)
                         AND c.contype IN ('p', 'u', 'x')
                        WHERE i.schemaname IN (:schemas)
                          AND NOT (i.schemaname = 'public' AND i.tablename = 'flyway_schema_history')""")
                .param("schemas", CHECKED_SCHEMAS)
                .query((rs, row) -> new DbObject(rs.getString("schema_name"), rs.getString("table_name"),
                        rs.getString("name"), rs.getString("type"), null))
                .list();

        assertThat(indexes).as("indexes found").isNotEmpty();
        List<String> violations = new ArrayList<>();
        for (DbObject index : indexes) {
            String table = index.table();
            String expected = switch (index.type()) {
                case "p" -> "pk_" + table;
                case "u" -> "uq_" + table + "_[a-z0-9_]+";
                default -> "ix_" + table + "_[a-z0-9_]+";
            };
            if (!index.name().matches(expected)) {
                violations.add(index.describe(expected));
            }
        }
        assertThat(violations).isEmpty();
    }

    private record DbObject(String schema, String table, String name, String type, String referencedTable) {

        String describe(String expected) {
            return "%s.%s: %s (type %s) does not match %s".formatted(schema, table, name, type, expected);
        }
    }
}
