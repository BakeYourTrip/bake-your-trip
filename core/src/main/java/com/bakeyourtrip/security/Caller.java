package com.bakeyourtrip.security;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

import com.bakeyourtrip.common.ApiException;

/** The authenticated REST caller, read from the Keycloak access token. */
public record Caller(String sub, String username, Set<String> roles, String corpCd) {

    public static final Set<String> STAFF_ROLES = Set.of("integration", "support_agent", "support_supervisor", "finance_approver");

    public Caller {
        roles = roles == null ? Set.of() : Set.copyOf(roles);
        corpCd = corpCd == null || corpCd.isBlank() ? null : corpCd.trim();
    }

    public static Caller of(Jwt jwt) {
        return new Caller(jwt.getSubject(), username(jwt), realmRoles(jwt), jwt.getClaimAsString("corp_cd"));
    }

    /** The caller of the current request; a 401 problem when there is none. */
    public static Caller current() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Jwt jwt) {
            return of(jwt);
        }
        throw new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", "Authentication is required");
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    public boolean isIntegration() {
        return hasRole("integration");
    }

    public boolean isSupportAgent() {
        return hasRole("support_agent");
    }

    public boolean isSupportSupervisor() {
        return hasRole("support_supervisor");
    }

    public boolean isFinanceApprover() {
        return hasRole("finance_approver");
    }

    /** Integration, support agents, supervisors and finance approvers see everything. */
    public boolean isStaff() {
        return roles.stream().anyMatch(STAFF_ROLES::contains);
    }

    public boolean isTravelAdmin() {
        return hasRole("travel_admin");
    }

    public boolean isTraveller() {
        return hasRole("traveller");
    }

    /** Name recorded in REQ_BY / APPR_BY style columns. */
    public String principalName() {
        return username != null ? username : sub;
    }

    @SuppressWarnings("unchecked")
    static Set<String> realmRoles(Jwt jwt) {
        Object access = jwt.getClaim("realm_access");
        if (access instanceof Map<?, ?> map && map.get("roles") instanceof Collection<?> roles) {
            return Set.copyOf(((Collection<Object>) roles).stream().map(String::valueOf).toList());
        }
        return Set.of();
    }

    private static String username(Jwt jwt) {
        String preferred = jwt.getClaimAsString("preferred_username");
        return preferred != null ? preferred : jwt.getClaimAsString("email");
    }

    static List<String> authorities(Set<String> roles) {
        return roles.stream().map(r -> "ROLE_" + r).sorted().toList();
    }
}
