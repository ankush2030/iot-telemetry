package com.ankush.iot.platform.catalog.controller;

import com.ankush.iot.platform.catalog.dto.AssetTypeCreateRequest;
import com.ankush.iot.platform.catalog.dto.AssetTypeResponse;
import com.ankush.iot.platform.catalog.dto.AssetTypeUpdateRequest;
import com.ankush.iot.platform.catalog.service.AssetTypeService;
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
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/catalog/asset-types")
@RequiredArgsConstructor
@Tag(name = "Catalog - Asset Types")
public class AssetTypeController {

    private final AssetTypeService service;

    @PostMapping
    public ResponseEntity<AssetTypeResponse> create(@Valid @RequestBody AssetTypeCreateRequest req) {
        AssetTypeResponse created = service.create(req);
        return ResponseEntity
                .created(URI.create("/api/v1/catalog/asset-types/" + created.id()))
                .body(created);                                     // 201 + Location header
    }

    @GetMapping
    public PageResponse<AssetTypeResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return service.list(pageable);                              // ?page=0&size=20&sort=key,asc
    }

    @GetMapping("/{id}")
    public AssetTypeResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public AssetTypeResponse update(@PathVariable Long id, @Valid @RequestBody AssetTypeUpdateRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)                          // 204
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}