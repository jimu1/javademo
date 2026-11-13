package com.example.javademo.proxy;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Builds the proxy API key filter and scopes it to /api/proxy/* only.
 */
@Configuration
public class ProxySecurityConfig {

    @Bean
    public ProxyApiKeyFilter proxyApiKeyFilter(ProxyProperties properties, ObjectMapper objectMapper) {
        return new ProxyApiKeyFilter(properties, objectMapper);
    }

    @Bean
    public FilterRegistrationBean<ProxyApiKeyFilter> proxyApiKeyFilterRegistration(ProxyApiKeyFilter filter) {
        FilterRegistrationBean<ProxyApiKeyFilter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/api/proxy/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
