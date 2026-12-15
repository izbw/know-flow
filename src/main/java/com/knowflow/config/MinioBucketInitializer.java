package com.knowflow.config;

import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 启动时确保 MinIO 默认存储桶存在，避免全新环境因未手动建桶导致上传或启动导入失败。
 */
@Component
@Order(1)
@ConditionalOnProperty(name = "minio.init-bucket", havingValue = "true", matchIfMissing = true)
public class MinioBucketInitializer implements CommandLineRunner {

    private static final Logger logger = LoggerFactory.getLogger(MinioBucketInitializer.class);

    private final MinioClient minioClient;

    @Value("${minio.bucketName:uploads}")
    private String bucketName;

    public MinioBucketInitializer(MinioClient minioClient) {
        this.minioClient = minioClient;
    }

    @Override
    public void run(String... args) throws Exception {
        ensureBucketExists();
    }

    public void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder().bucket(bucketName).build()
        );
        if (!exists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder().bucket(bucketName).build()
            );
            logger.info("已自动创建 MinIO 存储桶: {}", bucketName);
        } else {
            logger.debug("MinIO 存储桶已存在: {}", bucketName);
        }
    }
}
