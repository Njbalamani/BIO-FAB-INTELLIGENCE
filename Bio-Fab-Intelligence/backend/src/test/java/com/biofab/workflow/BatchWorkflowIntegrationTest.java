package com.biofab.workflow;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class BatchWorkflowIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private static int counter = 0;

    private long idFrom(String response) throws Exception {
        return objectMapper.readTree(response).get("data").get("id").asLong();
    }

    private String managerToken() throws Exception {
        String username = "mgr" + System.nanoTime() + (counter++);
        String body = "{\"username\":\"" + username + "\",\"email\":\"" + username + "@ex.com\","
                + "\"password\":\"Password@123\",\"role\":\"manager\"}";
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
        String login = "{\"username\":\"" + username + "\",\"password\":\"Password@123\"}";
        String resp = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON).content(login)).andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resp).get("data").get("accessToken").asText();
    }

    @Test
    void fullBatchLifecycle() throws Exception {
        String token = managerToken();
        String fac = mockMvc.perform(post("/api/v1/facilities").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"code":"FAC-T1","name":"Test Facility","country":"Testland","status":"ACTIVE"}
                                """))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long facId = idFrom(fac);

        String line = mockMvc.perform(post("/api/v1/production-lines").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PL-T1\",\"name\":\"Test Line\",\"facilityId\":" + facId + "}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long lineId = idFrom(line);

        String bio = mockMvc.perform(post("/api/v1/bioreactors").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"BR-T1\",\"name\":\"Test Bioreactor\",\"productionLineId\":" + lineId
                                + ",\"capacityLiters\":1000.0}"))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        long bioId = idFrom(bio);

        String batch = mockMvc.perform(post("/api/v1/batches").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"batchCode\":\"BATCH-T1\",\"productName\":\"Test Product\",\"plannedQuantity\":100.0,\"unit\":\"kg\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.status").value("PLANNED"))
                .andReturn().getResponse().getContentAsString();
        long batchId = idFrom(batch);

        mockMvc.perform(patch("/api/v1/batches/" + batchId + "/status").param("status", "IN_PROGRESS")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.data.startedAt").isNotEmpty());

        mockMvc.perform(patch("/api/v1/batches/" + batchId + "/status").param("status", "COMPLETED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"))
                .andExpect(jsonPath("$.data.completedAt").isNotEmpty());
    }

    @Test
    void telemetryIngestionStoresReadings() throws Exception {
        String token = managerToken();
        String fac = mockMvc.perform(post("/api/v1/facilities").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"FAC-T2\",\"name\":\"Telemetry Facility\"}"))
                .andReturn().getResponse().getContentAsString();
        long facId = idFrom(fac);
        String line = mockMvc.perform(post("/api/v1/production-lines").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"PL-T2\",\"name\":\"Line\",\"facilityId\":" + facId + "}"))
                .andReturn().getResponse().getContentAsString();
        long lineId = idFrom(line);
        String bio = mockMvc.perform(post("/api/v1/bioreactors").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"BR-T2\",\"name\":\"Bio\",\"productionLineId\":" + lineId + ",\"capacityLiters\":500.0}"))
                .andReturn().getResponse().getContentAsString();
        long bioId = idFrom(bio);

        mockMvc.perform(post("/api/v1/process-parameters/readings").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bioreactorId\":" + bioId + ",\"parameterType\":\"TEMPERATURE\",\"value\":37.1,\"unit\":\"C\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.value").value(37.1));

        mockMvc.perform(post("/api/v1/process-parameters/readings/batch").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bioreactorId\":" + bioId + ",\"points\":["
                                + "{\"parameterType\":\"PH\",\"value\":7.0},"
                                + "{\"parameterType\":\"DISSOLVED_OXYGEN\",\"value\":40.0}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.ingested").value(2));

        mockMvc.perform(get("/api/v1/process-parameters/readings/" + bioId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3));
    }
}
