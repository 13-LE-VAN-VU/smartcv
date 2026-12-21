-- SmartCV AI: verified directed relationships between HARD skills.
-- Apply this migration to both development and test databases before starting the updated application.

CREATE TABLE skill_relationships (
    id BIGINT NOT NULL AUTO_INCREMENT,
    required_skill_id BIGINT NOT NULL,
    candidate_skill_id BIGINT NOT NULL,
    relationship_type VARCHAR(50) NOT NULL,
    rationale TEXT NOT NULL,
    priority SMALLINT NOT NULL,
    status ENUM('ACTIVE','INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3)
        ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    CONSTRAINT uk_skill_relationship_pair
        UNIQUE (required_skill_id, candidate_skill_id),
    CONSTRAINT fk_skill_relationship_required
        FOREIGN KEY (required_skill_id) REFERENCES skills(id),
    CONSTRAINT fk_skill_relationship_candidate
        FOREIGN KEY (candidate_skill_id) REFERENCES skills(id),
    INDEX idx_skill_relationship_required (required_skill_id),
    INDEX idx_skill_relationship_candidate (candidate_skill_id),
    INDEX idx_skill_relationship_status_priority (status, priority)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

ALTER TABLE admin_logs
    MODIFY COLUMN target_type ENUM(
        'USER',
        'SKILL',
        'SKILL_SYNONYM',
        'SCORE_CONFIG',
        'DISCOVERED_SKILL',
        'SKILL_RELATIONSHIP'
    ) NOT NULL;
