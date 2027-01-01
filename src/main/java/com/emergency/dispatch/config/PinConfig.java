package com.emergency.dispatch.config;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/** The paths that need the dispatcher PIN. Everything else is open or protected by a link token. */
@Configuration
@RequiredArgsConstructor
public class PinConfig implements WebMvcConfigurer {

    private final PinInterceptor pinInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(pinInterceptor).addPathPatterns(
                "/api/dispatcher/**",
                "/api/requests/**",
                "/api/assignments/**",
                "/api/volunteers/**",
                "/api/hubs/**",
                "/api/mock/**");
    }
}
