package com.bakeyourtrip.admin;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.bakeyourtrip.common.Times;

/** Reads and writes {@code APP_PARAM}, the runtime parameters changed from the Parameters page. */
@Repository
public class ParamRepository {

    public record Param(String name, String value, String updatedBy, String updatedAt) {
    }

    private final JdbcTemplate jdbc;

    ParamRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Param> all() {
        return jdbc.query("SELECT PARAM_NM, PARAM_VAL, UPD_BY, UPD_DT FROM APP_PARAM ORDER BY PARAM_NM", (rs, i) -> param(rs));
    }

    public Param find(String name) {
        List<Param> found = jdbc.query("SELECT PARAM_NM, PARAM_VAL, UPD_BY, UPD_DT FROM APP_PARAM WHERE PARAM_NM = ?",
                (rs, i) -> param(rs), name);
        return found.isEmpty() ? null : found.get(0);
    }

    /** Current values of the named parameters; missing names are absent from the map. */
    public Map<String, String> values(String... names) {
        Map<String, String> out = new HashMap<>();
        jdbc.query("SELECT PARAM_NM, PARAM_VAL FROM APP_PARAM", rs -> {
            String name = rs.getString("PARAM_NM");
            for (String wanted : names) {
                if (wanted.equals(name)) {
                    out.put(name, rs.getString("PARAM_VAL"));
                }
            }
        });
        return out;
    }

    boolean update(String name, String value, String updatedBy, LocalDateTime now) {
        return jdbc.update("UPDATE APP_PARAM SET PARAM_VAL = ?, UPD_BY = ?, UPD_DT = ? WHERE PARAM_NM = ?",
                value, updatedBy, now, name) > 0;
    }

    private static Param param(java.sql.ResultSet rs) throws java.sql.SQLException {
        return new Param(rs.getString("PARAM_NM"), rs.getString("PARAM_VAL"), rs.getString("UPD_BY"),
                Times.iso(rs.getObject("UPD_DT", LocalDateTime.class)));
    }
}
