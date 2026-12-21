package com.smartcv.admin.controller;

import com.smartcv.admin.dto.AdminScoreConfigResponse;
import com.smartcv.persistence.entity.scoring.ScoreConfigStatus;
import com.smartcv.persistence.repository.scoring.ScoreConfigRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/score-config")
public class AdminScoreConfigController {

    private final ScoreConfigRepository repository;

    public AdminScoreConfigController(ScoreConfigRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public AdminScoreConfigResponse getActiveConfig() {
        return repository.findByStatus(ScoreConfigStatus.ACTIVE)
                .map(AdminScoreConfigResponse::from)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Chưa có cấu hình trọng số đang hoạt động."
                ));
    }
}
