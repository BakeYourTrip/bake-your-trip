package com.bakeyourtrip.traveller;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.bakeyourtrip.security.Caller;

@Repository
class TravellerRepository {

    /** Company of a traveller: the ORG_XREF row that is effective on the given day. */
    private static final String SELECT =
            "SELECT p.PAX_ID, p.FIRST_NM, p.LAST_NM, p.EMAIL_ID, p.MOB_NO, "
                    + "(SELECT x.CORP_CD FROM ORG_XREF x WHERE x.ORG_ID = p.ORG_ID AND x.EFF_FROM <= ? "
                    + "AND (x.EFF_TO IS NULL OR x.EFF_TO >= ?)) AS CORP_CD "
                    + "FROM PAX_MST p WHERE p.DEL_FLG = 'N'";

    private final JdbcTemplate jdbc;

    TravellerRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    TravellerView findById(Caller caller, long paxId, LocalDate today) {
        return first(caller, today, " AND p.PAX_ID = ?", paxId);
    }

    TravellerView findByEmail(Caller caller, String email, LocalDate today) {
        return first(caller, today, " AND lower(p.EMAIL_ID) = lower(?)", email);
    }

    private TravellerView first(Caller caller, LocalDate today, String condition, Object value) {
        List<Object> args = new ArrayList<>();
        args.add(today);
        args.add(today);
        args.add(value);
        String scope = scope(caller, args, today);
        List<TravellerView> found = jdbc.query(SELECT + condition + scope + " ORDER BY p.PAX_ID LIMIT 1",
                (rs, i) -> new TravellerView(rs.getLong("PAX_ID"), rs.getString("FIRST_NM"), rs.getString("LAST_NM"),
                        rs.getString("EMAIL_ID"), rs.getString("MOB_NO"), trim(rs.getString("CORP_CD"))),
                args.toArray());
        return found.isEmpty() ? null : found.get(0);
    }

    /** Staff see every traveller, a company admin the travellers of the company, a traveller only themselves. */
    private static String scope(Caller caller, List<Object> args, LocalDate today) {
        if (caller.isStaff()) {
            return "";
        }
        if (caller.isTravelAdmin() && caller.corpCd() != null) {
            args.add(today);
            args.add(today);
            args.add(caller.corpCd());
            return " AND (SELECT x.CORP_CD FROM ORG_XREF x WHERE x.ORG_ID = p.ORG_ID AND x.EFF_FROM <= ? "
                    + "AND (x.EFF_TO IS NULL OR x.EFF_TO >= ?)) = ?";
        }
        if (caller.isTraveller()) {
            try {
                args.add(UUID.fromString(caller.sub()));
                return " AND p.KC_SUB = ?";
            } catch (IllegalArgumentException | NullPointerException e) {
                return " AND 1 = 0";
            }
        }
        return " AND 1 = 0";
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
