package com.urlshortener.repository;

import com.urlshortener.entity.ShortUrl;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    Optional<ShortUrl> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    List<ShortUrl> findTop5ByOrderByClickCountDesc();

    List<ShortUrl> findByCreatedByOrderByCreatedAtDesc(String createdBy);

    void deleteByExpiresAtBefore(LocalDateTime dateTime);
}
