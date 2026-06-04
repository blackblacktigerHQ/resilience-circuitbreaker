package com.blackblacktiger.circuitbreaker.examples.searchquery.web;

import com.blackblacktiger.circuitbreaker.examples.searchquery.SearchResourceKeys;
import com.blackblacktiger.circuitbreaker.examples.searchquery.service.SearchQueryService;
import com.blackblacktiger.circuitbreaker.examples.searchquery.simulator.SearchSimulatorMode;
import com.blackblacktiger.circuitbreaker.examples.searchquery.simulator.SearchSimulatorService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class SearchDemoController {

    private final SearchSimulatorService searchSimulator;
    private final SearchQueryService searchQueryService;

    public SearchDemoController(
            SearchSimulatorService searchSimulator,
            SearchQueryService searchQueryService) {
        this.searchSimulator = searchSimulator;
        this.searchQueryService = searchQueryService;
    }

    @GetMapping("/search/{tenantId}/reports")
    public Map<String, String> searchReports(
            @PathVariable String tenantId,
            @RequestParam(name = "queryType") String queryType) {
        return Map.of(
                "result", searchQueryService.searchReports(tenantId, queryType),
                "resourceKey", SearchResourceKeys.canonicalKey(tenantId, queryType),
                "queryType", queryType);
    }

    @PostMapping("/simulator/search/mode")
    public Map<String, Object> setSearchClusterMode(@RequestParam(name = "mode") SearchSimulatorMode mode) {
        searchSimulator.setMode(mode);
        return Map.of("mode", searchSimulator.mode().name());
    }
}
