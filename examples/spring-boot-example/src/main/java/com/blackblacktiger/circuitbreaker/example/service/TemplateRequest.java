package com.blackblacktiger.circuitbreaker.example.service;

import jakarta.validation.constraints.NotBlank;

public record TemplateRequest(
        @NotBlank String tenantId,
        @NotBlank String templateId) {
}
