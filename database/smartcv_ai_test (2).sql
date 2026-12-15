-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 15, 2026 at 11:13 AM
-- Server version: 10.4.32-MariaDB
-- PHP Version: 8.2.12

SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
START TRANSACTION;
SET time_zone = "+00:00";


/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!40101 SET NAMES utf8mb4 */;

--
-- Database: `smartcv_ai_test`
--

-- --------------------------------------------------------

--
-- Table structure for table `admin_logs`
--

CREATE TABLE `admin_logs` (
  `id` bigint(20) NOT NULL,
  `actor_id` bigint(20) NOT NULL,
  `action_type` varchar(100) NOT NULL,
  `target_type` enum('USER','SKILL','SKILL_SYNONYM','SCORE_CONFIG','DISCOVERED_SKILL') NOT NULL,
  `target_id` bigint(20) NOT NULL,
  `target_name_snapshot` varchar(255) NOT NULL,
  `old_value` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`old_value`)),
  `new_value` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`new_value`)),
  `result` enum('SUCCESS','FAILED') NOT NULL,
  `description` text DEFAULT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `analyses`
--

CREATE TABLE `analyses` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `cv_id` bigint(20) DEFAULT NULL,
  `score_config_id` bigint(20) NOT NULL,
  `status` enum('PENDING','RUNNING','COMPLETED','PARTIAL','FAILED') NOT NULL DEFAULT 'PENDING',
  `total_score` decimal(5,2) DEFAULT NULL,
  `hard_skill_score` decimal(5,2) DEFAULT NULL,
  `related_skill_score` decimal(5,2) DEFAULT NULL,
  `soft_skill_score` decimal(5,2) DEFAULT NULL,
  `ats_score` decimal(5,2) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL,
  `started_at` datetime(3) DEFAULT NULL,
  `completed_at` datetime(3) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `analysis_skills`
--

CREATE TABLE `analysis_skills` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `skill_id` bigint(20) NOT NULL,
  `skill_name_snapshot` varchar(255) NOT NULL,
  `skill_type_snapshot` enum('HARD','SOFT') NOT NULL,
  `requirement` enum('REQUIRED','PREFERRED','UNKNOWN') NOT NULL,
  `context` enum('USED','MENTIONED','LEARNING','UNKNOWN') NOT NULL,
  `match_status` enum('MATCHED','RELATED','MISSING') NOT NULL,
  `evidence_text` text DEFAULT NULL,
  `evidence_location` varchar(255) DEFAULT NULL,
  `related_skill_name` varchar(255) DEFAULT NULL,
  `relation_reason` text DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `analysis_skill_discovery_runs`
--

CREATE TABLE `analysis_skill_discovery_runs` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `status` enum('PENDING','COMPLETED','FAILED','SKIPPED') NOT NULL DEFAULT 'PENDING',
  `provider` varchar(50) DEFAULT NULL,
  `model` varchar(150) DEFAULT NULL,
  `error_code` varchar(100) DEFAULT NULL,
  `started_at` datetime(3) DEFAULT NULL,
  `completed_at` datetime(3) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `analysis_suggestions`
--

CREATE TABLE `analysis_suggestions` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `analysis_skill_id` bigint(20) DEFAULT NULL,
  `suggestion_type` enum('SKILL_GAP','CV_CONTENT','CV_FORMAT','ATS_IMPROVEMENT') NOT NULL,
  `source` enum('JAVA','AI','BOTH') NOT NULL,
  `content` text NOT NULL,
  `priority` enum('HIGH','MEDIUM','LOW') NOT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `analysis_tasks`
--

CREATE TABLE `analysis_tasks` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `task_type` enum('PDF_EXTRACTION','CV_STATISTICS','SKILL_MATCHING','SEMANTIC_MATCHING','CONTEXT_CLASSIFICATION','ATS_EVALUATION','SCORE_CALCULATION','CV_IMPROVEMENT_SUGGESTION') NOT NULL,
  `status` enum('PENDING','RUNNING','COMPLETED','FAILED','SKIPPED','NOT_APPLICABLE') NOT NULL DEFAULT 'PENDING',
  `error_code` varchar(100) DEFAULT NULL,
  `message` text DEFAULT NULL,
  `started_at` datetime(3) DEFAULT NULL,
  `completed_at` datetime(3) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `analysis_unrecognized_skills`
--

