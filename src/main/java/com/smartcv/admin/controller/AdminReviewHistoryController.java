package com.smartcv.admin.controller;

import com.smartcv.admin.dto.AdminReviewAction;
import com.smartcv.admin.dto.AdminReviewHistoryResponse;
import com.smartcv.admin.service.AdminReviewHistoryService;
import com.smartcv.persistence.entity.audit.AdminLogResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/review-history")
public class AdminReviewHistoryController {

    private static final int MAX_PAGE_SIZE = 100;
    private final AdminReviewHistoryService service;

    public AdminReviewHistoryController(AdminReviewHistoryService service) {
        this.service = service;
    }

    @GetMapping
    public Page<AdminReviewHistoryResponse> search(
            @RequestParam(required = false) AdminReviewAction action,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String skill,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) AdminLogResult result,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "page phải >= 0 và size phải từ 1 đến 100");
        }
        Pageable pageable = PageRequest.of(
                page, size,
                Sort.by(Sort.Order.desc("createdAt"), Sort.Order.desc("id"))
        );
        return service.search(
                action == null ? null : action.name(),
                actor, skill, from, to, result, pageable);
    }
}
