package com.bakeyourtrip.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.bakeyourtrip.testsupport.AbstractDbTest;

class WsUserBootstrapTest extends AbstractDbTest {

    @Autowired
    PasswordEncoder encoder;
    @Autowired
    WsUserBootstrap bootstrap;

    @Test
    void integrationUserExistsWithTheConfiguredPassword() {
        String hash = jdbc.queryForObject("SELECT PWD_HASH FROM WS_USER WHERE WS_USR_ID = 'INTG01'", String.class);
        assertTrue(encoder.matches("intg01-dev", hash));
        assertFalse(encoder.matches("wrong", hash));
        assertEquals("Y", jdbc.queryForObject("SELECT ACTV_FLG FROM WS_USER WHERE WS_USR_ID = 'INTG01'", String.class).trim());
    }

    @Test
    void runningAgainKeepsTheSameRow() {
        String before = jdbc.queryForObject("SELECT PWD_HASH FROM WS_USER WHERE WS_USR_ID = 'INTG01'", String.class);
        bootstrap.run(null);
        assertEquals(before, jdbc.queryForObject("SELECT PWD_HASH FROM WS_USER WHERE WS_USR_ID = 'INTG01'", String.class));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM WS_USER", Integer.class));
    }
}
