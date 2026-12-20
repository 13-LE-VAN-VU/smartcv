package com.smartcv.admin.controller;

import com.smartcv.admin.dto.SkillRelationshipRequest;
import com.smartcv.admin.dto.SkillRelationshipResponse;
import com.smartcv.admin.dto.SkillRelationshipStatusRequest;
import com.smartcv.admin.service.AdminSkillRelationshipService;
import com.smartcv.persistence.entity.skill.SkillRelationshipStatus;
import com.smartcv.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/skill-relationships")
public class AdminSkillRelationshipController {

    private final AdminSkillRelationshipService service;

    public AdminSkillRelationshipController(AdminSkillRelationshipService service) {
        this.service = service;
    }

    @GetMapping
    public List<SkillRelationshipResponse> list() {
        return service.list().stream().map(SkillRelationshipResponse::from).toList();
    }

    @PostMapping
    public ResponseEntity<SkillRelationshipResponse> create(
            @AuthenticationPrincipal CustomUserDetails admin,
            @Valid @RequestBody SkillRelationshipRequest request
    ) {
        var result = service.create(
                admin.getUserId(), request.requiredSkillId(), request.candidateSkillId(),
                request.relationshipType(), request.rationale(), request.priority()
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(SkillRelationshipResponse.from(result));
    }

    @PutMapping("/{relationshipId}")
    public SkillRelationshipResponse update(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long relationshipId,
            @Valid @RequestBody SkillRelationshipRequest request
    ) {
        return SkillRelationshipResponse.from(service.update(
                admin.getUserId(), relationshipId, request.requiredSkillId(), request.candidateSkillId(),
                request.relationshipType(), request.rationale(), request.priority()
        ));
    }

    @PatchMapping("/{relationshipId}/status")
    public SkillRelationshipResponse changeStatus(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long relationshipId,
            @Valid @RequestBody SkillRelationshipStatusRequest request
    ) {
        return SkillRelationshipResponse.from(
                service.changeStatus(admin.getUserId(), relationshipId, request.status())
        );
    }

    @DeleteMapping("/{relationshipId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long relationshipId
    ) {
        service.delete(admin.getUserId(), relationshipId);
        return ResponseEntity.noContent().build();
    }
}
