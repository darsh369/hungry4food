package com.sapient.hffmerchantservice.storage;

import com.amazonaws.services.s3.AmazonS3;
import com.amazonaws.services.s3.AmazonS3ClientBuilder;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.sapient.hffmerchantservice.web.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;

/**
 * Streams images straight to S3 (nothing is written to local disk).
 * Credentials come from the default AWS chain: env vars, ~/.aws, or the EC2/EKS IAM role.
 * The bucket (or a CloudFront distribution in front of it) must allow public reads of objects.
 */
@Component
@ConditionalOnProperty(name = "app.storage.type", havingValue = "s3")
public class S3ImageStorage implements ImageStorage {

    private final AmazonS3 s3;
    private final String bucket;

    public S3ImageStorage(@Value("${app.storage.s3-bucket}") String bucket,
                          @Value("${app.storage.aws-region}") String region) {
        if (bucket == null || bucket.isBlank()) {
            throw new IllegalStateException("S3_BUCKET must be set when STORAGE_TYPE=s3");
        }
        this.bucket = bucket;
        this.s3 = AmazonS3ClientBuilder.standard().withRegion(region).build();
    }

    @Override
    public String store(MultipartFile file) {
        String key = "images/" + ImageValidator.validateAndName(file);
        ObjectMetadata meta = new ObjectMetadata();
        meta.setContentLength(file.getSize());
        meta.setContentType(file.getContentType());
        try (InputStream in = file.getInputStream()) {
            s3.putObject(bucket, key, in, meta);
        } catch (IOException | RuntimeException e) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "UPLOAD_FAILED", "Could not upload the image");
        }
        return s3.getUrl(bucket, key).toString();
    }
}
