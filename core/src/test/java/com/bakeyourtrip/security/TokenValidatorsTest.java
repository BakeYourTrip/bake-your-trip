package com.bakeyourtrip.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

class TokenValidatorsTest {

    static final String INTERNAL = "http://keycloak:8180/realms/byt";
    static final String PUBLIC = "http://localhost:8180/realms/byt";

    static KeyPair keys;
    static NimbusJwtDecoder decoder;

    @BeforeAll
    static void setUp() throws Exception {
        KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
        gen.initialize(2048);
        keys = gen.generateKeyPair();
        decoder = NimbusJwtDecoder.withPublicKey((RSAPublicKey) keys.getPublic()).build();
        decoder.setJwtValidator(TokenValidators.create(Set.of(INTERNAL, PUBLIC), "byt-api"));
    }

    static String token(String issuer, List<String> audience, Instant expires) throws JOSEException {
        JWTClaimsSet claims = new JWTClaimsSet.Builder()
                .issuer(issuer).subject("10000000-0000-4000-8000-000000000001").audience(audience)
                .issueTime(Date.from(expires.minusSeconds(300))).expirationTime(Date.from(expires))
                .claim("preferred_username", "traveller@meridianbank.example")
                .claim("corp_cd", "MRDN")
                .claim("realm_access", Map.of("roles", List.of("traveller")))
                .build();
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
        jwt.sign(new RSASSASigner(keys.getPrivate()));
        return jwt.serialize();
    }

    @Test
    void acceptsTheInternalAndThePublicIssuer() throws Exception {
        Instant later = Instant.now().plusSeconds(300);
        assertEquals("MRDN", decoder.decode(token(INTERNAL, List.of("byt-api", "account"), later)).getClaimAsString("corp_cd"));
        decoder.decode(token(PUBLIC, List.of("byt-api"), later));
    }

    @Test
    void rejectsAnotherIssuer() throws Exception {
        assertThrows(JwtException.class, () -> decoder.decode(token("http://evil.example/realms/byt", List.of("byt-api"), Instant.now().plusSeconds(300))));
    }

    @Test
    void rejectsATokenForAnotherAudience() throws Exception {
        assertThrows(JwtException.class, () -> decoder.decode(token(INTERNAL, List.of("account"), Instant.now().plusSeconds(300))));
    }

    @Test
    void rejectsAnExpiredToken() throws Exception {
        assertThrows(JwtException.class, () -> decoder.decode(token(INTERNAL, List.of("byt-api"), Instant.now().minusSeconds(600))));
    }

    @Test
    void callerIsBuiltFromTheClaims() throws Exception {
        Jwt jwt = decoder.decode(token(INTERNAL, List.of("byt-api"), Instant.now().plusSeconds(300)));
        Caller caller = Caller.of(jwt);
        assertEquals("10000000-0000-4000-8000-000000000001", caller.sub());
        assertEquals("traveller@meridianbank.example", caller.username());
        assertEquals("MRDN", caller.corpCd());
        assertEquals(Set.of("traveller"), caller.roles());
    }
}
