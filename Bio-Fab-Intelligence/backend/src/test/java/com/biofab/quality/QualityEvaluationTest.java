package com.biofab.quality;

import com.biofab.domain.entity.QualityMeasurement;
import com.biofab.domain.enums.QualityStatus;
import com.biofab.repository.QualityMeasurementRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class QualityEvaluationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private QualityMeasurementRepository qualityRepository;

    @Autowired
    private ObjectMapper objectMapper;

    private String analystToken() throws Exception {
        String username = "analyst" + System.nanoTime();
        String body = "{\"username\":\"" + username + "\",\"email\":\"" + username + "@ex.com\","
                + "\"password\":\"Password@123\",\"role\":\"analyst\"}";
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        String login = "{\"username\":\"" + username + "\",\"password\":\"Password@123\"}";
        String resp = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(login)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).get("data").get("accessToken").asText();
    }

    @Test
    void outOfLimitsMeasurementIsMarkedFail() throws Exception {
        String token = analystToken();
        mockMvc.perform(post("/api/v1/quality").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"parameter":"Purity","measuredValue":80.0,"lowerLimit":90.0,"upperLimit":100.0,"unit":"%"}
                                """))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.data.status").value("FAIL"));

        QualityMeasurement last = qualityRepository.findAll().stream()
                .filter(q -> "Purity".equals(q.getParameter()))
                .reduce((a, b) -> b).orElseThrow();
        assertThat(last.getStatus()).isEqualTo(QualityStatus.FAIL);
    }
}
