package com.blackblacktiger.circuitbreaker.examples.paymentgateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PaymentGatewayExampleSmokeTest {

    private static final String CHARGE_BODY = """
            {"amount":49.99,"currency":"USD"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void acmeStripeCircuitOpensWithoutAffectingGlobex() throws Exception {
        mockMvc.perform(post("/api/simulator/payments/mode").param("mode", "failing"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/payments/acme/charge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CHARGE_BODY))
                .andExpect(status().is5xxServerError());
        mockMvc.perform(post("/api/payments/acme/charge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CHARGE_BODY))
                .andExpect(status().is5xxServerError());
        mockMvc.perform(post("/api/payments/acme/charge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CHARGE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value(startsWith("payment-unavailable:acme:")));

        mockMvc.perform(get("/api/circuit-breakers/acme/EXTERNAL_API/stripe.charge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("OPEN"));

        mockMvc.perform(get("/api/circuit-breakers/globex/EXTERNAL_API/stripe.charge"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.state").value("CLOSED"));

        mockMvc.perform(post("/api/simulator/payments/mode").param("mode", "healthy"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/payments/globex/charge")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CHARGE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result").value(startsWith("stripe-charge-ok:globex:")));
    }
}
