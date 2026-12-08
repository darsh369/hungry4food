package com.sapient.hffmerchantservice.storage;

import com.sapient.hffmerchantservice.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Pattern;

/** Default storage: a local folder (a Docker volume in docker-compose). Images are served by ImageController. */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "local", matchIfMissing = true)
public class LocalImageStorage implements ImageStorage {

    public static final String URL_PREFIX = "/api/v1/merchant/images/";
    private static final Pattern SAFE_NAME = Pattern.compile("^[0-9a-f\\-]{36}\\.(jpg|png|webp)$");

    private final Path dir;

    public LocalImageStorage(@Value("${app.storage.local-dir}") String dir) throws IOException {
        this.dir = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(this.dir);
    }

    @Override
    public String store(MultipartFile file) {
        String name = ImageValidator.validateAndName(file);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, dir.resolve(name));
        } catch (IOException e) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "UPLOAD_FAILED", "Could not save the image");
        }
        return URL_PREFIX + name;
    }

    /** Only names we generated are accepted, so "../" tricks cannot read other files. */
    public Optional<Path> find(String name) {
        if (name == null || !SAFE_NAME.matcher(name).matches()) {
            return Optional.empty();
        }
        Path path = dir.resolve(name).normalize();
        return path.startsWith(dir) && Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
    }
}
