package com.urlshortener.service;

import com.urlshortener.dto.CreateShortUrlRequest;
import com.urlshortener.dto.ShortUrlResponse;
import com.urlshortener.entity.ShortUrl;
import com.urlshortener.exception.InvalidUrlException;
import com.urlshortener.exception.ShortUrlNotFoundException;
import com.urlshortener.repository.ShortUrlRepository;
import com.urlshortener.util.ShortCodeGenerator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ShortUrlService {

    private static final int MAX_RETRIES = 5;

    private final ShortUrlRepository repository;
    private final UrlSafetyService urlSafetyService;
    private final String baseUrl;
    private final long anonymousTtlHours;

    public ShortUrlService(ShortUrlRepository repository,
                           UrlSafetyService urlSafetyService,
                           @Value("${app.base-url:http://localhost:8080/}") String baseUrl,
                           @Value("${app.url.anonymous-ttl-hours:1}") long anonymousTtlHours) {
        this.repository = repository;
        this.urlSafetyService = urlSafetyService;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl : baseUrl + "/";
        this.anonymousTtlHours = anonymousTtlHours;
    }

    public ShortUrlResponse createShortUrl(CreateShortUrlRequest request, String username) {
        validateUrl(request.longUrl());
        urlSafetyService.checkUrl(request.longUrl());

        String shortCode = generateUniqueCode();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime expiresAt = (username == null) ? now.plusHours(anonymousTtlHours) : request.expiresAt();

        ShortUrl shortUrl = new ShortUrl(shortCode, request.longUrl(), now, expiresAt, username);

        ShortUrl saved = repository.save(shortUrl);
        return toResponse(saved);
    }

    public long getAnonymousTtlHours() {
        return anonymousTtlHours;
    }

    public String getOriginalUrl(String shortCode) {
        ShortUrl shortUrl = repository.findByShortCode(shortCode)
                .orElseThrow(() -> new ShortUrlNotFoundException(shortCode));

        if (shortUrl.isExpired()) {
            throw new ShortUrlNotFoundException(shortCode);
        }

        shortUrl.incrementClickCount();
        repository.save(shortUrl);

        return shortUrl.getOriginalUrl();
    }

    public List<ShortUrlResponse> getUrlsByUser(String username) {
        return repository.findByCreatedByOrderByCreatedAtDesc(username).stream()
                .filter(url -> !url.isExpired())
                .map(this::toResponse)
                .toList();
    }

    public List<ShortUrlResponse> getAllShortUrls() {
        return repository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private void validateUrl(String url) {
        try {
            URI uri = new URI(url);
            uri.toURL();
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equals("http") && !scheme.equals("https"))) {
                throw new InvalidUrlException(url);
            }
        } catch (URISyntaxException | MalformedURLException | IllegalArgumentException e) {
            throw new InvalidUrlException(url);
        }
    }

    private String generateUniqueCode() {
        for (int i = 0; i < MAX_RETRIES; i++) {
            String code = ShortCodeGenerator.generate();
            if (!repository.existsByShortCode(code)) {
                return code;
            }
        }
        throw new IllegalStateException("Failed to generate a unique short code after " + MAX_RETRIES + " attempts");
    }

    private ShortUrlResponse toResponse(ShortUrl entity) {
        return new ShortUrlResponse(
                entity.getId(),
                entity.getShortCode(),
                baseUrl + entity.getShortCode(),
                entity.getOriginalUrl(),
                entity.getCreatedAt(),
                entity.getExpiresAt()
        );
    }
}
