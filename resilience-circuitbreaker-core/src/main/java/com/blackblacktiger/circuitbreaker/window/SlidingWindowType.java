package com.blackblacktiger.circuitbreaker.window;

/**
 * Strategy for retaining recent call outcomes when the circuit is {@code CLOSED}.
 */
public enum SlidingWindowType {

    /** Retains the last N recorded calls. */
    COUNT_BASED,

    /** Retains calls recorded within a configured duration. */
    TIME_BASEED
}
