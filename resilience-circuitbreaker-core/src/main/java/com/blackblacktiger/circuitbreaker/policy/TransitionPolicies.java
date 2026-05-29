package com.blackblacktiger.circuitbreaker.policy;

/**
 * Internal factory for transition policies.
 */
public final class TransitionPolicies {

    private static volatile CircuitBreakerTransitionPolicy defaultPolicy =
            DefaultCircuitBreakerTransitionPolicy.INSTANCE;

    private TransitionPolicies() {
    }

    /** Returns the policy used by state coordination unless replaced internally. */
    public static CircuitBreakerTransitionPolicy defaultPolicy() {
        return defaultPolicy;
    }

    /** Replaces the default policy for internal wiring (not exposed on the public API yet). */
    static void useDefault(CircuitBreakerTransitionPolicy policy) {
        defaultPolicy = policy == null
                ? DefaultCircuitBreakerTransitionPolicy.INSTANCE
                : policy;
    }
}
