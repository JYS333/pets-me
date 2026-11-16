package com.ruoyi.front.config;

import com.ruoyi.pets.config.PetsProperties;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class FrontWebConfig implements WebMvcConfigurer
{
    private final PetsProperties properties;

    public FrontWebConfig(PetsProperties properties)
    {
        this.properties = properties;
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry)
    {
        Path root = Path.of(properties.getMedia().getLocalRoot()).toAbsolutePath().normalize();
        try
        {
            Files.createDirectories(root);
        }
        catch (IOException e)
        {
            throw new IllegalStateException("无法创建媒体目录", e);
        }
        registry.addResourceHandler("/media/**")
                .addResourceLocations(root.toUri().toString());
    }
}
