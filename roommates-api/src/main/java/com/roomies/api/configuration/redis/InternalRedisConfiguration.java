package com.roomies.api.configuration.redis;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.connection.RedisClusterConfiguration;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisConfiguration;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceClientConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.connection.lettuce.RedisCredentialsProviderFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

import io.lettuce.authx.TokenBasedRedisCredentialsProvider;
import io.lettuce.core.ClientOptions;
import io.lettuce.core.cluster.ClusterClientOptions;
import redis.clients.authentication.core.TokenAuthConfig;
import redis.clients.authentication.entraid.EntraIDTokenAuthConfigBuilder;
import redis.clients.authentication.entraid.ManagedIdentityInfo.UserManagedIdentityType;

@Configuration
@EnableCaching
public class InternalRedisConfiguration {
    private static final String REDIS_SCOPE = "https://redis.azure.com/.default";

    @Bean
    @ConditionalOnProperty(prefix = "roomies.redis", name = "environment", havingValue = "local")
    RedisConnectionFactory localRedisConnectionFactory(
            @Value("${spring.data.redis.host}") String host,
            @Value("${spring.data.redis.port}") int port) {
        return new LettuceConnectionFactory(new RedisStandaloneConfiguration(host, port));
    }

    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(prefix = "roomies.redis", name = "environment", havingValue = "cloud")
    TokenBasedRedisCredentialsProvider redisCredentialsProvider(
            @Value("${roomies.redis.azure.managed-identity-client-id:}") String managedIdentityClientId)
            throws Exception {
        try (EntraIDTokenAuthConfigBuilder builder = EntraIDTokenAuthConfigBuilder.builder()) {
            builder.scopes(Set.of(REDIS_SCOPE));
            if (StringUtils.hasText(managedIdentityClientId)) {
                builder.userAssignedManagedIdentity(UserManagedIdentityType.CLIENT_ID, managedIdentityClientId);
            } else {
                builder.systemAssignedManagedIdentity();
            }
            TokenAuthConfig authConfig = builder.build();
            return TokenBasedRedisCredentialsProvider.create(authConfig);
        }
    }

    @Bean
    @ConditionalOnProperty(prefix = "roomies.redis", name = "environment", havingValue = "cloud")
    RedisConnectionFactory cloudRedisConnectionFactory(
            @Value("${roomies.redis.azure.host:}") String host,
            @Value("${roomies.redis.azure.port:10000}") int port,
            RedisCredentialsProviderFactory credentialsProviderFactory) {
        Assert.hasText(host, "roomies.redis.azure.host must be configured for cloud Redis");
        RedisClusterConfiguration clusterConfiguration = new RedisClusterConfiguration(List.of(host + ":" + port));
        ClusterClientOptions clientOptions = ClusterClientOptions.builder()
                .reauthenticateBehavior(ClientOptions.ReauthenticateBehavior.ON_NEW_CREDENTIALS)
                .build();
        LettuceClientConfiguration clientConfiguration = LettuceClientConfiguration.builder()
                .useSsl()
                .and()
                .redisCredentialsProviderFactory(credentialsProviderFactory)
                .clientOptions(clientOptions)
                .build();
        return new LettuceConnectionFactory(clusterConfiguration, clientConfiguration);
    }

    @Bean
    @ConditionalOnProperty(prefix = "roomies.redis", name = "environment", havingValue = "cloud")
    RedisCredentialsProviderFactory redisCredentialsProviderFactory(
            TokenBasedRedisCredentialsProvider credentialsProvider) {
        return new RedisCredentialsProviderFactory() {
            @Override
            public TokenBasedRedisCredentialsProvider createCredentialsProvider(
                    RedisConfiguration redisConfiguration) {
                return credentialsProvider;
            }
        };
    }

    @Bean
    RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }
}
