package com.whaa.knowledge.config;

import io.minio.MinioClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class InfrastructureConfig {
    @Bean
    MinioClient minioClient(AppProperties p) {
        return MinioClient.builder().endpoint(p.minio().endpoint()).credentials(p.minio().accessKey(), p.minio().secretKey()).build();
    }
}

