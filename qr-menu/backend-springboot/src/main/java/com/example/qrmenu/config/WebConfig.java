package com.example.qrmenu.config;

import com.example.qrmenu.security.JwtInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Configuration
public class WebConfig implements WebMvcConfigurer {

    private final JwtInterceptor jwtInterceptor;
    private final String uploadDir;
    private final String corsOrigins;

    public WebConfig(JwtInterceptor jwtInterceptor,
                     @Value("${app.upload-dir}") String uploadDir,
                     @Value("${app.cors-origins}") String corsOrigins) {
        this.jwtInterceptor = jwtInterceptor;
        this.uploadDir = uploadDir;
        this.corsOrigins = corsOrigins;
    }

    /** Le jeton est exigé partout SAUF sur ces routes publiques. */
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(jwtInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns("/auth/login", "/auth/register", "/cafes/**", "/uploads/**", "/health", "/error");
    }

    /** Autorise la page client React (autre port) à appeler l'API : localhost et réseau local pendant le développement. */
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> patterns = new ArrayList<>(List.of(
                "http://localhost:*", "http://127.0.0.1:*",
                "http://192.168.*.*:*", "http://10.*.*.*:*", "http://172.*.*.*:*"));
        patterns.addAll(Arrays.stream(corsOrigins.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
        registry.addMapping("/**")
                .allowedOriginPatterns(patterns.toArray(new String[0]))
                .allowedMethods("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
                .allowedHeaders("*");
    }

    /** Les images envoyées par le gérant sont servies sur /uploads/... */
    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        File dir = new File(uploadDir).getAbsoluteFile();
        dir.mkdirs();
        registry.addResourceHandler("/uploads/**").addResourceLocations(dir.toURI().toString());
    }
}
