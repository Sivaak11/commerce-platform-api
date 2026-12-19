package com.commerce.config;

import com.commerce.service.CatalogImportService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@Order(10)
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.catalog.import-on-startup", havingValue = "true", matchIfMissing = true)
public class CatalogImportRunner implements CommandLineRunner {

    private final CatalogImportService catalogImportService;

    @Value("${app.catalog.seed-path:../database/catalog_seed/catalog_seed_5000.json.gz}")
    private String seedPath;

    @Value("${app.catalog.force-reimport:false}")
    private boolean forceReimport;

    @Override
    public void run(String... args) {
        catalogImportService.importIfNeeded(seedPath, forceReimport);
    }
}
