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
 *
 * <p>The protected resource is {@code {tenantId}:{resourceType}:{resourceId}}, not the Java method.
 * Methods that resolve to the same key share one circuit.
 *
 * <p>{@code resourceId} and {@code tenantId} may be literal strings or Spring Expression Language
 * (SpEL) expressions evaluated against method parameters (for example {@code "#templateId"}).
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface CircuitProtected {

    /** Category of the protected resource. */
    ResourceType resourceType();

    /**
     * Resource identifier, or a SpEL expression (for example {@code "#orderId"}) evaluated against
     * method parameters.
     */
    String resourceId();

    /**
     * Tenant identifier, or a SpEL expression. When blank, the resource key uses the global tenant.
     */
    String tenantId() default "";

    /**
     * Overrides the configured mode for this method only. {@link CircuitBreakerMode#DRY_RUN} never
     * blocks calls but still records outcomes and emits calibration events.
     */
    CircuitBreakerMode mode() default CircuitBreakerMode.LIVE;

    /**
     * Name of a fallback method on the same bean, with the same parameter types plus a trailing
     * {@link Throwable}. Invoked when the circuit blocks a call in {@link CircuitBreakerMode#LIVE},
     * or when a failure occurs while OPEN and a fallback is configured.
     */
    String fallbackMethod() default "";
}
