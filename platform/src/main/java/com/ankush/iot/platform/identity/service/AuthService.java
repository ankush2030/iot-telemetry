package com.ankush.iot.platform.identity.service;

import com.ankush.iot.platform.common.exception.BadRequestException;
import com.ankush.iot.platform.common.exception.OrganizationSuspendedException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import com.ankush.iot.platform.identity.dto.ChangePasswordRequest;
import com.ankush.iot.platform.identity.dto.CurrentUserResponse;
import com.ankush.iot.platform.identity.dto.LoginRequest;
import com.ankush.iot.platform.identity.dto.LoginResponse;
import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import com.ankush.iot.platform.identity.security.JwtProperties;
import com.ankush.iot.platform.identity.security.JwtTokenService;
import com.ankush.iot.platform.tenant.entity.OrgStatus;
import com.ankush.iot.platform.tenant.entity.Organization;
import com.ankush.iot.platform.tenant.repository.OrganizationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final AppUserRepository appUserRepository;
    private final OrganizationRepository organizationRepository;
    private final AuthorityService authorityService;
    private final JwtTokenService jwtTokenService;
    private final JwtProperties jwtProperties;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public LoginResponse login(LoginRequest req) {
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);

        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(normalizedEmail, req.password())
            );
        } catch (DisabledException ex) {
            throw new DisabledException("Account is disabled", ex);
        } catch (AuthenticationException ex) {
            throw new BadCredentialsException("Invalid email or password", ex);
        }

        AppUser user = appUserRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));

        if (user.getUserType() == UserType.ORG) {
            Organization org = organizationRepository.findById(user.getOrgId())
                    .orElseThrow(() -> new BadCredentialsException("Invalid email or password"));
            if (org.getStatus() == OrgStatus.SUSPENDED) {
                throw new OrganizationSuspendedException("Organization is suspended");
            }
        }

        user.setLastLoginAt(Instant.now());
        appUserRepository.save(user);

        String token = jwtTokenService.generateToken(user);
        return LoginResponse.bearer(token, jwtProperties.accessTokenTtl().toSeconds(), user.isMustChangePassword());
    }

    public CurrentUserResponse me(Long userId) {
        AppUser user = findUserOrThrow(userId);
        return CurrentUserResponse.from(user, authorityService.authoritiesFor(user));
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest req) {
        AppUser user = findUserOrThrow(userId);

        if (!passwordEncoder.matches(req.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        if (passwordEncoder.matches(req.newPassword(), user.getPasswordHash())) {
            throw new BadRequestException("New password must be different from current password");
        }

        user.setPasswordHash(passwordEncoder.encode(req.newPassword()));
        user.setMustChangePassword(false);
        appUserRepository.save(user);
    }

    private AppUser findUserOrThrow(Long userId) {
        return appUserRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
    }
}
