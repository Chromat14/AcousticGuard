package com.project.acousticguard.audio.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.acousticguard.auth.entity.AppUser;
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

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    private LocalDateTime analyzedAt;

    public SingleTrackHistory() {}

    public SingleTrackHistory(String fileName, String detectedKey, double bpm,
                              int totalDetectedNotes, String notesPreviewCsv, AppUser owner) {
        this.fileName = fileName;
        this.detectedKey = detectedKey;
        this.bpm = bpm;
        this.totalDetectedNotes = totalDetectedNotes;
        this.notesPreviewCsv = notesPreviewCsv;
        this.owner = owner;
        this.analyzedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getFileName() { return fileName; }
    public String getDetectedKey() { return detectedKey; }
    public double getBpm() { return bpm; }
    public int getTotalDetectedNotes() { return totalDetectedNotes; }
    public String getNotesPreviewCsv() { return notesPreviewCsv; }
    public AppUser getOwner() { return owner; }
    public LocalDateTime getAnalyzedAt() { return analyzedAt; }
}
