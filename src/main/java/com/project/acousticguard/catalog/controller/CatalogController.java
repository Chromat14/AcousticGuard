package com.project.acousticguard.catalog.controller;

import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.catalog.dto.CatalogMatchDto;
import com.project.acousticguard.catalog.entity.ProtectedTrack;
import com.project.acousticguard.catalog.service.CatalogService;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
            @RequestPart("file") MultipartFile audioFile,
            @AuthenticationPrincipal AppUser currentUser) throws Exception {

        ProtectedTrack saved = catalogService.registerTrack(title, artist, audioFile, currentUser);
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

    @GetMapping("/my-vault")
    public ResponseEntity<List<ProtectedTrack>> getMyVault(@AuthenticationPrincipal AppUser currentUser) {
        return ResponseEntity.ok(catalogService.getUserProtectedTracks(currentUser));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deleteProtectedTrack(@PathVariable Long id,
                                                  @AuthenticationPrincipal AppUser currentUser) {
        catalogService.deleteTrack(id, currentUser);
        return ResponseEntity.ok(Map.of("message", "Protected track deleted successfully."));
    }

    @PostMapping(value = "/scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<List<CatalogMatchDto>> scanTrackAgainstCatalog(
            @RequestPart("suspect") MultipartFile suspectFile) throws Exception {

        return ResponseEntity.ok(catalogService.scanAgainstCatalog(suspectFile));
    }
}
