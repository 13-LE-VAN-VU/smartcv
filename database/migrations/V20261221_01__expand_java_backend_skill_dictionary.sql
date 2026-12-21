-- SmartCV AI: expand the core Java/backend skill dictionary.
-- Safe to re-run: each canonical skill and synonym is inserted only when absent.
-- Apply to development and test databases before validating the updated dictionary.

INSERT INTO skills (name, type, status, description, created_at, updated_at)
SELECT 'Spring MVC', 'HARD', 'ACTIVE',
       'Spring Framework module for building web applications and MVC controllers',
       CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
WHERE NOT EXISTS (
    SELECT 1 FROM skills WHERE LOWER(TRIM(name)) = LOWER('Spring MVC')
);

INSERT INTO skills (name, type, status, description, created_at, updated_at)
SELECT 'JUnit 5', 'HARD', 'ACTIVE',
       'Java testing framework, including the JUnit Jupiter programming model',
       CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
WHERE NOT EXISTS (
    SELECT 1 FROM skills WHERE LOWER(TRIM(name)) = LOWER('JUnit 5')
);

INSERT INTO skills (name, type, status, description, created_at, updated_at)
SELECT 'Postman', 'HARD', 'ACTIVE',
       'API development and testing platform',
       CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
WHERE NOT EXISTS (
    SELECT 1 FROM skills WHERE LOWER(TRIM(name)) = LOWER('Postman')
);

INSERT INTO skills (name, type, status, description, created_at, updated_at)
SELECT 'Object-Oriented Programming', 'HARD', 'ACTIVE',
       'Programming paradigm based on objects, classes, encapsulation, inheritance and polymorphism',
       CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
WHERE NOT EXISTS (
    SELECT 1 FROM skills
    WHERE LOWER(TRIM(name)) = LOWER('Object-Oriented Programming')
);

INSERT INTO skills (name, type, status, description, created_at, updated_at)
SELECT 'Spring Security', 'HARD', 'ACTIVE',
       'Spring framework for authentication, authorization and application security',
       CURRENT_TIMESTAMP(3), CURRENT_TIMESTAMP(3)
WHERE NOT EXISTS (
    SELECT 1 FROM skills WHERE LOWER(TRIM(name)) = LOWER('Spring Security')
);

-- RESTful API is an accepted naming variant of the existing REST API skill.
INSERT INTO skill_synonyms (skill_id, synonym, normalized_value, created_at)
SELECT s.id, 'RESTful API', 'restful api', CURRENT_TIMESTAMP(3)
FROM skills s
WHERE LOWER(TRIM(s.name)) = LOWER('REST API')
  AND NOT EXISTS (
      SELECT 1 FROM skill_synonyms ss
      WHERE ss.normalized_value = 'restful api'
  );

-- Spring Web MVC is a naming variant of Spring MVC.
INSERT INTO skill_synonyms (skill_id, synonym, normalized_value, created_at)
SELECT s.id, 'Spring Web MVC', 'spring web mvc', CURRENT_TIMESTAMP(3)
FROM skills s
WHERE LOWER(TRIM(s.name)) = LOWER('Spring MVC')
  AND NOT EXISTS (
      SELECT 1 FROM skill_synonyms ss
      WHERE ss.normalized_value = 'spring web mvc'
  );

-- JUnit Jupiter is the programming model used by JUnit 5.
INSERT INTO skill_synonyms (skill_id, synonym, normalized_value, created_at)
SELECT s.id, 'JUnit Jupiter', 'junit jupiter', CURRENT_TIMESTAMP(3)
FROM skills s
WHERE LOWER(TRIM(s.name)) = LOWER('JUnit 5')
  AND NOT EXISTS (
      SELECT 1 FROM skill_synonyms ss
      WHERE ss.normalized_value = 'junit jupiter'
  );

-- OOP is the common acronym for Object-Oriented Programming.
INSERT INTO skill_synonyms (skill_id, synonym, normalized_value, created_at)
SELECT s.id, 'OOP', 'oop', CURRENT_TIMESTAMP(3)
FROM skills s
WHERE LOWER(TRIM(s.name)) = LOWER('Object-Oriented Programming')
  AND NOT EXISTS (
      SELECT 1 FROM skill_synonyms ss
      WHERE ss.normalized_value = 'oop'
  );
