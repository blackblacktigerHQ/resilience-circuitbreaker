package com.blackblacktiger.circuitbreaker.resource;

/**
 * Categories of protected resources. Circuit breaker identity is scoped per resource key,
 * not per Java method.
 */
public enum ResourceType {
    EXTERNAL_API,
    SDK_INVOCATION,
    CUSTOM
}
