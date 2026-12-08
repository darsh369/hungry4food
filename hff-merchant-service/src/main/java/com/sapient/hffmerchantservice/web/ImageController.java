package com.sapient.hffmerchantservice.web;

import com.sapient.hffmerchantservice.storage.LocalImageStorage;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

/** Serves images saved by LocalImageStorage. Not used when STORAGE_TYPE=s3. */
@RestController
@RequestMapping("/api/v1/merchant/images")
public class ImageController {

    private final ObjectProvider<LocalImageStorage> storage;

    public ImageController(ObjectProvider<LocalImageStorage> storage) {
        this.storage = storage;
    }

    @GetMapping("/{name}")
    public ResponseEntity<Resource> image(@PathVariable String name) {
        LocalImageStorage local = storage.getIfAvailable();
        if (local == null) {
            return ResponseEntity.notFound().build();
        }
        return local.find(name)
                .<ResponseEntity<Resource>>map(path -> {
                    Resource resource = new FileSystemResource(path);
                    MediaType type = MediaTypeFactory.getMediaType(resource).orElse(MediaType.APPLICATION_OCTET_STREAM);
                    return ResponseEntity.ok()
                            .contentType(type)
                            .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                            .body(resource);
                })
                .orElse(ResponseEntity.notFound().build());
    }
}
