CREATE TABLE blocked_domains (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    pattern    VARCHAR(255) NOT NULL,
    reason     VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    CONSTRAINT uk_blocked_domains_pattern UNIQUE (pattern)
);
