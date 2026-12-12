package com.ankush.iot.platform.catalog.repository;

import com.ankush.iot.platform.catalog.entity.DataPoint;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DataPointRepository extends JpaRepository<DataPoint, Long> {

    boolean existsByKey(String key);
}