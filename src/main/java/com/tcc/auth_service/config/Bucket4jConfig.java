package com.prueba.tareas.configuration;
import io.github.bucket4j.Bandwidth;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.BucketConfiguration;
import io.github.bucket4j.Refill;
import io.github.bucket4j.distributed.proxy.ProxyManager;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Configuration
public class Bucket4jConfig {

    @Bean
    public Bandwidth bandwidth() {
        // 3 solicitudes cada hora por usuario
        return Bandwidth.classic(5, Refill.intervally(5, Duration.ofHours(1)));
    }
    // Configuración base del bucket (3 solicitudes por hora)
    @Bean
    public BucketConfiguration bucketConfiguration() {
        return BucketConfiguration.builder()
                .addLimit(Bandwidth.builder()
                        .capacity(5)
                        .refillIntervally(5, Duration.ofHours(1))
                        .build())
                .build();
    }



    // Almacenamiento en memoria (para producción considera Caffeine o Guava Cache)
    @Bean
    public Map<String, Bucket> bucketsCache() {
        return new ConcurrentHashMap<>();
    }
}
