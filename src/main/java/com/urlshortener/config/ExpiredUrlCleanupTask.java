package com.urlshortener.config;

import com.urlshortener.repository.ShortUrlRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Component
public class ExpiredUrlCleanupTask {

    private final ShortUrlRepository repository;

    public ExpiredUrlCleanupTask(ShortUrlRepository repository) {
        this.repository = repository;
    }

    @Scheduled(fixedRate = 600000)
    @Transactional
    public void cleanupExpiredUrls() {
        repository.deleteByExpiresAtBefore(LocalDateTime.now());
    }
}
