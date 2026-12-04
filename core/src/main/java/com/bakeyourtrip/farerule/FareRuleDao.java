package com.bakeyourtrip.farerule;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class FareRuleDao {

    public static final String PENALTY_CATEGORY = "16";

    private static final String COLUMNS = "CARR_CD, FARE_BASIS, RL_CAT, CNX_PCT, CNX_CAP, RL_TXT, EFF_FROM, EFF_TO";

    private final JdbcTemplate jdbc;

    public FareRuleDao(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** The penalty rule in force on {@code day} for a carrier and fare basis. */
    public Optional<RuleVo> penaltyRule(String carrCd, String fareBasis, LocalDate day) {
        return jdbc.query("SELECT " + COLUMNS + " FROM FARE_RL WHERE CARR_CD = ? AND FARE_BASIS = ? AND RL_CAT = ? "
                + "AND EFF_FROM <= ? AND (EFF_TO IS NULL OR EFF_TO >= ?) ORDER BY EFF_FROM DESC",
                (rs, i) -> rule(rs), carrCd, fareBasis, PENALTY_CATEGORY, day, day).stream().findFirst();
    }

    /** Rules in force on {@code day} for every fare basis flown on the booking. */
    public List<RuleVo> penaltyRulesForBooking(long bkgId, LocalDate day) {
        return jdbc.query("SELECT " + COLUMNS + " FROM FARE_RL r WHERE r.RL_CAT = ? AND r.EFF_FROM <= ? "
                + "AND (r.EFF_TO IS NULL OR r.EFF_TO >= ?) AND EXISTS (SELECT 1 FROM BKG_SEG s WHERE s.BKG_ID = ? "
                + "AND s.CARR_CD = r.CARR_CD AND s.FARE_BASIS = r.FARE_BASIS) ORDER BY r.CARR_CD, r.FARE_BASIS, r.EFF_FROM DESC",
                (rs, i) -> rule(rs), PENALTY_CATEGORY, day, day, bkgId);
    }

    public List<RuleVo> penaltyRules(String carrCd, String fareBasis, LocalDate day) {
        return jdbc.query("SELECT " + COLUMNS + " FROM FARE_RL WHERE CARR_CD = ? AND FARE_BASIS = ? AND RL_CAT = ? "
                + "AND EFF_FROM <= ? AND (EFF_TO IS NULL OR EFF_TO >= ?) ORDER BY EFF_FROM DESC",
                (rs, i) -> rule(rs), carrCd, fareBasis, PENALTY_CATEGORY, day, day);
    }

    private static RuleVo rule(ResultSet rs) throws SQLException {
        return new RuleVo(rs.getString(1).trim(), rs.getString(2), rs.getString(3).trim(), rs.getBigDecimal(4), rs.getLong(5),
                rs.getString(6), rs.getObject(7, LocalDate.class), rs.getObject(8, LocalDate.class));
    }
}
