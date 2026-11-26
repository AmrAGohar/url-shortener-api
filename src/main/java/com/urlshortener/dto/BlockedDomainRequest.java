package com.urlshortener.dto;

import jakarta.validation.constraints.NotBlank;

public record BlockedDomainRequest(
        @NotBlank(message = "Pattern must not be blank")
        String pattern,
        @NotBlank(message = "Reason must not be blank")
        String reason
) {
}
