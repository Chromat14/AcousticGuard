package com.project.acousticguard.report.controller;

import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.auth.entity.Role;
import com.project.acousticguard.comparison.entity.ComparisonHistory;
import com.project.acousticguard.comparison.repository.ComparisonHistoryRepository;
import com.project.acousticguard.report.service.PdfReportService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/audio")
@CrossOrigin(origins = "http://localhost:5173")
public class ReportExportController {

    private final ComparisonHistoryRepository historyRepository;
    private final PdfReportService pdfReportService;

    public ReportExportController(ComparisonHistoryRepository historyRepository,
                                  PdfReportService pdfReportService) {
        this.historyRepository = historyRepository;
        this.pdfReportService = pdfReportService;
    }

    @GetMapping("/history/{id}/pdf")
    public ResponseEntity<byte[]> downloadPdfReport(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUser currentUser) throws Exception {

        ComparisonHistory record = historyRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Comparison report not found with ID: " + id));

        boolean isOwner = record.getOwner() != null && record.getOwner().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN;

        if (!isOwner && !isAdmin) {
            throw new AccessDeniedException("You do not have permission to download this report.");
        }

        byte[] pdfBytes = pdfReportService.generateCertificate(record);

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=AcousticGuard_Report_" + id + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdfBytes);
    }
}
