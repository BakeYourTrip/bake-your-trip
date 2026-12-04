package com.bakeyourtrip.testsupport;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.bakeyourtrip.security.Caller;

/**
 * Authenticated callers for MockMvc tests. The users and ids are those of the development realm and seed, so
 * {@link #TRAVELLER_SUB} sees the bookings of {@code traveller@meridianbank.example} in {@code db/dev-seed}.
 *
 * <pre>
 * mvc.perform(get("/api/v2/bookings").with(TestTokens.travelAdmin()))
 * </pre>
 */
public final class TestTokens {

    public static final String TRAVELLER_SUB = "10000000-0000-4000-8000-000000000001";
    public static final String CONSUMER_SUB = "10000000-0000-4000-8000-000000000002";
    public static final String TRAVEL_ADMIN_SUB = "10000000-0000-4000-8000-000000000003";
    public static final String AGENT_SUB = "10000000-0000-4000-8000-000000000004";
    public static final String SUPERVISOR_SUB = "10000000-0000-4000-8000-000000000005";
    public static final String FINANCE_SUB = "10000000-0000-4000-8000-000000000006";
    public static final String OPS_SUB = "10000000-0000-4000-8000-000000000007";
    public static final String INTEGRATION_SUB = "10000000-0000-4000-8000-0000000000ff";

    private TestTokens() {
    }

    public static Jwt token(String sub, String username, String corpCd, String... roles) {
        Jwt.Builder builder = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject(sub)
                .claim("preferred_username", username)
                .claim("email", username)
                .claim("realm_access", Map.of("roles", List.of(roles)));
        if (corpCd != null) {
            builder.claim("corp_cd", corpCd);
        }
        return builder.build();
    }

    public static RequestPostProcessor as(String sub, String username, String corpCd, String... roles) {
        Jwt token = token(sub, username, corpCd, roles);
        GrantedAuthority[] authorities = Arrays.stream(roles).map(r -> new SimpleGrantedAuthority("ROLE_" + r)).toArray(GrantedAuthority[]::new);
        return jwt().jwt(token).authorities(authorities);
    }

    public static Caller caller(String sub, String username, String corpCd, String... roles) {
        return new Caller(sub, username, Set.of(roles), corpCd);
    }

    public static RequestPostProcessor traveller() {
        return as(TRAVELLER_SUB, "traveller@meridianbank.example", "MRDN", "traveller");
    }

    public static RequestPostProcessor consumer() {
        return as(CONSUMER_SUB, "asha.sharma@example.com", null, "traveller");
    }

    public static RequestPostProcessor travelAdmin() {
        return as(TRAVEL_ADMIN_SUB, "travel.admin@meridianbank.example", "MRDN", "travel_admin");
    }

    public static RequestPostProcessor travelAdmin(String corpCd) {
        return as(TRAVEL_ADMIN_SUB, "travel.admin@" + corpCd.toLowerCase() + ".example", corpCd, "travel_admin");
    }

    public static RequestPostProcessor supportAgent() {
        return as(AGENT_SUB, "agent@bakeyourtrip.example", null, "support_agent");
    }

    public static RequestPostProcessor supportSupervisor() {
        return as(SUPERVISOR_SUB, "supervisor@bakeyourtrip.example", null, "support_supervisor");
    }

    public static RequestPostProcessor financeApprover() {
        return as(FINANCE_SUB, "finance@bakeyourtrip.example", null, "finance_approver");
    }

    public static RequestPostProcessor opsAnalyst() {
        return as(OPS_SUB, "ops@bakeyourtrip.example", null, "ops_analyst");
    }

    public static RequestPostProcessor integration() {
        return as(INTEGRATION_SUB, "service-account-byt-integration", null, "integration");
    }
}
