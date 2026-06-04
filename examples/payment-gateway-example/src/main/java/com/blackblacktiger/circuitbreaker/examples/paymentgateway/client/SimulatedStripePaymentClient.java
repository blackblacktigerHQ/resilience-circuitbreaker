package com.blackblacktiger.circuitbreaker.examples.paymentgateway.client;

import com.blackblacktiger.circuitbreaker.examples.paymentgateway.simulator.PaymentSimulatorService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class SimulatedStripePaymentClient {

    private final PaymentSimulatorService paymentSimulator;

    public SimulatedStripePaymentClient(PaymentSimulatorService paymentSimulator) {
        this.paymentSimulator = paymentSimulator;
    }

    public String charge(String tenantId, BigDecimal amount, String currency) {
        paymentSimulator.simulateStripeCharge();
        return "stripe-charge-ok:" + tenantId + ":" + amount + ":" + currency + ":" + UUID.randomUUID();
    }
}
