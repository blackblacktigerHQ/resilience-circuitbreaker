package com.blackblacktiger.circuitbreaker.examples.searchquery;

import org.springframework.stereotype.Component;

/**
 * Canonical resource ids for search query categories ({@code EXTERNAL_API} only).
 */
@Component("searchResourceKeys")
public class SearchResourceKeys {

    public static final String REPORTS_BASIC = "search.reports.basic";
    public static final String REPORTS_EXPENSIVE = "search.reports.expensive";

    public String resourceId(String queryType) {
        return resolve(queryType);
    }

    public static String canonicalKey(String tenantId, String queryType) {
        return tenantId + ":EXTERNAL_API:" + resolve(queryType);
    }

    public static String resolve(String queryType) {
        return switch (normalize(queryType)) {
            case "basic" -> REPORTS_BASIC;
            case "expensive" -> REPORTS_EXPENSIVE;
            default -> throw new IllegalArgumentException(
                    "Unknown queryType: " + queryType + " (expected basic or expensive)");
        };
    }

    private static String normalize(String queryType) {
        return queryType == null ? "" : queryType.trim().toLowerCase();
    }
}
