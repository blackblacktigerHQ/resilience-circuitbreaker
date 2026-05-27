package com.blackblacktiger.circuitbreaker.core;

/**
 * Runnable that may throw checked exceptions.
 */
@FunctionalInterface
public interface CheckedRunnable {
    void run() throws Exception;
}
