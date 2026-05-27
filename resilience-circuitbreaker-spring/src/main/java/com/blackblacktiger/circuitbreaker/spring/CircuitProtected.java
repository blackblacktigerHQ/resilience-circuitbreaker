package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a method as an interception point for a resource-level circuit breaker.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface CircuitProtected {

    ResourceType resourceType();

    String resourceId();

    String tenantId() default "";

    CircuitBreakerMode mode() default CircuitBreakerMode.LIVE;

    String fallbackMethod() default "";
}
