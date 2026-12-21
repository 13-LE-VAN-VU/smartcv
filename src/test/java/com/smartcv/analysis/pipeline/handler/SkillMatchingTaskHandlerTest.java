package com.smartcv.analysis.pipeline.handler;

import com.smartcv.persistence.entity.analysis.Analysis;
import com.smartcv.persistence.entity.analysis.AnalysisSkill;
import com.smartcv.persistence.entity.analysis.AnalysisTaskType;
import com.smartcv.persistence.entity.analysis.CvSnapshot;
import com.smartcv.persistence.entity.analysis.JdSnapshot;
import com.smartcv.persistence.entity.analysis.SkillMatchStatus;
import com.smartcv.persistence.entity.analysis.SkillRequirement;
import com.smartcv.persistence.entity.cv.CvExtractionStatus;
import com.smartcv.persistence.entity.skill.Skill;
import com.smartcv.persistence.entity.skill.SkillStatus;
import com.smartcv.persistence.entity.skill.SkillSynonym;
import com.smartcv.persistence.entity.skill.SkillType;
import com.smartcv.persistence.repository.analysis.AnalysisRepository;
import com.smartcv.persistence.repository.analysis.AnalysisSkillRepository;
import com.smartcv.persistence.repository.analysis.CvSnapshotRepository;
import com.smartcv.persistence.repository.analysis.JdSnapshotRepository;
import com.smartcv.persistence.repository.skill.SkillRepository;
import com.smartcv.persistence.repository.skill.SkillSynonymRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.StreamSupport;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SkillMatchingTaskHandlerTest {

    @Mock
    private AnalysisRepository analysisRepository;

    @Mock
    private CvSnapshotRepository cvSnapshotRepository;

    @Mock
    private JdSnapshotRepository jdSnapshotRepository;

    @Mock
    private SkillRepository skillRepository;

    @Mock
    private SkillSynonymRepository skillSynonymRepository;

    @Mock
    private AnalysisSkillRepository analysisSkillRepository;

    @Mock
    private Analysis analysis;

    @Mock
    private CvSnapshot cvSnapshot;

    @Mock
    private JdSnapshot jdSnapshot;

    private SkillMatchingTaskHandler handler;

    @BeforeEach
    void setUp() {

        handler = new SkillMatchingTaskHandler(
                analysisRepository,
                cvSnapshotRepository,
                jdSnapshotRepository,
                skillRepository,
                skillSynonymRepository,
                analysisSkillRepository
        );

        // Cấu hình mặc định dùng chung.
        // Một số test không sử dụng tất cả các mock này.

        lenient().when(analysis.getId())
                .thenReturn(1L);

        lenient().when(analysisRepository.findById(1L))
                .thenReturn(Optional.of(analysis));

        lenient().when(cvSnapshotRepository.findByAnalysis_Id(1L))
                .thenReturn(Optional.of(cvSnapshot));

        lenient().when(jdSnapshotRepository.findByAnalysis_Id(1L))
                .thenReturn(Optional.of(jdSnapshot));

        lenient().when(cvSnapshot.getExtractionStatus())
                .thenReturn(CvExtractionStatus.COMPLETED);

        lenient().when(cvSnapshot.getExtractedText())
                .thenReturn("Experienced with Java.");

        lenient().when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Java.");

        lenient().when(skillSynonymRepository.findAll())
                .thenReturn(List.of());
    }

    @Test
    void shouldReturnCorrectTaskType() {

        assertEquals(
                AnalysisTaskType.SKILL_MATCHING,
                handler.getTaskType()
        );
    }

    @Test
    void shouldCreateMatchedSkillWhenSkillExistsInCv() {

        Skill skill = createSkill(10L, "Java");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillMatchStatus.MATCHED,
                result.getMatchStatus()
        );

        assertEquals(
                SkillRequirement.REQUIRED,
                result.getRequirement()
        );

        assertNotNull(result.getEvidenceText());

        assertEquals(
                "CV",
                result.getEvidenceLocation()
        );
    }

    @Test
    void shouldPreferProjectUsageEvidenceOverEarlierSkillListMention() {

        Skill skill = createSkill(10L, "Java");

        when(cvSnapshot.getExtractedText()).thenReturn("""
                TECHNICAL SKILLS
                Java, Spring Boot

                EDUCATION
                Bachelor of Information Technology.
                Coursework includes databases and software engineering.

                PROJECTS
                Employee Management Web Application
                Developed backend services using Java and Spring Boot to implement
                employee CRUD operations and persist data in MySQL.
                """);

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
        org.junit.jupiter.api.Assertions.assertTrue(
                result.getEvidenceText().contains(
                        "Developed backend services using Java"
                ),
                "Evidence should prefer the project description over the skill list."
        );
    }

    @Test
    void shouldPreferProjectSentenceInSingleLineCvExtraction() {
        Skill skill = createSkill(10L, "Java");

        when(cvSnapshot.getExtractedText()).thenReturn(
                "TECHNICAL SKILLS: Java, Spring Boot. "
                        + "PROJECTS: Built an employee management backend using Java "
                        + "and Spring Boot to implement authentication."
        );

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertTrue(result.getEvidenceText().contains("Built an employee management backend"));
        assertFalse(result.getEvidenceText().contains("TECHNICAL SKILLS"));
    }

    @Test
    void shouldPreferFullProjectBulletForLongSpringDataJpaHibernateAndOopEvidence() {
        Skill springDataJpa = createSkill(60L, "Spring Data JPA");
        Skill hibernate = createSkill(61L, "Hibernate");
        Skill oop = createSkill(62L, "Object-Oriented Programming");

        when(jdSnapshot.getJdContent()).thenReturn("""
                Required skills: Spring Data JPA, Hibernate,
                and Object-Oriented Programming.
                """);
        when(cvSnapshot.getExtractedText()).thenReturn("""
                TECHNICAL SKILLS
                Spring Data JPA, Hibernate, Object-Oriented Programming

                PROJECTS
                Developed an employee management backend application with layered architecture, authentication, validation, transaction handling, and persistence operations; implemented repository-based data access using Spring Data JPA and Hibernate.
                Applied object-oriented design and separated controller, service, repository, and model responsibilities.
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(springDataJpa, hibernate, oop));

        handler.execute(1L);

        ArgumentCaptor<Iterable<AnalysisSkill>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(analysisSkillRepository).saveAll(captor.capture());

        Map<String, AnalysisSkill> results = StreamSupport.stream(
                        captor.getValue().spliterator(), false
                )
                .collect(java.util.stream.Collectors.toMap(
                        result -> result.getSkill().getName(),
                        result -> result
                ));

        assertEquals(3, results.size());
        assertTrue(results.get("Spring Data JPA").getEvidenceText()
                .contains("Developed an employee management backend application"));
        assertTrue(results.get("Spring Data JPA").getEvidenceText()
                .contains("implemented repository-based data access"));
        assertTrue(results.get("Hibernate").getEvidenceText()
                .contains("Developed an employee management backend application"));
        assertTrue(results.get("Hibernate").getEvidenceText()
                .contains("implemented repository-based data access"));
        assertTrue(results.get("Object-Oriented Programming").getEvidenceText()
                .contains("Applied object-oriented design and separated controller"));
    }

    @Test
    void shouldPreferProjectTechnologyStackOverTitleSummaryAndTechnicalSkills() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Java.");
        when(cvSnapshot.getExtractedText()).thenReturn("""
                JUNIOR JAVA BACKEND DEVELOPER

                PROFESSIONAL SUMMARY
                Computer Science student with hands-on experience building Java web applications
                using Spring Boot and Spring MVC.

                TECHNICAL SKILLS
                Programming: Java, SQL

                PROJECTS
                Employee Management Web Application
                Java, Spring Boot, Spring MVC, Spring Data JPA, Hibernate, MySQL, Maven
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertTrue(result.getEvidenceText().contains(
                "Java, Spring Boot, Spring MVC"
        ));
        assertTrue(!result.getEvidenceText().contains(
                "JUNIOR JAVA BACKEND DEVELOPER"
        ));
    }

    @Test
    void shouldCreateMissingSkillWhenSkillDoesNotExistInCv() {

        Skill skill = createSkill(10L, "Java");

        when(cvSnapshot.getExtractedText())
                .thenReturn("Experienced with JavaScript.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillMatchStatus.MISSING,
                result.getMatchStatus()
        );

        assertNull(result.getEvidenceText());

        assertNull(result.getEvidenceLocation());
    }

    @Test
    void shouldNotMatchJavaInsideJavaScript() {

        Skill skill = createSkill(10L, "Java");

        when(cvSnapshot.getExtractedText())
                .thenReturn("Experienced with JavaScript development.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillMatchStatus.MISSING,
                result.getMatchStatus()
        );
    }

    @Test
    void shouldNotMatchJavaWhenJdOnlyMentionsJavaSe() {

        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Java SE.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        handler.execute(1L);

        verify(analysisSkillRepository, never())
                .saveAll(any());
    }

    @Test
    void shouldIgnoreVersionControlSynonymOfGit() {

        Skill git = createSkill(30L, "Git");

        SkillSynonym synonym = mock(SkillSynonym.class);

        when(synonym.getSkill()).thenReturn(git);

        when(synonym.getSynonym())
                .thenReturn("Version Control");

        when(skillSynonymRepository.findAll())
                .thenReturn(List.of(synonym));

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Version Control.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(git));

        handler.execute(1L);

        verify(analysisSkillRepository, never())
                .saveAll(any());
    }

    @Test
    void shouldMatchNewJavaBackendSkillsFromDictionary() {
        List<Skill> skills = List.of(
                createSkill(50L, "Spring MVC"),
                createSkill(51L, "JUnit 5"),
                createSkill(52L, "Postman"),
                createSkill(53L, "Object-Oriented Programming"),
                createSkill(54L, "Spring Security")
        );

        when(jdSnapshot.getJdContent()).thenReturn("""
                Required skills: Spring MVC, JUnit 5, Postman,
                Object-Oriented Programming, and Spring Security.
                """);
        when(cvSnapshot.getExtractedText()).thenReturn("""
                Developed a backend application using Spring MVC and Spring Security.
                Wrote unit tests with JUnit 5, tested endpoints with Postman,
                and applied Object-Oriented Programming principles.
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(skills);

        handler.execute(1L);

        ArgumentCaptor<Iterable<AnalysisSkill>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(analysisSkillRepository).saveAll(captor.capture());

        List<AnalysisSkill> results = StreamSupport.stream(
                        captor.getValue().spliterator(), false
                )
                .toList();

        assertEquals(5, results.size());
        assertEquals(
                Set.of(
                        "Spring MVC",
                        "JUnit 5",
                        "Postman",
                        "Object-Oriented Programming",
                        "Spring Security"
                ),
                results.stream()
                        .map(result -> result.getSkill().getName())
                        .collect(java.util.stream.Collectors.toSet())
        );
        assertEquals(
                5,
                results.stream()
                        .filter(result -> result.getMatchStatus() == SkillMatchStatus.MATCHED)
                        .count()
        );
    }

    @Test
    void shouldMatchRestfulApiSynonym() {
        Skill skill = createSkill(55L, "REST API");
        SkillSynonym synonym = mock(SkillSynonym.class);
        when(synonym.getSkill()).thenReturn(skill);
        when(synonym.getSynonym()).thenReturn("RESTful API");

        when(skillSynonymRepository.findAll()).thenReturn(List.of(synonym));
        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: RESTful APIs.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Implemented RESTful API endpoints.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
        assertEquals("REST API", result.getSkill().getName());
    }

    @Test
    void shouldMatchSpringWebMvcSynonym() {
        Skill skill = createSkill(56L, "Spring MVC");
        SkillSynonym synonym = mock(SkillSynonym.class);
        when(synonym.getSkill()).thenReturn(skill);
        when(synonym.getSynonym()).thenReturn("Spring Web MVC");

        when(skillSynonymRepository.findAll()).thenReturn(List.of(synonym));
        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Spring Web MVC.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Built web controllers with Spring Web MVC.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
    }

    @Test
    void shouldMatchJUnitJupiterSynonym() {
        Skill skill = createSkill(57L, "JUnit 5");
        SkillSynonym synonym = mock(SkillSynonym.class);
        when(synonym.getSkill()).thenReturn(skill);
        when(synonym.getSynonym()).thenReturn("JUnit Jupiter");

        when(skillSynonymRepository.findAll()).thenReturn(List.of(synonym));
        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: JUnit Jupiter.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Wrote unit tests using JUnit Jupiter.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
    }

    @Test
    void shouldMatchOopSynonym() {
        Skill skill = createSkill(58L, "Object-Oriented Programming");
        SkillSynonym synonym = mock(SkillSynonym.class);
        when(synonym.getSkill()).thenReturn(skill);
        when(synonym.getSynonym()).thenReturn("OOP");

        when(skillSynonymRepository.findAll()).thenReturn(List.of(synonym));
        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: OOP.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Applied OOP principles when designing the application.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
    }

    @Test
    void shouldMatchPluralApiFormInJdAndCv() {
        Skill skill = createSkill(40L, "REST API");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: REST APIs.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Developed REST APIs for the application.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
        assertEquals(SkillRequirement.REQUIRED, result.getRequirement());
    }

    @Test
    void shouldNotMatchApiWhenEmbeddedInAnotherIdentifier() {
        Skill skill = createSkill(41L, "API");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: APIServer development.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        handler.execute(1L);

        verify(analysisSkillRepository, never()).saveAll(any());
    }

    @Test
    void shouldNormalizeCompatibilityCharactersInSkillAlias() {
        Skill skill = createSkill(42L, "Ｓｐｒｉｎｇ　Ｂｏｏｔ");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Spring Boot.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Developed a service using Spring Boot.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
    }

    @Test
    void shouldMatchSkillUsingValidSynonym() {

        Skill javascript = createSkill(20L, "JavaScript");

        SkillSynonym synonym = mock(SkillSynonym.class);

        when(synonym.getSkill()).thenReturn(javascript);

        when(synonym.getSynonym()).thenReturn("JS");

        when(skillSynonymRepository.findAll())
                .thenReturn(List.of(synonym));

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: JS.");

        when(cvSnapshot.getExtractedText())
                .thenReturn("Developed applications using JS.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(javascript));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillMatchStatus.MATCHED,
                result.getMatchStatus()
        );
    }

    @Test
    void shouldClassifyPreferredSkill() {

        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Nice to have Java.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillRequirement.PREFERRED,
                result.getRequirement()
        );
    }

    @Test
    void shouldNotTreatExplicitlyNotRequiredSkillAsRequired() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is not required for this role.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.UNKNOWN, result.getRequirement());
    }

    @Test
    void shouldScopeNegatedRequirementToTheCorrectSkillClause() {
        Skill java = createSkill(10L, "Java");
        Skill springBoot = createSkill(11L, "Spring Boot");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is not required, but Spring Boot is required.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Built applications using Java and Spring Boot.");
        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(java, springBoot));

        handler.execute(1L);

        ArgumentCaptor<Iterable<AnalysisSkill>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(analysisSkillRepository).saveAll(captor.capture());

        Map<String, AnalysisSkill> results = StreamSupport.stream(
                        captor.getValue().spliterator(), false
                )
                .collect(java.util.stream.Collectors.toMap(
                        result -> result.getSkill().getName(),
                        result -> result
                ));

        assertEquals(SkillRequirement.UNKNOWN, results.get("Java").getRequirement());
        assertEquals(SkillRequirement.REQUIRED, results.get("Spring Boot").getRequirement());
    }

    @Test
    void shouldNotApplyNegationToAnotherPreferredSkillInSameSentence() {
        Skill java = createSkill(10L, "Java");
        Skill springBoot = createSkill(11L, "Spring Boot");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is not required, but Spring Boot preferred.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Built applications using Java and Spring Boot.");
        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(java, springBoot));

        handler.execute(1L);

        ArgumentCaptor<Iterable<AnalysisSkill>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(analysisSkillRepository).saveAll(captor.capture());

        Map<String, AnalysisSkill> results = StreamSupport.stream(
                        captor.getValue().spliterator(), false
                )
                .collect(java.util.stream.Collectors.toMap(
                        result -> result.getSkill().getName(),
                        result -> result
                ));

        assertEquals(SkillRequirement.UNKNOWN, results.get("Java").getRequirement());
        assertEquals(SkillRequirement.PREFERRED, results.get("Spring Boot").getRequirement());
    }

    @Test
    void shouldNotInheritRequiredHeadingWhenSkillIsExplicitlyNotRequired() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent()).thenReturn("""
                ## Requirements
                - Java is not required for this role.
                """);

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.UNKNOWN, result.getRequirement());
    }

    @Test
    void shouldClassifyNotRequiredButNiceToHaveAsPreferred() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is not required but nice to have.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.PREFERRED, result.getRequirement());
    }

    @Test
    void shouldTreatNotNecessarilyRequiredAsUnknown() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is not necessarily required.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.UNKNOWN, result.getRequirement());
    }

    @Test
    void shouldClassifyVietnameseNotRequiredButAdvantageAsPreferred() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java không bắt buộc nhưng là lợi thế.");
        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.PREFERRED, result.getRequirement());
    }

    @Test
    void shouldScopeVietnameseNegationToTheCorrectSkill() {
        Skill java = createSkill(10L, "Java");
        Skill springBoot = createSkill(11L, "Spring Boot");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java không bắt buộc, nhưng Spring Boot bắt buộc.");
        when(cvSnapshot.getExtractedText())
                .thenReturn("Built applications using Java and Spring Boot.");
        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(java, springBoot));

        handler.execute(1L);

        ArgumentCaptor<Iterable<AnalysisSkill>> captor =
                ArgumentCaptor.forClass(Iterable.class);
        verify(analysisSkillRepository).saveAll(captor.capture());

        Map<String, AnalysisSkill> results = StreamSupport.stream(
                        captor.getValue().spliterator(), false
                )
                .collect(java.util.stream.Collectors.toMap(
                        result -> result.getSkill().getName(),
                        result -> result
                ));

        assertEquals(SkillRequirement.UNKNOWN, results.get("Java").getRequirement());
        assertEquals(SkillRequirement.REQUIRED, results.get("Spring Boot").getRequirement());
    }

    @Test
    void shouldNotTreatNotOnlyRequiredAsNegation() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is not only required but essential.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.REQUIRED, result.getRequirement());
    }

    @Test
    void shouldStillClassifyPositiveRequiredStatementAsRequired() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Java is required for this role.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.REQUIRED, result.getRequirement());
    }

    @Test
    void shouldMatchHyphenatedSkillAndInheritRequiredHeadingAcrossBlankLine() {

        Skill skill = createSkill(10L, "Spring Boot");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required Skills:\n\n- Spring-Boot");

        when(cvSnapshot.getExtractedText())
                .thenReturn("Built an API using Spring-Boot.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillMatchStatus.MATCHED, result.getMatchStatus());
        assertEquals(SkillRequirement.REQUIRED, result.getRequirement());
    }


    @Test
    void shouldInheritRequiredHeadingFromNumberedSection() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent()).thenReturn("""
                1. Required Skills
                2. Java
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.REQUIRED, result.getRequirement());
    }

    @Test
    void shouldInheritRequirementsHeadingAcrossMultipleBullets() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent()).thenReturn("""
                ## Requirements
                - Knowledge of SQL.
                - Familiarity with Java 17 or later.
                - Experience with Spring Boot.
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.REQUIRED, result.getRequirement());
    }

    @Test
    void shouldInheritPreferredQualificationsHeadingAcrossMultipleBullets() {
        Skill skill = createSkill(10L, "AWS");

        when(jdSnapshot.getJdContent()).thenReturn("""
                ## Preferred Qualifications
                - Knowledge of Microservices.
                - Familiarity with CI/CD and AWS.
                - Understanding of Agile/Scrum.
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.PREFERRED, result.getRequirement());
    }

    @Test
    void shouldClassifyIsAnAdvantageAsPreferred() {
        Skill skill = createSkill(10L, "Docker");

        when(jdSnapshot.getJdContent())
                .thenReturn("Familiarity with Docker and Spring Security is an advantage.");
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.PREFERRED, result.getRequirement());
    }

    @Test
    void shouldNotInferRequirementFromGenericQualificationsHeading() {
        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent()).thenReturn("""
                ## Qualifications
                - Experience with Java.
                """);
        when(skillRepository.findAllByStatusOrderByNameAsc(SkillStatus.ACTIVE))
                .thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(SkillRequirement.UNKNOWN, result.getRequirement());
    }

    @Test
    void shouldNotMatchJavaWhenJdUsesHyphenatedJavaEdition() {

        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Required skills: Java-SE.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        handler.execute(1L);

        verify(analysisSkillRepository, never())
                .saveAll(any());
    }

    @Test
    void shouldPrioritizeRequiredOverPreferred() {

        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Nice to have Java. Required: Java.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillRequirement.REQUIRED,
                result.getRequirement()
        );
    }

    @Test
    void shouldUseUnknownWhenRequirementIsNotSpecified() {

        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Experience with Java is expected.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        AnalysisSkill result = executeAndGetSingleResult();

        assertEquals(
                SkillRequirement.UNKNOWN,
                result.getRequirement()
        );
    }

    @Test
    void shouldNotCreateAnalysisSkillWhenNoSkillAppearsInJd() {

        Skill skill = createSkill(10L, "Java");

        when(jdSnapshot.getJdContent())
                .thenReturn("Experience with Python is expected.");

        when(skillRepository.findAllByStatusOrderByNameAsc(
                SkillStatus.ACTIVE
        )).thenReturn(List.of(skill));

        handler.execute(1L);

        verify(analysisSkillRepository, never())
                .saveAll(any());
    }

    @Test
    void shouldThrowExceptionWhenCvExtractionFailed() {

        when(cvSnapshot.getExtractionStatus())
                .thenReturn(CvExtractionStatus.FAILED);

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(1L)
        );

        verify(skillRepository, never())
                .findAllByStatusOrderByNameAsc(any());

        verify(analysisSkillRepository, never())
                .saveAll(any());
    }

    @Test
    void shouldThrowExceptionWhenAnalysisDoesNotExist() {

        when(analysisRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThrows(
                IllegalStateException.class,
                () -> handler.execute(1L)
        );

        verify(cvSnapshotRepository, never())
                .findByAnalysis_Id(any());

        verify(jdSnapshotRepository, never())
                .findByAnalysis_Id(any());
    }

    @Test
    void shouldRejectInvalidAnalysisId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> handler.execute(0L)
        );

        verifyNoInteractions(
                analysisRepository,
                cvSnapshotRepository,
                jdSnapshotRepository,
                skillRepository,
                skillSynonymRepository,
                analysisSkillRepository
        );
    }

    /**
     * Tạo Skill mock.
     *
     * Phải cấu hình getType() vì constructor AnalysisSkill
     * yêu cầu SkillType không được null.
     */
    private Skill createSkill(Long id, String name) {

        Skill skill = mock(Skill.class);

        lenient().when(skill.getId())
                .thenReturn(id);

        lenient().when(skill.getName())
                .thenReturn(name);

        lenient().when(skill.getType())
                .thenReturn(SkillType.HARD);

        lenient().when(
                analysisSkillRepository.findByAnalysis_IdAndSkill_Id(
                        1L,
                        id
                )
        ).thenReturn(Optional.empty());

        return skill;
    }

    /**
     * Chạy Handler và lấy AnalysisSkill được lưu.
     */
    private AnalysisSkill executeAndGetSingleResult() {

        handler.execute(1L);

        ArgumentCaptor<Iterable<AnalysisSkill>> captor =
                ArgumentCaptor.forClass(Iterable.class);

        verify(analysisSkillRepository)
                .saveAll(captor.capture());

        return StreamSupport.stream(
                        captor.getValue().spliterator(),
                        false
                )
                .findFirst()
                .orElseThrow();
    }
}
