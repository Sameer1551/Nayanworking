package com.nayaneyecare;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Base class for integration tests.
 * Provides common configuration: Spring context, MockMvc, and test profile.
 *
 * Usage:
 * <pre>
 * class MyIntegrationTest extends BaseIntegrationTest {
 *     @Autowired MockMvc mockMvc;
 *     // ... tests
 * }
 * </pre>
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {
    // Common test utilities can be added here
}
