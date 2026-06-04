package com.blackblacktiger.circuitbreaker.examples.searchquery.client;

import com.blackblacktiger.circuitbreaker.examples.searchquery.SearchResourceKeys;
import com.blackblacktiger.circuitbreaker.examples.searchquery.simulator.SearchSimulatorService;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class SimulatedSearchClient {

    private final SearchSimulatorService searchSimulator;

    public SimulatedSearchClient(SearchSimulatorService searchSimulator) {
        this.searchSimulator = searchSimulator;
    }

    public String searchReports(String tenantId, String queryType) {
        if (SearchResourceKeys.REPORTS_EXPENSIVE.equals(SearchResourceKeys.resolve(queryType))) {
            searchSimulator.simulateExpensiveQuery();
        }
        return "search-ok:" + tenantId + ":" + queryType + ":" + UUID.randomUUID();
    }
}
