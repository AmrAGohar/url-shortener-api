package com.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public record CreateShortUrlRequest(
        @NotBlank(message = "URL must not be blank")
        String longUrl,
        LocalDateTime expiresAt
) {
}
