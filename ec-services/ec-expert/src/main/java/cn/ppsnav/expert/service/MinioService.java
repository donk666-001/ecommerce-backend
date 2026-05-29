package cn.ppsnav.expert.service;

import cn.ppsnav.common.core.enums.ResponseCode;
import cn.ppsnav.common.core.exception.BusinessException;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

/**
 * MinIO 对象存储服务（认证附件上传）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucket;

    /**
     * 上传认证附件到 MinIO
     * @param file   上传的文件
     * @param userId 申请用户 ID（用于隔离目录）
     * @return MinIO objectKey，格式 expert-apply/{userId}/{uuid}-{fileName}
     */
    public String upload(MultipartFile file, Long userId) {
        String originalName = file.getOriginalFilename() != null
                ? file.getOriginalFilename() : "attachment";
        String objectKey = "expert-apply/" + userId + "/" + UUID.randomUUID() + "-" + originalName;
        try {
            ensureBucketExists();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectKey)
                            .stream(file.getInputStream(), file.getSize(), -1)
                            .contentType(file.getContentType() != null
                                    ? file.getContentType() : "application/octet-stream")
                            .build()
            );
            log.info("[MinioService] 上传成功: bucket={}, objectKey={}", bucket, objectKey);
            return objectKey;
        } catch (Exception e) {
            log.error("[MinioService] 上传失败: {}", e.getMessage(), e);
            throw new BusinessException(ResponseCode.FAILED, "附件上传失败，请重试");
        }
    }

    private void ensureBucketExists() throws Exception {
        boolean exists = minioClient.bucketExists(
                BucketExistsArgs.builder()
                        .bucket(bucket)
                        .build()
        );
        if (!exists) {
            minioClient.makeBucket(
                    MakeBucketArgs.builder()
                            .bucket(bucket)
                            .build()
            );
            log.info("[MinioService] bucket created: {}", bucket);
        }
    }
}
