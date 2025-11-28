package org.example.securefileexchangeservice.service;

import lombok.RequiredArgsConstructor;
import org.example.securefileexchangeservice.config.S3Config;
import org.example.securefileexchangeservice.model.FileInfo;
import org.example.securefileexchangeservice.model.FileStats;
import org.example.securefileexchangeservice.security.SecurityContext;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FileService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final S3Config.S3Properties s3Properties;

    public String uploadFile(MultipartFile file) {

        UUID fileId = UUID.randomUUID();
        String objectKey = "files/" + SecurityContext.getApiKey() + "/" + fileId;

        String originalName = file.getOriginalFilename();
        String safeFilename = URLEncoder.encode(originalName, StandardCharsets.UTF_8)
                .replace("+", "%20");

        try (InputStream is = file.getInputStream()) {
            PutObjectRequest putRequest = PutObjectRequest.builder()
                    .bucket(s3Properties.getBucket())
                    .key(objectKey)
                    .contentType(file.getContentType())
                    .metadata(Map.of("owner", SecurityContext.getApiKey(), "filename", safeFilename))
                    .build();

            s3Client.putObject(putRequest, RequestBody.fromInputStream(is, file.getSize()));

            return fileId.toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to upload file", e);
        }
    }

    public List<String> listFiles() {
        ListObjectsV2Request listObjectsV2Request = ListObjectsV2Request.builder()
                .bucket(s3Properties.getBucket())
                .prefix("files/" + SecurityContext.getApiKey())
                .build();

        List<S3Object> contents = s3Client.listObjectsV2(listObjectsV2Request).contents();

        return contents.stream()
                .map(objectKey -> Path.of(objectKey.key()).getName(2).toString())
                .toList();
    }

    public FileInfo getFileInfo(UUID fileId) {

        HeadObjectRequest build = HeadObjectRequest.builder()
                .bucket(s3Properties.getBucket())
                .key("files/" + SecurityContext.getApiKey() + "/" + fileId.toString())
                .build();
        HeadObjectResponse headObjectResponse = s3Client.headObject(build);

        String encoded = headObjectResponse.metadata().get("filename");
        String originalName = URLDecoder.decode(encoded, StandardCharsets.UTF_8);

        return FileInfo.builder()
                .contentLength(headObjectResponse.contentLength())
                .contentType(headObjectResponse.contentType())
                .owner(headObjectResponse.metadata().get("owner"))
                .filename(originalName)
                .build();
    }

    public String createShareLink(UUID fileId, int expiresInSec) {
        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(s3Properties.getBucket())
                .key("files/" + SecurityContext.getApiKey() + "/" + fileId.toString())
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(Duration.ofSeconds(expiresInSec))
                .getObjectRequest(request)
                .build();

        PresignedGetObjectRequest presignedRequest = s3Presigner.presignGetObject(presignRequest);

        return presignedRequest.url().toExternalForm();
    }

    public void deleteFile(UUID fileId) {
        DeleteObjectResponse deleteObjectResponse = s3Client.deleteObject(DeleteObjectRequest.builder()
                .bucket(s3Properties.getBucket())
                .key("files/" + SecurityContext.getApiKey() + "/" + fileId.toString())
                .build());

        System.out.println();
    }

    public FileStats getStats() {

        ListObjectsV2Request listObjectsV2Request = ListObjectsV2Request.builder()
                .bucket(s3Properties.getBucket())
                .prefix("files/" + SecurityContext.getApiKey())
                .build();

        ListObjectsV2Response listObjectsV2Response = s3Client.listObjectsV2(listObjectsV2Request);
        double totalSize = listObjectsV2Response.contents().stream()
                .map(S3Object::size)
                .mapToDouble(Long::doubleValue)
                .sum();
        return new FileStats(listObjectsV2Response.contents().size(), (long) totalSize);
    }
}
