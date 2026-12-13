package com.ankush.iot.platform.identity.controller;

import com.ankush.iot.platform.common.dto.PageResponse;
import com.ankush.iot.platform.identity.dto.OrgUserCreateRequest;
import com.ankush.iot.platform.identity.dto.OrgUserResponse;
import com.ankush.iot.platform.identity.dto.OrgUserStatusUpdateRequest;
import com.ankush.iot.platform.identity.dto.OrgUserUpdateRequest;
import com.ankush.iot.platform.identity.service.OrgUserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users")
public class OrgUserController {

    private final OrgUserService orgUserService;

    @GetMapping
    @PreAuthorize("hasAuthority('USERS_READ')")
    public PageResponse<OrgUserResponse> list(@PageableDefault(size = 20, sort = "id") Pageable pageable) {
        return orgUserService.list(pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('USERS_READ')")
    public OrgUserResponse get(@PathVariable Long id) {
        return orgUserService.get(id);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('USERS_MANAGE')")
    public ResponseEntity<OrgUserResponse> create(@Valid @RequestBody OrgUserCreateRequest req) {
        OrgUserResponse created = orgUserService.create(req);
        return ResponseEntity
                .created(URI.create("/api/v1/users/" + created.id()))
                .body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('USERS_MANAGE')")
    public OrgUserResponse update(@PathVariable Long id, @Valid @RequestBody OrgUserUpdateRequest req) {
        return orgUserService.update(id, req);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('USERS_MANAGE')")
    public OrgUserResponse updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody OrgUserStatusUpdateRequest req) {
        return orgUserService.updateStatus(id, req);
    }
}
