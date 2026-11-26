package com.urlshortener.controller;

import com.urlshortener.config.SecurityConfig;
import com.urlshortener.dto.CreateShortUrlRequest;
import com.urlshortener.dto.ShortUrlResponse;
import com.urlshortener.service.JwtService;
import com.urlshortener.service.ShortUrlService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ShortUrlController.class)
@Import(SecurityConfig.class)
class ShortUrlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShortUrlService shortUrlService;

    @MockBean
    private JwtService jwtService;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void createShortUrl_validRequest_returns201() throws Exception {
        ShortUrlResponse response = new ShortUrlResponse(
                1L, "aB91xZ", "http://localhost:8080/aB91xZ",
                "https://www.example.com", LocalDateTime.now(), null);
        when(shortUrlService.createShortUrl(any(), any())).thenReturn(response);

        CreateShortUrlRequest request = new CreateShortUrlRequest("https://www.example.com", null);

        mockMvc.perform(post("/api/v1/short-urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").value("aB91xZ"))
                .andExpect(jsonPath("$.originalUrl").value("https://www.example.com"));
    }

    @Test
    void createShortUrl_blankUrl_returns400() throws Exception {
        CreateShortUrlRequest request = new CreateShortUrlRequest("", null);

        mockMvc.perform(post("/api/v1/short-urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getMyUrls_unauthenticated_returns403() throws Exception {
        mockMvc.perform(get("/api/v1/short-urls"))
                .andExpect(status().isForbidden());
    }
}
