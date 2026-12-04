package com.project.acousticguard.catalog.controller;

import com.project.acousticguard.catalog.dto.CatalogMatchDto;
import com.project.acousticguard.catalog.entity.ProtectedTrack;
import com.project.acousticguard.catalog.service.CatalogService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/catalog")
@CrossOrigin(origins = "http://localhost:5173")
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    @PostMapping(value = "/register", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> registerProtectedTrack(
            @RequestParam("title") String title,
            @RequestParam("artist") String artist,
            @RequestParam("file") MultipartFile audioFile) throws Exception {

        ProtectedTrack saved = catalogService.registerTrack(title, artist, audioFile);
        return ResponseEntity.ok(Map.of(
                "message", "Track registered into Protected Catalog successfully!",
                "trackId", saved.getId(),
                "title", saved.getTitle(),
                "artist", saved.getArtistName(),
                "bpm", saved.getBpm()
        ));
    }

    @GetMapping
    public ResponseEntity<List<ProtectedTrack>> listCatalog() {
        return ResponseEntity.ok(catalogService.getAllProtectedTracks());
    }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<CatalogMatchDto>> scanTrackAgainstCatalog(
            @RequestParam("suspect") MultipartFile suspectFile) throws Exception {

        return ResponseEntity.ok(catalogService.scanAgainstCatalog(suspectFile));
    }
}
