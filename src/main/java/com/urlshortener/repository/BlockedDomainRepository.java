package com.urlshortener.repository;

import com.urlshortener.entity.BlockedDomain;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface BlockedDomainRepository extends JpaRepository<BlockedDomain, Long> {

    Optional<BlockedDomain> findByPattern(String pattern);

    boolean existsByPattern(String pattern);
}
