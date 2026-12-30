package io.github.arthursouto.claraapi.identity.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import java.util.stream.Stream;

/** Credentials of the S3 compatible storage. All four, or none. */
@ConfigurationProperties("clara.storage")
public record StorageProperties(String endpoint, String bucket, String accessKeyId, String secretAccessKey) {

    public boolean configured() {
        long filled = Stream.of(endpoint, bucket, accessKeyId, secretAccessKey)
                .filter(value -> value != null && !value.isBlank())
                .count();
        if (filled != 0 && filled != 4) {
            throw new IllegalStateException("Set all the CLARA_R2_* variables, or none of them");
        }
        return filled == 4;
    }

    @Override
    public String toString() {
        return "StorageProperties[bucket=" + bucket + "]";
    }
}
