package com.bakeyourtrip.security;

import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;

import com.bakeyourtrip.common.ApiException;

/**
 * Which bookings a caller may see. A request outside the scope is answered with 404, never 403.
 *
 * <pre>
 * Scope.Clause scope = Scope.bookings(caller, "h");
 * jdbc.query("SELECT ... FROM BKG_HDR h WHERE " + scope.sql() + " AND ...", args(scope.params(), ...));
 * </pre>
 */
public final class Scope {

    private Scope() {
    }

    /** A SQL boolean expression with positional parameters. */
    public record Clause(String sql, List<Object> params) {
    }

    /** Predicate on a BKG_HDR row aliased {@code alias}. */
    public static Clause bookings(Caller caller, String alias) {
        String a = alias == null || alias.isBlank() ? "" : alias + ".";
        if (caller.isStaff()) {
            return new Clause("1 = 1", List.of());
        }
        if (caller.isTravelAdmin() && caller.corpCd() != null) {
            return new Clause(a + "CORP_CD = ?", List.of(caller.corpCd()));
        }
        if (caller.isTraveller()) {
            try {
                UUID sub = UUID.fromString(caller.sub());
                return new Clause(a + "PAX_ID IN (SELECT PAX_ID FROM PAX_MST WHERE KC_SUB = ?)", List.of(sub));
            } catch (IllegalArgumentException | NullPointerException e) {
                return new Clause("1 = 0", List.of());
            }
        }
        return new Clause("1 = 0", List.of());
    }

    /** True when the booking with this PNR exists (and is not soft deleted) and the caller may see it. */
    public static boolean pnrVisible(JdbcTemplate jdbc, Caller caller, String pnr) {
        Clause scope = bookings(caller, "h");
        Object[] args = new Object[1 + scope.params().size()];
        args[0] = pnr;
        for (int i = 0; i < scope.params().size(); i++) {
            args[i + 1] = scope.params().get(i);
        }
        Integer n = jdbc.queryForObject(
                "SELECT count(*) FROM BKG_HDR h WHERE h.PNR = ? AND h.DEL_FLG = 'N' AND " + scope.sql(), Integer.class, args);
        return n != null && n > 0;
    }

    public static void requirePnr(JdbcTemplate jdbc, Caller caller, String pnr) {
        if (!pnrVisible(jdbc, caller, pnr)) {
            throw ApiException.notFound("Booking " + pnr + " not found");
        }
    }

    /** Concatenates positional parameters: {@code Scope.args(scope.params(), a, b)}. */
    public static Object[] args(List<Object> scopeParams, Object... more) {
        Object[] out = new Object[scopeParams.size() + more.length];
        for (int i = 0; i < scopeParams.size(); i++) {
            out[i] = scopeParams.get(i);
        }
        System.arraycopy(more, 0, out, scopeParams.size(), more.length);
        return out;
    }
}
