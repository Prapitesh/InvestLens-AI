package com.investlens.config;

import com.investlens.service.DemoService;
import com.investlens.service.ProductCatalog;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CatalogConfiguration {

    @Bean
    ApplicationRunner initializeCatalog(ProductCatalog catalog, DemoService demo) {
        return args -> {
            catalog.seedDemoCatalog();
            demo.seed();
        };
    }
}