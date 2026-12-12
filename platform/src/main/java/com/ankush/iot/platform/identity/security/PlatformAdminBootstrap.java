package com.ankush.iot.platform.identity.security;

import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;
import com.ankush.iot.platform.identity.repository.AppUserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
public class PlatformAdminBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(PlatformAdminBootstrap.class);

    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final String adminFullName;

    public PlatformAdminBootstrap(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.admin.email}") String adminEmail,
            @Value("${app.bootstrap.admin.password:}") String adminPassword,
            @Value("${app.bootstrap.admin.full-name}") String adminFullName) {
        this.appUserRepository = appUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail;
        this.adminPassword = adminPassword;
        this.adminFullName = adminFullName;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (appUserRepository.existsByUserType(UserType.PLATFORM)) {
            return;
        }
        if (adminPassword == null || adminPassword.isBlank()) {
            log.warn("No PLATFORM user exists and app.bootstrap.admin.password is blank; skipping platform admin bootstrap");
            return;
        }

        AppUser admin = new AppUser(
                null,
                adminEmail.trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(adminPassword),
                adminFullName.trim(),
                UserType.PLATFORM,
                UserStatus.ACTIVE,
                false
        );
        appUserRepository.save(admin);
        log.info("Bootstrapped initial platform admin account: {}", admin.getEmail());
    }
}
