package com.roomies.api.middleware;

import com.roomies.api.service.ApiKeyManagementService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AccessTokenAuthenticationFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesTheUserAssociatedWithAValidAccessToken() throws Exception {
        ApiKeyManagementService apiKeyManagementService = mock(ApiKeyManagementService.class);
        when(apiKeyManagementService.getUserIdForAccessToken("access-token"))
                .thenReturn(Optional.of("user-123"));
        AccessTokenAuthenticationFilter filter = new AccessTokenAuthenticationFilter(apiKeyManagementService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer access-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, response, filterChain);

        assertTrue(SecurityContextHolder.getContext().getAuthentication().isAuthenticated());
        assertEquals("user-123", SecurityContextHolder.getContext().getAuthentication().getPrincipal());
        verify(apiKeyManagementService).getUserIdForAccessToken("access-token");
    }

    @Test
    void rejectsAnInvalidAccessTokenWithoutContinuingTheChain() throws Exception {
        ApiKeyManagementService apiKeyManagementService = mock(ApiKeyManagementService.class);
        when(apiKeyManagementService.getUserIdForAccessToken("invalid")).thenReturn(Optional.empty());
        AccessTokenAuthenticationFilter filter = new AccessTokenAuthenticationFilter(apiKeyManagementService);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer invalid");
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, response, filterChain);

        assertEquals(401, response.getStatus());
        assertNull(filterChain.getRequest());
    }

    @Test
    void continuesWithoutAuthorizationHeaderAndRejectsUnsupportedSchemes() throws Exception {
        ApiKeyManagementService service = mock(ApiKeyManagementService.class);
        AccessTokenAuthenticationFilter filter = new AccessTokenAuthenticationFilter(service);
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain noHeaderChain = new MockFilterChain();

        filter.doFilter(new MockHttpServletRequest(), response, noHeaderChain);

        assertEquals(200, response.getStatus());
        org.junit.jupiter.api.Assertions.assertNotNull(noHeaderChain.getRequest());

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic credentials");
        MockFilterChain unsupportedChain = new MockFilterChain();
        filter.doFilter(request, response, unsupportedChain);

        assertEquals(401, response.getStatus());
        assertNull(unsupportedChain.getRequest());
    }
}
