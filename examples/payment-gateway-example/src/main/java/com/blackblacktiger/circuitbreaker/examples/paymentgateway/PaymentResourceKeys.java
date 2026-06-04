package com.blackblacktiger.circuitbreaker.examples.paymentgateway;

/**
 * Canonical resource ids for payment provider circuits ({@code EXTERNAL_API} only).
 */
public final class PaymentResourceKeys {

    public static final String STRIPE_CHARGE = "stripe.charge";

    private PaymentResourceKeys() {
    }
}
