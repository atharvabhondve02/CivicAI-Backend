package com.civicai.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {

    private static final String CLOUDINARY_PREFIX = "cloudinary:";

    private static final long MAX_FILE_SIZE = 5 * 1024 * 1024;

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg",
            "image/png",
            "image/webp"
    );

    private static final HttpClient HTTP_CLIENT =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .build();

    private final Path uploadDirectory;
    private final boolean cloudinaryEnabled;
    private final Cloudinary cloudinary;

    public ImageStorageService(
            @Value("${app.upload.dir:uploads}") String uploadDir,
            @Value("${cloudinary.enabled:false}") boolean cloudinaryEnabled,
            ObjectProvider<Cloudinary> cloudinaryProvider) {

        this.uploadDirectory = Paths.get(uploadDir)
                .toAbsolutePath()
                .normalize();

        this.cloudinaryEnabled = cloudinaryEnabled;
        this.cloudinary = cloudinaryProvider.getIfAvailable();

        if (cloudinaryEnabled && cloudinary == null) {
            throw new IllegalStateException(
                    "Cloudinary is enabled but not configured"
            );
        }
    }

    public String storeImage(MultipartFile image) throws IOException {

        if (image == null || image.isEmpty()) {
            return null;
        }

        if (image.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException(
                    "Image must be smaller than 5 MB"
            );
        }

        String contentType = image.getContentType();

        if (contentType == null ||
                !ALLOWED_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {

            throw new IllegalArgumentException(
                    "Only JPEG, PNG and WEBP images are allowed"
            );
        }

        String extension = getExtension(contentType);

        if (cloudinaryEnabled) {
            return storeInCloudinary(image, extension);
        }

        return storeLocally(image, extension);
    }

    private String storeLocally(
            MultipartFile image,
            String extension) throws IOException {

        Files.createDirectories(uploadDirectory);

        String fileName = UUID.randomUUID() + extension;

        Path destination = uploadDirectory.resolve(fileName).normalize();

        if (!destination.startsWith(uploadDirectory)) {
            throw new IOException("Invalid image destination");
        }

        Files.copy(image.getInputStream(), destination);

        return fileName;
    }

    private String storeInCloudinary(
            MultipartFile image,
            String extension) throws IOException {

        try {
            String publicId = "civicai/" + UUID.randomUUID();

            Map<?, ?> result = cloudinary.uploader().upload(
                    image.getBytes(),
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "type", "authenticated",
                            "public_id", publicId,
                            "asset_folder", "civicai",
                            "overwrite", false
                    )
            );

            String uploadedPublicId =
                    (String) result.get("public_id");

            String format = (String) result.get("format");

            if (uploadedPublicId == null || format == null) {
                throw new IOException(
                        "Cloudinary did not return image details"
                );
            }

            return CLOUDINARY_PREFIX +
                    uploadedPublicId + "|" + format;

        } catch (IOException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IOException(
                    "Failed to upload image to Cloudinary",
                    exception
            );
        }
    }

    public ImageContent loadImage(String imageReference)
            throws IOException {

        if (imageReference == null || imageReference.isBlank()) {
            throw new IllegalArgumentException("Invalid image reference");
        }

        if (isCloudinaryImage(imageReference)) {
            return loadFromCloudinary(imageReference);
        }

        Path imagePath = getImagePath(imageReference);

        if (!Files.exists(imagePath) ||
                !Files.isRegularFile(imagePath)) {
            throw new java.nio.file.NoSuchFileException(
                    imagePath.toString()
            );
        }

        byte[] bytes = Files.readAllBytes(imagePath);

        String contentType = Files.probeContentType(imagePath);

        if (contentType == null ||
                !contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            contentType = getContentTypeFromExtension(
                    getFileExtension(imageReference)
            );
        }

        if (contentType == null ||
                !contentType.startsWith("image/")) {
            throw new IOException("Unsupported stored image type");
        }

        return new ImageContent(bytes, contentType);
    }

    private ImageContent loadFromCloudinary(String imageReference)
            throws IOException {

        if (cloudinary == null) {
            throw new IOException("Cloudinary is not configured");
        }

        String storedValue =
                imageReference.substring(CLOUDINARY_PREFIX.length());

        int separator = storedValue.lastIndexOf('|');

        if (separator <= 0 || separator == storedValue.length() - 1) {
            throw new IOException("Invalid Cloudinary image reference");
        }

        String publicId = storedValue.substring(0, separator);
        String format = storedValue.substring(separator + 1);

        try {
            Map<String, Object> options = ObjectUtils.asMap(
                    "type", "authenticated",
                    "resource_type", "image",
                    "expires_at",
                    Instant.now().plusSeconds(60).getEpochSecond()
            );

            String downloadUrl = cloudinary.privateDownload(
                    publicId,
                    format,
                    options
            );

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(downloadUrl))
                    .timeout(Duration.ofSeconds(20))
                    .GET()
                    .build();

            HttpResponse<byte[]> response = HTTP_CLIENT.send(
                    request,
                    HttpResponse.BodyHandlers.ofByteArray()
            );

            if (response.statusCode() != 200) {
                throw new IOException(
                        "Cloudinary image retrieval failed"
                );
            }

            byte[] bytes = response.body();

            if (bytes.length == 0 || bytes.length > MAX_FILE_SIZE) {
                throw new IOException("Invalid retrieved image size");
            }

            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("");

            if (contentType.contains(";")) {
                contentType = contentType.substring(
                        0, contentType.indexOf(';')
                );
            }

            if (!contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
                contentType = getContentTypeFromExtension(format);
            }

            if (contentType == null ||
                    !contentType.startsWith("image/")) {
                throw new IOException("Invalid retrieved image type");
            }

            return new ImageContent(bytes, contentType);

        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();

            throw new IOException(
                    "Cloudinary image retrieval was interrupted",
                    exception
            );

        } catch (IOException exception) {
            throw exception;

        } catch (Exception exception) {
            throw new IOException(
                    "Unable to retrieve image from Cloudinary",
                    exception
            );
        }
    }

    public boolean isCloudinaryImage(String imageReference) {
        return imageReference != null &&
                imageReference.startsWith(CLOUDINARY_PREFIX);
    }

    public Path getImagePath(String fileName) {

        if (fileName == null || fileName.isBlank() ||
                fileName.contains("/") ||
                fileName.contains("\\") ||
                isCloudinaryImage(fileName)) {

            throw new IllegalArgumentException("Invalid image name");
        }

        Path imagePath = uploadDirectory.resolve(fileName).normalize();

        if (!imagePath.startsWith(uploadDirectory)) {
            throw new IllegalArgumentException("Invalid image path");
        }

        return imagePath;
    }

    private String getExtension(String contentType) {

        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new IllegalArgumentException(
                    "Unsupported image type"
            );
        };
    }

    private String getFileExtension(String fileName) {

        int dot = fileName.lastIndexOf('.');

        return dot >= 0 ? fileName.substring(dot + 1) : "";
    }

    private String getContentTypeFromExtension(String extension) {

        if (extension == null) {
            return null;
        }

        return switch (extension.toLowerCase(Locale.ROOT)) {
            case "jpg", "jpeg" -> "image/jpeg";
            case "png" -> "image/png";
            case "webp" -> "image/webp";
            default -> null;
        };
    }

    public record ImageContent(
            byte[] bytes,
            String contentType) {
    }
}
