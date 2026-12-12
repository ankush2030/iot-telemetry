package com.ankush.iot.platform.catalog.service;

import com.ankush.iot.platform.catalog.dto.DataPointCreateRequest;
import com.ankush.iot.platform.catalog.dto.DataPointResponse;
import com.ankush.iot.platform.catalog.dto.DataPointUpdateRequest;
import com.ankush.iot.platform.catalog.entity.DataPoint;
import com.ankush.iot.platform.catalog.repository.AssetTypeDataPointRepository;
import com.ankush.iot.platform.catalog.repository.DataPointRepository;
import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.common.exception.ConflictException;
import com.ankush.iot.platform.common.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)     // default for all methods; writes override below
public class DataPointService {

    private final DataPointRepository dataPointRepository;
    private final AssetTypeDataPointRepository mappingRepository;

    @Transactional
    public DataPointResponse create(DataPointCreateRequest req) {
        if (dataPointRepository.existsByKey(req.key())) {
            throw new ConflictException("Data point with key '" + req.key() + "' already exists");
        }
        DataPoint dp = new DataPoint(req.key(), req.name(), req.description(), req.dataType());
        return DataPointResponse.from(dataPointRepository.save(dp));
    }

    public PageResponse<DataPointResponse> list(Pageable pageable) {
        return PageResponse.from(dataPointRepository.findAll(pageable).map(DataPointResponse::from));
    }

    public DataPointResponse get(Long id) {
        return DataPointResponse.from(findOrThrow(id));
    }

    @Transactional
    public DataPointResponse update(Long id, DataPointUpdateRequest req) {
        DataPoint dp = findOrThrow(id);
        if (dp.getDataType() != req.dataType() && mappingRepository.existsByDataPointId(id)) {
            throw new ConflictException("Cannot change dataType: data point is mapped to one or more asset types");
        }
        dp.setName(req.name());
        dp.setDescription(req.description());
        dp.setDataType(req.dataType());
        // saveAndFlush → UPDATE runs now → @PreUpdate sets updatedAt before we build the response
        return DataPointResponse.from(dataPointRepository.saveAndFlush(dp));
    }

    @Transactional
    public void delete(Long id) {
        DataPoint dp = findOrThrow(id);
        if (mappingRepository.existsByDataPointId(id)) {
            throw new ConflictException("Cannot delete: data point is mapped to one or more asset types");
        }
        dataPointRepository.delete(dp);
    }

    private DataPoint findOrThrow(Long id) {
        return dataPointRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("DataPoint", id));
    }
}