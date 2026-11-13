package com.example.javademo.admin;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;

/**
 * Builds the admin token filter and scopes it to /admin/* only, with highest
 * precedence so it runs before any other filter.
 */
@Configuration
public class AdminSecurityConfig {

    @Bean
    public AdminAuthFilter adminAuthFilter(AdminOpsProperties properties, ObjectMapper objectMapper) {
        return new AdminAuthFilter(properties, objectMapper);
    }

    @Bean
    public FilterRegistrationBean<AdminAuthFilter> adminAuthFilterRegistration(AdminAuthFilter filter) {
        FilterRegistrationBean<AdminAuthFilter> registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/admin/*");
        registration.setOrder(Ordered.HIGHEST_PRECEDENCE);
        return registration;
    }
}
