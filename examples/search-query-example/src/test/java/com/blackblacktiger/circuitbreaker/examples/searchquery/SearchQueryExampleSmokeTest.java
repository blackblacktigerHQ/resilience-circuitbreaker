package com.blackblacktiger.circuitbreaker.examples.searchquery;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SearchQueryExampleSmokeTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void expensiveCircuitOpensWithoutAffectingBasicOrOtherTenants() throws Exception {
        mockMvc.perform(post("/api/simulator/search/mode").param("mode", "failing"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/search/acme/reports").param("queryType", "expensive"))
                .andExpect(status().is5xxServerError());
        mockMvc.perform(get("/api/search/acme/reports").param("queryType", "expensive"))
                .andExpect(status().is5xxServerError());
        mockMvc.perform(get("/api/search/acme/reports").param("queryType", "expensive"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value(startsWith("search-degraded:acme:expensive")));

        mockMvc.perform(get("/api/circuit-breakers/acme/EXTERNAL_API/search.reports.expensive"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OPEN"));

        mockMvc.perform(get("/api/search/acme/reports").param("queryType", "basic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value(startsWith("search-ok:acme:basic:")));

        mockMvc.perform(get("/api/circuit-breakers/acme/EXTERNAL_API/search.reports.basic"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CLOSED"));

        mockMvc.perform(get("/api/circuit-breakers/globex/EXTERNAL_API/search.reports.expensive"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CLOSED"));

        mockMvc.perform(post("/api/simulator/search/mode").param("mode", "healthy"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/search/globex/reports").param("queryType", "expensive"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value(startsWith("search-ok:globex:expensive:")));
    }
}
