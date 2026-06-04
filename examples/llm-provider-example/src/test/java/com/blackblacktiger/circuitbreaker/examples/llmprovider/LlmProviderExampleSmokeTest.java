package com.blackblacktiger.circuitbreaker.examples.llmprovider;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class LlmProviderExampleSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void contextLoadsAndHealthyGenerateWorks() throws Exception {
        mockMvc.perform(post("/api/simulator/llm/mode").param("mode", "healthy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode", is("HEALTHY")));

        mockMvc.perform(post("/api/llm/acme/generate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"smoke test\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result", containsString("llm-ok:acme")))
                .andExpect(jsonPath("$.resourceKey", is("acme:EXTERNAL_API:openai.generate")));
    }

    @Test
    void dryRunCalibrateEndpointReturnsResult() throws Exception {
        mockMvc.perform(post("/api/simulator/llm/mode").param("mode", "healthy"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/llm/globex/generate/calibrate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"prompt\":\"calibrate smoke\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mode", is("DRY_RUN")))
                .andExpect(jsonPath("$.result", containsString("llm-ok:globex")));
    }

    @Test
    void circuitBreakerStateEndpointIsReachable() throws Exception {
        mockMvc.perform(get("/api/circuit-breakers/acme/EXTERNAL_API/openai.generate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state", is("CLOSED")))
                .andExpect(jsonPath("$.resourceKey", is("acme:EXTERNAL_API:openai.generate")));
    }
}
