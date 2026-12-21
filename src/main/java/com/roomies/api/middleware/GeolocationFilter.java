package com.roomies.api.middleware;

import com.roomies.api.repository.mongo.RoommateRepository;
import com.roomies.api.service.location.GeoLocationService;
import com.roomies.api.util.Utils;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

@Component
@RequiredArgsConstructor
@Slf4j
public class GeolocationFilter extends OncePerRequestFilter {

    private final RoommateRepository repository;
    private final GeoLocationService geoLocationService;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String ip = Utils.getRealIp(request);
        if (Objects.nonNull(ip)) {
            try {
                if (repository.findByIp(ip).isEmpty()) {
                    geoLocationService.reverseLookup(ip).ifPresent(info -> {
                        String userAgent = request.getHeader("User-Agent");
                        if (userAgent != null) {
                            info.getUserAgents().add(userAgent);
                        }
                        repository.save(info);
                    });
                }
            } catch (DataAccessException exception) {
                log.warn("Could not save request geolocation information", exception);
            }
        }

        filterChain.doFilter(request, response);
    }
}
