package com.urlshortener.controller;

import com.urlshortener.config.SecurityConfig;
import com.urlshortener.exception.ShortUrlNotFoundException;
import com.urlshortener.service.JwtService;
import com.urlshortener.service.ShortUrlService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UrlRedirectController.class)
@Import(SecurityConfig.class)
class UrlRedirectControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private ShortUrlService shortUrlService;

    @MockBean
    private JwtService jwtService;

    @Test
    void redirect_existingCode_returns302() throws Exception {
        when(shortUrlService.getOriginalUrl("abc123")).thenReturn("https://www.example.com");

        mockMvc.perform(get("/abc123"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://www.example.com"));
    }

    @Test
    void redirect_nonExistentCode_returns404() throws Exception {
        when(shortUrlService.getOriginalUrl("zzzzzz"))
                .thenThrow(new ShortUrlNotFoundException("zzzzzz"));

        mockMvc.perform(get("/zzzzzz"))
                .andExpect(status().isNotFound());
    }

    @Test
    void redirect_invalidCodeFormat_returns404() throws Exception {
        mockMvc.perform(get("/nope"))
                .andExpect(status().isNotFound());
    }
}
