package com.example.safety.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.nio.file.Path;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Value("${app.storage.upload-dir:./uploads}")
    private String uploadDir;

    @Value("${app.ai.image-dir:./ai_image}")
    private String aiImageDir;

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        String location = Path.of(uploadDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/uploads/**").addResourceLocations(location.endsWith("/") ? location : location + "/");
        String imageLocation = Path.of(aiImageDir).toAbsolutePath().normalize().toUri().toString();
        registry.addResourceHandler("/ai-image/**")
                .addResourceLocations(imageLocation.endsWith("/") ? imageLocation : imageLocation + "/");
    }
}