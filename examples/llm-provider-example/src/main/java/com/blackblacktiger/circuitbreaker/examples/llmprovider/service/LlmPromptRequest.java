package com.blackblacktiger.circuitbreaker.examples.llmprovider.service;

import jakarta.validation.constraints.NotBlank;

public record LlmPromptRequest(@NotBlank String prompt) {
}
