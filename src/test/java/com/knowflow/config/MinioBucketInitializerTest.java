package com.knowflow.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MinioBucketInitializerTest {

    @Mock
    private MinioClient minioClient;

    @InjectMocks
    private MinioBucketInitializer initializer;

    @Test
    void createsBucketWhenMissing() throws Exception {
        ReflectionTestUtils.setField(initializer, "bucketName", "uploads");
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(false);

        initializer.run();

        verify(minioClient).makeBucket(any(MakeBucketArgs.class));
    }

    @Test
    void skipsCreationWhenBucketAlreadyExists() throws Exception {
        ReflectionTestUtils.setField(initializer, "bucketName", "uploads");
        when(minioClient.bucketExists(any(BucketExistsArgs.class))).thenReturn(true);

        initializer.run();

        verify(minioClient, never()).makeBucket(any(MakeBucketArgs.class));
    }
}
