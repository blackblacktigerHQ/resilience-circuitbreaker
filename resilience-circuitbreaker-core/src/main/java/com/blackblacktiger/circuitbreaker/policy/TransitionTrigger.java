package com.blackblacktiger.circuitbreaker.policy;

/**
 * Describes why a transition policy evaluation is being performed.
 */
public enum TransitionTrigger {

    /** After a completed call while {@code CLOSED}. */
    AFTER_CLOSED_CALL,

    /** After a successful trial call while {@code HALF_OPEN}. */
    AFTER_HALF_OPEN_SUCCESS,

    /** After a failed trial call while {@code HALF_OPEN}. */
    AFTER_HALF_OPEN_FAILURE,

    /** Timed refresh (for example OPEN timeout or time-based window eviction). */
    ON_REFRESH
}
