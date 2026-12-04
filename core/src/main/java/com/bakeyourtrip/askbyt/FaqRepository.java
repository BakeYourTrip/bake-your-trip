package com.bakeyourtrip.askbyt;

import java.util.List;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class FaqRepository {

    record Faq(int id, List<String> keywords, String answer) {
    }

    private final JdbcTemplate jdbc;

    FaqRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    List<Faq> active() {
        return jdbc.query("SELECT FAQ_ID, KEYWORDS, ANSWER FROM FAQ_KB WHERE ACTV_FLG = 'Y' ORDER BY FAQ_ID",
                (rs, i) -> new Faq(rs.getInt("FAQ_ID"), keywords(rs.getString("KEYWORDS")), rs.getString("ANSWER")));
    }

    private static List<String> keywords(String csv) {
        return java.util.Arrays.stream(csv.split(","))
                .map(k -> k.trim().toLowerCase())
                .filter(k -> !k.isEmpty())
                .toList();
    }
}
