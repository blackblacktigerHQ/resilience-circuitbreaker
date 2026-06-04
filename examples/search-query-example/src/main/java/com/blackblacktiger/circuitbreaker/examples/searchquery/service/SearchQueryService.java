package com.blackblacktiger.circuitbreaker.examples.searchquery.service;

import com.blackblacktiger.circuitbreaker.examples.searchquery.client.SimulatedSearchClient;
import com.blackblacktiger.circuitbreaker.resource.ResourceType;
import com.blackblacktiger.circuitbreaker.spring.CircuitProtected;
import org.springframework.stereotype.Service;

@Service
public class SearchQueryService {

    private final SimulatedSearchClient searchClient;

    public SearchQueryService(SimulatedSearchClient searchClient) {
        this.searchClient = searchClient;
    }

    @CircuitProtected(
            resourceType = ResourceType.EXTERNAL_API,
            resourceId = "#{@searchResourceKeys.resourceId(#queryType)}",
            tenantId = "#tenantId",
            fallbackMethod = "searchDegraded")
    public String searchReports(String tenantId, String queryType) {
        return searchClient.searchReports(tenantId, queryType);
    }

    public String searchDegraded(String tenantId, String queryType, Throwable cause) {
        return "search-degraded:" + tenantId + ":" + queryType;
    }
}
