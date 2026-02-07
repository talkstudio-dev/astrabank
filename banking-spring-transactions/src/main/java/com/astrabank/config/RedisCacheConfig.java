package com.astrabank.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.serializer.StringRedisSerializer;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

/**
 * Redis Cache Configuration
 * 
 * Configures multi-level caching with different TTLs per cache region
 */
@Configuration
@EnableCaching
public class RedisCacheConfig {

    /**
     * Configure cache manager with custom TTLs for different cache regions
     */
    @Bean
    public CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
        // Configure JSON serialization for Redis values
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        
        GenericJackson2JsonRedisSerializer serializer = 
            new GenericJackson2JsonRedisSerializer(objectMapper);

        // Default cache configuration
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration
            .defaultCacheConfig()
            .entryTtl(Duration.ofMinutes(10)) // Default TTL: 10 minutes
            .serializeKeysWith(
                RedisSerializationContext.SerializationPair.fromSerializer(
                    new StringRedisSerializer()
                )
            )
            .serializeValuesWith(
                RedisSerializationContext.SerializationPair.fromSerializer(serializer)
            )
            .disableCachingNullValues(); // Don't cache null values

        // Custom TTL configurations for different cache regions
        Map<String, RedisCacheConfiguration> cacheConfigurations = new HashMap<>();
        
        // Account data - 5 minutes TTL (frequently updated)
        cacheConfigurations.put("accounts", 
            defaultConfig.entryTtl(Duration.ofMinutes(5)));
        
        cacheConfigurations.put("accounts-with-customer", 
            defaultConfig.entryTtl(Duration.ofMinutes(5)));
        
        // Balance - 3 minutes TTL (very frequently updated)
        cacheConfigurations.put("account-balances", 
            defaultConfig.entryTtl(Duration.ofMinutes(3)));
        
        // Customer data - 10 minutes TTL (rarely updated)
        cacheConfigurations.put("customers", 
            defaultConfig.entryTtl(Duration.ofMinutes(10)));
        
        // Transactions - 3 minutes TTL
        cacheConfigurations.put("transactions", 
            defaultConfig.entryTtl(Duration.ofMinutes(3)));

        return RedisCacheManager.builder(connectionFactory)
            .cacheDefaults(defaultConfig)
            .withInitialCacheConfigurations(cacheConfigurations)
            .transactionAware() // Enable transaction-aware caching
            .build();
    }
}
