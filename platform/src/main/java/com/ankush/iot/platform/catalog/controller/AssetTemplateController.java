package com.ankush.iot.platform.catalog.controller;

import com.ankush.iot.platform.catalog.dto.AssetTemplateCreateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTemplateResponse;
import com.ankush.iot.platform.catalog.dto.AssetTemplateStatusUpdateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTemplateUpdateRequest;
import com.ankush.iot.platform.catalog.service.AssetTemplateService;
import com.ankush.iot.platform.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/catalog/asset-templates")
@RequiredArgsConstructor
@Tag(name = "Catalog - Asset Templates")
public class AssetTemplateController {

    private final AssetTemplateService service;

    @PostMapping
    public ResponseEntity<AssetTemplateResponse> create(@Valid @RequestBody AssetTemplateCreateRequest req) {
        AssetTemplateResponse created = service.create(req);
        return ResponseEntity
                .created(URI.create("/api/v1/catalog/asset-templates/" + created.id()))
                .body(created);
    }

    @GetMapping
    public PageResponse<AssetTemplateResponse> list(
            @RequestParam(required = false) Long assetTypeId,
            @PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return service.list(assetTypeId, pageable);
    }

    @GetMapping("/{id}")
    public AssetTemplateResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public AssetTemplateResponse update(
            @PathVariable Long id,
            @Valid @RequestBody AssetTemplateUpdateRequest req) {
        return service.update(id, req);
    }

    @PatchMapping("/{id}/status")
    public AssetTemplateResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AssetTemplateStatusUpdateRequest req) {
        return service.updateStatus(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
