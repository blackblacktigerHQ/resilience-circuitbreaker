package com.blackblacktiger.circuitbreaker.examples.paymentgateway.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record PaymentChargeRequest(
        @NotNull @Positive BigDecimal amount,
        @NotBlank String currency) {
}
