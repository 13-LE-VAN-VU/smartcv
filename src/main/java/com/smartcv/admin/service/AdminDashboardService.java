package com.smartcv.admin.service;

import com.smartcv.admin.dto.AdminDashboardActivityResponse;
import com.smartcv.admin.dto.AdminDashboardSummaryResponse;
import com.smartcv.admin.dto.AdminDiscoveryRunStatisticsResponse;
import com.smartcv.persistence.entity.analysis.SkillDiscoveryRunStatus;
import com.smartcv.persistence.entity.skill.DiscoveredSkillStatus;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.analysis.AnalysisSkillDiscoveryRunRepository;
import com.smartcv.persistence.repository.audit.AdminLogRepository;
import com.smartcv.persistence.repository.audit.AdminReviewActivityProjection;
import com.smartcv.persistence.repository.skill.DiscoveredSkillRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminDashboardService {

    private static final int DEFAULT_ACTIVITY_DAYS = 30;
    private static final int MAX_ACTIVITY_DAYS = 366;

    private final SkillRepository skillRepository;
    private final DiscoveredSkillRepository discoveredSkillRepository;
    private final AnalysisSkillDiscoveryRunRepository discoveryRunRepository;
    private final AdminLogRepository adminLogRepository;

    public AdminDashboardService(
            SkillRepository skillRepository,
            DiscoveredSkillRepository discoveredSkillRepository,
            AnalysisSkillDiscoveryRunRepository discoveryRunRepository,
            AdminLogRepository adminLogRepository
    ) {
        this.skillRepository = skillRepository;
        this.discoveredSkillRepository = discoveredSkillRepository;
        this.discoveryRunRepository = discoveryRunRepository;
        this.adminLogRepository = adminLogRepository;
    }

    @Transactional(readOnly = true)
    public AdminDashboardSummaryResponse getSummary() {
        return new AdminDashboardSummaryResponse(
                skillRepository.count(),
                skillRepository.countByType(SkillType.HARD),
                skillRepository.countByType(SkillType.SOFT),
                skillRepository.countByStatus(SkillStatus.ACTIVE),
                skillRepository.countByStatus(SkillStatus.INACTIVE),
                discoveredSkillRepository.count(),
                discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.PENDING),
                discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.APPROVED),
                discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.REJECTED),
                discoveredSkillRepository.countByStatus(DiscoveredSkillStatus.MERGED)
        );
    }

    @Transactional(readOnly = true)
    public AdminDiscoveryRunStatisticsResponse getDiscoveryRunStatistics() {
        return new AdminDiscoveryRunStatisticsResponse(
                discoveryRunRepository.count(),
                discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.PENDING),
                discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.COMPLETED),
                discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.FAILED),
                discoveryRunRepository.countByStatus(SkillDiscoveryRunStatus.SKIPPED)
        );
    }

    @Transactional(readOnly = true)
    public AdminDashboardActivityResponse getReviewActivity(
            LocalDate from, LocalDate to
    ) {
        LocalDate today = LocalDate.now();
        LocalDate effectiveTo = to == null ? today : to;
        LocalDate effectiveFrom = from == null
                ? effectiveTo.minusDays(DEFAULT_ACTIVITY_DAYS - 1L)
                : from;
        validateDateRange(effectiveFrom, effectiveTo);

        LocalDateTime fromTime = effectiveFrom.atStartOfDay();
        LocalDateTime toTimeExclusive = effectiveTo.plusDays(1).atStartOfDay();

        Map<LocalDate, long[]> countsByDate = new HashMap<>();
        List<AdminReviewActivityProjection> rows =
                adminLogRepository.countDiscoveredSkillReviewActionsByDay(
                        fromTime, toTimeExclusive);

        for (AdminReviewActivityProjection row : rows) {
            LocalDate date = row.getActivityDate().toLocalDate();
            long[] counts = countsByDate.computeIfAbsent(date, ignored -> new long[3]);
            switch (row.getActionType()) {
                case "APPROVE_DISCOVERED_SKILL" -> counts[0] = row.getTotal();
                case "REJECT_DISCOVERED_SKILL" -> counts[1] = row.getTotal();
                case "MERGE_DISCOVERED_SKILL" -> counts[2] = row.getTotal();
                default -> { /* Query đã giới hạn action type. */ }
            }
        }

        List<AdminDashboardActivityResponse.DailyReviewActivity> activities =
                new ArrayList<>();
        for (LocalDate date = effectiveFrom; !date.isAfter(effectiveTo); date = date.plusDays(1)) {
            long[] counts = countsByDate.getOrDefault(date, new long[3]);
            long total = counts[0] + counts[1] + counts[2];
            activities.add(new AdminDashboardActivityResponse.DailyReviewActivity(
                    date, counts[0], counts[1], counts[2], total));
        }

        return new AdminDashboardActivityResponse(
                effectiveFrom, effectiveTo, List.copyOf(activities));
    }

    private static void validateDateRange(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Ngày bắt đầu không được sau ngày kết thúc");
        }
        if (from.plusDays(MAX_ACTIVITY_DAYS - 1L).isBefore(to)) {
            throw new IllegalArgumentException(
                    "Khoảng thời gian thống kê không được vượt quá 366 ngày");
        }
    }
}
