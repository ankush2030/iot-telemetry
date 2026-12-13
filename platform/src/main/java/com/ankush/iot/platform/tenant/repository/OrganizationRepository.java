package com.ankush.iot.platform.tenant.repository;

import com.ankush.iot.platform.tenant.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrganizationRepository extends JpaRepository<Organization, Long> {

    boolean existsByKey(String key);
}
