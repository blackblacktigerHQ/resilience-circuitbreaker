package com.blackblacktiger.circuitbreaker.spring;

import com.blackblacktiger.circuitbreaker.core.CircuitBreaker;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerDecision;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerMode;
import com.blackblacktiger.circuitbreaker.core.CircuitBreakerState;
import com.blackblacktiger.circuitbreaker.core.CheckedRunnable;
import com.blackblacktiger.circuitbreaker.core.CheckedSupplier;
import com.blackblacktiger.circuitbreaker.resource.ResourceKey;

import java.time.Duration;

/**
 * Decorator applying annotation-level mode while delegating state to the underlying breaker.
 */
final class ModeOverridingCircuitBreaker implements CircuitBreaker {

    private final CircuitBreaker delegate;
    private final CircuitBreakerMode mode;

    ModeOverridingCircuitBreaker(CircuitBreaker delegate, CircuitBreakerMode mode) {
        this.delegate = delegate;
        this.mode = mode;
    }

    @Override
    public <T> T execute(CheckedSupplier<T> supplier) {
        if (mode == CircuitBreakerMode.DRY_RUN) {
            CircuitBreakerDecision decision = tryAcquirePermission();
            if (decision.isDryRunWouldBlock()) {
                return executeDryRun(supplier);
            }
        }
        return delegate.execute(supplier);
    }

    @Override
    public void executeVoid(CheckedRunnable runnable) {
        execute(() -> {
            runnable.run();
            return null;
        });
    }

    @Override
    public CircuitBreakerDecision tryAcquirePermission() {
        CircuitBreakerDecision decision = delegate.tryAcquirePermission();
        if (mode != CircuitBreakerMode.DRY_RUN) {
            return decision;
        }
        if (!decision.isAllowed()) {
            return CircuitBreakerDecision.dryRunWouldBlock(decision.state(), decision.reason(), delegate.resourceKey());
        }
        if (decision.isDryRunWouldBlock()) {
            return decision;
        }
        return decision;
    }

    @Override
    public void recordSuccess(Duration duration) {
        delegate.recordSuccess(duration);
    }

    @Override
    public void recordFailure(Throwable throwable, Duration duration) {
        delegate.recordFailure(throwable, duration);
    }

    @Override
    public ResourceKey resourceKey() {
        return delegate.resourceKey();
    }

    @Override
    public CircuitBreakerState currentState() {
        return delegate.currentState();
    }

    private <T> T executeDryRun(CheckedSupplier<T> supplier) {
        long start = System.nanoTime();
        try {
            T result = supplier.get();
            recordSuccess(Duration.ofNanos(System.nanoTime() - start));
            return result;
        } catch (RuntimeException ex) {
            recordFailure(ex, Duration.ofNanos(System.nanoTime() - start));
            throw ex;
        } catch (Exception ex) {
            recordFailure(ex, Duration.ofNanos(System.nanoTime() - start));
            throw new RuntimeException(ex);
        }
    }
}
