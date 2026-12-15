-- phpMyAdmin SQL Dump
-- version 5.2.1
-- https://www.phpmyadmin.net/
--
-- Host: 127.0.0.1
-- Generation Time: Dec 15, 2026 at 11:12 AM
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
-- Database: `smartcv_ai`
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

--
-- Dumping data for table `admin_logs`
--

INSERT INTO `admin_logs` (`id`, `actor_id`, `action_type`, `target_type`, `target_id`, `target_name_snapshot`, `old_value`, `new_value`, `result`, `description`, `created_at`) VALUES
(1, 1, 'UPDATE_USER_STATUS', 'USER', 1, 'db_test_user', '{\"status\":\"ACTIVE\"}', '{\"status\":\"BLOCKED\"}', 'SUCCESS', 'Test admin log with valid JSON.', '2026-11-16 17:23:33.718'),
(2, 11, 'CHANGE_STATUS', 'SKILL', 15, 'Hibernate', '{\"id\":15,\"name\":\"Hibernate\",\"type\":\"HARD\",\"status\":\"ACTIVE\",\"description\":\"Java ORM framework\"}', '{\"id\":15,\"name\":\"Hibernate\",\"type\":\"HARD\",\"status\":\"INACTIVE\",\"description\":\"Java ORM framework\"}', 'SUCCESS', 'Thay đổi trạng thái kỹ năng', '2026-12-15 17:03:56.472'),
(3, 11, 'CHANGE_STATUS', 'SKILL', 15, 'Hibernate', '{\"id\":15,\"name\":\"Hibernate\",\"type\":\"HARD\",\"status\":\"INACTIVE\",\"description\":\"Java ORM framework\"}', '{\"id\":15,\"name\":\"Hibernate\",\"type\":\"HARD\",\"status\":\"ACTIVE\",\"description\":\"Java ORM framework\"}', 'SUCCESS', 'Thay đổi trạng thái kỹ năng', '2026-12-15 17:04:13.978');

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

--
-- Dumping data for table `analyses`
--

INSERT INTO `analyses` (`id`, `user_id`, `cv_id`, `score_config_id`, `status`, `total_score`, `hard_skill_score`, `related_skill_score`, `soft_skill_score`, `ats_score`, `created_at`, `started_at`, `completed_at`) VALUES
(1, 1, 1, 1, 'RUNNING', NULL, 80.00, 70.00, 90.00, NULL, '2026-11-16 17:01:43.411', '2026-11-23 20:32:15.118', NULL),
(2, 1, 1, 1, 'RUNNING', NULL, NULL, NULL, NULL, NULL, '0000-00-00 00:00:00.000', '2026-11-23 20:32:15.117', NULL),
(5, 10, 6, 1, 'FAILED', NULL, NULL, NULL, NULL, NULL, '2026-11-22 20:01:46.567', '2026-11-23 20:31:22.621', '2026-11-23 20:31:22.762'),
(6, 10, 6, 1, 'FAILED', NULL, NULL, NULL, NULL, NULL, '2026-11-22 20:27:57.184', '2026-11-23 20:31:22.621', '2026-11-23 20:31:22.762'),
(7, 10, 6, 1, 'FAILED', NULL, NULL, NULL, NULL, NULL, '2026-11-22 20:29:43.680', '2026-11-23 20:31:22.771', '2026-11-23 20:31:22.866'),
(8, 10, 6, 1, 'FAILED', NULL, NULL, NULL, NULL, NULL, '2026-11-22 20:51:45.017', '2026-11-23 20:31:22.771', '2026-11-23 20:31:22.868'),
(9, 10, 6, 1, 'FAILED', NULL, NULL, NULL, NULL, NULL, '2026-11-22 20:58:00.409', '2026-11-23 20:31:22.872', '2026-11-23 20:31:22.972'),
(10, 10, 6, 1, 'PARTIAL', NULL, NULL, NULL, NULL, NULL, '2026-11-26 21:25:53.973', '2026-11-26 21:25:54.066', '2026-11-26 21:25:54.987'),
(11, 10, 6, 1, 'PARTIAL', NULL, NULL, NULL, NULL, NULL, '2026-11-26 21:48:07.353', '2026-11-26 21:48:07.453', '2026-11-26 21:48:10.050'),
(12, 10, 6, 1, 'PARTIAL', NULL, NULL, NULL, NULL, NULL, '2026-11-26 22:16:03.940', '2026-11-26 22:16:04.115', '2026-11-26 22:16:06.637'),
(13, 10, 9, 1, 'PARTIAL', NULL, 37.50, 50.00, NULL, 75.00, '2026-11-27 18:48:01.006', '2026-11-27 18:48:01.129', '2026-11-27 18:48:12.337'),
(14, 10, 6, 1, 'COMPLETED', 43.13, 43.75, 50.00, 0.00, 75.00, '2026-11-28 20:10:41.226', '2026-11-28 20:10:41.369', '2026-11-28 20:10:50.109'),
(15, 10, 9, 1, 'PARTIAL', NULL, NULL, NULL, NULL, NULL, '2026-12-08 20:09:55.878', '2026-12-08 20:09:56.061', '2026-12-08 20:09:57.290'),
(16, 10, 6, 1, 'PARTIAL', NULL, NULL, NULL, NULL, NULL, '2026-12-08 20:27:15.633', '2026-12-08 20:27:15.780', '2026-12-08 20:27:18.240'),
(17, 10, 16, 1, 'COMPLETED', 46.88, 56.25, 0.00, 50.00, 75.00, '2026-12-08 21:12:01.461', '2026-12-08 21:12:01.564', '2026-12-08 21:12:11.549'),
(18, 10, 16, 1, 'COMPLETED', 72.09, 66.67, 100.00, 50.00, 75.00, '2026-12-08 21:39:52.787', '2026-12-08 21:39:52.945', '2026-12-08 21:40:03.668'),
(19, 10, 16, 1, 'COMPLETED', 50.00, 62.50, 0.00, 50.00, 75.00, '2026-12-08 21:42:53.858', '2026-12-08 21:42:53.928', '2026-12-08 21:43:01.586'),
(20, 10, 16, 1, 'COMPLETED', 46.88, 56.25, 0.00, 50.00, 75.00, '2026-12-08 21:57:48.179', '2026-12-08 21:57:48.258', '2026-12-08 21:57:57.706'),
(21, 10, 16, 1, 'COMPLETED', 66.88, 56.25, 100.00, 50.00, 75.00, '2026-12-08 22:00:00.152', '2026-12-08 22:00:00.272', '2026-12-08 22:00:13.093'),
(22, 10, 16, 1, 'COMPLETED', 46.88, 56.25, 0.00, 50.00, 75.00, '2026-12-08 22:13:00.107', '2026-12-08 22:13:00.164', '2026-12-08 22:13:14.098'),
(23, 10, 16, 1, 'COMPLETED', 73.13, 68.75, 100.00, 50.00, 75.00, '2026-12-09 19:59:30.135', '2026-12-09 19:59:30.308', '2026-12-09 19:59:44.547'),
(24, 10, 16, 1, 'COMPLETED', 46.88, 56.25, 0.00, 50.00, 75.00, '2026-12-09 20:06:04.039', '2026-12-09 20:06:04.158', '2026-12-09 20:06:16.778'),
(25, 10, 16, 1, 'COMPLETED', 43.75, 50.00, 0.00, 50.00, 75.00, '2026-12-15 17:08:20.119', '2026-12-15 17:08:20.771', '2026-12-15 17:08:30.568');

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

--
-- Dumping data for table `analysis_skills`
--

