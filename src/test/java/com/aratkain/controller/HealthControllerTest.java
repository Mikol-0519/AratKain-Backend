package com.aratkain.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The backend is a public catalogue: authentication is owned by Supabase and
 * the Spring JWT endpoints are gone. These tests pin that contract - the
 * health probe stays reachable (three callers depend on it) and CORS still
 * answers a preflight from an allowed origin.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HealthControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthEndpointIsPubliclyReachable() throws Exception {
        mvc.perform(get("/api/auth/health"))
           .andExpect(status().isOk())
           .andExpect(content().string("AratKain backend is running!"));
    }

    @Test
    void preflightFromAnAllowedOriginGetsCorsHeaders() throws Exception {
        mvc.perform(options("/api/establishments")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
           .andExpect(status().isOk())
           .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    @Test
    void preflightFromAnUnknownOriginGetsNoCorsHeader() throws Exception {
        mvc.perform(options("/api/establishments")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
           .andExpect(header().doesNotExist("Access-Control-Allow-Origin"));
    }
}
