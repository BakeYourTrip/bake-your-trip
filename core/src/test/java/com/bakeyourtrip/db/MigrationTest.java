package com.bakeyourtrip.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

import com.bakeyourtrip.testsupport.AbstractDbTest;

class MigrationTest extends AbstractDbTest {

    static final Set<String> CORE_TABLES = Set.of("airline_mst", "arpt_mst", "corp_acct", "org_xref", "pax_mst", "bkg_hdr",
            "bkg_seg", "fare_rl", "rfnd_req", "rfnd_ldgr", "pymt_txn", "flt_stat", "webhook_sub", "webhook_evt",
            "webhook_dlvry", "notif_outbox", "ws_user", "app_param", "faq_kb");

    static final List<String> BUSINESS_TABLES = List.of("airline_mst", "arpt_mst", "corp_acct", "org_xref", "pax_mst",
            "bkg_hdr", "bkg_seg", "fare_rl", "rfnd_req", "rfnd_ldgr", "pymt_txn", "flt_stat");

    @Test
    void allMigrationsRanInTheCoreSchema() {
        List<String> versions = jdbc.queryForList("SELECT version FROM core.flyway_schema_history WHERE success ORDER BY installed_rank", String.class)
                .stream().filter(v -> v != null).toList();
        assertEquals(List.of("1", "2", "3", "4", "5", "6", "7"), versions);
        Set<String> tables = jdbc.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'core' AND table_type = 'BASE TABLE'", String.class)
                .stream().filter(t -> !t.equals("flyway_schema_history")).collect(Collectors.toSet());
        assertEquals(CORE_TABLES, tables);
    }

    @Test
    void referenceDataIsLoaded() {
        assertEquals(5, count("core.airline_mst"));
        assertEquals(13, count("core.arpt_mst"));
        assertEquals(6, count("core.corp_acct"));
        assertEquals(6, count("core.org_xref"));
        assertEquals("P", jdbc.queryForObject("SELECT tier_cd FROM core.corp_acct WHERE corp_cd = 'MRDN'", String.class));
        assertEquals(4058, jdbc.queryForObject("SELECT org_id FROM core.org_xref WHERE corp_cd = 'KSTL'", Integer.class));
        assertEquals("ASK_BYT_MODE", jdbc.queryForObject("SELECT param_nm FROM core.app_param WHERE param_nm = 'ASK_BYT_MODE'", String.class));
        assertEquals("legacy", jdbc.queryForObject("SELECT param_val FROM core.app_param WHERE param_nm = 'ASK_BYT_MODE'", String.class));
    }

    @Test
    void columnCommentsAreTheOnlyDocumentation() {
        assertEquals("amt", comment("bkg_seg", "base_fare"));
        assertEquals("amt", comment("rfnd_ldgr", "cr_amt"));
        assertEquals("HK, TK, XX, UN, RF", comment("bkg_hdr", "bkg_stat_cd"));
        assertEquals("P, A, R, D, X", comment("rfnd_req", "sts"));
        assertEquals("comma separated", comment("rfnd_req", "seg_ids"));
        assertEquals(null, jdbc.queryForObject(
                "SELECT obj_description('core.bkg_hdr'::regclass, 'pg_class')", String.class));
    }

    @Test
    void reportingHasOneViewPerBusinessTableAndARefreshLog() {
        List<String> views = jdbc.queryForList("SELECT matviewname FROM pg_matviews WHERE schemaname = 'rpt'", String.class);
        assertEquals(12, views.size());
        assertEquals(Set.copyOf(BUSINESS_TABLES), Set.copyOf(views));
        assertEquals(1, count("rpt.rpt_refresh_log"));
        for (String table : BUSINESS_TABLES) {
            List<String> core = jdbc.queryForList("SELECT column_name FROM information_schema.columns WHERE table_schema = 'core' AND table_name = ? ORDER BY ordinal_position", String.class, table);
            List<String> rpt = jdbc.queryForList(
                    "SELECT a.attname FROM pg_attribute a JOIN pg_class c ON c.oid = a.attrelid JOIN pg_namespace n ON n.oid = c.relnamespace "
                            + "WHERE n.nspname = 'rpt' AND c.relname = ? AND a.attnum > 0 AND NOT a.attisdropped ORDER BY a.attnum", String.class, table);
            assertEquals(core, rpt, "columns of " + table);
        }
    }

    @Test
    void viewsRefreshConcurrently() {
        for (String table : BUSINESS_TABLES) {
            jdbc.execute("REFRESH MATERIALIZED VIEW CONCURRENTLY rpt." + table);
        }
    }

    @Test
    void reportingRoleReadsRptOnly() throws Exception {
        try (Connection c = opsReadonlyConnection(); Statement st = c.createStatement()) {
            assertEquals("rpt", single(st, "SHOW search_path"));
            assertEquals("10s", single(st, "SHOW statement_timeout"));
            assertEquals("on", single(st, "SHOW default_transaction_read_only"));
            for (String table : BUSINESS_TABLES) {
                try (ResultSet rs = st.executeQuery("SELECT count(*) FROM rpt." + table)) {
                    assertTrue(rs.next());
                }
            }
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM bkg_hdr")) {
                assertTrue(rs.next());
            }
            try (ResultSet rs = st.executeQuery("SELECT count(*) FROM rpt.rpt_refresh_log")) {
                assertTrue(rs.next());
            }
        }
    }

    @Test
    void reportingRoleCannotReadCoreOrWrite() throws Exception {
        try (Connection c = opsReadonlyConnection(); Statement st = c.createStatement()) {
            assertEquals("42501", sqlState(() -> st.executeQuery("SELECT count(*) FROM core.bkg_hdr")));
            assertEquals("42501", sqlState(() -> st.executeQuery("SELECT count(*) FROM core.ws_user")));
            String write = sqlState(() -> st.executeUpdate("INSERT INTO rpt.rpt_refresh_log (refreshed_at) VALUES (now())"));
            assertTrue(write.equals("25006") || write.equals("42501"), "write refused, got " + write);
            String ddl = sqlState(() -> st.executeUpdate("CREATE TABLE rpt.x (a int)"));
            assertTrue(ddl.equals("25006") || ddl.equals("42501"), "ddl refused, got " + ddl);
        }
    }

    @Test
    void reportingQueriesOverTenSecondsAreCancelled() throws Exception {
        try (Connection c = opsReadonlyConnection(); Statement st = c.createStatement()) {
            assertEquals("57014", sqlState(() -> st.executeQuery("SELECT pg_sleep(12)")));
        }
    }

    interface SqlAction {
        void run() throws SQLException;
    }

    private static String sqlState(SqlAction action) {
        SQLException e = assertThrows(SQLException.class, action::run);
        return e.getSQLState();
    }

    private static String single(Statement st, String sql) throws SQLException {
        try (ResultSet rs = st.executeQuery(sql)) {
            rs.next();
            return rs.getString(1);
        }
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private String comment(String table, String column) {
        return jdbc.queryForObject(
                "SELECT col_description(('core.' || ?)::regclass, (SELECT attnum FROM pg_attribute WHERE attrelid = ('core.' || ?)::regclass AND attname = ?))",
                String.class, table, table, column);
    }
}
