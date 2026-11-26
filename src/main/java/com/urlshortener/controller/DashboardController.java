package com.urlshortener.controller;

import com.urlshortener.dto.DashboardResponse;
import com.urlshortener.dto.DashboardResponse.TopUrlResponse;
import com.urlshortener.repository.ShortUrlRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class DashboardController {

    private final ShortUrlRepository shortUrlRepository;
    private final String baseUrl;

    public DashboardController(ShortUrlRepository shortUrlRepository,
                               @Value("${app.base-url:http://localhost:8080/}") String baseUrl) {
        this.shortUrlRepository = shortUrlRepository;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
    }

    @GetMapping
    public DashboardResponse getDashboard() {
        long totalUrls = shortUrlRepository.count();
        List<TopUrlResponse> topUrls = shortUrlRepository.findTop5ByOrderByClickCountDesc()
                .stream()
                .map(entity -> new TopUrlResponse(
                        entity.getShortCode(),
                        baseUrl + entity.getShortCode(),
                        entity.getOriginalUrl(),
                        entity.getClickCount()
                ))
                .toList();
        return new DashboardResponse(totalUrls, topUrls);
    }
}
