package com.urlshortener.config;

import com.urlshortener.entity.BlockedDomain;
import com.urlshortener.entity.User;
import com.urlshortener.repository.BlockedDomainRepository;
import com.urlshortener.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Map;

@Component
public class DataSeeder implements CommandLineRunner {

    private final BlockedDomainRepository blockedDomainRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public DataSeeder(BlockedDomainRepository blockedDomainRepository,
                      UserRepository userRepository,
                      PasswordEncoder passwordEncoder) {
        this.blockedDomainRepository = blockedDomainRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedBlockedDomains();
        seedAdminUser();
    }

    private void seedBlockedDomains() {
        if (blockedDomainRepository.count() > 0) {
            return;
        }

        List<Map<String, String>> defaults = List.of(
                Map.of("pattern", "blocked-adult-site.example", "reason", "Adult content"),
                Map.of("pattern", "blocked-adult-videos.example", "reason", "Adult content"),
                Map.of("pattern", "blocked-weapons-market.example", "reason", "Weapons trade"),
                Map.of("pattern", "blocked-arms-dealer.example", "reason", "Weapons trade"),
                Map.of("pattern", "illegal-marketplace.example", "reason", "Illegal marketplace"),
                Map.of("pattern", "darkweb-forum.example", "reason", "Illegal marketplace"),
                Map.of("pattern", ".onion", "reason", "Tor hidden service")
        );

        defaults.forEach(entry ->
                blockedDomainRepository.save(new BlockedDomain(entry.get("pattern"), entry.get("reason")))
        );
    }

    private void seedAdminUser() {
        if (userRepository.existsByUsername("admin")) {
            return;
        }

        userRepository.save(new User(
                "admin",
                passwordEncoder.encode(sha256("admin123")),
                User.Role.ADMIN
        ));
    }

    private String sha256(String input) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(input.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : hash) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException(e);
        }
    }
}
