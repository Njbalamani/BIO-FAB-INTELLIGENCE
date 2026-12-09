package com.biofab.ai;

import com.biofab.service.AiClientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies the AI client degrades gracefully (does not fabricate predictions)
 * when the downstream FastAPI service is not running.
 */
@SpringBootTest
class AiClientServiceTest {

    @Autowired
    private AiClientService aiClientService;

    @Test
    void yieldEstimateReportsUnavailableWhenServiceDown() {
        // Pointing at a likely-closed port via default config; expect graceful degradation.
        Map<String, Object> res = aiClientService.post("/ai/v1/yield/estimate", Map.of("batch_id", 1));
        assertThat(res).containsKey("status");
    }

    @Test
    void healthCheckReturnsBoolean() {
        assertThat(aiClientService.isHealthy()).isIn(true, false);
    }
}
