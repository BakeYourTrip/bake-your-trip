package com.bakeyourtrip.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Makes sure the SOAP integration user {@code INTG01} exists with the configured password. */
@Component
public class WsUserBootstrap implements ApplicationRunner {

    public static final String INTEGRATION_USER = "INTG01";

    private static final Logger LOG = LoggerFactory.getLogger(WsUserBootstrap.class);

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;
    private final String password;

    public WsUserBootstrap(JdbcTemplate jdbc, PasswordEncoder encoder, @Value("${byt.ws.intg01-password:}") String password) {
        this.jdbc = jdbc;
        this.encoder = encoder;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (password == null || password.isBlank()) {
            return;
        }
        String current = jdbc.query("SELECT PWD_HASH FROM WS_USER WHERE WS_USR_ID = ?",
                rs -> rs.next() ? rs.getString(1) : null, INTEGRATION_USER);
        if (current == null) {
            jdbc.update("INSERT INTO WS_USER (WS_USR_ID, PWD_HASH, ACTV_FLG) VALUES (?, ?, 'Y')",
                    INTEGRATION_USER, encoder.encode(password));
            LOG.info("created SOAP user {}", INTEGRATION_USER);
        } else if (!encoder.matches(password, current)) {
            jdbc.update("UPDATE WS_USER SET PWD_HASH = ?, ACTV_FLG = 'Y' WHERE WS_USR_ID = ?", encoder.encode(password), INTEGRATION_USER);
            LOG.info("updated SOAP user {}", INTEGRATION_USER);
        }
    }
}
