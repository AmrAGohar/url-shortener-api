package com.urlshortener.service;

import com.urlshortener.entity.BlockedDomain;
import com.urlshortener.exception.UnsafeUrlException;
import com.urlshortener.repository.BlockedDomainRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UrlSafetyServiceTest {

    @Mock
    private BlockedDomainRepository blockedDomainRepository;

    private UrlSafetyService safetyService;

    @BeforeEach
    void setUp() {
        safetyService = new UrlSafetyService(blockedDomainRepository, "");
    }

    @Test
    void checkUrl_safeUrl_passes() {
        when(blockedDomainRepository.findAll()).thenReturn(List.of(
                new BlockedDomain("blocked-site.example", "Adult content")
        ));

        assertDoesNotThrow(() -> safetyService.checkUrl("https://www.google.com"));
    }

    @Test
    void checkUrl_exactBlockedDomain_throws() {
        when(blockedDomainRepository.findAll()).thenReturn(List.of(
                new BlockedDomain("blocked-site.example", "Adult content")
        ));

        UnsafeUrlException ex = assertThrows(UnsafeUrlException.class,
                () -> safetyService.checkUrl("https://blocked-site.example/something"));
        assertTrue(ex.getMessage().contains("Adult content"));
    }

    @Test
    void checkUrl_subdomainOfBlocked_throws() {
        when(blockedDomainRepository.findAll()).thenReturn(List.of(
                new BlockedDomain("blocked-site.example", "Adult content")
        ));

        assertThrows(UnsafeUrlException.class,
                () -> safetyService.checkUrl("https://www.blocked-site.example/page"));
    }

    @Test
    void checkUrl_patternInPath_throws() {
        when(blockedDomainRepository.findAll()).thenReturn(List.of(
                new BlockedDomain("silkroad", "Illegal marketplace")
        ));

        assertThrows(UnsafeUrlException.class,
                () -> safetyService.checkUrl("https://example.com/silkroad/shop"));
    }

    @Test
    void checkUrl_onionDomain_throws() {
        when(blockedDomainRepository.findAll()).thenReturn(List.of(
                new BlockedDomain(".onion", "Tor hidden service")
        ));

        assertThrows(UnsafeUrlException.class,
                () -> safetyService.checkUrl("https://something.onion/page"));
    }

    @Test
    void checkUrl_caseInsensitive_throws() {
        when(blockedDomainRepository.findAll()).thenReturn(List.of(
                new BlockedDomain("blocked-site.example", "Adult content")
        ));

        assertThrows(UnsafeUrlException.class,
                () -> safetyService.checkUrl("https://BLOCKED-SITE.EXAMPLE/video"));
    }
}
