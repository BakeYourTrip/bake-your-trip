package com.bakeyourtrip.ws;

import org.apache.wss4j.common.ext.WSSecurityException;
import org.apache.wss4j.dom.handler.RequestData;
import org.apache.wss4j.dom.message.token.UsernameToken;
import org.apache.wss4j.dom.validate.Credential;
import org.apache.wss4j.dom.validate.Validator;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

/** Checks a WS-Security UsernameToken (plain text password) against {@code WS_USER}. */
public class WsUserValidator implements Validator {

    private final JdbcTemplate jdbc;
    private final PasswordEncoder encoder;

    public WsUserValidator(JdbcTemplate jdbc, PasswordEncoder encoder) {
        this.jdbc = jdbc;
        this.encoder = encoder;
    }

    @Override
    public Credential validate(Credential credential, RequestData data) throws WSSecurityException {
        UsernameToken token = credential == null ? null : credential.getUsernametoken();
        if (token == null || token.getName() == null || token.getPassword() == null) {
            throw new WSSecurityException(WSSecurityException.ErrorCode.FAILED_AUTHENTICATION);
        }
        String hash = jdbc.query("SELECT PWD_HASH FROM WS_USER WHERE WS_USR_ID = ? AND ACTV_FLG = 'Y'",
                rs -> rs.next() ? rs.getString(1) : null, token.getName());
        if (hash == null || !encoder.matches(token.getPassword(), hash)) {
            throw new WSSecurityException(WSSecurityException.ErrorCode.FAILED_AUTHENTICATION);
        }
        return credential;
    }
}
