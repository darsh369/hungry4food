package com.sapient.hffmerchantservice.storage;

import com.sapient.hffmerchantservice.web.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.UUID;

/** Accepts only real JPEG / PNG / WEBP files (checked by their first bytes, not just the header). */
public final class ImageValidator {

    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final Map<String, String> EXTENSIONS = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp");

    private ImageValidator() {
    }

    /** Returns a fresh, safe file name such as "3f2a...e1.png". The uploaded name is never used. */
    public static String validateAndName(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw bad("The image is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE", "Images must be 5 MB or smaller");
        }
        String ext = EXTENSIONS.get(file.getContentType());
        if (ext == null || !magicBytesMatch(file, ext)) {
            throw bad("Only JPEG, PNG or WEBP images are allowed");
        }
        return UUID.randomUUID() + "." + ext;
    }

    private static boolean magicBytesMatch(MultipartFile file, String ext) {
        byte[] h = new byte[12];
        try (InputStream in = file.getInputStream()) {
            if (in.readNBytes(h, 0, h.length) < 12) {
                return false;
            }
        } catch (IOException e) {
            return false;
        }
        return switch (ext) {
            case "jpg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case "png" -> (h[0] & 0xFF) == 0x89 && h[1] == 'P' && h[2] == 'N' && h[3] == 'G';
            case "webp" -> h[0] == 'R' && h[1] == 'I' && h[2] == 'F' && h[3] == 'F'
                    && h[8] == 'W' && h[9] == 'E' && h[10] == 'B' && h[11] == 'P';
            default -> false;
        };
    }

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_IMAGE", message);
    }
}
