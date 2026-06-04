package com.blackblacktiger.circuitbreaker.examples.paymentgateway.simulator;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Global payment-provider behavior (Stripe outage, latency, healthy). Tenant circuits remain isolated.
 */
@Service
public class PaymentSimulatorService {

    private static final long SLOW_CALL_LATENCY_MILLIS = 2_500L;

    private final AtomicReference<PaymentSimulatorMode> mode =
            new AtomicReference<>(PaymentSimulatorMode.HEALTHY);

    public PaymentSimulatorMode mode() {
        return mode.get();
    }

    public void setMode(PaymentSimulatorMode mode) {
        this.mode.set(mode);
    }

    public void simulateStripeCharge() {
        switch (mode.get()) {
            case HEALTHY -> {
            }
            case SLOW -> sleep(SLOW_CALL_LATENCY_MILLIS);
            case FAILING -> throw new RuntimeException("Simulated Stripe charge failure");
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while simulating slow Stripe charge", ex);
        }
    }
}
