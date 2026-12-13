package com.ankush.iot.platform.identity.repository;

import com.ankush.iot.platform.identity.entity.Role;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RoleRepository extends JpaRepository<Role, Long> {

    List<Role> findAllByOrgIdOrderBySystemDescNameAsc(Long orgId);

    Optional<Role> findByIdAndOrgId(Long id, Long orgId);

    Optional<Role> findByOrgIdAndNameAndSystemTrue(Long orgId, String name);

    boolean existsByOrgIdAndNameIgnoreCase(Long orgId, String name);

    boolean existsByOrgIdAndNameIgnoreCaseAndIdNot(Long orgId, String name, Long id);
}
