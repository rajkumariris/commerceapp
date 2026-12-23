package com.commerce.commerceapp.shared.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage")
public record StorageProperties(
        String localDir,
        long maxImageSizeBytes
) {
    public StorageProperties {
        if (localDir == null || localDir.isBlank()) {
            localDir = "./uploads";
        }
        if (maxImageSizeBytes <= 0) {
            maxImageSizeBytes = 5L * 1024 * 1024;
        }
    }
}

