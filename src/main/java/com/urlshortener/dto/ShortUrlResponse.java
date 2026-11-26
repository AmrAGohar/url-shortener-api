package com.urlshortener.dto;

import java.time.LocalDateTime;

public record ShortUrlResponse(
        Long id,
        String shortCode,
        String shortUrl,
        String originalUrl,
        LocalDateTime createdAt,
        LocalDateTime expiresAt
) {
}
