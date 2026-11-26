package com.urlshortener.dto;

import java.util.List;

public record DashboardResponse(
        long totalUrls,
        List<TopUrlResponse> topUrls
) {
    public record TopUrlResponse(
            String shortCode,
            String shortUrl,
            String originalUrl,
            long clickCount
    ) {}
}
