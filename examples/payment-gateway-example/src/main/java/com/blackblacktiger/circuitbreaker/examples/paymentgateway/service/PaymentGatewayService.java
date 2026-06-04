package com.blackblacktiger.circuitbreaker.examples.paymentgateway.service;

import com.blackblacktiger.circuitbreaker.examples.paymentgateway.PaymentResourceKeys;
import com.blackblacktiger.circuitbreaker.examples.paymentgateway.client.SimulatedStripePaymentClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class PaymentGatewayService {

    private final SimulatedStripePaymentClient stripeClient;

    public PaymentGatewayService(SimulatedStripePaymentClient stripeClient) {
        this.stripeClient = stripeClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = PaymentResourceKeys.STRIPE_CHARGE,
            tenantId = "#tenantId",
            fallbackMethod = "paymentUnavailable")
    public String charge(String tenantId, PaymentChargeRequest request) {
        return stripeClient.charge(tenantId, request.amount(), request.currency());
    }

    public String paymentUnavailable(String tenantId, PaymentChargeRequest request, Throwable cause) {
        return "payment-unavailable:" + tenantId + ":" + request.currency();
    }
}
