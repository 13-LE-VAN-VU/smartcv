package com.smartcv;

import com.smartcv.analysis.startup.AnalysisStartupRunner;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.core.env.Environment;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("test")
class SmartcvAiApplicationTests {

	@Autowired
	private Environment environment;

	// Prevent recovery/dispatch of persisted Analysis records during context tests.
	@MockitoBean
	private AnalysisStartupRunner analysisStartupRunner;

	@Test
	void contextLoadsUsingIsolatedTestProfile() {
		assertTrue(environment.matchesProfiles("test"));
		assertTrue(environment.getProperty("spring.datasource.url")
				.contains("smartcv_ai_test"));
	}
}
