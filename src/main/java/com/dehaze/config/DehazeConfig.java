package com.dehaze.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "dehaze")
@Getter
@Setter
public class DehazeConfig {

    private Embedding embedding = new Embedding();
    private Monitoring monitoring = new Monitoring();
    private RateLimit rateLimit = new RateLimit();
    private Trial trial = new Trial();
    private Giveaway giveaway = new Giveaway();

    @Getter
    @Setter
    public static class Embedding {
        private String provider = "mock";
        private int dimension = 1536;
    }

    @Getter
    @Setter
    public static class Monitoring {
        private String mode = "usagestats";
    }

    @Getter
    @Setter
    public static class RateLimit {
        private int authRequestsPerMinute = 5;
        private int apiRequestsPerMinute = 100;
        private int recommendRequestsPerMinute = 20;
    }

    @Getter
    @Setter
    public static class Trial {
        private int durationDays = 10;
    }

    @Getter
    @Setter
    public static class Giveaway {
        private int percentileThreshold = 95;
    }
}
