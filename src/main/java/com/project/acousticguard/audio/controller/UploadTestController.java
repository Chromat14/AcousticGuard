package com.project.acousticguard.audio.controller;

import com.project.acousticguard.audio.service.FileStorageService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audio")
public class UploadTestController {

    private final FileStorageService storageService;

    // Constructor Injection (Best practice in Spring Boot)
    public UploadTestController(FileStorageService storageService) {
        this.storageService = storageService;
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadTwoSongs(
            @RequestParam("original") MultipartFile originalSong,
            @RequestParam("suspect") MultipartFile suspectSong) {
        try {
            Path origPath = storageService.saveFile(originalSong);
            Path suspectPath = storageService.saveFile(suspectSong);

            return ResponseEntity.ok(Map.of(
                    "message", "Both audio files uploaded successfully!",
                    "originalSavedAs", origPath.getFileName().toString(),
                    "suspectSavedAs", suspectPath.getFileName().toString(),
                    "originalSizeKB", originalSong.getSize() / 1024,
                    "suspectSizeKB", suspectSong.getSize() / 1024
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
