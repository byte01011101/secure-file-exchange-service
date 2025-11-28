package org.example.securefileexchangeservice.controller;

import lombok.RequiredArgsConstructor;
import org.example.securefileexchangeservice.service.FileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class FileController {

    private final FileService fileService;

    @PostMapping("/files/upload")
    public ResponseEntity<String> uploadFile(@RequestPart("file") MultipartFile file) {
        String fileId = fileService.uploadFile(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(fileId);
    }

    @GetMapping("/files")
    public List<String> listFiles() {
        return fileService.listFiles();
    }

    @GetMapping("/files/{fileId}")
    public ResponseEntity<?> getFileInfo(@PathVariable UUID fileId) {
        var info = fileService.getFileInfo(fileId);
        return ResponseEntity.ok(info);
    }

    @PostMapping("/files/{fileId}/share")
    public ResponseEntity<Map<String, String>> createShareLink(
            @PathVariable UUID fileId,
            @RequestBody Map<String, Integer> request) {

        Integer expiresIn = request.getOrDefault("expires_in", 3600);
        if (expiresIn <= 0 || expiresIn > 86400) {
            expiresIn = 3600;
        }

        String url = fileService.createShareLink(fileId, expiresIn);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @DeleteMapping("/files/{fileId}")
    public ResponseEntity<Void> deleteFile(@PathVariable UUID fileId) {
        fileService.deleteFile(fileId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/stats")
    public ResponseEntity<?> getStats() {
        var stats = fileService.getStats();
        return ResponseEntity.ok(stats);
    }
}
