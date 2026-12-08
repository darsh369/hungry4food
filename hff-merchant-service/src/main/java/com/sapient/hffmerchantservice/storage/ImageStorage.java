package com.sapient.hffmerchantservice.storage;

import org.springframework.web.multipart.MultipartFile;

public interface ImageStorage {
    /** Stores a validated image and returns the URL the browser should use to load it. */
    String store(MultipartFile file);
}
