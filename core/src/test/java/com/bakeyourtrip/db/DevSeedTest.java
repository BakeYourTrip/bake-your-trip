package com.bakeyourtrip.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;
import org.springframework.transaction.annotation.Transactional;

import com.bakeyourtrip.common.ApiException;
import com.bakeyourtrip.security.Caller;
import com.bakeyourtrip.security.Scope;
import com.bakeyourtrip.testsupport.AbstractDbTest;
import com.bakeyourtrip.testsupport.TestTokens;

/** Loads the development seed inside a transaction that is rolled back, then checks it and the booking scope rules. */
@Transactional
class DevSeedTest extends AbstractDbTest {

    @BeforeEach
    void loadSeed() throws Exception {
        String sql = Files.readAllLines(Path.of("..", "db", "dev-seed", "dev-seed.sql")).stream()
                .filter(line -> !line.trim().equals("BEGIN;") && !line.trim().equals("COMMIT;"))
                .reduce("", (a, b) -> a + b + "\n");
        jdbc.execute((java.sql.Connection c) -> {
            ScriptUtils.executeSqlScript(c, new ByteArrayResource(sql.getBytes(StandardCharsets.UTF_8)));
            return null;
        });
    }

    @Test
    void seedHasTheDocumentedShape() {
        assertEquals(10, count("PAX_MST"));
        assertEquals(12, count("BKG_HDR"));
        assertEquals(15, count("BKG_SEG"));
        assertEquals(7, count("RFND_REQ"));
        assertEquals(Set.of("P", "A", "R", "D", "X"),
                Set.copyOf(jdbc.queryForList("SELECT DISTINCT TRIM(STS) FROM RFND_REQ", String.class)));
        assertEquals(12, count("ORG_XREF"));
        assertEquals(6, jdbc.queryForObject("SELECT count(*) FROM ORG_XREF WHERE SRC_SYS = 'LEGACY' AND EFF_TO IS NOT NULL", Integer.class));
        assertEquals(Set.of("Z1", "Z2", "Z3", "Z4", "Z5"),
                Set.copyOf(jdbc.queryForList("SELECT DISTINCT TRIM(CARR_CD) FROM FARE_RL WHERE RL_CAT = '16'", String.class)));
        assertEquals("Cancellation: 10% of total fare, maximum INR 3,000 per booking",
                jdbc.queryForObject("SELECT RL_TXT FROM FARE_RL WHERE CARR_CD = 'Z1' AND FARE_BASIS = 'YFLX'", String.class));
        assertEquals(1845000L, jdbc.queryForObject("SELECT TOT_AMT FROM BKG_HDR WHERE PNR = 'K7Q2ZP'", Long.class));
    }

    @Test
    void everySegmentHasFareRulesAndFlightStatus() {
        assertEquals(0, jdbc.queryForObject(
                "SELECT count(*) FROM BKG_SEG s WHERE NOT EXISTS (SELECT 1 FROM FARE_RL r WHERE r.CARR_CD = s.CARR_CD AND r.FARE_BASIS = s.FARE_BASIS)", Integer.class));
        // only the two return legs of the round trips have no flight status yet
        assertEquals(2, jdbc.queryForObject(
                "SELECT count(*) FROM BKG_SEG s WHERE NOT EXISTS (SELECT 1 FROM FLT_STAT f WHERE f.CARR_CD = s.CARR_CD AND f.FLT_NO = s.FLT_NO AND f.DEP_DATE = s.DEP_DT::date)", Integer.class));
    }

    @Test
    void staffSeeEveryBooking() {
        assertEquals(12, visible(TestTokens.caller(TestTokens.AGENT_SUB, "agent", null, "support_agent")));
        assertEquals(12, visible(TestTokens.caller(TestTokens.FINANCE_SUB, "finance", null, "finance_approver")));
        assertEquals(12, visible(TestTokens.caller(TestTokens.INTEGRATION_SUB, "svc", null, "integration")));
    }

    @Test
    void travelAdminSeesOnlyTheirCompany() {
        assertEquals(4, visible(TestTokens.caller(TestTokens.TRAVEL_ADMIN_SUB, "admin", "MRDN", "travel_admin")));
        assertEquals(2, visible(TestTokens.caller(TestTokens.TRAVEL_ADMIN_SUB, "admin", "CRST", "travel_admin")));
        assertEquals(0, visible(TestTokens.caller(TestTokens.TRAVEL_ADMIN_SUB, "admin", "KSTL", "travel_admin")));
        assertEquals(0, visible(TestTokens.caller(TestTokens.TRAVEL_ADMIN_SUB, "admin", null, "travel_admin")));
    }

    @Test
    void travellerSeesOnlyTheirOwnBookings() {
        assertEquals(2, visible(TestTokens.caller(TestTokens.TRAVELLER_SUB, "t", "MRDN", "traveller")));
        assertEquals(2, visible(TestTokens.caller(TestTokens.CONSUMER_SUB, "a", null, "traveller")));
        assertEquals(0, visible(TestTokens.caller("not-a-uuid", "x", null, "traveller")));
        assertEquals(0, visible(TestTokens.caller("99999999-0000-4000-8000-000000000000", "x", null, "traveller")));
    }

    @Test
    void otherRolesSeeNothing() {
        assertEquals(0, visible(TestTokens.caller(TestTokens.OPS_SUB, "ops", null, "ops_analyst")));
    }

    @Test
    void outOfScopePnrIsNotFound() {
        Caller traveller = TestTokens.caller(TestTokens.TRAVELLER_SUB, "t", "MRDN", "traveller");
        assertTrue(Scope.pnrVisible(jdbc, traveller, "K7Q2ZP"));
        assertFalse(Scope.pnrVisible(jdbc, traveller, "B8N4VF"));
        ApiException e = assertThrows(ApiException.class, () -> Scope.requirePnr(jdbc, traveller, "B8N4VF"));
        assertEquals(404, e.status().value());
        assertEquals("not_found", e.code());
        assertFalse(Scope.pnrVisible(jdbc, TestTokens.caller("x", "x", "CRST", "travel_admin"), "K7Q2ZP"));
    }

    @Test
    void ledgerNetsToWhatWasPaidOut() {
        assertEquals(550000L, jdbc.queryForObject(
                "SELECT sum(CASE WHEN TXN_TYP = 'CR' THEN CR_AMT ELSE -CR_AMT END) FROM RFND_LDGR WHERE RFND_REF = 'RF00048206' AND POST_STS = 'P'", Long.class));
    }

    private int visible(Caller caller) {
        Scope.Clause scope = Scope.bookings(caller, "h");
        return jdbc.queryForObject("SELECT count(*) FROM BKG_HDR h WHERE " + scope.sql(), Integer.class, scope.params().toArray());
    }

    private int count(String table) {
        return jdbc.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }
}
