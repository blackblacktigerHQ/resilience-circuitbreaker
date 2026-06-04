package com.blackblacktiger.circuitbreaker.examples.searchquery.simulator;

import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicReference;

/**
 * Global search-cluster behavior. Slow and failing modes apply only to expensive query paths
 * (see {@link com.blackblacktiger.circuitbreaker.examples.searchquery.client.SimulatedSearchClient}).
 */
@Service
public class SearchSimulatorService {

    private static final long SLOW_CALL_LATENCY_MILLIS = 2_500L;

    private final AtomicReference<SearchSimulatorMode> mode =
            new AtomicReference<>(SearchSimulatorMode.HEALTHY);

    public SearchSimulatorMode mode() {
        return mode.get();
    }

    public void setMode(SearchSimulatorMode mode) {
        this.mode.set(mode);
    }

    public void simulateExpensiveQuery() {
        switch (mode.get()) {
            case HEALTHY -> {
            }
            case SLOW -> sleep(SLOW_CALL_LATENCY_MILLIS);
            case FAILING -> throw new RuntimeException("Simulated expensive search query failure");
        }
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while simulating slow search query", ex);
        }
    }
}
