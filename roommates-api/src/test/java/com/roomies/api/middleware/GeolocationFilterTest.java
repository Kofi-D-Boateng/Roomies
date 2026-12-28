package com.roomies.api.middleware;

import com.roomies.api.model.external.ip2location.GeolocationInformation;
import com.roomies.api.repository.mongo.RoommateRepository;
import com.roomies.api.service.location.GeoLocationService;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GeolocationFilterTest {

    @Test
    void looksUpAndStoresUnknownIpWithTheRequestUserAgent() throws Exception {
        RoommateRepository repository = mock(RoommateRepository.class);
        GeoLocationService geoLocationService = mock(GeoLocationService.class);
        GeolocationFilter filter = new GeolocationFilter(repository, geoLocationService);
        GeolocationInformation information = GeolocationInformation.builder().ip("192.0.2.10").build();
        when(repository.findByIp("192.0.2.10")).thenReturn(Optional.empty());
        when(geoLocationService.reverseLookup("192.0.2.10")).thenReturn(Optional.of(information));
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        request.addHeader("User-Agent", "RoomiesTest/1.0");
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        assertEquals(Set.of("RoomiesTest/1.0"), information.getUserAgents());
        verify(repository).save(information);
        assertEquals(request, filterChain.getRequest());
    }

    @Test
    void skipsLookupWhenIpIsAlreadyStoredAndContinuesTheChain() throws Exception {
        RoommateRepository repository = mock(RoommateRepository.class);
        GeoLocationService geoLocationService = mock(GeoLocationService.class);
        GeolocationFilter filter = new GeolocationFilter(repository, geoLocationService);
        when(repository.findByIp("192.0.2.10"))
                .thenReturn(Optional.of(GeolocationInformation.builder().ip("192.0.2.10").build()));
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        verify(geoLocationService, never()).reverseLookup("192.0.2.10");
        assertEquals(request, filterChain.getRequest());
    }

    @Test
    void continuesWhenTheLookupDoesNotReturnGeolocationData() throws Exception {
        RoommateRepository repository = mock(RoommateRepository.class);
        GeoLocationService geoLocationService = mock(GeoLocationService.class);
        GeolocationFilter filter = new GeolocationFilter(repository, geoLocationService);
        when(repository.findByIp("192.0.2.10")).thenReturn(Optional.empty());
        when(geoLocationService.reverseLookup("192.0.2.10")).thenReturn(Optional.empty());
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        verify(repository, never()).save(org.mockito.ArgumentMatchers.any(GeolocationInformation.class));
        assertEquals(request, filterChain.getRequest());
    }

    @Test
    void continuesWhenGeolocationPersistenceFails() throws Exception {
        RoommateRepository repository = mock(RoommateRepository.class);
        GeoLocationService geoLocationService = mock(GeoLocationService.class);
        GeolocationFilter filter = new GeolocationFilter(repository, geoLocationService);
        GeolocationInformation information = GeolocationInformation.builder().ip("192.0.2.10").build();
        when(repository.findByIp("192.0.2.10")).thenReturn(Optional.empty());
        when(geoLocationService.reverseLookup("192.0.2.10")).thenReturn(Optional.of(information));
        org.mockito.Mockito.doThrow(new DataAccessResourceFailureException("database unavailable"))
                .when(repository).save(information);
        MockHttpServletRequest request = requestFrom("192.0.2.10");
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        assertEquals(request, filterChain.getRequest());
    }

    @Test
    void continuesWithoutLookupWhenTheRequestHasNoIpAddress() throws Exception {
        RoommateRepository repository = mock(RoommateRepository.class);
        GeoLocationService geoLocationService = mock(GeoLocationService.class);
        GeolocationFilter filter = new GeolocationFilter(repository, geoLocationService);
        MockHttpServletRequest request = requestFrom(null);
        MockFilterChain filterChain = new MockFilterChain();

        filter.doFilter(request, new MockHttpServletResponse(), filterChain);

        verify(repository, never()).findByIp(org.mockito.ArgumentMatchers.any());
        verify(geoLocationService, never()).reverseLookup(org.mockito.ArgumentMatchers.any());
        assertEquals(request, filterChain.getRequest());
    }

    private MockHttpServletRequest requestFrom(String ip) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(ip);
        return request;
    }
}
