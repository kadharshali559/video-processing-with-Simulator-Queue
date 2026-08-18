package com.mca.video.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC Configuration class that registers interceptors (like authentication guards)
 * into Spring MVC's request handling pipeline.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Autowired
    private AuthInterceptor authInterceptor;

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // Apply authentication rules globally across App and Admin modules
        registry.addInterceptor(authInterceptor)
                .addPathPatterns("/app/**", "/admin/**");
    }
}
