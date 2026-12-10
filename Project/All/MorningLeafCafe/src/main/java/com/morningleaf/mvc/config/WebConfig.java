package com.morningleaf.mvc.config;

import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final AppSettings settings;
    private final PhoneRequiredInterceptor phoneRequiredInterceptor;

    public WebConfig(AppSettings settings, PhoneRequiredInterceptor phoneRequiredInterceptor) {
        this.settings = settings;
        this.phoneRequiredInterceptor = phoneRequiredInterceptor;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(settings.getUploadDir()).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(location.endsWith("/") ? location : location + "/");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(phoneRequiredInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/profile", "/profile/**",
                        "/logout", "/login", "/register",
                        "/verify-pending", "/verify-email", "/resend-verification",
                        "/oauth2/**", "/login/oauth2/**",
                        "/error", "/error/**",
                        "/payment/payos/webhook",
                        "/css/**", "/js/**", "/images/**", "/videos/**", "/uploads/**",
                        "/favicon.ico"
                );
    }
}
