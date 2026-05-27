package com.blackblacktiger.circuitbreaker.core;

/**
 * Supplier that may throw checked exceptions.
 *
 * @param <T> result type
 */
@FunctionalInterface
public interface CheckedSupplier<T> {
    T get() throws Exception;
}
