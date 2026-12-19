package com.atelierflow.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockFilterChain;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AuthRateLimitFilterTest {

    @Test
    void blocksEleventhLoginAttemptFromSameIpWithinWindow() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(new ObjectMapper());

        for (int i = 0; i < 10; i++) {
            MockHttpServletResponse response = invoke(filter, "/api/v1/auth/login");
            assertEquals(200, response.getStatus());
        }

        MockHttpServletResponse blocked = invoke(filter, "/api/v1/auth/login");
        assertEquals(429, blocked.getStatus());
        org.junit.jupiter.api.Assertions.assertEquals("no-store", blocked.getHeader("Cache-Control"));
        long retryAfter = Long.parseLong(blocked.getHeader("Retry-After"));
        org.junit.jupiter.api.Assertions.assertTrue(retryAfter > 0 && retryAfter <= 900);
    }

    @Test
    void appliesSeparateLimitsToRegistrationAndLogin() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter(new ObjectMapper());

        for (int i = 0; i < 5; i++) {
            assertEquals(200, invoke(filter, "/api/v1/auth/register").getStatus());
        }
        assertEquals(429, invoke(filter, "/api/v1/auth/register").getStatus());
        assertEquals(200, invoke(filter, "/api/v1/auth/login").getStatus());
    }

    private MockHttpServletResponse invoke(AuthRateLimitFilter filter, String path) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setServletPath(path);
        request.setRemoteAddr("192.0.2.10");
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(request, response, new MockFilterChain());
        return response;
    }
}
