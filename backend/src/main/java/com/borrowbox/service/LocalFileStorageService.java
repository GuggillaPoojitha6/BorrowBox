package com.borrowbox.service;

import com.borrowbox.exception.BadRequestException;
import com.borrowbox.exception.ResourceNotFoundException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class LocalFileStorageService implements FileStorageService {

    private static final Set<String> ALLOWED_FOLDERS = Set.of("products", "profiles", "disputes");
    private static final Map<String, String> ALLOWED_MIME_TO_EXT = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/webp", "webp",
            "image/gif", "gif"
    );
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");

    private final Path rootLocation;
    private final long maxFileSizeBytes;

    public LocalFileStorageService(
            @Value("${borrowbox.storage.upload-dir}") String uploadDir,
            @Value("${borrowbox.storage.max-file-size-bytes:5242880}") long maxFileSizeBytes) {
        this.rootLocation = Paths.get(uploadDir).toAbsolutePath().normalize();
        this.maxFileSizeBytes = maxFileSizeBytes;
        try {
            Files.createDirectories(this.rootLocation);
        } catch (IOException e) {
            throw new IllegalStateException("Could not initialize upload storage directory", e);
        }
    }

    @Override
    public String storeImage(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file cannot be empty");
        }
        if (!ALLOWED_FOLDERS.contains(folder)) {
            throw new BadRequestException("Unsupported upload folder");
        }
        if (file.getSize() > maxFileSizeBytes) {
            throw new BadRequestException("Image file exceeds maximum allowed size of 5 MB");
        }

        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase() : "";
        String originalFilename = StringUtils.cleanPath(file.getOriginalFilename() != null ? file.getOriginalFilename() : "");
        String ext = extractExtension(originalFilename);

        if (!ALLOWED_MIME_TO_EXT.containsKey(contentType) || !ALLOWED_EXTENSIONS.contains(ext)) {
            throw new BadRequestException("Invalid image format. Allowed formats: JPG, JPEG, PNG, WEBP, GIF");
        }

        String normalizedExt = ALLOWED_MIME_TO_EXT.get(contentType);
        String uniqueFilename = UUID.randomUUID() + "." + normalizedExt;

        try {
            Path targetFolder = this.rootLocation.resolve(folder).normalize();
            Files.createDirectories(targetFolder);
            Path destination = targetFolder.resolve(uniqueFilename).normalize();
            if (!destination.startsWith(targetFolder)) {
                throw new BadRequestException("Invalid file path");
            }
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
            }
            return "/api/files/" + folder + "/" + uniqueFilename;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store uploaded image", e);
        }
    }

    @Override
    public Resource loadImageAsResource(String folder, String filename) {
        if (!ALLOWED_FOLDERS.contains(folder) || filename.contains("..")) {
            throw new BadRequestException("Invalid file path");
        }
        try {
            Path filePath = this.rootLocation.resolve(folder).resolve(filename).normalize();
            if (!filePath.startsWith(this.rootLocation.resolve(folder))) {
                throw new BadRequestException("Invalid file path");
            }
            Resource resource = new UrlResource(filePath.toUri());
            if (!resource.exists() || !resource.isReadable()) {
                throw new ResourceNotFoundException("File not found");
            }
            return resource;
        } catch (MalformedURLException e) {
            throw new ResourceNotFoundException("File not found");
        }
    }

    @Override
    public void deleteImageIfLocal(String fileUrl) {
        if (fileUrl == null || !fileUrl.startsWith("/api/files/")) {
            return;
        }
        String remainder = fileUrl.substring("/api/files/".length());
        String[] parts = remainder.split("/", 2);
        if (parts.length != 2 || !ALLOWED_FOLDERS.contains(parts[0]) || parts[1].contains("..")) {
            return;
        }
        try {
            Path target = this.rootLocation.resolve(parts[0]).resolve(parts[1]).normalize();
            if (target.startsWith(this.rootLocation)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ignored) {
            // Best-effort cleanup
        }
    }

    private String extractExtension(String filename) {
        int idx = filename.lastIndexOf('.');
        if (idx < 0 || idx == filename.length() - 1) {
            return "";
        }
        return filename.substring(idx + 1).toLowerCase();
    }
}
