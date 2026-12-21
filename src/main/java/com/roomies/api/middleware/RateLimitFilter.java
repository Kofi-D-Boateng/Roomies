package com.roomies.api.middleware;

import com.roomies.api.model.response.RateLimitDecision;
import com.roomies.api.service.RateLimiterService;
import com.roomies.api.util.Utils;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiterService rateLimiter;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        try {
            RateLimitDecision decision = rateLimiter.checkRequest(Utils.getRealIp(request));
            if (!decision.allowed()) {
                response.setHeader("Retry-After", String.valueOf(decision.retryAfterSeconds()));
                response.sendError(HttpStatus.TOO_MANY_REQUESTS.value());
                return;
            }
        } catch (DataAccessException exception) {
            log.error("Rate limiting is unavailable; rejecting request", exception);
            response.sendError(HttpStatus.SERVICE_UNAVAILABLE.value());
            return;
        }

        filterChain.doFilter(request, response);
    }
}
