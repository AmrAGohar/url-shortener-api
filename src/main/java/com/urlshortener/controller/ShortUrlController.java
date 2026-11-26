package com.urlshortener.controller;

import com.urlshortener.dto.CreateShortUrlRequest;
import com.urlshortener.dto.ShortUrlResponse;
import com.urlshortener.service.ShortUrlService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/short-urls")
public class ShortUrlController {

    private final ShortUrlService shortUrlService;

    public ShortUrlController(ShortUrlService shortUrlService) {
        this.shortUrlService = shortUrlService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShortUrlResponse createShortUrl(@Valid @RequestBody CreateShortUrlRequest request,
                                           Authentication authentication) {
        String username = (authentication != null) ? authentication.getName() : null;
        return shortUrlService.createShortUrl(request, username);
    }

    @GetMapping
    public List<ShortUrlResponse> getMyUrls(Authentication authentication) {
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Login required to view your URLs");
        }
        return shortUrlService.getUrlsByUser(authentication.getName());
    }

    @GetMapping("/config")
    public Map<String, Object> getConfig() {
        return Map.of("anonymousTtlHours", shortUrlService.getAnonymousTtlHours());
    }
}
