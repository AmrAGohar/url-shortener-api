CREATE TABLE short_urls (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    short_code  VARCHAR(20)  NOT NULL,
    original_url TEXT        NOT NULL,
    created_at  TIMESTAMP    NOT NULL,
    expires_at  TIMESTAMP    NULL,
    click_count BIGINT       NOT NULL DEFAULT 0,
    created_by  VARCHAR(255) NULL,
    CONSTRAINT uk_short_urls_short_code UNIQUE (short_code)
);