INSERT INTO `analysis_skills` (`id`, `analysis_id`, `skill_id`, `skill_name_snapshot`, `skill_type_snapshot`, `requirement`, `context`, `match_status`, `evidence_text`, `evidence_location`, `related_skill_name`, `relation_reason`) VALUES
(1, 1, 1, 'Java', 'HARD', 'REQUIRED', 'USED', 'MATCHED', 'Developed applications using Java.', 'Technical Skills', NULL, NULL),
(2, 1, 2, 'Spring Boot', 'HARD', 'REQUIRED', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(5, 10, 12, 'Git', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Cơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful A', 'CV', NULL, NULL),
(6, 10, 1, 'Java', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(7, 10, 5, 'MySQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(8, 10, 13, 'REST API', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 't mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'CV', NULL, NULL),
(9, 10, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(10, 10, 4, 'SQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'm/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở', 'CV', NULL, NULL),
(11, 11, 12, 'Git', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Cơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful A', 'CV', NULL, NULL),
(12, 11, 1, 'Java', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(13, 11, 5, 'MySQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(14, 11, 13, 'REST API', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 't mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'CV', NULL, NULL),
(15, 11, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(16, 11, 4, 'SQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'm/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở', 'CV', NULL, NULL),
(17, 12, 12, 'Git', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Cơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful A', 'CV', NULL, NULL),
(18, 12, 1, 'Java', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(19, 12, 5, 'MySQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(20, 12, 13, 'REST API', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 't mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'CV', NULL, NULL),
(21, 12, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(22, 12, 4, 'SQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'm/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở', 'CV', NULL, NULL),
(23, 13, 16, 'Docker', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'A ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroser', 'CV', NULL, NULL),
(24, 13, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công', 'CV', NULL, NULL),
(25, 13, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(26, 13, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nD', 'CV', NULL, NULL),
(27, 13, 5, 'MySQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(28, 13, 11, 'Python', 'HARD', 'PREFERRED', 'MENTIONED', 'RELATED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', 'Java', 'Cùng là ngôn ngữ lập trình OOP dùng cho backend, có thể thay thế Python trong nhiều dự án'),
(29, 13, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(30, 14, 21, 'Communication', 'SOFT', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(31, 14, 16, 'Docker', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'A ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroser', 'CV', NULL, NULL),
(32, 14, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'Cơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful A', 'CV', NULL, NULL),
(33, 14, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công', 'CV', NULL, NULL),
(34, 14, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(35, 14, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nD', 'CV', NULL, NULL),
(36, 14, 5, 'MySQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(37, 14, 23, 'Problem Solving', 'SOFT', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(38, 14, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(39, 14, 3, 'Spring Framework', 'HARD', 'UNKNOWN', 'MENTIONED', 'RELATED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', 'Spring Boot', 'Spring Boot is built on top of Spring Framework'),
(40, 15, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'A ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroser', 'CV', NULL, NULL),
(41, 15, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công', 'CV', NULL, NULL),
(42, 15, 1, 'Java', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(43, 15, 14, 'JPA', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nD', 'CV', NULL, NULL),
(44, 15, 5, 'MySQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(45, 15, 11, 'Python', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(46, 15, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(47, 15, 3, 'Spring Framework', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(48, 15, 4, 'SQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'm/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở', 'CV', NULL, NULL),
(49, 16, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'A ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroser', 'CV', NULL, NULL),
(50, 16, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công', 'CV', NULL, NULL),
(51, 16, 1, 'Java', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'n-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/', 'CV', NULL, NULL),
(52, 16, 14, 'JPA', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nD', 'CV', NULL, NULL),
(53, 16, 5, 'MySQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'Spring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS', 'CV', NULL, NULL),
(54, 16, 11, 'Python', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(55, 16, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'ĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis', 'CV', NULL, NULL),
(56, 16, 3, 'Spring Framework', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(57, 16, 4, 'SQL', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MATCHED', 'm/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở', 'CV', NULL, NULL),
(58, 17, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(59, 17, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(60, 17, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(61, 17, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(62, 17, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(63, 17, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(64, 17, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(65, 17, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(66, 17, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(67, 17, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(68, 17, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(69, 18, 10, 'Bootstrap', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'oyee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations', 'CV', NULL, NULL),
(70, 18, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(71, 18, 8, 'CSS', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'rogramming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology', 'CV', NULL, NULL),
(72, 18, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(73, 18, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(74, 18, 7, 'HTML', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'riented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Te', 'CV', NULL, NULL),
(75, 18, 1, 'Java', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(76, 18, 9, 'JavaScript', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', '-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• REST', 'CV', NULL, NULL),
(77, 18, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(78, 18, 6, 'MariaDB', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'oot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHu', 'CV', NULL, NULL),
(79, 18, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(80, 18, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(81, 18, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(82, 18, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(83, 18, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(84, 19, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(85, 19, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(86, 19, 12, 'Git', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(87, 19, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(88, 19, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(89, 19, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(90, 19, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(91, 19, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(92, 19, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(93, 19, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(94, 19, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(95, 20, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(96, 20, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(97, 20, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(98, 20, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(99, 20, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(100, 20, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(101, 20, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(102, 20, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(103, 20, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(104, 20, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(105, 20, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(106, 21, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(107, 21, 16, 'Docker', 'HARD', 'UNKNOWN', 'USED', 'RELATED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', 'Spring Boot', 'Docker thường được dùng để container hoá ứng dụng Spring Boot'),
(108, 21, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(109, 21, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(110, 21, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(111, 21, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(112, 21, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(113, 21, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(114, 21, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(115, 21, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(116, 21, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(117, 22, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(118, 22, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(119, 22, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(120, 22, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(121, 22, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(122, 22, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(123, 22, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(124, 22, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(125, 22, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(126, 22, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(127, 22, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(128, 23, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(129, 23, 16, 'Docker', 'HARD', 'UNKNOWN', 'USED', 'RELATED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', 'Spring Boot', 'Docker is used to containerize and deploy Spring Boot applications'),
(130, 23, 12, 'Git', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(131, 23, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(132, 23, 1, 'Java', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(133, 23, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(134, 23, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(135, 23, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(136, 23, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(137, 23, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(138, 23, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(139, 24, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(140, 24, 16, 'Docker', 'HARD', 'UNKNOWN', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(141, 24, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(142, 24, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(143, 24, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(144, 24, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(145, 24, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(146, 24, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(147, 24, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(148, 24, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(149, 24, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL),
(150, 25, 10, 'Bootstrap', 'HARD', 'PREFERRED', 'MENTIONED', 'MATCHED', 'oyee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations', 'CV', NULL, NULL),
(151, 25, 21, 'Communication', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo beco', 'CV', NULL, NULL),
(152, 25, 8, 'CSS', 'HARD', 'PREFERRED', 'MENTIONED', 'MATCHED', 'rogramming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology', 'CV', NULL, NULL),
(153, 25, 16, 'Docker', 'HARD', 'PREFERRED', 'UNKNOWN', 'MISSING', NULL, NULL, NULL, NULL),
(154, 25, 12, 'Git', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'sing Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Deve', 'CV', NULL, NULL),
(155, 25, 15, 'Hibernate', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'ackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n•', 'CV', NULL, NULL),
(156, 25, 7, 'HTML', 'HARD', 'PREFERRED', 'MENTIONED', 'MATCHED', 'riented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Te', 'CV', NULL, NULL),
(157, 25, 1, 'Java', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation:', 'CV', NULL, NULL),
(158, 25, 9, 'JavaScript', 'HARD', 'PREFERRED', 'MENTIONED', 'MATCHED', '-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• REST', 'CV', NULL, NULL),
(159, 25, 14, 'JPA', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Qu', 'CV', NULL, NULL),
(160, 25, 6, 'MariaDB', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'oot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHu', 'CV', NULL, NULL),
(161, 25, 5, 'MySQL', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'amming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basi', 'CV', NULL, NULL),
(162, 25, 23, 'Problem Solving', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'tions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietna', 'CV', NULL, NULL),
(163, 25, 2, 'Spring Boot', 'HARD', 'UNKNOWN', 'USED', 'MATCHED', 'riented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, a', 'CV', NULL, NULL),
(164, 25, 4, 'SQL', 'HARD', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'o real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Da', 'CV', NULL, NULL),
(165, 25, 22, 'Teamwork', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 'asic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Nativ', 'CV', NULL, NULL),
(166, 25, 24, 'Time Management', 'SOFT', 'UNKNOWN', 'MENTIONED', 'MATCHED', 's to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Inter', 'CV', NULL, NULL);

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

--
-- Dumping data for table `analysis_suggestions`
--

INSERT INTO `analysis_suggestions` (`id`, `analysis_id`, `analysis_skill_id`, `suggestion_type`, `source`, `content`, `priority`, `created_at`) VALUES
(2, 13, NULL, 'CV_FORMAT', 'AI', 'Sử dụng các tiêu đề chuẩn bằng tiếng Anh như “Professional Experience”, “Education”, “Certifications”, “Technical Skills”, “Projects” để ATS nhận diện các mục.', 'HIGH', '2026-11-27 18:48:12.203'),
(3, 13, NULL, 'CV_FORMAT', 'AI', 'Sắp xếp lại thông tin kinh nghiệm theo mẫu thống nhất: vị trí, công ty, địa điểm, thời gian, mô tả ngắn gọn và các gạch đầu dòng, giúp ATS dễ dàng trích xuất.', 'MEDIUM', '2026-11-27 18:48:12.217'),
(4, 13, 23, 'CV_CONTENT', 'AI', 'Thay “Kafka” bằng “Apache Kafka” để đồng nhất với từ khóa trong mô tả công việc.', 'HIGH', '2026-11-27 18:48:12.226'),
(5, 13, NULL, 'CV_CONTENT', 'AI', 'Thêm cụm từ “High Availability” vào mô tả dự án ví điện tử để phản ánh yêu cầu “đảm bảo High Availability” của JD.', 'HIGH', '2026-11-27 18:48:12.251'),
(6, 13, NULL, 'CV_CONTENT', 'AI', 'Mở rộng mô tả công việc hiện tại bằng cách liệt kê “Integration Test” cùng với “Unit Test” để khớp với yêu cầu của JD.', 'MEDIUM', '2026-11-27 18:48:12.271'),
(7, 13, NULL, 'CV_CONTENT', 'AI', 'Sử dụng cụm từ “Performance analysis” hoặc “Performance testing” trong phần mô tả tối ưu hiệu năng để phù hợp với “phân tích hiệu năng” của JD.', 'MEDIUM', '2026-11-27 18:48:12.278'),
(8, 13, NULL, 'CV_CONTENT', 'AI', 'Thêm địa điểm (thành phố) cho mỗi vị trí công việc, ví dụ “Hà Nội”, để đáp ứng thông tin vị trí trong JD và cải thiện khả năng nhận diện ATS.', 'LOW', '2026-11-27 18:48:12.289'),
(9, 13, NULL, 'CV_FORMAT', 'AI', 'Tách riêng mục “Chứng chỉ” thành một phần “Certifications” với tiêu đề rõ ràng, giúp ATS nhận diện nhanh chóng.', 'MEDIUM', '2026-11-27 18:48:12.299'),
(10, 14, 30, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Communication vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-11-28 20:10:45.400'),
(11, 14, 37, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Problem Solving vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-11-28 20:10:45.412'),
(12, 14, NULL, 'ATS_IMPROVEMENT', 'AI', 'Add standard section headings such as \"Professional Experience\", \"Education\", \"Technical Skills\" so ATS can recognize CV structure.', 'HIGH', '2026-11-28 20:10:49.993'),
(13, 14, NULL, 'CV_CONTENT', 'AI', 'Include the keyword \"Clean Code\" in the summary or skills section to match the JD requirement.', 'MEDIUM', '2026-11-28 20:10:50.002'),
(14, 14, 37, 'CV_CONTENT', 'AI', 'Add the phrase \"Problem Solving\" to describe your analytical abilities, aligning with the JD.', 'MEDIUM', '2026-11-28 20:10:50.019'),
(15, 14, 30, 'CV_CONTENT', 'AI', 'Insert a brief statement about \"Communication Skills\" (e.g., collaborating with cross‑functional teams) to satisfy the JD.', 'MEDIUM', '2026-11-28 20:10:50.027'),
(16, 14, 39, 'CV_CONTENT', 'AI', 'Add the exact term \"Spring Framework\" alongside \"Spring Boot\" to cover the JD requirement.', 'LOW', '2026-11-28 20:10:50.033'),
(17, 14, NULL, 'CV_FORMAT', 'AI', 'Use bullet points for each responsibility/achievement instead of long paragraphs to enhance readability and ATS parsing.', 'MEDIUM', '2026-11-28 20:10:50.043'),
(18, 14, NULL, 'CV_FORMAT', 'AI', 'Create a concise \"Technical Skills\" list grouped by category (Languages, Frameworks, Databases, DevOps, etc.) rather than the current multiline block.', 'MEDIUM', '2026-11-28 20:10:50.049'),
(19, 15, 45, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Python vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 20:09:57.215'),
(20, 15, 47, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Spring Framework vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 20:09:57.226'),
(21, 16, 54, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Python vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 20:27:17.986'),
(22, 16, 56, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Spring Framework vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 20:27:17.990'),
(23, 17, 59, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Docker vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 21:12:06.837'),
(24, 17, NULL, 'CV_FORMAT', 'AI', 'Create a dedicated \"Contact Information\" block at the very top that lists Name, Email, Phone, and Location on separate lines or a single line separated by separators, e.g., \"Nguyen Van A | +84-000-000-000 | candidate@example.com | Da Nang, Vietnam\". This clear block helps ATS recognize all three required contact fields.', 'HIGH', '2026-12-08 21:12:11.432'),
(25, 17, NULL, 'ATS_IMPROVEMENT', 'AI', 'Reformat the phone number to an internationally recognized pattern without spaces (e.g., \"+84-000-000-000\") so the ATS can correctly detect the phone field.', 'HIGH', '2026-12-08 21:12:11.447'),
(26, 17, NULL, 'CV_FORMAT', 'AI', 'Add a \"Professional Experience\" (or \"Work Experience\") section heading above the project descriptions and list each project as a separate entry with role, technologies, and key responsibilities. This gives the ATS an additional recognized structural section beyond Education.', 'HIGH', '2026-12-08 21:12:11.457'),
(27, 17, 61, 'CV_CONTENT', 'AI', 'Group the backend‑related tools under a clear sub‑heading such as \"Frameworks & Libraries: Spring Boot, Spring MVC, Spring Data JPA, Hibernate\" to mirror the JD terminology and improve keyword matching.', 'MEDIUM', '2026-12-08 21:12:11.469'),
(28, 17, 60, 'CV_CONTENT', 'AI', 'Create a \"Version Control & Build Tools\" line that lists \"Git, Maven\" together, matching the JD\'s requirement for familiarity with Git and Maven.', 'MEDIUM', '2026-12-08 21:12:11.481'),
(29, 17, NULL, 'CV_CONTENT', 'AI', 'Add a concise \"Testing\" subsection that explicitly mentions \"JUnit\" (and, if applicable, \"Mockito\") to align with the JD\'s unit‑testing expectation.', 'MEDIUM', '2026-12-08 21:12:11.489'),
(30, 17, NULL, 'CV_FORMAT', 'AI', 'Standardize bullet style and avoid line‑breaks inside a single bullet (e.g., keep each responsibility on its own bullet). This improves readability for both recruiters and ATS parsers.', 'LOW', '2026-12-08 21:12:11.498'),
(31, 17, NULL, 'CV_CONTENT', 'AI', 'Separate the \"Languages\" information into its own section with proficiency levels (e.g., \"English – Intermediate\") to make language skills clearer for ATS scanning.', 'LOW', '2026-12-08 21:12:11.508'),
(32, 18, NULL, 'ATS_IMPROVEMENT', 'AI', 'Reformat the phone number to a standard pattern without spaces (e.g., +84-000-000-000) so ATS can reliably detect it.', 'HIGH', '2026-12-08 21:40:03.551'),
(33, 18, NULL, 'CV_FORMAT', 'AI', 'Replace current section headings with ATS‑friendly standard titles such as \"SUMMARY\", \"SKILLS\", and \"EXPERIENCE\" to improve section recognition.', 'MEDIUM', '2026-12-08 21:40:03.567'),
(34, 18, NULL, 'CV_FORMAT', 'AI', 'Combine all contact details (name, title, email, phone, location, GitHub) into a single line or a clearly labeled \"CONTACT INFORMATION\" block at the top of the CV for easier parsing.', 'MEDIUM', '2026-12-08 21:40:03.575'),
(35, 18, NULL, 'CV_CONTENT', 'AI', 'Enhance project bullet points by adding any measurable outcomes or impact statements (e.g., number of users, performance improvements) that can be quantified without fabricating data.', 'LOW', '2026-12-08 21:40:03.582'),
(36, 18, NULL, 'CV_CONTENT', 'AI', 'Merge the \"SOFT SKILLS\" list with the technical skills under a unified \"SKILLS\" section to help ATS capture all competencies in one place.', 'MEDIUM', '2026-12-08 21:40:03.592'),
(37, 18, NULL, 'CV_FORMAT', 'AI', 'Use a consistent bullet style (e.g., hyphens or solid dots) across all sections to improve visual consistency and ATS readability.', 'LOW', '2026-12-08 21:40:03.601'),
(38, 18, NULL, 'CV_FORMAT', 'AI', 'Trim less critical details (such as basic HTML/CSS knowledge) to reduce the CV to two pages, keeping focus on core Java backend competencies.', 'LOW', '2026-12-08 21:40:03.610'),
(39, 19, 85, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Docker vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 21:42:58.201'),
(40, 19, NULL, 'CV_FORMAT', 'AI', 'Reformat the contact information to a single line or standard layout (e.g., Name | Phone | Email | Location) so the ATS can reliably detect the phone number.', 'HIGH', '2026-12-08 21:43:01.515'),
(41, 19, NULL, 'CV_FORMAT', 'AI', 'Add a clear \"Professional Experience\" (or \"Work Experience\") heading before the project entries so the ATS can recognize the experience section.', 'HIGH', '2026-12-08 21:43:01.523'),
(42, 20, 96, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Docker vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 21:57:53.475'),
(43, 20, NULL, 'CV_FORMAT', 'AI', 'Sửa định dạng số điện thoại để ATS nhận dạng được. Ví dụ: viết thành \"Phone: +84-000-000-000\" thay vì \"Phone: +84 000 000 000\".', 'HIGH', '2026-12-08 21:57:57.667'),
(44, 20, NULL, 'ATS_IMPROVEMENT', 'AI', 'Thêm tiêu đề mục \"PROFESSIONAL EXPERIENCE\" trước phần mô tả dự án để ATS nhận diện được mục Kinh nghiệm chuyên môn.', 'HIGH', '2026-12-08 21:57:57.671'),
(45, 20, NULL, 'CV_CONTENT', 'AI', 'Mô tả chi tiết hơn việc viết unit test bằng JUnit trong các dự án để phản ánh yêu cầu \"Write unit tests\" trong JD.', 'LOW', '2026-12-08 21:57:57.676'),
(46, 21, NULL, 'CV_FORMAT', 'AI', 'Reformat the phone number to a standard international format (e.g., +84-000-000-000) so ATS can recognize it.', 'HIGH', '2026-12-08 22:00:13.019'),
(47, 21, NULL, 'CV_FORMAT', 'AI', 'Add a clear “Contact Information” heading and list name, email, phone, location, and GitHub on one line to improve ATS detection.', 'HIGH', '2026-12-08 22:00:13.032'),
(48, 21, NULL, 'ATS_IMPROVEMENT', 'AI', 'Highlight “Spring MVC” explicitly in the summary or skills section to increase keyword match with JD.', 'MEDIUM', '2026-12-08 22:00:13.040'),
(49, 21, NULL, 'CV_CONTENT', 'AI', 'Group version‑control tools under a clear label (e.g., “Version Control: Git, Maven”) to match JD keywords.', 'LOW', '2026-12-08 22:00:13.051'),
(50, 22, 118, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Docker vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-08 22:13:07.240'),
(51, 22, NULL, 'ATS_IMPROVEMENT', 'AI', 'Format the phone number in a single line without spaces (e.g., +84-000-000-000) to ensure ATS can detect it.', 'HIGH', '2026-12-08 22:13:14.026'),
(52, 22, NULL, 'ATS_IMPROVEMENT', 'AI', 'Add standard section headings such as \"Work Experience\" or \"Professional Experience\" so ATS can recognize the experience section.', 'HIGH', '2026-12-08 22:13:14.031'),
(53, 22, NULL, 'CV_CONTENT', 'AI', 'Include the term \"Spring MVC\" in your summary to match the JD requirement for basic experience with Spring MVC.', 'MEDIUM', '2026-12-08 22:13:14.035'),
(54, 22, NULL, 'CV_CONTENT', 'AI', 'Add a brief statement about unit testing experience with JUnit (and learn Mockito) to align with JD\'s testing expectations.', 'MEDIUM', '2026-12-08 22:13:14.041'),
(55, 22, 118, 'CV_CONTENT', 'AI', 'If you have any exposure to Docker, mention it (e.g., \"Familiar with Docker containerization\") to address the JD requirement.', 'MEDIUM', '2026-12-08 22:13:14.045'),
(56, 22, NULL, 'CV_FORMAT', 'AI', 'Standardize bullet points to use a single dash and keep each bullet on one line to improve readability for ATS.', 'MEDIUM', '2026-12-08 22:13:14.051'),
(57, 22, NULL, 'ATS_IMPROVEMENT', 'AI', 'Insert additional JD keywords such as \"Microservices\", \"CI/CD\", \"AWS\", \"PostgreSQL\" if you have related experience, otherwise consider a brief learning note.', 'LOW', '2026-12-08 22:13:14.059'),
(58, 22, NULL, 'CV_CONTENT', 'AI', 'Rewrite the Professional Summary to be concise (2-3 sentences) and start with a strong opening that includes key JD keywords (Java, Spring Boot, RESTful APIs, MySQL).', 'MEDIUM', '2026-12-08 22:13:14.063'),
(59, 22, NULL, 'CV_FORMAT', 'AI', 'Place the contact information (name, email, phone, location) at the top in a single line or block to ensure ATS extracts all three fields.', 'HIGH', '2026-12-08 22:13:14.069'),
(60, 22, 117, 'CV_CONTENT', 'AI', 'Add a \"Languages\" section that clearly states proficiency levels (e.g., English – Intermediate) to match JD\'s communication expectations.', 'LOW', '2026-12-08 22:13:14.073'),
(61, 23, NULL, 'ATS_IMPROVEMENT', 'AI', 'Format the phone number without spaces (e.g., +84-000-000-000) so ATS can recognize it.', 'HIGH', '2026-12-09 19:59:44.444'),
(62, 23, NULL, 'ATS_IMPROVEMENT', 'AI', 'Rename section headings to standard names such as \"Experience\", \"Skills\", and \"Projects\" to improve ATS structure detection.', 'HIGH', '2026-12-09 19:59:44.457'),
(63, 23, NULL, 'ATS_IMPROVEMENT', 'AI', 'Create an \"Experience\" section and list project experience under it so ATS can match the \"Work Experience\" criterion.', 'MEDIUM', '2026-12-09 19:59:44.461'),
(64, 23, NULL, 'CV_CONTENT', 'AI', 'Emphasize unit testing experience by expanding the JUnit entry, e.g., \"JUnit – wrote unit tests for REST controllers\".', 'MEDIUM', '2026-12-09 19:59:44.504'),
(65, 23, 135, 'CV_CONTENT', 'AI', 'Highlight the use of Spring MVC and Spring Data JPA in the project description to match JD requirements.', 'MEDIUM', '2026-12-09 19:59:44.516'),
(66, 23, 128, 'CV_CONTENT', 'AI', 'Align soft‑skill keywords with the JD by listing \"Problem‑solving, Communication, Teamwork, Time management\" under a dedicated \"Soft Skills\" section.', 'LOW', '2026-12-09 19:59:44.519'),
(67, 23, NULL, 'CV_FORMAT', 'AI', 'Use consistent bullet formatting (e.g., dash or •) and ensure each bullet starts with an action verb for better readability.', 'LOW', '2026-12-09 19:59:44.522'),
(68, 23, NULL, 'CV_CONTENT', 'AI', 'Combine the \"Professional Summary\" and \"Career Objective\" into a single concise summary that directly mentions interest in junior Java backend roles.', 'MEDIUM', '2026-12-09 19:59:44.524'),
(69, 23, NULL, 'ATS_IMPROVEMENT', 'AI', 'Place the GitHub URL on a separate line without preceding label to increase ATS recognition.', 'LOW', '2026-12-09 19:59:44.530'),
(70, 24, 140, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Docker vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'LOW', '2026-12-09 20:06:08.733'),
(71, 24, NULL, 'ATS_IMPROVEMENT', 'AI', 'Định dạng số điện thoại theo chuẩn quốc tế (ví dụ: +84-000-000-000) để ATS có thể nhận diện đầy đủ thông tin liên hệ.', 'HIGH', '2026-12-09 20:06:16.623'),
(72, 24, NULL, 'ATS_IMPROVEMENT', 'AI', 'Thêm mục \"Professional Experience\" (hoặc \"Work Experience\") và di chuyển các dự án vào mục này để ATS nhận diện phần kinh nghiệm làm việc.', 'HIGH', '2026-12-09 20:06:16.646'),
(73, 24, NULL, 'CV_FORMAT', 'AI', 'Sắp xếp lại cấu trúc CV theo thứ tự chuẩn: Contact Information → Professional Summary → Technical Skills → Professional Experience → Education → Projects → Soft Skills → Languages → Career Objective.', 'MEDIUM', '2026-12-09 20:06:16.653'),
(74, 24, NULL, 'CV_CONTENT', 'AI', 'Thêm ngày/tháng năm cho mỗi dự án (ví dụ: Jan 2024 – Apr 2024) để thể hiện thời gian thực hiện và tăng tính thuyết phục.', 'MEDIUM', '2026-12-09 20:06:16.661'),
(75, 24, NULL, 'CV_CONTENT', 'AI', 'Nếu có, bổ sung các số liệu hoặc kết quả đo lường (ví dụ: số lượng người dùng, thời gian phản hồi) cho các dự án hiện có; hiện tại mô tả chưa chứa bất kỳ chỉ số nào.', 'LOW', '2026-12-09 20:06:16.670'),
(76, 24, 140, 'ATS_IMPROVEMENT', 'AI', 'Thêm hoặc nhắc tới Docker trong mục Technical Skills hoặc Projects để đáp ứng yêu cầu \"Basic knowledge of Docker\" trong JD.', 'MEDIUM', '2026-12-09 20:06:16.676'),
(77, 24, NULL, 'CV_CONTENT', 'AI', 'Mô tả chi tiết hơn về kinh nghiệm unit testing, bao gồm việc sử dụng JUnit (và Mockito nếu có) để phù hợp với yêu cầu \"unit testing with JUnit and Mockito\" của JD.', 'MEDIUM', '2026-12-09 20:06:16.690'),
(78, 24, NULL, 'CV_FORMAT', 'AI', 'Sử dụng ký tự gạch đầu dòng thống nhất (ví dụ: •) và tránh ngắt câu trong cùng một mục để ATS phân tích dễ dàng hơn.', 'LOW', '2026-12-09 20:06:16.709'),
(79, 24, NULL, 'ATS_IMPROVEMENT', 'AI', 'Chuẩn hoá cách ghi trình độ ngôn ngữ (ví dụ: English – Intermediate (B2)) để ATS nhận diện mức độ thành thạo một cách rõ ràng.', 'LOW', '2026-12-09 20:06:16.719'),
(80, 25, 153, 'SKILL_GAP', 'JAVA', 'Bổ sung kỹ năng Docker vào CV nếu bạn thực sự có kiến thức hoặc kinh nghiệm; nên nêu rõ dự án, công việc hoặc nhiệm vụ đã áp dụng kỹ năng này.', 'MEDIUM', '2026-12-15 17:08:26.459'),
(81, 25, NULL, 'CV_FORMAT', 'AI', 'Reformat the phone number to remove spaces (e.g., +84123456789) so ATS can recognize it as a valid contact number.', 'HIGH', '2026-12-15 17:08:30.488'),
(82, 25, NULL, 'CV_FORMAT', 'AI', 'Add an explicit \"Contact Information\" heading before the name, email, phone and location lines to make the contact block easier for ATS to detect.', 'HIGH', '2026-12-15 17:08:30.496'),
(83, 25, NULL, 'CV_FORMAT', 'AI', 'Rename the \"PROJECT EXPERIENCE\" section to \"Professional Experience\" so ATS can classify it as work experience.', 'MEDIUM', '2026-12-15 17:08:30.501'),
(84, 25, NULL, 'CV_FORMAT', 'AI', 'Insert a top‑level \"Skills\" heading before the current \"TECHNICAL SKILLS\" list to improve section detection by ATS.', 'MEDIUM', '2026-12-15 17:08:30.505'),
(85, 25, NULL, 'ATS_IMPROVEMENT', 'AI', 'Add a bullet describing that you wrote unit tests with JUnit in your projects to align with the JD requirement \"Write basic unit tests using JUnit\".', 'HIGH', '2026-12-15 17:08:30.510'),
(86, 25, NULL, 'CV_CONTENT', 'AI', 'Mention JUnit explicitly in the testing skills line (e.g., \"JUnit (Basic) – used for unit testing in projects\") to strengthen the match with the job description.', 'MEDIUM', '2026-12-15 17:08:30.519'),
(87, 25, NULL, 'CV_FORMAT', 'AI', 'Use consistent bullet symbols (e.g., hyphens) for all list items across sections to improve ATS parsing reliability.', 'LOW', '2026-12-15 17:08:30.523'),
(88, 25, NULL, 'CV_FORMAT', 'AI', 'Separate each major section (Contact Information, Professional Summary, Skills, Education, Professional Experience, Soft Skills, Languages) with a blank line and keep headings in uppercase for clear ATS section boundaries.', 'LOW', '2026-12-15 17:08:30.528');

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

--
-- Dumping data for table `analysis_tasks`
--

INSERT INTO `analysis_tasks` (`id`, `analysis_id`, `task_type`, `status`, `error_code`, `message`, `started_at`, `completed_at`) VALUES
(1, 1, 'SKILL_MATCHING', 'COMPLETED', NULL, NULL, '2026-11-16 17:09:11.264', '2026-11-16 17:09:11.264'),
(2, 2, 'SKILL_MATCHING', 'COMPLETED', NULL, NULL, '2026-11-16 17:14:26.273', '2026-11-16 17:14:26.273'),
(3, 5, 'CV_STATISTICS', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: CV_STATISTICS', '2026-11-23 20:31:22.643', '2026-11-23 20:31:22.653'),
(4, 5, 'SKILL_MATCHING', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: SKILL_MATCHING', '2026-11-23 20:31:22.666', '2026-11-23 20:31:22.674'),
(5, 5, 'SEMANTIC_MATCHING', 'SKIPPED', NULL, 'SKILL_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.707'),
(6, 5, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.719'),
(7, 5, 'ATS_EVALUATION', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: ATS_EVALUATION', '2026-11-23 20:31:22.686', '2026-11-23 20:31:22.693'),
(8, 5, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-23 20:31:22.734'),
(9, 5, 'CV_IMPROVEMENT_SUGGESTION', 'SKIPPED', NULL, 'Không có kết quả phân tích để tạo gợi ý.', NULL, '2026-11-23 20:31:22.744'),
(10, 6, 'CV_STATISTICS', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: CV_STATISTICS', '2026-11-23 20:31:22.643', '2026-11-23 20:31:22.653'),
(11, 6, 'SKILL_MATCHING', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: SKILL_MATCHING', '2026-11-23 20:31:22.666', '2026-11-23 20:31:22.674'),
(12, 6, 'SEMANTIC_MATCHING', 'SKIPPED', NULL, 'SKILL_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.707'),
(13, 6, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.719'),
(14, 6, 'ATS_EVALUATION', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: ATS_EVALUATION', '2026-11-23 20:31:22.686', '2026-11-23 20:31:22.693'),
(15, 6, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-23 20:31:22.734'),
(16, 6, 'CV_IMPROVEMENT_SUGGESTION', 'SKIPPED', NULL, 'Không có kết quả phân tích để tạo gợi ý.', NULL, '2026-11-23 20:31:22.744'),
(17, 7, 'CV_STATISTICS', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: CV_STATISTICS', '2026-11-23 20:31:22.782', '2026-11-23 20:31:22.786'),
(18, 7, 'SKILL_MATCHING', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: SKILL_MATCHING', '2026-11-23 20:31:22.797', '2026-11-23 20:31:22.802'),
(19, 7, 'SEMANTIC_MATCHING', 'SKIPPED', NULL, 'SKILL_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.824'),
(20, 7, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.833'),
(21, 7, 'ATS_EVALUATION', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: ATS_EVALUATION', '2026-11-23 20:31:22.809', '2026-11-23 20:31:22.815'),
(22, 7, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-23 20:31:22.844'),
(23, 7, 'CV_IMPROVEMENT_SUGGESTION', 'SKIPPED', NULL, 'Không có kết quả phân tích để tạo gợi ý.', NULL, '2026-11-23 20:31:22.853'),
(24, 8, 'CV_STATISTICS', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: CV_STATISTICS', '2026-11-23 20:31:22.785', '2026-11-23 20:31:22.789'),
(25, 8, 'SKILL_MATCHING', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: SKILL_MATCHING', '2026-11-23 20:31:22.799', '2026-11-23 20:31:22.804'),
(26, 8, 'SEMANTIC_MATCHING', 'SKIPPED', NULL, 'SKILL_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.826'),
(27, 8, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.835'),
(28, 8, 'ATS_EVALUATION', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: ATS_EVALUATION', '2026-11-23 20:31:22.813', '2026-11-23 20:31:22.818'),
(29, 8, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-23 20:31:22.847'),
(30, 8, 'CV_IMPROVEMENT_SUGGESTION', 'SKIPPED', NULL, 'Không có kết quả phân tích để tạo gợi ý.', NULL, '2026-11-23 20:31:22.855'),
(31, 9, 'CV_STATISTICS', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: CV_STATISTICS', '2026-11-23 20:31:22.879', '2026-11-23 20:31:22.885'),
(32, 9, 'SKILL_MATCHING', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: SKILL_MATCHING', '2026-11-23 20:31:22.897', '2026-11-23 20:31:22.902'),
(33, 9, 'SEMANTIC_MATCHING', 'SKIPPED', NULL, 'SKILL_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.931'),
(34, 9, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-11-23 20:31:22.941'),
(35, 9, 'ATS_EVALUATION', 'FAILED', 'HANDLER_NOT_FOUND', 'Không tìm thấy Handler cho Task: ATS_EVALUATION', '2026-11-23 20:31:22.913', '2026-11-23 20:31:22.920'),
(36, 9, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-23 20:31:22.952'),
(37, 9, 'CV_IMPROVEMENT_SUGGESTION', 'SKIPPED', NULL, 'Không có kết quả phân tích để tạo gợi ý.', NULL, '2026-11-23 20:31:22.962'),
(38, 10, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:25:54.123', '2026-11-26 21:25:54.165'),
(39, 10, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:25:54.189', '2026-11-26 21:25:54.439'),
(40, 10, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:25:54.670', '2026-11-26 21:25:54.704'),
(41, 10, 'CONTEXT_CLASSIFICATION', 'FAILED', 'TASK_EXECUTION_FAILED', 'Gemini is disabled. Set SMARTCV_AI_GEMINI_ENABLED=true.', '2026-11-26 21:25:54.734', '2026-11-26 21:25:54.854'),
(42, 10, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:25:54.467', '2026-11-26 21:25:54.654'),
(43, 10, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-26 21:25:54.877'),
(44, 10, 'CV_IMPROVEMENT_SUGGESTION', 'FAILED', 'TASK_EXECUTION_FAILED', 'Gemini is disabled. Set SMARTCV_AI_GEMINI_ENABLED=true.', '2026-11-26 21:25:54.900', '2026-11-26 21:25:54.960'),
(45, 11, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:48:07.506', '2026-11-26 21:48:07.549'),
(46, 11, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:48:07.578', '2026-11-26 21:48:07.782'),
(47, 11, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:48:08.023', '2026-11-26 21:48:08.057'),
(48, 11, 'CONTEXT_CLASSIFICATION', 'FAILED', 'TASK_EXECUTION_FAILED', 'Gemini request failed.', '2026-11-26 21:48:08.077', '2026-11-26 21:48:09.618'),
(49, 11, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 21:48:07.808', '2026-11-26 21:48:08.003'),
(50, 11, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-26 21:48:09.677'),
(51, 11, 'CV_IMPROVEMENT_SUGGESTION', 'FAILED', 'TASK_EXECUTION_FAILED', 'Gemini request failed.', '2026-11-26 21:48:09.740', '2026-11-26 21:48:10.020'),
(52, 12, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 22:16:04.193', '2026-11-26 22:16:04.269'),
(53, 12, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 22:16:04.298', '2026-11-26 22:16:04.488'),
(54, 12, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 22:16:04.776', '2026-11-26 22:16:04.823'),
(55, 12, 'CONTEXT_CLASSIFICATION', 'FAILED', 'TASK_EXECUTION_FAILED', 'Gemini request failed.', '2026-11-26 22:16:04.852', '2026-11-26 22:16:06.231'),
(56, 12, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-26 22:16:04.519', '2026-11-26 22:16:04.725'),
(57, 12, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-11-26 22:16:06.257'),
(58, 12, 'CV_IMPROVEMENT_SUGGESTION', 'FAILED', 'TASK_EXECUTION_FAILED', 'Gemini request failed.', '2026-11-26 22:16:06.296', '2026-11-26 22:16:06.596'),
(59, 13, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:01.194', '2026-11-27 18:48:01.259'),
(60, 13, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:01.296', '2026-11-27 18:48:01.589'),
(61, 13, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:01.881', '2026-11-27 18:48:04.342'),
(62, 13, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:04.363', '2026-11-27 18:48:05.732'),
(63, 13, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:01.619', '2026-11-27 18:48:01.849'),
(64, 13, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:05.763', '2026-11-27 18:48:05.813'),
(65, 13, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-27 18:48:05.835', '2026-11-27 18:48:12.311'),
(66, 14, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:41.421', '2026-11-28 20:10:41.460'),
(67, 14, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:41.492', '2026-11-28 20:10:41.789'),
(68, 14, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:42.064', '2026-11-28 20:10:43.794'),
(69, 14, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:43.834', '2026-11-28 20:10:45.213'),
(70, 14, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:41.818', '2026-11-28 20:10:42.021'),
(71, 14, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:45.252', '2026-11-28 20:10:45.321'),
(72, 14, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-11-28 20:10:45.341', '2026-11-28 20:10:50.071'),
(73, 15, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:09:56.153', '2026-12-08 20:09:56.215'),
(74, 15, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:09:56.243', '2026-12-08 20:09:56.536'),
(75, 15, 'SEMANTIC_MATCHING', 'FAILED', 'TASK_EXECUTION_FAILED', 'Groq is disabled. Set SMARTCV_AI_GROQ_ENABLED=true.', '2026-12-08 20:09:56.873', '2026-12-08 20:09:57.072'),
(76, 15, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-12-08 20:09:57.097'),
(77, 15, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:09:56.573', '2026-12-08 20:09:56.842'),
(78, 15, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-12-08 20:09:57.118'),
(79, 15, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:09:57.145', '2026-12-08 20:09:57.263'),
(80, 16, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:27:15.827', '2026-12-08 20:27:15.871'),
(81, 16, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:27:15.899', '2026-12-08 20:27:16.127'),
(82, 16, 'SEMANTIC_MATCHING', 'FAILED', 'TASK_EXECUTION_FAILED', 'Groq API returned HTTP 401: Invalid API Key', '2026-12-08 20:27:16.371', '2026-12-08 20:27:17.903'),
(83, 16, 'CONTEXT_CLASSIFICATION', 'SKIPPED', NULL, 'SKILL_MATCHING hoặc SEMANTIC_MATCHING không hoàn thành.', NULL, '2026-12-08 20:27:17.914'),
(84, 16, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:27:16.158', '2026-12-08 20:27:16.346'),
(85, 16, 'SCORE_CALCULATION', 'SKIPPED', NULL, 'Không đủ kết quả đầu vào để tính Match Score.', NULL, '2026-12-08 20:27:17.928'),
(86, 16, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 20:27:17.943', '2026-12-08 20:27:18.223'),
(87, 17, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:01.621', '2026-12-08 21:12:01.676'),
(88, 17, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:01.707', '2026-12-08 21:12:01.951'),
(89, 17, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:02.241', '2026-12-08 21:12:04.536'),
(90, 17, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:04.568', '2026-12-08 21:12:06.622'),
(91, 17, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:01.973', '2026-12-08 21:12:02.217'),
(92, 17, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:06.655', '2026-12-08 21:12:06.716'),
(93, 17, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:12:06.761', '2026-12-08 21:12:11.525'),
(94, 18, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:53.019', '2026-12-08 21:39:53.057'),
(95, 18, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:53.091', '2026-12-08 21:39:53.537'),
(96, 18, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:53.878', '2026-12-08 21:39:53.954'),
(97, 18, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:53.990', '2026-12-08 21:39:58.470'),
(98, 18, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:53.565', '2026-12-08 21:39:53.834'),
(99, 18, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:58.487', '2026-12-08 21:39:58.542'),
(100, 18, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:39:58.564', '2026-12-08 21:40:03.626'),
(101, 19, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:53.962', '2026-12-08 21:42:54.122'),
(102, 19, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:54.139', '2026-12-08 21:42:54.239'),
(103, 19, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:54.379', '2026-12-08 21:42:55.606'),
(104, 19, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:55.624', '2026-12-08 21:42:58.106'),
(105, 19, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:54.255', '2026-12-08 21:42:54.350'),
(106, 19, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:58.124', '2026-12-08 21:42:58.157'),
(107, 19, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:42:58.173', '2026-12-08 21:43:01.548'),
(108, 20, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:48.274', '2026-12-08 21:57:48.298'),
(109, 20, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:48.320', '2026-12-08 21:57:48.444'),
(110, 20, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:48.535', '2026-12-08 21:57:50.242'),
(111, 20, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:50.256', '2026-12-08 21:57:53.397'),
(112, 20, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:48.455', '2026-12-08 21:57:48.526'),
(113, 20, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:53.423', '2026-12-08 21:57:53.445'),
(114, 20, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 21:57:53.454', '2026-12-08 21:57:57.692'),
(115, 21, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:00.324', '2026-12-08 22:00:00.368'),
(116, 21, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:00.407', '2026-12-08 22:00:00.622'),
(117, 21, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:00.840', '2026-12-08 22:00:03.440'),
(118, 21, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:03.472', '2026-12-08 22:00:05.722'),
(119, 21, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:00.646', '2026-12-08 22:00:00.809'),
(120, 21, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:05.750', '2026-12-08 22:00:05.808'),
(121, 21, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:00:05.830', '2026-12-08 22:00:13.060'),
(122, 22, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:00.185', '2026-12-08 22:13:00.549'),
(123, 22, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:00.726', '2026-12-08 22:13:00.920'),
(124, 22, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:01.081', '2026-12-08 22:13:02.327'),
(125, 22, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:02.347', '2026-12-08 22:13:07.100'),
(126, 22, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:00.946', '2026-12-08 22:13:01.065'),
(127, 22, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:07.120', '2026-12-08 22:13:07.176'),
(128, 22, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-08 22:13:07.199', '2026-12-08 22:13:14.081'),
(129, 23, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:30.368', '2026-12-09 19:59:30.433'),
(130, 23, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:30.465', '2026-12-09 19:59:30.724'),
(131, 23, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:30.999', '2026-12-09 19:59:33.141'),
(132, 23, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:33.171', '2026-12-09 19:59:36.693'),
(133, 23, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:30.754', '2026-12-09 19:59:30.961'),
(134, 23, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:36.701', '2026-12-09 19:59:36.718'),
(135, 23, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 19:59:36.728', '2026-12-09 19:59:44.536'),
(136, 24, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:04.185', '2026-12-09 20:06:04.234'),
(137, 24, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:04.253', '2026-12-09 20:06:04.382'),
(138, 24, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:04.746', '2026-12-09 20:06:05.807'),
(139, 24, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:05.824', '2026-12-09 20:06:08.624'),
(140, 24, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:04.405', '2026-12-09 20:06:04.727'),
(141, 24, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:08.644', '2026-12-09 20:06:08.673'),
(142, 24, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-09 20:06:08.694', '2026-12-09 20:06:16.748'),
(143, 25, 'CV_STATISTICS', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:20.799', '2026-12-15 17:08:20.845'),
(144, 25, 'SKILL_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:20.870', '2026-12-15 17:08:21.122'),
(145, 25, 'SEMANTIC_MATCHING', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:21.390', '2026-12-15 17:08:23.322'),
(146, 25, 'CONTEXT_CLASSIFICATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:23.369', '2026-12-15 17:08:26.322'),
(147, 25, 'ATS_EVALUATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:21.135', '2026-12-15 17:08:21.367'),
(148, 25, 'SCORE_CALCULATION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:26.345', '2026-12-15 17:08:26.379'),
(149, 25, 'CV_IMPROVEMENT_SUGGESTION', 'COMPLETED', NULL, 'Task completed successfully', '2026-12-15 17:08:26.400', '2026-12-15 17:08:30.544');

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

--
-- Dumping data for table `api_logs`
--

INSERT INTO `api_logs` (`id`, `analysis_id`, `analysis_task_id`, `task_type`, `provider`, `model_name`, `status`, `request_time`, `response_time`, `duration_ms`, `token_usage`, `error_code`, `error_message`) VALUES
(1, 1, 1, 'SKILL_MATCHING', 'TEST_PROVIDER', 'TEST_MODEL', 'SUCCESS', '2026-11-16 17:10:16.393', '2026-11-16 17:10:16.393', 1500, 500, NULL, NULL);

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

--
-- Dumping data for table `ats_results`
--

INSERT INTO `ats_results` (`id`, `analysis_id`, `criterion_code`, `criterion_name_snapshot`, `result`, `explanation`, `is_required`) VALUES
(1, 1, 'ATS-01', 'Contact Information', 'PASS', 'Email and phone number were recognized.', 1),
(2, 10, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(3, 10, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(4, 10, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(5, 10, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(6, 11, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(7, 11, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(8, 11, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(9, 11, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(10, 12, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(11, 12, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(12, 12, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(13, 12, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(14, 13, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(15, 13, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(16, 13, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(17, 13, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(18, 14, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(19, 14, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(20, 14, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(21, 14, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(22, 15, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(23, 15, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(24, 15, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(25, 15, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(26, 16, 'ATS-01', 'Contact Information', 'PASS', 'Nhận diện được 3/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=có.', 1),
(27, 16, 'ATS-02', 'CV Structure', 'FAIL', 'Nhận diện được 0 mục cấu trúc phù hợp: không phát hiện mục phù hợp.', 1),
(28, 16, 'ATS-03', 'CV Length', 'PASS', 'CV có 1 trang và 596 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(29, 16, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 13 thuật ngữ kỹ năng: Docker, Git, Hibernate, Java, Java SE, JavaScript, JS, JPA, MySQL, Node.js, REST API, Spring Boot, SQL.', 1),
(30, 17, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(31, 17, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(32, 17, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(33, 17, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(34, 18, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(35, 18, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(36, 18, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(37, 18, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(38, 19, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(39, 19, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(40, 19, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(41, 19, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(42, 20, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(43, 20, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(44, 20, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(45, 20, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(46, 21, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(47, 21, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(48, 21, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(49, 21, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(50, 22, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(51, 22, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(52, 22, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(53, 22, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(54, 23, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(55, 23, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(56, 23, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(57, 23, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(58, 24, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(59, 24, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(60, 24, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(61, 24, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1),
(62, 25, 'ATS-01', 'Contact Information', 'WARN', 'Nhận diện được 2/3 thông tin liên hệ: họ tên=có, email=có, số điện thoại=không.', 1),
(63, 25, 'ATS-02', 'CV Structure', 'WARN', 'Nhận diện được 1 mục cấu trúc phù hợp: Education.', 1),
(64, 25, 'ATS-03', 'CV Length', 'PASS', 'CV có 3 trang và 337 từ. Khoảng tham chiếu: 1-3 trang, 300-1200 từ. Số trang=đạt; số từ=đạt.', 1),
(65, 25, 'ATS-04', 'Term Recognition', 'PASS', 'Nhận diện được 16 thuật ngữ kỹ năng: Bootstrap, Communication, CSS, Git, Version Control, Hibernate, HTML, Java, JavaScript, JPA, MariaDB, MySQL, Spring Boot, SQL, Teamwork, Time Management.', 1);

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

--
-- Dumping data for table `cvs`
--

INSERT INTO `cvs` (`id`, `user_id`, `file_name`, `storage_path`, `file_size_bytes`, `page_count`, `extracted_text`, `extraction_status`, `extraction_error_code`, `uploaded_at`) VALUES
(1, 1, 'test_valid.pdf', 'uploads/test_valid.pdf', 102400, 2, NULL, 'COMPLETED', NULL, '2026-11-16 16:54:59.071'),
(6, 10, 'cv-ast.pdf', 'E:\\NAM 3\\DACS 4\\smartcv-storage\\cvs\\9e8ed6d4-0011-47fe-a6c3-f92fc60538e1.pdf', 289995, 1, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, '2026-11-21 19:53:11.730'),
(9, 10, 'cv-ast (1) (1).pdf', 'E:\\NAM 3\\DACS 4\\smartcv-storage\\cvs\\239d3e15-d46a-4d0d-9fc3-cf597593064f.pdf', 289995, 1, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, '2026-11-23 21:26:30.418'),
(10, 10, '24ITE118_Phạm Ngọc Việt_Lab06.pdf', 'E:\\NAM 3\\DACS 4\\smartcv-storage\\cvs\\4042176c-11ef-40a6-8d40-1d6f870201d3.pdf', 829059, 4, 'BÁO CÁO THỰC HÀNH LAB 6: DAX & DASHBOARD\n\nI. NHIỆM VỤ 1: VIẾT CÔNG THỨC DAX CƠ BẢN VÀ DASHBOARD\n1. Tạo các Measures (Chỉ số) cơ bản\nThực hành tạo 4 thước đo cơ bản tại bảng FactSales bằng ngôn ngữ DAX:\n• Total Revenue = SUM(\'FactSales\'[TotalRevenue])\n• Order Count = COUNTROWS(\'FactSales\')\n• Average Revenue Per Order = DIVIDE([Total Revenue], [Order Count])\n• Total Quantity Sold = SUM(\'FactSales\'[Quantity])\n\n2. Trực quan hóa Dashboard cơ bản\n• Sử dụng Cards Visual để hiển thị tổng quan các measures: Total Revenue, Order\nCount, Average Revenue Per Order.\n• Tạo Clustered Bar Chart để phân tích Total Revenue theo Country.\n• Tạo Line Chart để theo dõi biến động Total Revenue theo thời gian\n(OrderDate/FullDate).\nII. NHIỆM VỤ 2: MEASURES NÂNG CAO VÀ DASHBOARD ĐỘNG\n1. Viết Measures nâng cao với hàm AVERAGEX\nThực hành tính toán trung bình lặp qua từng dòng dữ liệu bằng hàm AVERAGEX kết\nhợp hàm VALUES:\n• Doanh thu trung bình mỗi khách hàng: Average Revenue Per Customer =\nAVERAGEX(VALUES(\'FactSales\'[CustomerKey]), [Total Revenue]). Hàm\nVALUES tạo danh sách khách hàng duy nhất, AVERAGEX lặp qua từng khách hàng\nđể tính tổng doanh thu rồi lấy trung bình.\n• Doanh thu trung bình hàng tháng: Average Monthly Revenue =\nAVERAGEX(VALUES(\'DimDate\'[Month]), [Total Revenue]). Lặp qua từng tháng\nđể tính trung bình doanh thu.\n\n2. Hoàn thiện Dashboard động với tính năng Cross-filtering\n• Thiết lập Slicer (Bộ lọc) theo trường Country để lọc toàn bộ báo cáo nhanh chóng.\n• Bổ sung biểu đồ Treemap (Sơ đồ cây) thể hiện Total Revenue phân bổ theo Category.\n• Thực hành tính năng lọc chéo (Cross-filtering): Nhấp chọn một danh mục trên\nTreemap, các thẻ Cards, Bar Chart và Line Chart lập tức tự động cập nhật dữ liệu\nriêng cho danh mục được chọn, giúp phân tích sâu sắc hơn.\n\nIII. KẾT LUẬN & BÀI HỌC RÚT RA\nThông qua Lab 6, em đã đạt được các kỹ năng:\n• Nắm vững vai trò và cú pháp cơ bản của ngôn ngữ biểu thức phân tích dữ liệu DAX\n(SUM, COUNTROWS, DIVIDE) để tạo Measure.\n• Hiểu cơ chế hoạt động của hàm lặp AVERAGEX và hàm trả về bảng VALUES trong\ncác kịch bản tính toán phức tạp.\n• Biết cách tích hợp các visual (Card, Bar Chart, Line Chart, Treemap, Slicer) vào\nchung một trang Dashboard để tận dụng tối đa sức mạnh lọc chéo (Cross-filtering)\ntrong Power BI.', 'COMPLETED', NULL, '2026-11-23 21:28:41.715'),
(13, 10, '24ITB232_Lê Văn Vũ_Lab3-ETL (1) (1).pdf', 'E:\\NAM 3\\DACS 4\\smartcv-storage\\cvs\\0709bb18-a7bd-47b4-acbc-ebf7cb234ce4.pdf', 1442879, 5, 'BÁO CÁO BÀI TẬP\nLab 3: ETL\nNhiệm vụ 1: Chuẩn bị CSV mẫu\n\nNhiệm vụ 2: Các bước ETL chi tiết\nB1: Load dữ liệu từ CSV vào SQL Server\nTạo bảng tạm\n\nSử dụng Bulk Insert để nạp dữ liệu:\n\nB2: Làm sạch và chuyển đổi dữ liệu (Transform)\nChuyển đổi kiểu dữ liệu: Bảng Staging_Sales có cột OrderDate ở dạng VARCHAR, cần chuyển\nsang DATE.\n\nXử lý giá trị NULL: Giả sử có một vài bản ghi bị thiếu thông tin. Ta có thể cập nhật chúng hoặc\nloại bỏ. Ví dụ: Cập nhật giá trị NULL của cột Email\n\nB3: Mapping dữ liệu từ OLTP → Dim/Facts (Load)\n\nNhiệm vụ 3: Thực hành xây dựng một quy trình ETL đầy đủ để nạp dữ liệu từ file nguồn vào\ncác bảng Dimension (DimProduct, DimCustomer).\n3.1.\n\n3.2. Kiểm tra tính toàn vẹn dữ liệu (Data Integrity)', 'COMPLETED', NULL, '2026-11-23 22:25:25.875'),
(15, 10, 'Lab3a.pdf', 'E:\\NAM 3\\DACS 4\\smartcv-storage\\cvs\\4b5cd5ec-d685-43a5-8604-68efc99211d9.pdf', 269937, 4, 'LAB 3A: TÌM ĐƯỜNG CHO NGƯỜI DU LỊCH\n1. Mục tiêu\nSau khi hoàn thành bài thực hành, sinh viên có thể:\n• Mô hình hóa một bài toán dưới dạng bài toán tìm kiếm.\n• Biểu diễn không gian trạng thái bằng đồ thị.\n• Sử dụng frontier và reached trong quá trình tìm kiếm.\n• Tìm một đường đi từ vị trí bắt đầu đến vị trí đích.\n• Khôi phục và hiển thị đường đi tìm được.\n2. Nội dung thực hành\nMột người du lịch đang tham quan thành phố và muốn tìm đường từ Khách sạn đến Phố\ncổ Hội An. Bản đồ du lịch được mô phỏng bằng một đồ thị gồm các địa điểm và các\ntuyến đường nối giữa chúng.\nCác địa điểm gồm:\n• Khách sạn\n• Cầu Rồng\n• Chợ Hàn\n• Biển Mỹ Khê\n• Bán đảo Sơn Trà\n• Ngũ Hành Sơn\n• Phố cổ Hội An\nMỗi tuyến đường có một chi phí di chuyển quy ước. Các giá trị này dùng cho bài thực\nhành và không phải khoảng cách thực tế.\nBản đồ mô phỏng:\n\nNhiệm vụ của người du lịch là tìm một đường đi từ vị trí bắt đầu đến vị trí đích trên bản\nđồ.\nBước 1. Xác định bài toán tìm kiếm\nXác định các thành phần:\n• State: địa điểm hiện tại của người du lịch.\n• Initial state: địa điểm bắt đầu.\n• Goal state: địa điểm cần đến.\n• Actions: các địa điểm có thể đi tới từ vị trí hiện tại.\n• Transition: sau khi chọn một tuyến đường, người du lịch chuyển sang địa điểm mới.\n• Action cost: chi phí của tuyến đường vừa đi qua.\nTrong bài thực hành này:\nInitial state = \"Khách sạn\"\nGoal state = \"Phố cổ Hội An\"\nBước 2. Biểu diễn bản đồ bằng đồ thị\nBiểu diễn bản đồ bằng Python, ví dụ:\ngraph = {\n\"Khách sạn\": [(\"Cầu Rồng\", 2), (\"Chợ Hàn\", 3)],\n\"Cầu Rồng\": [(\"Khách sạn\", 2), (\"Biển Mỹ Khê\", 2), (\"Chợ Hàn\", 1)],\n\"Chợ Hàn\": [(\"Khách sạn\", 3), (\"Cầu Rồng\", 1),\n(\"Ngũ Hành Sơn\", 5), (\"Phố cổ Hội An\", 7)],\n\"Biển Mỹ Khê\": [(\"Cầu Rồng\", 2), (\"Bán đảo Sơn Trà\", 3),\n(\"Ngũ Hành Sơn\", 2)],\n\"Bán đảo Sơn Trà\": [(\"Biển Mỹ Khê\", 3)],\n\"Ngũ Hành Sơn\": [(\"Biển Mỹ Khê\", 2), (\"Chợ Hàn\", 5),\n(\"Phố cổ Hội An\", 3)],\n\"Phố cổ Hội An\": [(\"Chợ Hàn\", 7), (\"Ngũ Hành Sơn\", 3)]\n}\nMỗi phần tử có dạng:\n(\"địa điểm kế tiếp\", chi phí)\nVí dụ:\n(\"Cầu Rồng\", 2)\nnghĩa là từ vị trí hiện tại có thể đi đến Cầu Rồng với chi phí 2.\nBước 3. Cài đặt quá trình tìm kiếm\nTrong quá trình tìm kiếm cần quản lý:\n• frontier: các đường đi đã phát hiện nhưng chưa được xét tiếp.\n• reached: các địa điểm đã được tìm thấy để tránh lặp lại không cần thiết.\n• parent hoặc path: thông tin dùng để khôi phục đường đi.\n• path_cost: tổng chi phí từ vị trí bắt đầu đến vị trí hiện tại.\nViết hàm:\ndef search(graph, start, goal):\npass\nThuật toán thực hiện:\n1. Đưa vị trí bắt đầu vào frontier.\n2. Lấy một phần tử từ frontier để xét.\n3. Nếu địa điểm hiện tại là goal thì dừng.\n4. Nếu chưa phải goal, sinh các địa điểm có thể đi tiếp.\n5. Đưa các địa điểm chưa cần loại bỏ vào frontier và cập nhật reached.\n6. Lặp lại cho đến khi tìm thấy goal hoặc frontier rỗng.\n7. Khôi phục đường đi từ start đến goal.\nKết quả cần in ra, ví dụ:\nStart: Khách sạn\nGoal: Phố cổ Hội An\nPath: Khách sạn -> ... -> Phố cổ Hội An\nTotal cost: ...\nExpanded nodes: ...\nBước 4. Thử nghiệm\nChạy chương trình với ít nhất 3 cặp vị trí bắt đầu và vị trí đích khác nhau.\nVí dụ:\nTrường hợp 1:\nStart = \"Khách sạn\", Goal = \"Phố cổ Hội An\"\nTrường hợp 2:\nStart = \"Chợ Hàn\", Goal = \"Bán đảo Sơn Trà\"\nTrường hợp 3:\nStart = \"Biển Mỹ Khê\", Goal = \"Phố cổ Hội An\"\nVới mỗi trường hợp, ghi lại kết quả gồm:\n• Vị trí bắt đầu.\n• Vị trí đích.\n• Đường đi tìm được.\n• Tổng chi phí.\n• Số node được mở rộng.\nTrường hợp Start Goal Đường đi Tổng chi phí\nSố node mở\nrộng\n1\n2\n3\nGỞI VÔ NHÓM ZALO LÀ GỘP THÀNH 1 HÌNH CODE VÀ HÌNH PRINT\nTRÊN TERMINAL QUÁ TRÌNH CHẠY', 'COMPLETED', NULL, '2026-11-26 21:46:40.054'),
(16, 10, 'cv-NGUYEN VAN A.pdf', 'E:\\NAM 3\\DACS 4\\smartcv-storage\\cvs\\4fe8b5e6-ff51-4d0a-a4ff-ec2a1d252ebe.pdf', 233472, 3, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, '2026-12-08 21:10:46.232');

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

--
-- Dumping data for table `cv_snapshots`
--

INSERT INTO `cv_snapshots` (`id`, `analysis_id`, `extracted_text`, `extraction_status`, `extraction_error_code`, `page_count`, `word_count`, `character_count`, `has_email`, `has_phone`, `candidate_profile`, `profile_detection_source`, `profile_detection_reason`, `profile_detection_evidence`, `created_at`) VALUES
(1, 1, 'Java Developer with experience in Spring Boot and MySQL.', 'COMPLETED', NULL, 2, 10, 58, 1, 1, 'EARLY_CAREER', 'JAVA', 'Test profile classification.', '[\"Java Developer\", \"Spring Boot\"]', '2026-11-16 17:02:43.170'),
(3, 5, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, NULL, NULL, NULL, NULL, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-22 20:01:46.744'),
(4, 6, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, NULL, NULL, NULL, NULL, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-22 20:27:57.246'),
(5, 7, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, NULL, NULL, NULL, NULL, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-22 20:29:43.691'),
(6, 8, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, NULL, NULL, NULL, NULL, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-22 20:51:45.085'),
(7, 9, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, NULL, NULL, NULL, NULL, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-22 20:58:00.414'),
(8, 10, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-26 21:25:53.992'),
(9, 11, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-26 21:48:07.371'),
(10, 12, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-26 22:16:04.025'),
(11, 13, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-27 18:48:01.051'),
(12, 14, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-11-28 20:10:41.283'),
(13, 15, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 20:09:55.936'),
(14, 16, 'NGUYỄN VĂN AN\nSENIOR BACKEND & FULL-STACK SOFTWARE ENGINEER\nEmail: an.nguyen@email.com\nSĐT: 0987.654.321\nĐịa chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicroservices RESTful API\nEvent-Driven (Kafka)\nClean Architecture\nHỌC VẤN\nĐại học Bách Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850 (Đọc & Viết\nchuyên ngành thành thạo)\nTÓM TẮT NĂNG LỰC\nKỹ sư Phần mềm với 3+ năm kinh nghiệm thiết kế, phát triển và tối ưu\nhóa hệ thống Web/Backend quy mô lớn bằng Java Spring Boot,\nMicroservices và ReactJS. Có thế mạnh về tối ưu hóa truy vấn CSDL,\nxây dựng hạ tầng CI/CD và thiết kế API chuẩn REST. Giàu kinh nghiệm\nlàm việc theo mô hình Agile/Scrum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi API trung bình từ 350ms xuống 80ms.\nXây dựng pipeline CI/CD tự động bằng Jenkins và Docker Kubernetes,\nrút ngắn thời gian triển khai sản phẩm lên môi trường Production từ 2 giờ\nxuống 15 phút.\nHướng dẫn (Mentor) cho 4 lập trình viên Junior, thực hiện Code Review\nvà đảm bảo tuân thủ tiêu chuẩn Clean Architecture & Unit Test (độ phủ\ncode > 80%).\nCông nghệ sử dụng: Java 17, Spring Boot, Spring Cloud, PostgreSQL, Redis,\nKafka, Docker, Kubernetes, AWS.\nFull-Stack Developer 02/2022 – 05/2023\nCông ty TNHH Giải pháp Phần mềm VTI\nTham gia phát triển hệ thống Quản trị Nguồn nhân lực (HRM SaaS) cho\nkhách hàng Nhật Bản với hơn 20.000 người dùng hàng ngày.\nPhát triển các module quản lý chấm công, tính lương và xuất báo cáo\nbằng Spring Boot (Backend) và ReactJS với Redux Toolkit (Frontend).\nPhối hợp cùng bộ phận QA thiết kế và chạy hơn 200 kịch bản Integration\nTest, giảm thiểu 40% lỗi phát sinh trong giai đoạn nghiệm thu (UAT).\nCông nghệ sử dụng: Java 11, Spring Boot, MySQL, ReactJS, TypeScript, Docker,\nRESTful API.\nDỰ ÁN TIÊU BIỂU\nHệ thống Phân tích & Đánh giá CV Thông minh\n(SmartCV AI)\n10/2024 –\n01/2025\nVai trò: Lead Backend Developer (Dự án Cá nhân / Đồ án)\nXây dựng RESTful API tự động trích xuất văn bản từ file CV (PDF/DOCX)\nvà đối chiếu với Job Description bằng thuật toán khớp kỹ năng và ngữ\nnghĩa.\nCấu hình hệ thống trọng số điểm ATS linh hoạt (`ScoreConfig`) và ghi log\nkiểm toán chi tiết (`AdminLog`/`ApiLog`).\nXử lý bất đồng bộ các tác vụ phân tích AI (`AnalysisTask`) giúp giao diện\nngười dùng hiển thị tiến trình mượt mà không bị treo trang.\nCông nghệ sử dụng: Spring Boot, JPA/Hibernate, MySQL, REST API,\nHTML5/CSS3, Fetch API.\nCV Lập trình viên Phần mềm — Nguyễn Văn An Trang 1 / 1', 'COMPLETED', NULL, 1, 596, 3285, 1, 1, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 20:27:15.697'),
(15, 17, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 21:12:01.488'),
(16, 18, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 21:39:52.860');
INSERT INTO `cv_snapshots` (`id`, `analysis_id`, `extracted_text`, `extraction_status`, `extraction_error_code`, `page_count`, `word_count`, `character_count`, `has_email`, `has_phone`, `candidate_profile`, `profile_detection_source`, `profile_detection_reason`, `profile_detection_evidence`, `created_at`) VALUES
(17, 19, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 21:42:53.879'),
(18, 20, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 21:57:48.190'),
(19, 21, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 22:00:00.207'),
(20, 22, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-08 22:13:00.119'),
(21, 23, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-09 19:59:30.192'),
(22, 24, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-09 20:06:04.064'),
(23, 25, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursework:\n• Object-Oriented Programming\n• Database Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organize application components.\n• Used Git for source code management.\nPersonal Expense Management Application\nTechnologies: Java, MySQL, HTML, CSS, JavaScript\n• Designed a database to manage income and expense records.\n• Implemented user authentication and transaction management.\n• Developed functions for adding, updating, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programming\nskills, learning modern backend technologies, and participating in collaborative software\ndevelopment projects.', 'COMPLETED', NULL, 3, 337, 2434, 1, 0, 'UNKNOWN', 'DEFAULT_UNKNOWN', NULL, NULL, '2026-12-15 17:08:20.208');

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

--
-- Dumping data for table `jd_snapshots`
--

INSERT INTO `jd_snapshots` (`id`, `analysis_id`, `job_title`, `jd_content`, `created_at`) VALUES
(1, 5, 'Java Backend Developer', 'Requirements: Java Core, OOP, Spring Boot, Spring MVC, Spring Data JPA, MySQL, REST API, Git, Maven. Knowledge of software development lifecycle, database design and problem solving.', '2026-11-22 20:01:46.754'),
(2, 6, 'Java Backend Developer', 'Requirements: Java Core, OOP, Spring Boot, Spring MVC, Spring Data JPA, MySQL, REST API, Git, Maven. Knowledge of software development lifecycle, database design and problem solving.', '2026-11-22 20:27:57.252'),
(3, 7, 'Java Backend Developer', 'We are looking for a Java Backend Developer with knowledge of Java, Spring Boot, REST API, SQL, MySQL, Git and OOP. Candidates should understand object-oriented programming, database design and software development processes.', '2026-11-22 20:29:43.696'),
(4, 8, 'Java Backend Developer', 'Requirements: Java Core, OOP, Spring Boot, Spring MVC, Spring Data JPA, MySQL, REST API, Git, Maven. Knowledge of software development lifecycle, database design and problem solving.', '2026-11-22 20:51:45.105'),
(5, 9, 'Java Backend Developer', 'We are looking for a Java Backend Developer with experience in Java, Spring Boot, REST API, SQL and MySQL. Candidates should understand object-oriented programming, database design and software development principles.', '2026-11-22 20:58:00.419'),
(6, 10, 'Java Backend Developer', 'We are looking for a Java Backend Developer with experience in Java, Spring Boot, REST API, SQL, MySQL, Git and object-oriented programming.', '2026-11-26 21:25:54.004'),
(7, 11, 'Java Backend Developer', 'We are looking for a Java Backend Developer with experience in Java, Spring Boot, REST API, SQL, MySQL, Git and object-oriented programming.', '2026-11-26 21:48:07.377'),
(8, 12, 'Java Backend Developer', 'We are looking for a Java Backend Developer with experience in Java, Spring Boot, REST API, SQL, MySQL, Git and object-oriented programming.', '2026-11-26 22:16:04.033'),
(9, 13, 'Senior Backend Engineer', '\nTUYỂN DỤNG: SENIOR BACKEND ENGINEER (FINTECH / PAYMENT PLATFORM)\n\nĐịa điểm: Cầu Giấy, Hà Nội (Hybrid).\nHình thức: Toàn thời gian.\nMức lương: $2,500 – $3,500.\n\n1. MÔ TẢ CÔNG VIỆC\n\nThiết kế, phát triển và duy trì các dịch vụ Backend theo kiến trúc Microservices và Event-Driven, đảm bảo High Availability và khả năng mở rộng.\n\nXây dựng và tối ưu RESTful API, các luồng xử lý giao dịch tài chính thời gian thực.\n\nTối ưu truy vấn cơ sở dữ liệu quan hệ, thiết kế caching và tìm kiếm phân tán.\n\nThiết lập Cloud Infrastructure và CI/CD tự động hóa.\n\nPhối hợp Product Owner, QA, Frontend theo Agile/Scrum; code review, mentoring, Clean Code và Unit Test.\n\n2. YÊU CẦU ỨNG VIÊN\n\nKinh nghiệm:\n- Tốt nghiệp Đại học CNTT, Khoa học Máy tính hoặc ngành liên quan.\n- 4–5+ năm kinh nghiệm Backend.\n- Ưu tiên Fintech, Ví điện tử, Ngân hàng hoặc Thương mại điện tử quy mô lớn.\n\nCore Tech Stack:\n- Java 17+.\n- Spring Boot, Spring Cloud, Hibernate/JPA.\n- Microservices, RESTful API, Clean Architecture.\n- Apache Kafka.\n- PostgreSQL, MySQL, Redis.\n- Docker, Kubernetes (K8s).\n- Jenkins hoặc GitLab CI.\n- AWS: EC2, S3, EKS, RDS.\n- Unit Test, Integration Test và phân tích hiệu năng.\n\nNice-to-have:\n- Golang hoặc Python.\n- Terraform.\n- Prometheus, Grafana, ELK Stack.\n- Elasticsearch.\n- AWS Certified Solutions Architect hoặc OCP Java.\n- Tiếng Anh tương đương TOEIC 800+.\n\n3. QUYỀN LỢI\n\nMôi trường công nghệ hiện đại, xử lý dữ liệu lớn, Agile chuyên nghiệp.\nThưởng tháng 13, thưởng hiệu suất và xét tăng lương 2 lần/năm.\nTài trợ chứng chỉ AWS, Kubernetes, Java.\nBảo hiểm sức khỏe và khám sức khỏe định kỳ.\n', '2026-11-27 18:48:01.063'),
(10, 14, 'BACKEND DEVELOPER', '\n        Job Title: Backend Developer\n\n        Requirements:\n        - Java 17+\n        - Spring Boot\n        - Spring Framework\n        - Hibernate and JPA\n        - RESTful API\n        - Microservices\n        - MySQL and PostgreSQL\n        - Redis\n        - Docker\n        - Git\n        - Unit Testing\n        - Clean Code\n        - Problem Solving\n        - Communication Skills\n    ', '2026-11-28 20:10:41.292'),
(11, 15, 'enior Backend Engineer (Java / Microservices)', 'MÔ TẢ CÔNG VIỆC (JOB DESCRIPTION)\nVị trí tuyển dụng: Senior Backend Engineer (Java / Microservices)\n\nHình thức làm việc: Toàn thời gian (Full-time) | Địa điểm: Hà Nội (Hybrid)\n\n1. Giới thiệu công việc\nChúng tôi đang tìm kiếm một Senior Backend Engineer gia nhập đội ngũ phát triển nền tảng Thanh toán số & Tài chính tiêu dùng (Fintech). Bạn sẽ trực tiếp tham gia thiết kế kiến trúc hệ thống chịu tải cao, tối ưu hóa hiệu năng xử lý giao dịch thời gian thực và dẫn dắt chất lượng kỹ thuật cho đội ngũ phát triển sản phẩm.\n\n2. Trách nhiệm chính\nThiết kế, phát triển và bảo trì các dịch vụ Backend Microservices có khả năng mở rộng cao (High Scalability) và độ sẵn sàng lớn (High Availability), đáp ứng hàng trăm nghìn giao dịch mỗi ngày.\n\nTối ưu hóa hiệu năng hệ thống, xử lý các điểm nghẽn (bottleneck) ở tầng ứng dụng và cơ sở dữ liệu (query tuning, caching) nhằm đảm bảo độ trễ API ở mức thấp nhất.\n\nXây dựng và vận hành các luồng xử lý dữ liệu bất đồng bộ theo kiến trúc Event-Driven.\n\nThiết lập, cải tiến quy trình CI/CD tự động hóa việc kiểm thử và triển khai lên môi trường Cloud.\n\nThực hiện Code Review, áp dụng các tiêu chuẩn Clean Architecture, Unit Test / Integration Test và hướng dẫn (mentor) các thành viên Junior trong nhóm.\n\nPhối hợp chặt chẽ với đội ngũ Frontend, Product Owner và QA theo quy trình Agile/Scrum.\n\n3. Yêu cầu ứng viên\nYêu cầu bắt buộc (Trùng khớp ~85–90% với CV):\n\nTốt nghiệp Đại học chuyên ngành Công nghệ Thông tin, Khoa học Máy tính hoặc các ngành liên quan.\n\nCó từ 3 năm kinh nghiệm trở lên ở vị trí Backend hoặc Full-Stack Developer.\n\nThành thạo ngôn ngữ Java (Java 11/17+) và hệ sinh thái Spring Framework (Spring Boot, Spring Cloud, Hibernate/JPA).\n\nKinh nghiệm thực tế vững chắc với kiến trúc Microservices, thiết kế RESTful API và lập trình hướng sự kiện (Apache Kafka hoặc RabbitMQ).\n\nThành thạo cơ sở dữ liệu quan hệ (PostgreSQL, MySQL) và giải pháp bộ nhớ đệm (Redis); có kỹ năng phân tích và tối ưu hóa câu truy vấn SQL.\n\nCó kinh nghiệm triển khai hệ thống với Docker, Kubernetes (K8s) và quy trình CI/CD (Jenkins, GitLab CI hoặc GitHub Actions).\n\nCó kiến thức và kinh nghiệm làm việc trên nền tảng AWS (EC2, S3, RDS...).\n\nĐọc hiểu tài liệu kỹ thuật tiếng Anh tốt (tương đương TOEIC 750+ trở lên).\n\nYêu cầu bổ sung / Điểm cộng (Tạo khoảng cách 20% để đạt mức khớp ~80%):\n\n(Chưa có trong CV) Có kinh nghiệm thực tế với Golang hoặc Python để phát triển các dịch vụ phụ trợ (worker/script) hiệu năng cao.\n\n(Chưa có trong CV) Đã từng triển khai hệ thống giám sát và truy vết phân tán (Observability) như Prometheus, Grafana, ELK Stack hoặc OpenTelemetry.\n\n(Chưa có trong CV) Có kinh nghiệm tích hợp cổng thanh toán quốc tế, chuẩn bảo mật tài chính (PCI-DSS) hoặc thiết kế hạ tầng bằng Terraform.\n\n(Có một phần trong CV) Có khả năng hỗ trợ phát triển giao diện cơ bản với ReactJS / TypeScript khi cần thiết là một lợi thế lớn.\n\nƯu tiên ứng viên sở hữu các chứng chỉ quốc tế về Cloud hoặc Java (AWS Certified Solutions Architect, OCP Java).', '2026-12-08 20:09:55.945'),
(12, 16, 'Senior Backend Engineer (Java / Microservices)', '1. Giới thiệu công việc\nChúng tôi đang tìm kiếm một Senior Backend Engineer gia nhập đội ngũ phát triển nền tảng Thanh toán số & Tài chính tiêu dùng (Fintech). Bạn sẽ trực tiếp tham gia thiết kế kiến trúc hệ thống chịu tải cao, tối ưu hóa hiệu năng xử lý giao dịch thời gian thực và dẫn dắt chất lượng kỹ thuật cho đội ngũ phát triển sản phẩm.\n\n2. Trách nhiệm chính\nThiết kế, phát triển và bảo trì các dịch vụ Backend Microservices có khả năng mở rộng cao (High Scalability) và độ sẵn sàng lớn (High Availability), đáp ứng hàng trăm nghìn giao dịch mỗi ngày.\n\nTối ưu hóa hiệu năng hệ thống, xử lý các điểm nghẽn (bottleneck) ở tầng ứng dụng và cơ sở dữ liệu (query tuning, caching) nhằm đảm bảo độ trễ API ở mức thấp nhất.\n\nXây dựng và vận hành các luồng xử lý dữ liệu bất đồng bộ theo kiến trúc Event-Driven.\n\nThiết lập, cải tiến quy trình CI/CD tự động hóa việc kiểm thử và triển khai lên môi trường Cloud.\n\nThực hiện Code Review, áp dụng các tiêu chuẩn Clean Architecture, Unit Test / Integration Test và hướng dẫn (mentor) các thành viên Junior trong nhóm.\n\nPhối hợp chặt chẽ với đội ngũ Frontend, Product Owner và QA theo quy trình Agile/Scrum.\n\n3. Yêu cầu ứng viên\nYêu cầu bắt buộc (Trùng khớp ~85–90% với CV):\n\nTốt nghiệp Đại học chuyên ngành Công nghệ Thông tin, Khoa học Máy tính hoặc các ngành liên quan.\n\nCó từ 3 năm kinh nghiệm trở lên ở vị trí Backend hoặc Full-Stack Developer.\n\nThành thạo ngôn ngữ Java (Java 11/17+) và hệ sinh thái Spring Framework (Spring Boot, Spring Cloud, Hibernate/JPA).\n\nKinh nghiệm thực tế vững chắc với kiến trúc Microservices, thiết kế RESTful API và lập trình hướng sự kiện (Apache Kafka hoặc RabbitMQ).\n\nThành thạo cơ sở dữ liệu quan hệ (PostgreSQL, MySQL) và giải pháp bộ nhớ đệm (Redis); có kỹ năng phân tích và tối ưu hóa câu truy vấn SQL.\n\nCó kinh nghiệm triển khai hệ thống với Docker, Kubernetes (K8s) và quy trình CI/CD (Jenkins, GitLab CI hoặc GitHub Actions).\n\nCó kiến thức và kinh nghiệm làm việc trên nền tảng AWS (EC2, S3, RDS...).\n\nĐọc hiểu tài liệu kỹ thuật tiếng Anh tốt (tương đương TOEIC 750+ trở lên).\n\nYêu cầu bổ sung / Điểm cộng (Tạo khoảng cách 20% để đạt mức khớp ~80%):\n\n(Chưa có trong CV) Có kinh nghiệm thực tế với Golang hoặc Python để phát triển các dịch vụ phụ trợ (worker/script) hiệu năng cao.\n\n(Chưa có trong CV) Đã từng triển khai hệ thống giám sát và truy vết phân tán (Observability) như Prometheus, Grafana, ELK Stack hoặc OpenTelemetry.\n\n(Chưa có trong CV) Có kinh nghiệm tích hợp cổng thanh toán quốc tế, chuẩn bảo mật tài chính (PCI-DSS) hoặc thiết kế hạ tầng bằng Terraform.\n\n(Có một phần trong CV) Có khả năng hỗ trợ phát triển giao diện cơ bản với ReactJS / TypeScript khi cần thiết là một lợi thế lớn.\n\nƯu tiên ứng viên sở hữu các chứng chỉ quốc tế về Cloud hoặc Java (AWS Certified Solutions Architect, OCP Java).', '2026-12-08 20:27:15.703'),
(13, 17, 'JUNIOR JAVA BACKEND DEVELOPER', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-08 21:12:01.502'),
(14, 18, 'Junior Java Backend Developer', '# NGUYEN VAN A\n**Junior Java Backend Developer**\n\nEmail: candidate@example.com  \nPhone: +84 000 000 000  \nLocation: Da Nang, Vietnam  \nGitHub: https://github.com/example\n\n## PROFESSIONAL SUMMARY\n\nSoftware Engineering student with a strong foundation in Java programming and Object-Oriented Programming. Experienced in developing backend applications using Java, Spring Boot, MySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software testing. Seeking a Junior Java Backend Developer position to improve technical skills and contribute to real-world software projects.\n\n## TECHNICAL SKILLS\n\n**Programming Languages**\n- Java\n- SQL\n- JavaScript (Basic)\n\n**Backend Development**\n- Spring Boot\n- Spring MVC\n- Spring Data JPA\n- RESTful API\n- Hibernate\n\n**Database**\n- MySQL\n- MariaDB\n- Database Design\n- SQL Queries\n\n**Development Tools**\n- IntelliJ IDEA\n- Git\n- GitHub\n- Maven\n- Postman\n\n**Testing**\n- JUnit (Basic)\n- Manual API Testing\n\n**Other Skills**\n- Object-Oriented Programming\n- MVC Architecture\n- Data Structures and Algorithms\n- Basic HTML and CSS\n\n## EDUCATION\n\n**Bachelor of Software Engineering**  \nUniversity of Information Technology  \n2023 – 2027\n\nRelevant Coursework:\n- Object-Oriented Programming\n- Database Management Systems\n- Software Engineering\n- Data Structures and Algorithms\n- Computer Networks\n\n## PROJECT EXPERIENCE\n\n### Employee Management System\n**Technologies:** Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n\n- Developed RESTful APIs for employee management.\n- Implemented CRUD operations for employee records.\n- Designed relational database tables and relationships.\n- Used Spring Data JPA and Hibernate for database operations.\n- Applied MVC architecture to organize application components.\n- Used Git for source code management.\n\n### Personal Expense Management Application\n**Technologies:** Java, MySQL, HTML, CSS, JavaScript\n\n- Designed a database to manage income and expense records.\n- Implemented user authentication and transaction management.\n- Developed functions for adding, updating, deleting, and viewing transactions.\n- Created basic reports to summarize financial activities.\n\n## SOFT SKILLS\n\n- Problem-solving\n- Teamwork\n- Time management\n- Self-learning\n- Communication\n\n## LANGUAGES\n\n- Vietnamese: Native\n- English: Intermediate\n\n## CAREER OBJECTIVE\n\nTo become a professional Java Backend Developer by continuously improving programming skills, learning modern backend technologies, and participating in collaborative software development projects.', '2026-12-08 21:39:52.866'),
(15, 19, 'Junior Java Backend Developer', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-08 21:42:53.885'),
(16, 20, 'JUNIOR JAVA BACKEND DEVELOPER', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-08 21:57:48.209'),
(17, 21, 'JUNIOR JAVA BACKEND DEVELOPER', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-08 22:00:00.216'),
(18, 22, 'JUNIOR JAVA BACKEND DEVELOPER', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-08 22:13:00.125'),
(19, 23, 'JUNIOR JAVA BACKEND DEVELOPER', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-09 19:59:30.198'),
(20, 24, 'JUNIOR JAVA BACKEND DEVELOPER', '# JUNIOR JAVA BACKEND DEVELOPER\n\n**Company:** TechSolutions Vietnam  \n**Location:** Da Nang, Vietnam  \n**Job Type:** Full-time  \n**Experience:** 0–2 years\n\n## JOB DESCRIPTION\n\nWe are looking for a motivated Junior Java Backend Developer to join our software development team. The ideal candidate should have a solid foundation in Java programming, experience with Spring Boot, and an understanding of relational databases and RESTful API development.\n\nYou will work with experienced developers to design, develop, test, and maintain backend services for enterprise applications.\n\n## RESPONSIBILITIES\n\n- Develop and maintain backend applications using Java and Spring Boot.\n- Design and implement RESTful APIs.\n- Work with relational databases such as MySQL or PostgreSQL.\n- Write clean, maintainable, and reusable code.\n- Participate in code reviews and technical discussions.\n- Write unit tests and perform application debugging.\n- Collaborate with frontend developers, QA engineers, and other team members.\n- Identify and resolve software defects.\n- Follow software development standards and Agile methodologies.\n\n## REQUIREMENTS\n\n### Technical Requirements\n\n- Bachelor\'s degree in Computer Science, Software Engineering, or a related field.\n- Good knowledge of Java Core and Object-Oriented Programming.\n- Experience with Java 17 or later.\n- Basic experience with Spring Boot and Spring MVC.\n- Understanding of Spring Data JPA and Hibernate.\n- Experience designing and using RESTful APIs.\n- Good knowledge of SQL and relational database design.\n- Experience with MySQL or PostgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis is an advantage.\n\n### Soft Skills\n\n- Strong problem-solving and analytical skills.\n- Good communication and teamwork.\n- Ability to work independently and collaboratively.\n- Willingness to learn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with Agile/Scrum development.\n- Knowledge of PostgreSQL and database optimization.\n\n## BENEFITS\n\n- Competitive salary based on experience.\n- Professional working environment.\n- Technical training and mentoring.\n- Opportunities to work on real-world enterprise projects.\n- Career development and promotion opportunities.\n\n## HOW TO APPLY\n\nInterested candidates should submit an updated CV describing their technical skills, education, and software development projects.', '2026-12-09 20:06:04.072'),
(21, 25, 'Junior Java Backend Developer (Fresher / Junior)', '1. Overview\nWe are looking for a motivated Junior Java Backend Developer to join our engineering team in developing and maintaining enterprise management systems. You will collaborate closely with senior backend engineers to design relational databases, build scalable RESTful APIs, and optimize application performance using Java and Spring Boot.\n\n2. Key Responsibilities\n\nDevelop, maintain, and enhance backend services and RESTful APIs using Java and Spring Boot.\n\nDesign relational database schemas, table relationships, and write optimized SQL queries for MySQL / MariaDB.\n\nImplement data access layers using Spring Data JPA and Hibernate following the MVC architectural pattern.\n\nCollaborate with frontend developers to integrate APIs and handle authentication and authorization flows.\n\nWrite basic unit tests using JUnit and perform API testing with Postman before feature delivery.\n\nManage source code with Git / GitHub and follow team development workflows.\n\n3. Requirements\n\nRequired Technical Skills (Hard Skills):\n\nSolid understanding of Object-Oriented Programming (OOP), data structures, and algorithms.\n\nHands-on experience building web applications or APIs with Java, Spring Boot, Spring MVC, Spring Data JPA, Hibernate, and RESTful API.\n\nProficiency in relational database design and SQL querying with MySQL or MariaDB.\n\nFamiliarity with Git / GitHub for version control, Maven for build automation, and Postman for API testing.\n\nPreferred / Related Skills:\n\nBasic knowledge of HTML, CSS, JavaScript, or Bootstrap to support frontend integration and testing.\n\nExperience writing unit tests with JUnit.\n\nExposure to Docker or Redis is a plus.\n\nSoft Skills & Languages:\n\nStrong problem-solving mindset, self-learning ability, and willingness to explore new technologies.\n\nGood teamwork, communication, and time management skills.\n\nIntermediate English proficiency (able to read and understand technical documentation).\n\n4. Benefits\n\nDirect mentorship from experienced Senior Backend Developers on real-world projects.\n\nCollaborative and dynamic working environment in Da Nang with bi-annual performance and salary reviews.\n\nFull social insurance, annual leave, and company allowances in accordance with labor regulations.', '2026-12-15 17:08:20.219');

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

--
-- Dumping data for table `score_configs`
--

INSERT INTO `score_configs` (`id`, `version`, `hard_skill_weight`, `related_skill_weight`, `soft_skill_weight`, `ats_weight`, `status`, `created_at`, `activated_at`) VALUES
(1, 1, 50.00, 20.00, 15.00, 15.00, 'ACTIVE', '2026-11-16 08:59:32.215', '2026-11-16 08:59:32.215');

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

--
-- Dumping data for table `skills`
--

INSERT INTO `skills` (`id`, `name`, `type`, `status`, `description`, `created_at`, `updated_at`) VALUES
(1, 'Java', 'HARD', 'ACTIVE', 'Java programming language', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(2, 'Spring Boot', 'HARD', 'ACTIVE', 'Java backend framework', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(3, 'Spring Framework', 'HARD', 'ACTIVE', 'Java application framework', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(4, 'SQL', 'HARD', 'ACTIVE', 'Structured Query Language', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(5, 'MySQL', 'HARD', 'ACTIVE', 'Relational database management system', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(6, 'MariaDB', 'HARD', 'ACTIVE', 'Relational database management system', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(7, 'HTML', 'HARD', 'ACTIVE', 'Markup language for web pages', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(8, 'CSS', 'HARD', 'ACTIVE', 'Stylesheet language', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(9, 'JavaScript', 'HARD', 'ACTIVE', 'Programming language for web development', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(10, 'Bootstrap', 'HARD', 'ACTIVE', 'Frontend CSS framework', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(11, 'Python', 'HARD', 'ACTIVE', 'Python programming language', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(12, 'Git', 'HARD', 'ACTIVE', 'Version control system', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(13, 'REST API', 'HARD', 'ACTIVE', 'RESTful web service interface', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(14, 'JPA', 'HARD', 'ACTIVE', 'Java Persistence API', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(15, 'Hibernate', 'HARD', 'ACTIVE', 'Java ORM framework', '2026-11-16 08:59:32.228', '2026-12-15 17:04:13.962'),
(16, 'Docker', 'HARD', 'ACTIVE', 'Containerization platform', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(17, 'React', 'HARD', 'ACTIVE', 'JavaScript frontend library', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(18, 'Node.js', 'HARD', 'ACTIVE', 'JavaScript runtime environment', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(19, 'Machine Learning', 'HARD', 'ACTIVE', 'Machine learning techniques', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(20, 'Data Analysis', 'HARD', 'ACTIVE', 'Data analysis techniques', '2026-11-16 08:59:32.228', '2026-11-16 08:59:32.228'),
(21, 'Communication', 'SOFT', 'ACTIVE', 'Communication skills', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(22, 'Teamwork', 'SOFT', 'ACTIVE', 'Ability to work in a team', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(23, 'Problem Solving', 'SOFT', 'ACTIVE', 'Problem-solving ability', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(24, 'Time Management', 'SOFT', 'ACTIVE', 'Time management skills', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(25, 'Critical Thinking', 'SOFT', 'ACTIVE', 'Critical thinking ability', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(26, 'Adaptability', 'SOFT', 'ACTIVE', 'Ability to adapt to change', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(27, 'Leadership', 'SOFT', 'ACTIVE', 'Leadership skills', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242'),
(28, 'Creativity', 'SOFT', 'ACTIVE', 'Creative thinking', '2026-11-16 08:59:32.242', '2026-11-16 08:59:32.242');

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

--
-- Dumping data for table `skill_synonyms`
--

INSERT INTO `skill_synonyms` (`id`, `skill_id`, `synonym`, `normalized_value`, `created_at`) VALUES
(1, 1, 'Java SE', 'java se', '2026-11-16 08:59:32.255'),
(2, 1, 'Java Enterprise Edition', 'java enterprise edition', '2026-11-16 08:59:32.266'),
(3, 2, 'Spring Boot Framework', 'spring boot framework', '2026-11-16 08:59:32.279'),
(4, 4, 'Structured Query Language', 'structured query language', '2026-11-16 08:59:32.291'),
(5, 9, 'JS', 'js', '2026-11-16 08:59:32.306'),
(6, 7, 'HyperText Markup Language', 'hypertext markup language', '2026-11-16 08:59:32.317'),
(7, 8, 'Cascading Style Sheets', 'cascading style sheets', '2026-11-16 08:59:32.328'),
(8, 12, 'Version Control', 'version control', '2026-11-16 08:59:32.339');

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

--
-- Dumping data for table `suggestion_evidences`
--

INSERT INTO `suggestion_evidences` (`id`, `suggestion_id`, `evidence_text`, `evidence_location`, `evidence_source`, `created_at`) VALUES
(2, 2, 'chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate', NULL, 'CV', '2026-11-27 18:48:12.208'),
(3, 3, 'crum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích', NULL, 'CV', '2026-11-27 18:48:12.220'),
(4, 4, '7+.\n- Spring Boot, Spring Cloud, Hibernate/JPA.\n- Microservices, RESTful API, Clean Architecture.\n- Apache Kafka.\n- PostgreSQL, MySQL, Redis.\n- Docker, Kubernetes (K8s).\n- Jenkins hoặc GitLab CI.\n- AWS: EC2, S3,', NULL, 'JD', '2026-11-27 18:48:12.248'),
(5, 5, 'Thiết kế, phát triển và duy trì các dịch vụ Backend theo kiến trúc Microservices và Event-Driven, đảm bảo High Availability và khả năng mở rộng.\n\nXây dựng và tối ưu RESTful API, các luồng xử lý giao dịch tài chính thời gian', NULL, 'JD', '2026-11-27 18:48:12.263'),
(6, 6, 'Redis.\n- Docker, Kubernetes (K8s).\n- Jenkins hoặc GitLab CI.\n- AWS: EC2, S3, EKS, RDS.\n- Unit Test, Integration Test và phân tích hiệu năng.\n\nNice-to-have:\n- Golang hoặc Python.\n- Terraform.\n- Prometheus, Grafana, EL', NULL, 'JD', '2026-11-27 18:48:12.274'),
(7, 7, 'ernetes (K8s).\n- Jenkins hoặc GitLab CI.\n- AWS: EC2, S3, EKS, RDS.\n- Unit Test, Integration Test và phân tích hiệu năng.\n\nNice-to-have:\n- Golang hoặc Python.\n- Terraform.\n- Prometheus, Grafana, ELK Stack.\n- Elasticsearc', NULL, 'JD', '2026-11-27 18:48:12.284'),
(8, 8, 'TUYỂN DỤNG: SENIOR BACKEND ENGINEER (FINTECH / PAYMENT PLATFORM)\n\nĐịa điểm: Cầu Giấy, Hà Nội (Hybrid).\nHình thức: Toàn thời gian.\nMức lương: $2,500 – $3,500.\n\n1. MÔ TẢ CÔNG VIỆC\n\nThiết kế, phá', NULL, 'JD', '2026-11-27 18:48:12.295'),
(9, 9, 'ch Khoa Hà Nội\nKỹ sư Công nghệ Phần mềm\n2019 – 2023 | Tốt nghiệp Loại Giỏi\n(GPA: 3.4/4.0)\nCHỨNG CHỈ\nAWS Certified Solutions Architect\nCấp bởi Amazon Web Services (2024)\nOracle Certified Professional (OCP\nJava SE 17)\nCấp bởi Oracle (2023)\nNGOẠI NGỮ\nTiếng Anh: TOEIC 850', NULL, 'CV', '2026-11-27 18:48:12.301'),
(10, 10, 'ocker\n        - Git\n        - Unit Testing\n        - Clean Code\n        - Problem Solving\n        - Communication Skills', NULL, 'JD', '2026-11-28 20:10:45.407'),
(11, 11, '- Redis\n        - Docker\n        - Git\n        - Unit Testing\n        - Clean Code\n        - Problem Solving\n        - Communication Skills', NULL, 'JD', '2026-11-28 20:10:45.418'),
(12, 12, 'chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate', NULL, 'CV', '2026-11-28 20:10:49.997'),
(13, 13, 'ySQL and PostgreSQL\n        - Redis\n        - Docker\n        - Git\n        - Unit Testing\n        - Clean Code\n        - Problem Solving\n        - Communication Skills', NULL, 'JD', '2026-11-28 20:10:50.013'),
(14, 14, '- Redis\n        - Docker\n        - Git\n        - Unit Testing\n        - Clean Code\n        - Problem Solving\n        - Communication Skills', NULL, 'JD', '2026-11-28 20:10:50.024'),
(15, 15, 'ocker\n        - Git\n        - Unit Testing\n        - Clean Code\n        - Problem Solving\n        - Communication Skills', NULL, 'JD', '2026-11-28 20:10:50.029'),
(16, 16, 'Title: Backend Developer\n\n        Requirements:\n        - Java 17+\n        - Spring Boot\n        - Spring Framework\n        - Hibernate and JPA\n        - RESTful API\n        - Microservices\n        - MySQL and Postg', NULL, 'JD', '2026-11-28 20:10:50.040'),
(17, 17, 'crum, luôn chú trọng đến tính mở rộng\n(Scalability), độ ổn định và Clean Code.\nKINH NGHIỆM LÀM VIỆC\nSenior Software Engineer 06/2023 – Hiện tại\nCông ty Cổ phần Công nghệ FPT Software\nChịu trách nhiệm thiết kế kiến trúc Backend Microservices cho hệ thống\nVí điện tử xử lý hơn 500.000 giao dịch/ngày.\nTối ưu hóa hiệu năng cơ sở dữ liệu PostgreSQL và tích hợp Redis Cache,\ngiúp giảm thời gian phản hồi', NULL, 'CV', '2026-11-28 20:10:50.046'),
(18, 18, 'chỉ: Quận Cầu Giấy, Hà Nội\nGitHub: github.com/an-nguyen-dev\nLinkedIn: linkedin.com/in/annguyen-dev\nKỸ NĂNG CHUYÊN MÔN\nLập trình chính\nJava JavaScript TypeScript\nSQL\nFrameworks & Libs\nSpring Boot Spring Cloud\nHibernate/JPA ReactJS\nNode.js\nCơ sở dữ liệu\nPostgreSQL MySQL Redis\nMongoDB\nDevOps & Công cụ\nDocker Kubernetes\nGit / GitHub Jenkins CI/CD\nAWS (EC2, S3)\nKiến trúc phần mềm\nMicr', NULL, 'CV', '2026-11-28 20:10:50.056'),
(19, 19, 'o khoảng cách 20% để đạt mức khớp ~80%):\n\n(Chưa có trong CV) Có kinh nghiệm thực tế với Golang hoặc Python để phát triển các dịch vụ phụ trợ (worker/script) hiệu năng cao.\n\n(Chưa có trong CV) Đã từng triển', NULL, 'JD', '2026-12-08 20:09:57.220'),
(20, 20, 'ở vị trí Backend hoặc Full-Stack Developer.\n\nThành thạo ngôn ngữ Java (Java 11/17+) và hệ sinh thái Spring Framework (Spring Boot, Spring Cloud, Hibernate/JPA).\n\nKinh nghiệm thực tế vững chắc với kiến trúc Microservi', NULL, 'JD', '2026-12-08 20:09:57.230'),
(21, 21, 'o khoảng cách 20% để đạt mức khớp ~80%):\n\n(Chưa có trong CV) Có kinh nghiệm thực tế với Golang hoặc Python để phát triển các dịch vụ phụ trợ (worker/script) hiệu năng cao.\n\n(Chưa có trong CV) Đã từng triển', NULL, 'JD', '2026-12-08 20:27:17.988'),
(22, 22, 'ở vị trí Backend hoặc Full-Stack Developer.\n\nThành thạo ngôn ngữ Java (Java 11/17+) và hệ sinh thái Spring Framework (Spring Boot, Spring Cloud, Hibernate/JPA).\n\nKinh nghiệm thực tế vững chắc với kiến trúc Microservi', NULL, 'JD', '2026-12-08 20:27:17.991'),
(23, 23, 'ty with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n-', NULL, 'JD', '2026-12-08 21:12:06.851'),
(24, 24, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 21:12:11.441'),
(25, 25, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 21:12:11.452'),
(26, 26, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee record', NULL, 'CV', '2026-12-08 21:12:11.464'),
(27, 27, 'l-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git', NULL, 'CV', '2026-12-08 21:12:11.476'),
(28, 28, 'pring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Archi', NULL, 'CV', '2026-12-08 21:12:11.484'),
(29, 29, '• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Ba', NULL, 'CV', '2026-12-08 21:12:11.494'),
(30, 30, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organiz', NULL, 'CV', '2026-12-08 21:12:11.503'),
(31, 31, 'ivities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programm', NULL, 'CV', '2026-12-08 21:12:11.511'),
(32, 32, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 21:40:03.563'),
(33, 33, 'te@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Prog', NULL, 'CV', '2026-12-08 21:40:03.571'),
(34, 34, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong', NULL, 'CV', '2026-12-08 21:40:03.579'),
(35, 35, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relat', NULL, 'CV', '2026-12-08 21:40:03.587'),
(36, 36, 'ing, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Ja', NULL, 'CV', '2026-12-08 21:40:03.595'),
(37, 37, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for database operations.\n• Applied MVC architecture to organiz', NULL, 'CV', '2026-12-08 21:40:03.606'),
(38, 38, 'ng\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevan', NULL, 'CV', '2026-12-08 21:40:03.614'),
(39, 39, 'ty with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n-', NULL, 'JD', '2026-12-08 21:42:58.209'),
(40, 40, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 21:43:01.519'),
(41, 41, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee record', NULL, 'CV', '2026-12-08 21:43:01.529'),
(42, 42, 'ty with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n-', NULL, 'JD', '2026-12-08 21:57:53.483'),
(43, 43, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 21:57:57.670'),
(44, 44, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee record', NULL, 'CV', '2026-12-08 21:57:57.673'),
(45, 45, '• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Ba', NULL, 'CV', '2026-12-08 21:57:57.682'),
(46, 46, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 22:00:13.028'),
(47, 47, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and', NULL, 'CV', '2026-12-08 22:00:13.034'),
(48, 48, 'l-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment To', NULL, 'CV', '2026-12-08 22:00:13.045'),
(49, 49, 'pring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Archi', NULL, 'CV', '2026-12-08 22:00:13.053'),
(50, 50, 'ty with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n-', NULL, 'JD', '2026-12-08 22:13:07.247'),
(51, 51, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-08 22:13:14.030'),
(52, 52, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for emp', NULL, 'CV', '2026-12-08 22:13:14.033'),
(53, 53, 'AL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Quer', NULL, 'CV', '2026-12-08 22:13:14.039'),
(54, 54, 'ase Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structure', NULL, 'CV', '2026-12-08 22:13:14.043'),
(55, 55, 'greSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis', NULL, 'JD', '2026-12-08 22:13:14.047'),
(56, 56, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relat', NULL, 'CV', '2026-12-08 22:13:14.055'),
(57, 57, 'arn new technologies.\n- Good time management and attention to detail.\n\n## PREFERRED QUALIFICATIONS\n\n- Experience with microservices architecture.\n- Knowledge of CI/CD pipelines.\n- Familiarity with AWS or other cloud platforms.\n- Experience with', NULL, 'JD', '2026-12-08 22:13:14.061'),
(58, 58, '+84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Familiar with database design, Git version control, and basic software\ntesting. Seeking a Junior Ja', NULL, 'CV', '2026-12-08 22:13:14.065'),
(59, 59, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong', NULL, 'CV', '2026-12-08 22:13:14.071'),
(60, 60, 'solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programm', NULL, 'CV', '2026-12-08 22:13:14.075'),
(61, 61, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-09 19:59:44.452'),
(62, 62, 'te@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Fa', NULL, 'CV', '2026-12-09 19:59:44.459'),
(63, 63, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for emp', NULL, 'CV', '2026-12-09 19:59:44.463'),
(64, 64, '• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structure', NULL, 'CV', '2026-12-09 19:59:44.509'),
(65, 65, 'l-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL\n• JavaScript (Basic)\nBackend Development\n• Spring Boot\n• Spring MVC\n• Spring Data JPA\n• RESTful API\n• Hibernate\nDatabase\n• MySQL\n• MariaDB\n• Database Design\n• SQL Queries\nDevelopment To', NULL, 'CV', '2026-12-09 19:59:44.518'),
(66, 66, 'ing, deleting, and viewing transactions.\n• Created basic reports to summarize financial activities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Ja', NULL, 'CV', '2026-12-09 19:59:44.520'),
(67, 67, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relat', NULL, 'CV', '2026-12-09 19:59:44.523'),
(68, 68, 'te@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring Boot,\nMySQL, and RESTful APIs. Fa', NULL, 'CV', '2026-12-09 19:59:44.524'),
(69, 69, 'va Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and', NULL, 'CV', '2026-12-09 19:59:44.533'),
(70, 70, 'ty with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n-', NULL, 'JD', '2026-12-09 20:06:08.743'),
(71, 71, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-09 20:06:16.637'),
(72, 72, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Dev', NULL, 'CV', '2026-12-09 20:06:16.649'),
(73, 73, 'te@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong foundation in Java programming and Object-\nOriented Programming. Experienced in developing backend applications using Java, Spring', NULL, 'CV', '2026-12-09 20:06:16.659'),
(74, 74, 'tems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relat', NULL, 'CV', '2026-12-09 20:06:16.665'),
(75, 75, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for d', NULL, 'CV', '2026-12-09 20:06:16.673'),
(76, 76, 'stgreSQL.\n- Familiarity with Git and Maven.\n- Understanding of unit testing with JUnit and Mockito.\n- Basic knowledge of Docker and containerization.\n- Understanding of authentication and authorization using Spring Security.\n- Familiarity with Redis', NULL, 'JD', '2026-12-09 20:06:16.682'),
(77, 77, '• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Ba', NULL, 'CV', '2026-12-09 20:06:16.702'),
(78, 78, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for d', NULL, 'CV', '2026-12-09 20:06:16.714'),
(79, 79, 'ivities.\nSOFT SKILLS\n• Problem-solving\n• Teamwork\n• Time management\n• Self-learning\n• Communication\nLANGUAGES\n• Vietnamese: Native\n• English: Intermediate\nCAREER OBJECTIVE\nTo become a professional Java Backend Developer by continuously improving programm', NULL, 'CV', '2026-12-09 20:06:16.724'),
(80, 80, 'o support frontend integration and testing.\n\nExperience writing unit tests with JUnit.\n\nExposure to Docker or Redis is a plus.\n\nSoft Skills & Languages:\n\nStrong problem-solving mindset, self-learning abilit', NULL, 'JD', '2026-12-15 17:08:26.467'),
(81, 81, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Enginee', NULL, 'CV', '2026-12-15 17:08:30.493'),
(82, 82, 'NGUYEN VAN A\nJunior Java Backend Developer\nEmail: candidate@example.com\nPhone: +84 000 000 000\nLocation: Da Nang, Vietnam\nGitHub: https://github.com/example\nPROFESSIONAL SUMMARY\nSoftware Engineering student with a strong', NULL, 'CV', '2026-12-15 17:08:30.498'),
(83, 83, 'base Management Systems\n• Software Engineering\n• Data Structures and Algorithms\n• Computer Networks\nPROJECT EXPERIENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Dev', NULL, 'CV', '2026-12-15 17:08:30.503'),
(84, 84, 'on control, and basic software\ntesting. Seeking a Junior Java Backend Developer position to improve technical skills and\ncontribute to real-world software projects.\nTECHNICAL SKILLS\nProgramming Languages\n• Java\n• SQL', NULL, 'CV', '2026-12-15 17:08:30.507'),
(85, 85, 'rate with frontend developers to integrate APIs and handle authentication and authorization flows.\n\nWrite basic unit tests using JUnit and perform API testing with Postman before feature delivery.\n\nManage source code with Git / GitHub', NULL, 'JD', '2026-12-15 17:08:30.515'),
(86, 86, '• Database Design\n• SQL Queries\nDevelopment Tools\n• IntelliJ IDEA\n• Git\n• GitHub\n• Maven\n• Postman\nTesting\n• JUnit (Basic)\n• Manual API Testing\nOther Skills\n• Object-Oriented Programming\n• MVC Architecture\n• Data Structure', NULL, 'CV', '2026-12-15 17:08:30.521'),
(87, 87, 'IENCE\nEmployee Management System\nTechnologies: Java, Spring Boot, Spring Data JPA, MySQL, Bootstrap\n• Developed RESTful APIs for employee management.\n• Implemented CRUD operations for employee records.\n• Designed relational database tables and relationships.\n• Used Spring Data JPA and Hibernate for d', NULL, 'CV', '2026-12-15 17:08:30.526'),
(88, 88, 'bject-Oriented Programming\n• MVC Architecture\n• Data Structures and Algorithms\n• Basic HTML and CSS\nEDUCATION\nBachelor of Software Engineering\nUniversity of Information Technology\n2023 – 2027\nRelevant Coursewo', NULL, 'CV', '2026-12-15 17:08:30.531');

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

--
-- Dumping data for table `usage_logs`
--

INSERT INTO `usage_logs` (`id`, `user_id`, `analysis_id`, `usage_time`, `activity_type`, `status`) VALUES
(2, 1, 1, '2026-11-16 17:32:36.733', 'CV_ANALYSIS', 'COMPLETED'),
(4, 1, NULL, '2026-11-16 17:33:28.898', 'CV_ANALYSIS', 'FAILED'),
(5, 1, NULL, '2026-11-16 17:33:56.930', 'CV_ANALYSIS', 'PARTIAL'),
(6, 1, NULL, '2026-11-16 17:36:51.911', 'CV_ANALYSIS', 'FAILED');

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
(1, NULL, 'db_test_user', 'db_test_user@example.com', 'test_hash_not_for_login', 'USER', 'ACTIVE', '2026-11-16 16:51:50.351', '2026-11-16 16:51:50.351'),
(2, 'Test User', 'testuser', 'testuser@example.com', '$2a$10$h/Kw3bt9ErsSPjZXgRYvGOa5xp8DgACybCEdOmj734embAX2e8XtG', 'USER', 'ACTIVE', '2026-11-19 20:21:08.849', '2026-11-19 20:21:08.849'),
(3, 'SmartCV Test', 'smartcv.test', 'smartcv.test@example.com', '$2a$10$R/576BDK3XjvN25syj8jHORkDKZe.cKTty6EyGiESlO8S10I2Au7K', 'USER', 'ACTIVE', '2026-11-19 21:48:59.914', '2026-11-19 21:48:59.914'),
(4, 'SmartCV Admin', 'smartcv.admin', 'smartcv.admin@example.com', '$2a$10$wgSHMVDk/YGiN1ndGsPZZ.k.LaGsIPivkWQ1B4pLgjxZdzJ0mPHru', 'ADMIN', 'ACTIVE', '2026-11-19 22:28:37.648', '2026-11-19 22:28:37.648'),
(5, 'SmartCV Frontend Test', 'smartcv.frontend.test', 'smartcv.frontend.test@example.com', '$2a$10$/tghBLNjqiykMhq4t/adi.dORXjN.o4SvK4q8Y46djw9faMjXs8ZG', 'USER', 'ACTIVE', '2026-11-20 15:04:11.047', '2026-11-20 15:04:11.047'),
(6, 'trung truc', 'user', 'user@example.com', '$2a$10$6i5OsiKCu6xlEWw3ClK7K.bpm0kNjackmQpqBVe8Vmo/CgGKr08qa', 'USER', 'ACTIVE', '2026-11-20 15:55:20.430', '2026-11-20 15:55:20.430'),
(7, 'le van vu', 'levan138206', 'levan138206@gmail.com', '$2a$10$ET4KYImluwDZleetv.qjKOCJaqfANJN0yAjmkefm0PPH5KUwofOva', 'USER', 'ACTIVE', '2026-11-20 16:06:48.361', '2026-11-20 16:06:48.361'),
(8, 'le van vu', 'nguyenphuongpn15015', 'nguyenphuongpn15015@gmail.com', '$2a$10$DZTzCMzbE8DAwbpwDeWju.m9Qguvz6InT0bM2.e/lGx2.rCyFb3Bq', 'USER', 'ACTIVE', '2026-11-20 16:09:08.818', '2026-11-20 16:09:08.818'),
(9, 'tuong', 'admin', 'admin@example.com', '$2a$10$8kshhZAlUsZ/2C/GseEvdOTPGVpEw/i3VOxi9ChvLbN7fjvaVsASa', 'USER', 'ACTIVE', '2026-11-20 16:10:27.639', '2026-11-20 16:10:27.639'),
(10, 'hung', 'hung', 'hung@gmail.com', '$2a$10$5xQlnfbZ7rHmKW1MapJw.Ove/0WQBgu2WwI8hi9uox5kHMr61tQCq', 'USER', 'ACTIVE', '2026-11-20 17:15:01.024', '2026-11-20 17:15:01.024'),
(11, 'SmartCV Administrator', 'admin.kxnp495i', 'admin.kxnp495i@example.com', '$2a$12$8Fm2CplXzHWGHi4wGzTQzefc6IM.NnLj4IWntHFeHld29.z8lSis6', 'ADMIN', 'ACTIVE', '2026-12-15 16:43:45.012', '2026-12-15 16:43:45.012');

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
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=4;

--
-- AUTO_INCREMENT for table `analyses`
--
ALTER TABLE `analyses`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=26;

--
-- AUTO_INCREMENT for table `analysis_skills`
--
ALTER TABLE `analysis_skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=167;

--
-- AUTO_INCREMENT for table `analysis_skill_discovery_runs`
--
ALTER TABLE `analysis_skill_discovery_runs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `analysis_suggestions`
--
ALTER TABLE `analysis_suggestions`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=89;

--
-- AUTO_INCREMENT for table `analysis_tasks`
--
ALTER TABLE `analysis_tasks`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=150;

--
-- AUTO_INCREMENT for table `analysis_unrecognized_skills`
--
ALTER TABLE `analysis_unrecognized_skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `api_logs`
--
ALTER TABLE `api_logs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

--
-- AUTO_INCREMENT for table `ats_results`
--
ALTER TABLE `ats_results`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=66;

--
-- AUTO_INCREMENT for table `cvs`
--
ALTER TABLE `cvs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=17;

--
-- AUTO_INCREMENT for table `cv_snapshots`
--
ALTER TABLE `cv_snapshots`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=24;

--
-- AUTO_INCREMENT for table `discovered_skills`
--
ALTER TABLE `discovered_skills`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT;

--
-- AUTO_INCREMENT for table `jd_snapshots`
--
ALTER TABLE `jd_snapshots`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=22;

--
-- AUTO_INCREMENT for table `score_configs`
--
ALTER TABLE `score_configs`
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=2;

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
  MODIFY `id` bigint(20) NOT NULL AUTO_INCREMENT, AUTO_INCREMENT=89;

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
