package io.github.arthursouto.claraapi.identity.infrastructure.adapter.out.storage;

import io.github.arthursouto.claraapi.identity.application.port.out.PhotoStorage;
import io.github.arthursouto.claraapi.shared.domain.exceptions.StorageUnavailableException;
import io.github.arthursouto.claraapi.identity.domain.model.ProfilePhoto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import java.util.Optional;

/** Any S3 compatible storage; Cloudflare R2 in this project. */
public class S3PhotoStorage implements PhotoStorage {

    private static final Logger LOGGER = LoggerFactory.getLogger(S3PhotoStorage.class);

    private final S3Client client;
    private final String bucket;

    public S3PhotoStorage(S3Client client, String bucket) {
        this.client = client;
        this.bucket = bucket;
    }

    @Override
    public void put(String key, ProfilePhoto photo) {
        try {
            client.putObject(
                    request -> request.bucket(bucket).key(key).contentType(photo.contentType()),
                    RequestBody.fromBytes(photo.content()));
        } catch (SdkException exception) {
            throw unavailable("store", exception);
        }
    }

    @Override
    public Optional<byte[]> get(String key) {
        try {
            return Optional.of(client.getObjectAsBytes(request -> request.bucket(bucket).key(key)).asByteArray());
        } catch (NoSuchKeyException exception) {
            return Optional.empty();
        } catch (SdkException exception) {
            throw unavailable("read", exception);
        }
    }

    @Override
    public void discard(String key) {
        try {
            client.deleteObject(request -> request.bucket(bucket).key(key));
        } catch (SdkException exception) {
            LOGGER.warn("Could not delete the file {}: {}", key, exception.getMessage());
        }
    }

    private static StorageUnavailableException unavailable(String action, SdkException exception) {
        LOGGER.error("Could not {} a file in the storage", action, exception);
        return new StorageUnavailableException();
    }
}
