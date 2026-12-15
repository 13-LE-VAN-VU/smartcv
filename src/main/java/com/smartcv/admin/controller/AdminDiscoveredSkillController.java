package com.smartcv.admin.controller;

import com.smartcv.admin.dto.*;
import com.smartcv.admin.service.AdminDiscoveredSkillService;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.SuggestedSkillType;
import com.smartcv.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin/discovered-skills")
public class AdminDiscoveredSkillController {

    private static final int MAX_PAGE_SIZE = 100;
    private final AdminDiscoveredSkillService service;

    public AdminDiscoveredSkillController(AdminDiscoveredSkillService service) {
        this.service = service;
    }

    @GetMapping
    public Page<DiscoveredSkillResponse> search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) DiscoveredSkillStatus status,
            @RequestParam(required = false) SuggestedSkillType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "page phải >= 0 và size phải từ 1 đến 100");
        }
        return service.search(q, status, type,
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "lastSeenAt")));
    }

    @GetMapping("/{id}")
    public DiscoveredSkillDetailResponse detail(@PathVariable Long id) {
        return service.getDetail(id);
    }

    @PostMapping("/{id}/approve")
    public DiscoveredSkillResponse approve(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody ApproveDiscoveredSkillRequest request
    ) {
        return service.approve(admin.getUserId(), id, request);
    }

    @PostMapping("/{id}/reject")
    public DiscoveredSkillResponse reject(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody RejectDiscoveredSkillRequest request
    ) {
        return service.reject(admin.getUserId(), id, request.reviewNote());
    }

    @PostMapping("/{id}/merge")
    public DiscoveredSkillResponse merge(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long id,
            @Valid @RequestBody MergeDiscoveredSkillRequest request
    ) {
        return service.merge(admin.getUserId(), id,
                request.targetSkillId(), request.reviewNote());
    }
}
