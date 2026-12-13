package com.ankush.iot.platform.identity.controller;

import com.ankush.iot.platform.identity.dto.RoleCreateRequest;
import com.ankush.iot.platform.identity.dto.RoleResponse;
import com.ankush.iot.platform.identity.dto.RoleUpdateRequest;
import com.ankush.iot.platform.identity.service.RoleService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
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
import java.util.List;

@RestController
@RequestMapping("/api/v1/roles")
@RequiredArgsConstructor
@Tag(name = "Roles")
public class RoleController {

    private final RoleService roleService;

    @GetMapping
    @PreAuthorize("hasAuthority('ROLES_READ')")
    public List<RoleResponse> list() {
        return roleService.list();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLES_READ')")
    public RoleResponse get(@PathVariable Long id) {
        return roleService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('ROLES_MANAGE')")
    public ResponseEntity<RoleResponse> create(@Valid @RequestBody RoleCreateRequest req) {
        RoleResponse created = roleService.create(req);
        return ResponseEntity
                .created(URI.create("/api/v1/roles/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('ROLES_MANAGE')")
    public RoleResponse update(@PathVariable Long id, @Valid @RequestBody RoleUpdateRequest req) {
        return roleService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('ROLES_MANAGE')")
    public void delete(@PathVariable Long id) {
        roleService.delete(id);
    }
}
