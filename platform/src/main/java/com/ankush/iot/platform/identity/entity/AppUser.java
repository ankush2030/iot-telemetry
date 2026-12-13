package com.ankush.iot.platform.identity.entity;

import com.ankush.iot.platform.common.persistence.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(name = "app_user")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AppUser extends BaseEntity {

    @Column(name = "org_id")
    private Long orgId;

    @Setter
    @Column(name = "role_id")
    private Long roleId;

    @Column(name = "email", nullable = false, updatable = false, unique = true, length = 255)
    private String email;

    @Setter
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Setter
    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_type", nullable = false, updatable = false, length = 20)
    private UserType userType;

    @Setter
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private UserStatus status = UserStatus.ACTIVE;

    @Setter
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    @Setter
    @Column(name = "last_login_at")
    private Instant lastLoginAt;

    public AppUser(
            Long orgId,
            String email,
            String passwordHash,
            String fullName,
            UserType userType,
            UserStatus status,
            boolean mustChangePassword) {
        this(orgId, null, email, passwordHash, fullName, userType, status, mustChangePassword);
    }

    public AppUser(
            Long orgId,
            Long roleId,
            String email,
            String passwordHash,
            String fullName,
            UserType userType,
            UserStatus status,
            boolean mustChangePassword) {
        this.orgId = orgId;
        this.roleId = roleId;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.userType = userType;
        this.status = status;
        this.mustChangePassword = mustChangePassword;
    }
}
