package com.urlshortener.service;

import com.urlshortener.dto.CreateShortUrlRequest;
import com.urlshortener.dto.ShortUrlResponse;
import com.urlshortener.entity.ShortUrl;
import com.urlshortener.exception.InvalidUrlException;
import com.urlshortener.exception.ShortUrlNotFoundException;
import com.urlshortener.repository.ShortUrlRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.mockito.Mockito.doNothing;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShortUrlServiceTest {

    @Mock
    private ShortUrlRepository repository;

    @Mock
    private UrlSafetyService urlSafetyService;

    private ShortUrlService service;

    @BeforeEach
    void setUp() {
        service = new ShortUrlService(repository, urlSafetyService, "http://localhost:8080/", 1);
    }

    @Test
    void createShortUrl_validUrl_returnsResponse() {
        when(repository.existsByShortCode(anyString())).thenReturn(false);
        when(repository.save(any(ShortUrl.class))).thenAnswer(invocation -> invocation.getArgument(0));

        CreateShortUrlRequest request = new CreateShortUrlRequest("https://www.example.com", null);
        ShortUrlResponse response = service.createShortUrl(request, null);

        assertNotNull(response.shortCode());
        assertEquals(6, response.shortCode().length());
        assertEquals("https://www.example.com", response.originalUrl());
        assertTrue(response.shortUrl().contains(response.shortCode()));
    }

    @Test
    void createShortUrl_invalidUrl_throwsException() {
        CreateShortUrlRequest request = new CreateShortUrlRequest("not-a-url", null);
        assertThrows(InvalidUrlException.class, () -> service.createShortUrl(request, null));
    }

    @Test
    void createShortUrl_ftpUrl_throwsException() {
        CreateShortUrlRequest request = new CreateShortUrlRequest("ftp://files.example.com/doc", null);
        assertThrows(InvalidUrlException.class, () -> service.createShortUrl(request, null));
    }

    @Test
    void getOriginalUrl_existingCode_returnsUrl() {
        ShortUrl entity = new ShortUrl("abc123", "https://www.example.com", LocalDateTime.now(), null);
        when(repository.findByShortCode("abc123")).thenReturn(Optional.of(entity));
        when(repository.save(any(ShortUrl.class))).thenAnswer(invocation -> invocation.getArgument(0));

        String result = service.getOriginalUrl("abc123");
        assertEquals("https://www.example.com", result);
    }

    @Test
    void getOriginalUrl_nonExistentCode_throwsException() {
        when(repository.findByShortCode("nope")).thenReturn(Optional.empty());
        assertThrows(ShortUrlNotFoundException.class, () -> service.getOriginalUrl("nope"));
    }

    @Test
    void getOriginalUrl_expiredCode_throwsException() {
        ShortUrl entity = new ShortUrl("exp123", "https://www.example.com",
                LocalDateTime.now().minusDays(2), LocalDateTime.now().minusDays(1));
        when(repository.findByShortCode("exp123")).thenReturn(Optional.of(entity));

        assertThrows(ShortUrlNotFoundException.class, () -> service.getOriginalUrl("exp123"));
    }

    @Test
    void getAllShortUrls_returnsList() {
        ShortUrl entity = new ShortUrl("abc123", "https://www.example.com", LocalDateTime.now(), null);
        when(repository.findAll()).thenReturn(List.of(entity));

        List<ShortUrlResponse> result = service.getAllShortUrls();
        assertEquals(1, result.size());
        assertEquals("abc123", result.get(0).shortCode());
    }
}
