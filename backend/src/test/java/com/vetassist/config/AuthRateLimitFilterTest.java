package com.vetassist.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class AuthRateLimitFilterTest {
    @Test void returns429AfterThirtyAuthenticationRequestsFromOneAddress() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter();
        AtomicInteger passed = new AtomicInteger();
        for (int i = 0; i < 31; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/auth/login");
            request.setRemoteAddr("192.0.2.17");
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> passed.incrementAndGet());
            if (i < 30) assertEquals(200, response.getStatus());
            else {
                assertEquals(429, response.getStatus());
                assertNotNull(response.getHeader("Retry-After"));
            }
        }
        assertEquals(30, passed.get());
    }

    @Test void authenticatedProfileAndOtherAuthRoutesDoNotConsumeCredentialAttemptLimit() throws Exception {
        AuthRateLimitFilter filter = new AuthRateLimitFilter();
        for (int i = 0; i < 40; i++) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/auth/me");
            request.setRemoteAddr("192.0.2.18");
            MockHttpServletResponse response = new MockHttpServletResponse();
            filter.doFilter(request, response, (req, res) -> ((MockHttpServletResponse) res).setStatus(204));
            assertEquals(204, response.getStatus());
        }
    }
}
