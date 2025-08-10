package com.open.config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * @version 1.0
 * @Author 嘉平十二
 * @Date 2024/7/1 11:05
 * @注释
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {
    @Override
    public void addCorsMappings(CorsRegistry registry) {
        registry.addMapping("/**") // 匹配所有路径
                //.allowedOrigins("http://114.115.165.12:8080","http://localhost:4000","http://localhost:4001","http://localhost:8080") // 允许来自指定前端地址的请求
                .allowedOrigins("*") // 允许来自所有地址的请求
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS") // 允许的请求方法
                .allowedHeaders("*") // 允许的请求头
                .allowCredentials(false); // 允许发送凭证（如 cookies）
    }
}
