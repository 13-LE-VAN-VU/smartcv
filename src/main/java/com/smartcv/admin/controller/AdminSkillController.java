package com.smartcv.admin.controller;

import com.smartcv.admin.dto.SkillRequest;
import com.smartcv.admin.dto.SkillResponse;
import com.smartcv.admin.dto.SkillStatusRequest;
import com.smartcv.admin.dto.SkillSynonymRequest;
import com.smartcv.admin.dto.SkillSynonymResponse;
import com.smartcv.admin.service.AdminSkillService;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.security.CustomUserDetails;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/skills")
public class AdminSkillController {

    private static final int MAX_PAGE_SIZE = 100;

    private final AdminSkillService adminSkillService;

    public AdminSkillController(AdminSkillService adminSkillService) {
        this.adminSkillService = adminSkillService;
    }

    @GetMapping
    public Page<SkillResponse> searchSkills(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) SkillStatus status,
            @RequestParam(required = false) SkillType type,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "page phải >= 0 và size phải từ 1 đến 100"
            );
        }

        return adminSkillService.search(
                q,
                status,
                type,
                PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "name"))
        ).map(SkillResponse::from);
    }

    @GetMapping("/{skillId}")
    public SkillResponse getSkill(@PathVariable Long skillId) {
        return SkillResponse.from(adminSkillService.getSkill(skillId));
    }

    @PostMapping
    public ResponseEntity<SkillResponse> createSkill(
            @AuthenticationPrincipal CustomUserDetails admin,
            @Valid @RequestBody SkillRequest request
    ) {
        SkillResponse response = SkillResponse.from(
                adminSkillService.createSkill(
                        admin.getUserId(),
                        request.name(),
                        request.type(),
                        request.description()
                )
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{skillId}")
    public SkillResponse updateSkill(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long skillId,
            @Valid @RequestBody SkillRequest request
    ) {
        return SkillResponse.from(
                adminSkillService.updateSkill(
                        admin.getUserId(),
                        skillId,
                        request.name(),
                        request.type(),
                        request.description()
                )
        );
    }

    @PatchMapping("/{skillId}/status")
    public SkillResponse changeSkillStatus(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long skillId,
            @Valid @RequestBody SkillStatusRequest request
    ) {
        return SkillResponse.from(
                adminSkillService.changeSkillStatus(
                        admin.getUserId(), skillId, request.status()
                )
        );
    }

    @GetMapping("/{skillId}/synonyms")
    public List<SkillSynonymResponse> getSynonyms(@PathVariable Long skillId) {
        return adminSkillService.getSynonyms(skillId).stream()
                .map(SkillSynonymResponse::from)
                .toList();
    }

    @PostMapping("/{skillId}/synonyms")
    public ResponseEntity<SkillSynonymResponse> createSynonym(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long skillId,
            @Valid @RequestBody SkillSynonymRequest request
    ) {
        SkillSynonymResponse response = SkillSynonymResponse.from(
                adminSkillService.createSynonym(
                        admin.getUserId(), skillId, request.synonym()
                )
        );
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{skillId}/synonyms/{synonymId}")
    public SkillSynonymResponse updateSynonym(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long skillId,
            @PathVariable Long synonymId,
            @Valid @RequestBody SkillSynonymRequest request
    ) {
        return SkillSynonymResponse.from(
                adminSkillService.updateSynonym(
                        admin.getUserId(), skillId, synonymId, request.synonym()
                )
        );
    }

    @DeleteMapping("/{skillId}/synonyms/{synonymId}")
    public ResponseEntity<Void> deleteSynonym(
            @AuthenticationPrincipal CustomUserDetails admin,
            @PathVariable Long skillId,
            @PathVariable Long synonymId
    ) {
        adminSkillService.deleteSynonym(admin.getUserId(), skillId, synonymId);
        return ResponseEntity.noContent().build();
    }
}
