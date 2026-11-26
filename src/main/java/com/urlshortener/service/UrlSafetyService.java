package com.urlshortener.service;

import com.urlshortener.entity.BlockedDomain;
import com.urlshortener.exception.UnsafeUrlException;
import com.urlshortener.repository.BlockedDomainRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import java.net.URI;
import java.util.List;
import java.util.Map;

@Service
public class UrlSafetyService {

    private static final Logger log = LoggerFactory.getLogger(UrlSafetyService.class);

    private final BlockedDomainRepository blockedDomainRepository;
    private final RestTemplate restTemplate;
    private final String safeBrowsingApiKey;
    private final boolean safeBrowsingEnabled;

    public UrlSafetyService(BlockedDomainRepository blockedDomainRepository,
                            @Value("${app.safe-browsing.api-key:}") String safeBrowsingApiKey) {
        this.blockedDomainRepository = blockedDomainRepository;
        this.restTemplate = new RestTemplate();
        this.safeBrowsingApiKey = safeBrowsingApiKey;
        this.safeBrowsingEnabled = safeBrowsingApiKey != null && !safeBrowsingApiKey.isBlank();
    }

    public void checkUrl(String url) {
        checkBlockedDomains(url);
        if (safeBrowsingEnabled) {
            checkGoogleSafeBrowsing(url);
        }
    }

    private void checkBlockedDomains(String url) {
        String host = extractHost(url).toLowerCase();
        List<BlockedDomain> blockedDomains = blockedDomainRepository.findAll();

        for (BlockedDomain blocked : blockedDomains) {
            String pattern = blocked.getPattern().toLowerCase();
            if (host.equals(pattern) || host.endsWith("." + pattern) || url.toLowerCase().contains(pattern)) {
                throw new UnsafeUrlException(
                        "URL blocked: matches pattern '" + blocked.getPattern() + "' (" + blocked.getReason() + ")");
            }
        }
    }

    private void checkGoogleSafeBrowsing(String url) {
        String apiUrl = "https://safebrowsing.googleapis.com/v4/threatMatches:find?key=" + safeBrowsingApiKey;

        Map<String, Object> requestBody = Map.of(
                "client", Map.of(
                        "clientId", "url-shortener",
                        "clientVersion", "1.0.0"
                ),
                "threatInfo", Map.of(
                        "threatTypes", List.of("MALWARE", "SOCIAL_ENGINEERING", "UNWANTED_SOFTWARE", "POTENTIALLY_HARMFUL_APPLICATION"),
                        "platformTypes", List.of("ANY_PLATFORM"),
                        "threatEntryTypes", List.of("URL"),
                        "threatEntries", List.of(Map.of("url", url))
                )
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restTemplate.postForObject(
                    apiUrl,
                    new HttpEntity<>(requestBody, headers),
                    Map.class
            );

            if (response != null && response.containsKey("matches")) {
                throw new UnsafeUrlException("URL flagged by Google Safe Browsing as potentially dangerous");
            }
        } catch (UnsafeUrlException e) {
            throw e;
        } catch (Exception e) {
            log.warn("Google Safe Browsing check failed, allowing URL: {}", e.getMessage());
        }
    }

    private String extractHost(String url) {
        try {
            return new URI(url).getHost();
        } catch (Exception e) {
            return "";
        }
    }
}
