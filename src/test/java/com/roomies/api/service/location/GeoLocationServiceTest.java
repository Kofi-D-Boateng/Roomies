package com.roomies.api.service.location;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.roomies.api.model.external.ip2location.GeolocationInformation;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Protocol;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;

class GeoLocationServiceTest {

    @Test
    void parsesSuccessfulLookupAndSendsRequestedIp() throws Exception {
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenReturn(response(200, "{\"city_name\":\"Seattle\"}"));
        ObjectMapper mapper = mock(ObjectMapper.class);
        GeolocationInformation parsed = GeolocationInformation.builder().cityName("Seattle").build();
        when(mapper.readValue(any(InputStream.class), eq(GeolocationInformation.class))).thenReturn(parsed);
        GeoLocationService service = new GeoLocationService("api-key", mapper, client);

        GeolocationInformation result = service.reverseLookup("192.0.2.1").orElseThrow();

        assertEquals("Seattle", result.getCityName());
        verify(client).newCall(org.mockito.ArgumentMatchers.argThat(request ->
                request.url().queryParameter("ip").equals("192.0.2.1")
                        && request.url().queryParameter("key").equals("api-key")));
        assertTrue(service.apiKeyIsSet());
    }

    @Test
    void returnsEmptyForUnsuccessfulResponseAndIoFailure() throws Exception {
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        when(call.execute()).thenReturn(response(503, "{}"));
        GeoLocationService service = new GeoLocationService("api-key", new ObjectMapper(), client);
        assertEquals(Optional.empty(), service.reverseLookup("192.0.2.2"));

        when(call.execute()).thenThrow(new IOException("network unavailable"));
        assertEquals(Optional.empty(), service.reverseLookup("192.0.2.2"));
    }

    @Test
    void returnsEmptyWhenSuccessfulResponseHasNoBody() throws Exception {
        OkHttpClient client = mock(OkHttpClient.class);
        Call call = mock(Call.class);
        when(client.newCall(any(Request.class))).thenReturn(call);
        Response responseWithoutBody = mock(Response.class);
        when(responseWithoutBody.isSuccessful()).thenReturn(true);
        when(responseWithoutBody.body()).thenReturn(null);
        when(call.execute()).thenReturn(responseWithoutBody);
        ObjectMapper mapper = mock(ObjectMapper.class);
        GeoLocationService service = new GeoLocationService("api-key", mapper, client);

        assertEquals(Optional.empty(), service.reverseLookup("192.0.2.3"));
        org.mockito.Mockito.verifyNoInteractions(mapper);
    }

    @Test
    void validatesApiKeyPresence() {
        GeoLocationService missing = new GeoLocationService(null, new ObjectMapper(), new OkHttpClient());
        assertThrows(IllegalStateException.class, missing::validateApiKeyIsPresent);
        assertFalse(new GeoLocationService("  ", new ObjectMapper(), new OkHttpClient()).apiKeyIsSet());
    }

    private Response response(int status, String body) {
        Request request = new Request.Builder().url("https://example.com").build();
        return new Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(status)
                .message("response")
                .body(body == null ? null : ResponseBody.create(okhttp3.MediaType.parse("application/json"), body))
                .build();
    }
}
