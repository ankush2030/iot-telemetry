package com.ankush.iot.platform.identity.repository;

import com.ankush.iot.platform.identity.entity.AppUser;
import com.ankush.iot.platform.identity.entity.UserStatus;
import com.ankush.iot.platform.identity.entity.UserType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface AppUserRepository extends JpaRepository<AppUser, Long> {

    Optional<AppUser> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByUserType(UserType userType);

    long countByOrgId(Long orgId);

    @Query("select u.orgId, count(u) from AppUser u where u.orgId in :orgIds group by u.orgId")
    List<Object[]> countUsersByOrgIds(@Param("orgIds") Collection<Long> orgIds);

    Page<AppUser> findAllByOrgId(Long orgId, Pageable pageable);

    Optional<AppUser> findByIdAndOrgId(Long id, Long orgId);

    boolean existsByRoleId(Long roleId);

    long countByRoleId(Long roleId);

    @Query("select u.roleId, count(u) from AppUser u where u.roleId in :roleIds group by u.roleId")
    List<Object[]> countUsersByRoleIds(@Param("roleIds") Collection<Long> roleIds);

    long countByOrgIdAndRoleIdAndStatus(Long orgId, Long roleId, UserStatus status);
}
