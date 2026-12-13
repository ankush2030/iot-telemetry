package com.ankush.iot.platform.identity.security;

import com.ankush.iot.platform.identity.entity.UserType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class CurrentUser {

    public Long userId() {
        return Long.valueOf(requireJwt().getSubject());
    }

    public Long orgId() {
        Object raw = requireJwt().getClaim("org_id");
        if (raw == null) {
            return null;
        }
        if (raw instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(raw.toString());
    }

    public Long requireOrgId() {
        Long orgId = orgId();
        if (orgId == null) {
            throw new AccessDeniedException("Organization context is required");
        }
        return orgId;
    }

    public UserType userType() {
        String raw = requireJwt().getClaimAsString("user_type");
        if (raw == null) {
            throw new AuthenticationCredentialsNotFoundException("Missing user_type claim");
        }
        return UserType.valueOf(raw);
    }

    private Jwt requireJwt() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return jwt;
        }
        throw new AuthenticationCredentialsNotFoundException("No authenticated JWT user in SecurityContext");
    }
}