CREATE TABLE `analysis_unrecognized_skills` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `discovered_skill_id` bigint(20) NOT NULL,
  `skill_name_snapshot` varchar(255) NOT NULL,
  `normalized_name_snapshot` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `suggested_type` enum('HARD','SOFT','UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
  `source` enum('JD','CV','BOTH') NOT NULL,
  `ai_explanation` varchar(1000) DEFAULT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `api_logs`
--

CREATE TABLE `api_logs` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `analysis_task_id` bigint(20) NOT NULL,
  `task_type` enum('PDF_EXTRACTION','CV_STATISTICS','SKILL_MATCHING','SEMANTIC_MATCHING','CONTEXT_CLASSIFICATION','ATS_EVALUATION','SCORE_CALCULATION','CV_IMPROVEMENT_SUGGESTION') NOT NULL,
  `provider` varchar(100) NOT NULL,
  `model_name` varchar(150) NOT NULL,
  `status` enum('SUCCESS','FAILED') NOT NULL,
  `request_time` datetime(3) NOT NULL,
  `response_time` datetime(3) DEFAULT NULL,
  `duration_ms` bigint(20) DEFAULT NULL,
  `token_usage` int(11) DEFAULT NULL,
  `error_code` varchar(100) DEFAULT NULL,
  `error_message` text DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `ats_results`
--

CREATE TABLE `ats_results` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `criterion_code` varchar(50) NOT NULL,
  `criterion_name_snapshot` varchar(255) NOT NULL,
  `result` enum('PASS','WARN','FAIL') NOT NULL,
  `explanation` text DEFAULT NULL,
  `is_required` tinyint(1) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `cvs`
--

CREATE TABLE `cvs` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `file_name` varchar(255) NOT NULL,
  `storage_path` varchar(500) NOT NULL,
  `file_size_bytes` bigint(20) NOT NULL,
  `page_count` int(11) DEFAULT NULL,
  `extracted_text` longtext DEFAULT NULL,
  `extraction_status` enum('COMPLETED','FAILED') NOT NULL,
  `extraction_error_code` varchar(100) DEFAULT NULL,
  `uploaded_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `cv_snapshots`
--

CREATE TABLE `cv_snapshots` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `extracted_text` longtext DEFAULT NULL,
  `extraction_status` enum('COMPLETED','FAILED') NOT NULL,
  `extraction_error_code` varchar(100) DEFAULT NULL,
  `page_count` int(11) DEFAULT NULL,
  `word_count` int(11) DEFAULT NULL,
  `character_count` int(11) DEFAULT NULL,
  `has_email` tinyint(1) DEFAULT NULL,
  `has_phone` tinyint(1) DEFAULT NULL,
  `candidate_profile` enum('EARLY_CAREER','EXPERIENCED','UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
  `profile_detection_source` enum('AI','JAVA','DEFAULT_UNKNOWN') NOT NULL DEFAULT 'DEFAULT_UNKNOWN',
  `profile_detection_reason` text DEFAULT NULL,
  `profile_detection_evidence` longtext CHARACTER SET utf8mb4 COLLATE utf8mb4_bin DEFAULT NULL CHECK (json_valid(`profile_detection_evidence`)),
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `discovered_skills`
--

CREATE TABLE `discovered_skills` (
  `id` bigint(20) NOT NULL,
  `skill_name` varchar(255) NOT NULL,
  `normalized_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL,
  `suggested_type` enum('HARD','SOFT','UNKNOWN') NOT NULL DEFAULT 'UNKNOWN',
  `status` enum('PENDING','APPROVED','REJECTED','MERGED') NOT NULL DEFAULT 'PENDING',
  `resolved_skill_id` bigint(20) DEFAULT NULL,
  `occurrence_count` bigint(20) NOT NULL DEFAULT 1,
  `first_seen_at` datetime(3) NOT NULL,
  `last_seen_at` datetime(3) NOT NULL,
  `created_at` datetime(3) NOT NULL,
  `updated_at` datetime(3) NOT NULL,
  `review_note` varchar(1000) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `jd_snapshots`
--

CREATE TABLE `jd_snapshots` (
  `id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) NOT NULL,
  `job_title` varchar(255) NOT NULL,
  `jd_content` longtext NOT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `score_configs`
--

CREATE TABLE `score_configs` (
  `id` bigint(20) NOT NULL,
  `version` int(11) NOT NULL,
  `hard_skill_weight` decimal(5,2) NOT NULL,
  `related_skill_weight` decimal(5,2) NOT NULL,
  `soft_skill_weight` decimal(5,2) NOT NULL,
  `ats_weight` decimal(5,2) NOT NULL,
  `status` enum('ACTIVE','INACTIVE') NOT NULL DEFAULT 'INACTIVE',
  `active_slot` tinyint(4) GENERATED ALWAYS AS (case when `status` = 'ACTIVE' then 1 else NULL end) STORED,
  `created_at` datetime(3) NOT NULL,
  `activated_at` datetime(3) DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;

-- --------------------------------------------------------

--
-- Table structure for table `skills`
--

CREATE TABLE `skills` (
  `id` bigint(20) NOT NULL,
  `name` varchar(255) NOT NULL,
  `type` enum('HARD','SOFT') NOT NULL,
  `status` enum('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
  `description` text DEFAULT NULL,
  `created_at` datetime(3) NOT NULL,
  `updated_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `skill_synonyms`
--

CREATE TABLE `skill_synonyms` (
  `id` bigint(20) NOT NULL,
  `skill_id` bigint(20) NOT NULL,
  `synonym` varchar(255) NOT NULL,
  `normalized_value` varchar(255) NOT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `suggestion_evidences`
--

CREATE TABLE `suggestion_evidences` (
  `id` bigint(20) NOT NULL,
  `suggestion_id` bigint(20) NOT NULL,
  `evidence_text` text NOT NULL,
  `evidence_location` varchar(255) DEFAULT NULL,
  `evidence_source` enum('CV','JD') NOT NULL,
  `created_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `usage_logs`
--

CREATE TABLE `usage_logs` (
  `id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  `analysis_id` bigint(20) DEFAULT NULL,
  `usage_time` datetime(3) NOT NULL,
  `activity_type` varchar(100) NOT NULL,
  `status` enum('COMPLETED','PARTIAL','FAILED') DEFAULT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- --------------------------------------------------------

--
-- Table structure for table `users`
--

CREATE TABLE `users` (
  `id` bigint(20) NOT NULL,
  `full_name` varchar(100) DEFAULT NULL,
  `username` varchar(30) NOT NULL,
  `email` varchar(255) NOT NULL,
  `password_hash` varchar(255) NOT NULL,
  `role` enum('USER','ADMIN') NOT NULL DEFAULT 'USER',
  `status` enum('ACTIVE','BLOCKED') NOT NULL DEFAULT 'ACTIVE',
  `created_at` datetime(3) NOT NULL,
  `updated_at` datetime(3) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

--
-- Dumping data for table `users`
--

INSERT INTO `users` (`id`, `full_name`, `username`, `email`, `password_hash`, `role`, `status`, `created_at`, `updated_at`) VALUES
(11, 'le van vu', 'vulv.24itb', 'vulv.24itb@vku.udn.vn', '$2a$10$A1.VWMHrZssjKh6Fg0NqBOKx7xYgvARv0dOy0.uAaiQc.b6dsTpUS', 'USER', 'ACTIVE', '2026-12-04 15:14:22.307', '2026-12-04 15:14:22.307');

--
-- Indexes for dumped tables
--

--
-- Indexes for table `admin_logs`
--
ALTER TABLE `admin_logs`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_admin_logs_actor_time` (`actor_id`,`created_at`),
  ADD KEY `idx_admin_logs_target` (`target_type`,`target_id`);

--
-- Indexes for table `analyses`
--
ALTER TABLE `analyses`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_analyses_user_created` (`user_id`,`created_at`),
  ADD KEY `idx_analyses_cv` (`cv_id`),
  ADD KEY `idx_analyses_score_config` (`score_config_id`),
  ADD KEY `idx_analyses_status_created` (`status`,`created_at`);

--
-- Indexes for table `analysis_skills`
--
ALTER TABLE `analysis_skills`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_analysis_skills_analysis_skill` (`analysis_id`,`skill_id`),
  ADD UNIQUE KEY `uk_analysis_skills_analysis_id_id` (`analysis_id`,`id`),
  ADD KEY `idx_analysis_skills_skill` (`skill_id`);

--
-- Indexes for table `analysis_skill_discovery_runs`
--
ALTER TABLE `analysis_skill_discovery_runs`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_analysis_skill_discovery_runs_analysis` (`analysis_id`),
  ADD KEY `idx_analysis_skill_discovery_runs_status` (`status`);

--
-- Indexes for table `analysis_suggestions`
--
ALTER TABLE `analysis_suggestions`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_suggestions_analysis` (`analysis_id`),
  ADD KEY `idx_suggestions_skill` (`analysis_id`,`analysis_skill_id`);

--
-- Indexes for table `analysis_tasks`
--
ALTER TABLE `analysis_tasks`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_tasks_analysis_type` (`analysis_id`,`task_type`),
  ADD UNIQUE KEY `uk_tasks_analysis_id_id` (`analysis_id`,`id`);

--
-- Indexes for table `analysis_unrecognized_skills`
--
ALTER TABLE `analysis_unrecognized_skills`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_analysis_unrecognized_analysis_normalized` (`analysis_id`,`normalized_name_snapshot`),
  ADD KEY `idx_analysis_unrecognized_discovered_skill` (`discovered_skill_id`);

--
-- Indexes for table `api_logs`
--
ALTER TABLE `api_logs`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_api_logs_analysis_time` (`analysis_id`,`request_time`),
  ADD KEY `idx_api_logs_task` (`analysis_task_id`),
  ADD KEY `fk_api_logs_task` (`analysis_id`,`analysis_task_id`);

--
-- Indexes for table `ats_results`
--
ALTER TABLE `ats_results`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_ats_analysis_criterion` (`analysis_id`,`criterion_code`);

--
-- Indexes for table `cvs`
--
ALTER TABLE `cvs`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_cvs_user_id` (`user_id`,`id`),
  ADD KEY `idx_cvs_user_uploaded` (`user_id`,`uploaded_at`);

--
-- Indexes for table `cv_snapshots`
--
ALTER TABLE `cv_snapshots`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_cv_snapshots_analysis` (`analysis_id`);

--
-- Indexes for table `discovered_skills`
--
ALTER TABLE `discovered_skills`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_discovered_skills_normalized_name` (`normalized_name`),
  ADD KEY `idx_discovered_skills_status_type` (`status`,`suggested_type`),
  ADD KEY `idx_discovered_skills_occurrence` (`occurrence_count`),
  ADD KEY `idx_discovered_skills_last_seen` (`last_seen_at`),
  ADD KEY `idx_discovered_skills_resolved` (`resolved_skill_id`);

--
-- Indexes for table `jd_snapshots`
--
ALTER TABLE `jd_snapshots`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_jd_snapshots_analysis` (`analysis_id`);

--
-- Indexes for table `score_configs`
--
ALTER TABLE `score_configs`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_score_configs_version` (`version`),
  ADD UNIQUE KEY `uk_score_configs_active_slot` (`active_slot`);

--
-- Indexes for table `skills`
--
ALTER TABLE `skills`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_skills_status_type` (`status`,`type`),
  ADD KEY `idx_skills_name` (`name`);

--
-- Indexes for table `skill_synonyms`
--
ALTER TABLE `skill_synonyms`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_skill_synonyms_normalized` (`normalized_value`),
  ADD KEY `idx_skill_synonyms_skill` (`skill_id`);

--
-- Indexes for table `suggestion_evidences`
--
ALTER TABLE `suggestion_evidences`
  ADD PRIMARY KEY (`id`),
  ADD KEY `idx_evidences_suggestion` (`suggestion_id`);

--
-- Indexes for table `usage_logs`
--
ALTER TABLE `usage_logs`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_usage_logs_analysis` (`analysis_id`),
  ADD KEY `idx_usage_logs_user_time` (`user_id`,`usage_time`);

--
-- Indexes for table `users`
--
ALTER TABLE `users`
  ADD PRIMARY KEY (`id`),
  ADD UNIQUE KEY `uk_users_username` (`username`),
  ADD UNIQUE KEY `uk_users_email` (`email`),
  ADD KEY `idx_users_role_status` (`role`,`status`);

--
-- AUTO_INCREMENT for dumped tables
--

--
-- AUTO_INCREMENT for table `admin_logs`
--
ALTER TABLE `admin_logs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- AUTO_INCREMENT for table `analyses`
--
ALTER TABLE `analyses`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `analysis_skills`
--
ALTER TABLE `analysis_skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `analysis_skill_discovery_runs`
--
ALTER TABLE `analysis_skill_discovery_runs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `analysis_suggestions`
--
ALTER TABLE `analysis_suggestions`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=19;

--
-- AUTO_INCREMENT for table `analysis_tasks`
--
ALTER TABLE `analysis_tasks`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=73;

--
-- AUTO_INCREMENT for table `analysis_unrecognized_skills`
--
ALTER TABLE `analysis_unrecognized_skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `api_logs`
--
ALTER TABLE `api_logs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `ats_results`
--
ALTER TABLE `ats_results`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `cvs`
--
ALTER TABLE `cvs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `cv_snapshots`
--
ALTER TABLE `cv_snapshots`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `discovered_skills`
--
ALTER TABLE `discovered_skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `jd_snapshots`
--
ALTER TABLE `jd_snapshots`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11;

--
-- AUTO_INCREMENT for table `score_configs`
--
ALTER TABLE `score_configs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `skills`
--
ALTER TABLE `skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=29;

--
-- AUTO_INCREMENT for table `skill_synonyms`
--
ALTER TABLE `skill_synonyms`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=11;

--
-- AUTO_INCREMENT for table `suggestion_evidences`
--
ALTER TABLE `suggestion_evidences`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=19;

--
-- AUTO_INCREMENT for table `usage_logs`
--
ALTER TABLE `usage_logs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=7;

--
-- AUTO_INCREMENT for table `users`
--
ALTER TABLE `users`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=12;

--
-- Constraints for dumped tables
--

--
-- Constraints for table `admin_logs`
--
ALTER TABLE `admin_logs`
  ADD CONSTRAINT `fk_admin_logs_actor` FOREIGN KEY (`actor_id`) REFERENCES `users` (`id`);

--
-- Constraints for table `analyses`
--
ALTER TABLE `analyses`
  ADD CONSTRAINT `fk_analyses_cv` FOREIGN KEY (`cv_id`) REFERENCES `cvs` (`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_analyses_score_config` FOREIGN KEY (`score_config_id`) REFERENCES `score_configs` (`id`),
  ADD CONSTRAINT `fk_analyses_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);

--
-- Constraints for table `analysis_skills`
--
ALTER TABLE `analysis_skills`
  ADD CONSTRAINT `fk_analysis_skills_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_analysis_skills_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`);

--
-- Constraints for table `analysis_skill_discovery_runs`
--
ALTER TABLE `analysis_skill_discovery_runs`
  ADD CONSTRAINT `fk_analysis_skill_discovery_runs_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `analysis_suggestions`
--
ALTER TABLE `analysis_suggestions`
  ADD CONSTRAINT `fk_suggestions_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_suggestions_analysis_skill` FOREIGN KEY (`analysis_id`,`analysis_skill_id`) REFERENCES `analysis_skills` (`analysis_id`, `id`) ON DELETE CASCADE;

--
-- Constraints for table `analysis_tasks`
--
ALTER TABLE `analysis_tasks`
  ADD CONSTRAINT `fk_tasks_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `analysis_unrecognized_skills`
--
ALTER TABLE `analysis_unrecognized_skills`
  ADD CONSTRAINT `fk_analysis_unrecognized_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_analysis_unrecognized_discovered_skill` FOREIGN KEY (`discovered_skill_id`) REFERENCES `discovered_skills` (`id`);

--
-- Constraints for table `api_logs`
--
ALTER TABLE `api_logs`
  ADD CONSTRAINT `fk_api_logs_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE,
  ADD CONSTRAINT `fk_api_logs_task` FOREIGN KEY (`analysis_id`,`analysis_task_id`) REFERENCES `analysis_tasks` (`analysis_id`, `id`) ON DELETE CASCADE;

--
-- Constraints for table `ats_results`
--
ALTER TABLE `ats_results`
  ADD CONSTRAINT `fk_ats_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `cvs`
--
ALTER TABLE `cvs`
  ADD CONSTRAINT `fk_cvs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);

--
-- Constraints for table `cv_snapshots`
--
ALTER TABLE `cv_snapshots`
  ADD CONSTRAINT `fk_cv_snapshots_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `discovered_skills`
--
ALTER TABLE `discovered_skills`
  ADD CONSTRAINT `fk_discovered_skills_resolved_skill` FOREIGN KEY (`resolved_skill_id`) REFERENCES `skills` (`id`);

--
-- Constraints for table `jd_snapshots`
--
ALTER TABLE `jd_snapshots`
  ADD CONSTRAINT `fk_jd_snapshots_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `skill_synonyms`
--
ALTER TABLE `skill_synonyms`
  ADD CONSTRAINT `fk_skill_synonyms_skill` FOREIGN KEY (`skill_id`) REFERENCES `skills` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `suggestion_evidences`
--
ALTER TABLE `suggestion_evidences`
  ADD CONSTRAINT `fk_evidences_suggestion` FOREIGN KEY (`suggestion_id`) REFERENCES `analysis_suggestions` (`id`) ON DELETE CASCADE;

--
-- Constraints for table `usage_logs`
--
ALTER TABLE `usage_logs`
  ADD CONSTRAINT `fk_usage_logs_analysis` FOREIGN KEY (`analysis_id`) REFERENCES `analyses` (`id`) ON DELETE SET NULL,
  ADD CONSTRAINT `fk_usage_logs_user` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`);
COMMIT;

/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
