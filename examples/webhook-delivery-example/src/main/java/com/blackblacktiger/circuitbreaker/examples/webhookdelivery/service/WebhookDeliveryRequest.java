package com.blackblacktiger.circuitbreaker.examples.webhookdelivery.service;

import jakarta.validation.constraints.NotBlank;

public record WebhookDeliveryRequest(@NotBlank String payload) {
}
