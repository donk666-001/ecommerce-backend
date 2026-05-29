package cn.ppsnav.user.service;

import cn.ppsnav.common.core.enums.ResponseCode;
import cn.ppsnav.common.core.exception.BusinessException;
import io.minio.BucketExistsArgs;
import io.minio.GetObjectArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.StatObjectResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class MinioService {

    private static final Set<String> AVATAR_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".webp", ".gif");

    private final MinioClient minioClient;

    @Value("${minio.bucket}")
    private String bucket;

    public String uploadAvatar(MultipartFile file, Long userId, String contentType) {
        String objectName = "u" + userId + "-" + UUID.randomUUID()
                + resolveAvatarExtension(file.getOriginalFilename(), contentType);
        try (InputStream inputStream = file.getInputStream()) {
            ensureBucketExists();
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(contentType)
                            .build()
            );
            log.info("[MinioService] avatar uploaded: bucket={}, objectName={}, userId={}", bucket, objectName, userId);
            return objectName;
        } catch (Exception e) {
            log.error("[MinioService] avatar upload failed: bucket={}, objectName={}, userId={}",
                    bucket, objectName, userId, e);
            throw new BusinessException(ResponseCode.FAILED, "头像上传失败，请稍后重试");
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

    public Resource loadAvatar(String objectName) {
        try (InputStream inputStream = minioClient.getObject(
                GetObjectArgs.builder()
                        .bucket(bucket)
                        .object(objectName)
                        .build())) {
            return new ByteArrayResource(inputStream.readAllBytes());
        } catch (Exception e) {
            log.warn("[MinioService] avatar load failed: bucket={}, objectName={}, error={}",
                    bucket, objectName, e.getMessage());
            throw new BusinessException(404, "头像不存在");
        }
    }

    public String getAvatarContentType(String objectName) {
        try {
            StatObjectResponse stat = minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(bucket)
                            .object(objectName)
                            .build()
            );
            String contentType = stat.contentType();
            return contentType != null && !contentType.isBlank() ? contentType : "application/octet-stream";
        } catch (Exception e) {
            log.warn("[MinioService] avatar stat failed: bucket={}, objectName={}, error={}",
                    bucket, objectName, e.getMessage());
            throw new BusinessException(404, "头像不存在");
        }
    }

    private String resolveAvatarExtension(String originalFilename, String contentType) {
        if (originalFilename != null) {
            String cleanName = originalFilename.replace("\\", "/");
            int dot = cleanName.lastIndexOf('.');
            if (dot >= 0 && dot < cleanName.length() - 1) {
                String ext = cleanName.substring(dot).toLowerCase();
                if (AVATAR_EXTENSIONS.contains(ext)) {
                    return ext;
                }
            }
        }
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
    }
}
