package com.ankush.iot.platform.catalog.controller;

import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointCreateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointResponse;
import com.ankush.iot.platform.catalog.dto.AssetTypeDataPointUpdateRequest;
import com.ankush.iot.platform.catalog.service.AssetTypeDataPointService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog/asset-types/{assetTypeId}/data-points")
@RequiredArgsConstructor
@Tag(name = "Catalog - Asset Type Data Points")
public class AssetTypeDataPointController {

    private final AssetTypeDataPointService service;

    @GetMapping
    public List<AssetTypeDataPointResponse> list(@PathVariable Long assetTypeId) {
        return service.list(assetTypeId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssetTypeDataPointResponse add(@PathVariable Long assetTypeId,
                                          @Valid @RequestBody AssetTypeDataPointCreateRequest req) {
        return service.add(assetTypeId, req);
    }

    @PutMapping("/{dataPointId}")
    public AssetTypeDataPointResponse update(@PathVariable Long assetTypeId,
                                             @PathVariable Long dataPointId,
                                             @Valid @RequestBody AssetTypeDataPointUpdateRequest req) {
        return service.update(assetTypeId, dataPointId, req);
    }

    @DeleteMapping("/{dataPointId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long assetTypeId, @PathVariable Long dataPointId) {
        service.remove(assetTypeId, dataPointId);
    }
}