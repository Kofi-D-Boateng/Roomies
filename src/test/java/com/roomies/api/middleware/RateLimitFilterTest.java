package com.roomies.api.middleware;

import com.roomies.api.model.response.RateLimitDecision;
import com.roomies.api.service.RateLimiterService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RateLimitFilterTest {

    @Test
    void allowsRequestsWhenTheRateLimitDecisionAllowsThem() throws Exception {
        RateLimiterService rateLimiter = mock(RateLimiterService.class);
        when(rateLimiter.checkRequest("192.0.2.10")).thenReturn(new RateLimitDecision(true, 5));
        RateLimitFilter filter = new RateLimitFilter(rateLimiter);
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, response, filterChain);

        verify(rateLimiter).checkRequest("192.0.2.10");
        assertEquals(request, filterChain.getRequest());
        assertEquals(200, response.getStatus());
    }

    @Test
    void rejectsLimitedRequestsWithRetryAfterAndDoesNotContinueTheChain() throws Exception {
        RateLimiterService rateLimiter = mock(RateLimiterService.class);
        when(rateLimiter.checkRequest("192.0.2.10")).thenReturn(new RateLimitDecision(false, 4));
        RateLimitFilter filter = new RateLimitFilter(rateLimiter);
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, response, filterChain);

        assertEquals(429, response.getStatus());
        assertEquals("4", response.getHeader("Retry-After"));
        assertNull(filterChain.getRequest());
    }

    @Test
    void rejectsRequestsWithServiceUnavailableWhenRateLimitingIsUnavailable() throws Exception {
        RateLimiterService rateLimiter = mock(RateLimiterService.class);
        when(rateLimiter.checkRequest("192.0.2.10"))
                .thenThrow(new DataAccessResourceFailureException("redis unavailable"));
        RateLimitFilter filter = new RateLimitFilter(rateLimiter);
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, response, filterChain);

        assertEquals(503, response.getStatus());
        assertNull(filterChain.getRequest());
    }

    private MockHttpServletRequest requestFrom(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(ip);
        return request;
    }
}
