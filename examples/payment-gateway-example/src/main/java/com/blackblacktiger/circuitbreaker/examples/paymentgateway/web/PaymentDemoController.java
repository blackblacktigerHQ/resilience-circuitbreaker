package com.blackblacktiger.circuitbreaker.examples.paymentgateway.web;

import com.blackblacktiger.circuitbreaker.examples.paymentgateway.PaymentResourceKeys;
import com.blackblacktiger.circuitbreaker.examples.paymentgateway.service.PaymentChargeRequest;
import com.blackblacktiger.circuitbreaker.examples.paymentgateway.service.PaymentGatewayService;
import com.blackblacktiger.circuitbreaker.examples.paymentgateway.simulator.PaymentSimulatorMode;
import com.blackblacktiger.circuitbreaker.examples.paymentgateway.simulator.PaymentSimulatorService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class PaymentDemoController {

    private final PaymentSimulatorService paymentSimulator;
    private final PaymentGatewayService paymentGatewayService;

    public PaymentDemoController(
            PaymentSimulatorService paymentSimulator,
            PaymentGatewayService paymentGatewayService) {
        this.paymentSimulator = paymentSimulator;
        this.paymentGatewayService = paymentGatewayService;
    }

    @PostMapping("/simulator/payments/mode")
    public Map<String, Object> setPaymentProviderMode(@RequestParam(name = "mode") PaymentSimulatorMode mode) {
        paymentSimulator.setMode(mode);
        return Map.of("mode", paymentSimulator.mode().name());
    }

    @PostMapping("/payments/{tenantId}/charge")
    public Map<String, String> charge(
            @PathVariable String tenantId,
            @Valid @RequestBody PaymentChargeRequest request) {
        return Map.of(
                "result", paymentGatewayService.charge(tenantId, request),
                "resourceKey", tenantId + ":EXTERNAL_API:" + PaymentResourceKeys.STRIPE_CHARGE);
    }
}
