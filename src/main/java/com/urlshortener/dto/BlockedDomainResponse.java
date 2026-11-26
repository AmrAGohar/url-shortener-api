package com.urlshortener.dto;

import java.time.LocalDateTime;

public record BlockedDomainResponse(
        Long id,
        String pattern,
        String reason,
        LocalDateTime createdAt
) {
}
