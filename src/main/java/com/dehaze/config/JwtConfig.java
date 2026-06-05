package com.dehaze.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "dehaze.jwt")
@Getter
@Setter
public class JwtConfig {
    private String secret;
    private long accessTokenExpiryMs = 86_400_000;       // 15 minutes
    private long refreshTokenExpiryMs = 2_592_000_000L; // 30 days
}
