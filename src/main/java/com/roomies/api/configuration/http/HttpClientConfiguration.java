package com.roomies.api.configuration.http;

import okhttp3.OkHttpClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.TimeUnit;

@Configuration
public class HttpClientConfiguration {

    @Bean
    OkHttpClient httpClient(
            @Value("${roomies.http-client.connect-timeout-ms:10000}") long connectTimeoutMillis,
            @Value("${roomies.http-client.read-timeout-ms:30000}") long readTimeoutMillis,
            @Value("${roomies.http-client.write-timeout-ms:30000}") long writeTimeoutMillis,
            @Value("${roomies.http-client.call-timeout-ms:60000}") long callTimeoutMillis) {
        return new OkHttpClient.Builder()
                .connectTimeout(connectTimeoutMillis, TimeUnit.MILLISECONDS)
                .readTimeout(readTimeoutMillis, TimeUnit.MILLISECONDS)
                .writeTimeout(writeTimeoutMillis, TimeUnit.MILLISECONDS)
                .callTimeout(callTimeoutMillis, TimeUnit.MILLISECONDS)
                .build();
    }
}
