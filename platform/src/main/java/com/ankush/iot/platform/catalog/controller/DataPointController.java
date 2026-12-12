package com.ankush.iot.platform.catalog.controller;

import com.ankush.iot.platform.catalog.dto.DataPointCreateRequest;
import com.ankush.iot.platform.catalog.dto.DataPointResponse;
import com.ankush.iot.platform.catalog.dto.DataPointUpdateRequest;
import com.ankush.iot.platform.catalog.service.DataPointService;
import com.ankush.iot.platform.common.dto.PageResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/catalog/data-points")
@RequiredArgsConstructor
@Tag(name = "Catalog - Data Points")
public class DataPointController {

    private final DataPointService service;

    @PostMapping
    public ResponseEntity<DataPointResponse> create(@Valid @RequestBody DataPointCreateRequest req) {
        DataPointResponse created = service.create(req);
        return ResponseEntity
                .created(URI.create("/api/v1/catalog/data-points/" + created.id()))
                .body(created);                                     // 201 + Location header
    }

    @GetMapping
    public PageResponse<DataPointResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return service.list(pageable);                              // ?page=0&size=20&sort=key,asc
    }

    @GetMapping("/{id}")
    public DataPointResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PutMapping("/{id}")
    public DataPointResponse update(@PathVariable Long id, @Valid @RequestBody DataPointUpdateRequest req) {
        return service.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)                          // 204
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}