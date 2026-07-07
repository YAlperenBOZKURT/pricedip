package com.pricedip;

import com.pricedip.config.PriceDipProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(PriceDipProperties.class)
public class PriceDipApplication {

    public static void main(String[] args) {
        SpringApplication.run(PriceDipApplication.class, args);
    }
}
