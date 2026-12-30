package com.satmis.storage;

import org.junit.jupiter.api.Test;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;
import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

// Signing is local, so the upload URL for Cloudflare R2 can be checked without an account
class ObjectStorageTest {

    private static final StorageProperties R2 = new StorageProperties(
            URI.create("https://account.r2.cloudflarestorage.com"), "auto", "satmis-images", "access", "secret",
            "https://img.satmis.example", true, Duration.ofSeconds(2), Duration.ofSeconds(5), Duration.ofSeconds(10));

    // Every signed header must also be in the bucket's CORS rule (docs/deploy.md); a checksum header added by a
    // newer SDK would make browsers refuse the upload.
    @Test
    void presignUpload_r2Endpoint_signsOnlyHeadersAllowedByCors() {
        try (S3Presigner presigner = new StorageConfig().s3Presigner(R2)) {
            ObjectStorage storage = new ObjectStorage(null, presigner, R2);

            PresignedUpload upload = storage.presignUpload("comments/2026/12/a.pdf", "application/pdf", 1000,
                    Duration.ofMinutes(10), true);

            assertThat(upload.url())
                    .startsWith("https://account.r2.cloudflarestorage.com/satmis-images/comments/2026/12/a.pdf?")
                    .contains("%2Fauto%2Fs3%2Faws4_request")
                    .doesNotContainIgnoringCase("checksum");
            assertThat(upload.headers().keySet())
                    .containsExactlyInAnyOrder("content-type", "cache-control", "content-disposition");
        }
    }

    @Test
    void publicUrl_customDomain_hasNoBucketInPath() {
        assertThat(new ObjectStorage(null, null, R2).publicUrl("listings/2026/12/a.webp"))
                .isEqualTo("https://img.satmis.example/listings/2026/12/a.webp");
    }
}
