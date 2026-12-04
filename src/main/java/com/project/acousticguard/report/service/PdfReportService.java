package com.project.acousticguard.report.service;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.project.acousticguard.comparison.entity.ComparisonHistory;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

@Service
public class PdfReportService {

    public byte[] generateCertificate(ComparisonHistory record) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 40, 40, 50, 50);
        PdfWriter.getInstance(document, out);
        document.open();

        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 20, new Color(15, 23, 42));
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 11, Color.GRAY);
        Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, new Color(15, 23, 42));
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 11, Color.BLACK);

        // Header
        document.add(new Paragraph("ACOUSTICGUARD — AUDIO SIMILARITY CERTIFICATE", titleFont));
        document.add(new Paragraph("Report ID: #AG-" + record.getId() + " | Generated: " +
                record.getComparedAt().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")), subFont));
        document.add(Chunk.NEWLINE);

        // 1. Track Details
        document.add(new Paragraph("1. Analyzed Audio Tracks", sectionFont));
        document.add(new Paragraph("Original Reference: " + stripUuid(record.getOriginalFileName()), bodyFont));
        document.add(new Paragraph("Suspect Track: " + stripUuid(record.getSuspectFileName()), bodyFont));
        document.add(Chunk.NEWLINE);

        // 2. Metrics Table
        document.add(new Paragraph("2. Acoustic & Musicological Metrics", sectionFont));
        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setSpacingBefore(10f);

        addRow(table, "Final Classification Verdict", record.getVerdict().replace("_", " "));
        addRow(table, "Melody Similarity (DTW Pitch Contour)", record.getMelodySimilarityPercent() + "%");
        addRow(table, "Timbre Similarity (MFCC Fingerprint)", record.getTimbreSimilarityPercent() + "%");
        addRow(table, "Tempo Comparison (BPM)", record.getOriginalBpm() + " BPM vs " + record.getSuspectBpm() + " BPM");
        addRow(table, "Matched 5-Second Sample Segments", String.valueOf(record.getMatchedSegmentsCount()));
        document.add(table);

        // 3. Forensic Musicology Assessment (AI Summary)
        if (record.getAiSummary() != null && !record.getAiSummary().isBlank()) {
            document.add(Chunk.NEWLINE);
            document.add(new Paragraph("3. Forensic Musicology Assessment", sectionFont));
            Paragraph summaryPara = new Paragraph(record.getAiSummary(), bodyFont);
            summaryPara.setSpacingBefore(6f);
            summaryPara.setLeading(16f);
            document.add(summaryPara);
        }

        document.add(Chunk.NEWLINE);
        document.add(new Paragraph("Verified automatically by AcousticGuard DSP Engine.", subFont));

        document.close();
        return out.toByteArray();
    }

    private void addRow(PdfPTable table, String key, String value) {
        PdfPCell cell1 = new PdfPCell(new Phrase(key));
        cell1.setPadding(8);
        cell1.setBackgroundColor(new Color(241, 245, 249));
        PdfPCell cell2 = new PdfPCell(new Phrase(value));
        cell2.setPadding(8);
        table.addCell(cell1);
        table.addCell(cell2);
    }

    private String stripUuid(String name) {
        if (name == null) return "Unknown";
        int idx = name.indexOf('_');
        return (idx >= 32) ? name.substring(idx + 1) : name;
    }
}
