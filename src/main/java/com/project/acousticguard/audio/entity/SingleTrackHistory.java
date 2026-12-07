package com.project.acousticguard.audio.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "single_track_history")
public class SingleTrackHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fileName;
    private String detectedKey;
    private double bpm;
    private int totalDetectedNotes;

    @Column(columnDefinition = "TEXT")
    private String notesPreviewCsv;

    private LocalDateTime analyzedAt;

    public SingleTrackHistory() {}

    public SingleTrackHistory(String fileName, String detectedKey, double bpm,
                              int totalDetectedNotes, String notesPreviewCsv) {
        this.fileName = fileName;
        this.detectedKey = detectedKey;
        this.bpm = bpm;
        this.totalDetectedNotes = totalDetectedNotes;
        this.notesPreviewCsv = notesPreviewCsv;
        this.analyzedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getFileName() { return fileName; }
    public String getDetectedKey() { return detectedKey; }
    public double getBpm() { return bpm; }
    public int getTotalDetectedNotes() { return totalDetectedNotes; }
    public String getNotesPreviewCsv() { return notesPreviewCsv; }
    public LocalDateTime getAnalyzedAt() { return analyzedAt; }
}
