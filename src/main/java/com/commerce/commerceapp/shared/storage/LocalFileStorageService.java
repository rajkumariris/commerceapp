package com.commerce.commerceapp.shared.storage;

import com.commerce.commerceapp.shared.exception.BadRequestException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.UUID;

@Service
public class LocalFileStorageService {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageService.class);
    private static final String PRODUCTS_SUBDIR = "products";
    private static final String PUBLIC_PRODUCTS_PREFIX = "/uploads/products/";
    private static final Map<String, String> ALLOWED_IMAGE_TYPES = Map.of(
            "image/jpeg", ".jpg",
            "image/jpg", ".jpg",
            "image/png", ".png",
            "image/webp", ".webp",
            "image/gif", ".gif");

    private final Path rootLocation;
    private final Path productsLocation;
    private final long maxImageSizeBytes;

    public LocalFileStorageService(StorageProperties properties) {
        this.rootLocation = Paths.get(properties.localDir()).toAbsolutePath().normalize();
        this.productsLocation = this.rootLocation.resolve(PRODUCTS_SUBDIR).normalize();
        this.maxImageSizeBytes = properties.maxImageSizeBytes();
        try {
            Files.createDirectories(this.productsLocation);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not initialize local storage directory: " + this.productsLocation,
                    ex);
        }
    }

    public String storeProductImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("EMPTY_FILE", "Image file must not be empty");
        }
        if (file.getSize() > maxImageSizeBytes) {
            throw new BadRequestException("FILE_TOO_LARGE", "Image file exceeds maximum allowed size");
        }

        String contentType = file.getContentType();
        String extension = contentType == null ? null : ALLOWED_IMAGE_TYPES.get(contentType.toLowerCase());
        if (extension == null) {
            throw new BadRequestException("UNSUPPORTED_FILE_TYPE",
                    "Only JPEG, PNG, WebP, and GIF images are supported");
        }

        String filename = UUID.randomUUID() + extension;
        Path destination = productsLocation.resolve(filename).normalize();
        if (!destination.startsWith(productsLocation)) {
            throw new BadRequestException("INVALID_FILE_PATH", "Invalid destination path");
        }

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to store uploaded image", ex);
        }

        return PUBLIC_PRODUCTS_PREFIX + filename;
    }

    public void deleteIfLocalUpload(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(PUBLIC_PRODUCTS_PREFIX)) {
            return;
        }
        String filename = imageUrl.substring(PUBLIC_PRODUCTS_PREFIX.length());
        if (filename.isBlank() || filename.contains("/") || filename.contains("\\")) {
            return;
        }

        Path target = productsLocation.resolve(filename).normalize();
        if (!target.startsWith(productsLocation)) {
            return;
        }

        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            log.warn("Failed to delete local image file {}", target, ex);
        }
    }

    public Path getRootLocation() {
        return rootLocation;
    }
}
