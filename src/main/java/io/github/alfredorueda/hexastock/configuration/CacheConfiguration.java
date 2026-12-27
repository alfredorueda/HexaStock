package io.github.alfredorueda.hexastock.configuration;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * Switches on Spring's cache support, so {@code @Cacheable} methods are cached.
 *
 * <p>The cache itself (Caffeine, the {@code stockPrices} cache, 5-minute expiry) is
 * configured in {@code application.properties}. The real stock price providers use it
 * to avoid asking the external API for the same quote again and again.</p>
 */
@Configuration
@EnableCaching
public class CacheConfiguration {
}
