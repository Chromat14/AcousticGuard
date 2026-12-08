package com.project.acousticguard.catalog.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.acousticguard.auth.entity.AppUser;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "protected_tracks")
public class ProtectedTrack {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String artistName;
    private String originalFileName;
    private double bpm;

    @Column(columnDefinition = "TEXT")
    private String serializedMidiNotes;

    @Column(columnDefinition = "TEXT")
    private String serializedAvgMfcc;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    private LocalDateTime registeredAt;

    public ProtectedTrack() {}

    public ProtectedTrack(String title, String artistName, String originalFileName,
                          double bpm, String serializedMidiNotes, String serializedAvgMfcc,
                          AppUser owner) {
        this.title = title;
        this.artistName = artistName;
        this.originalFileName = originalFileName;
        this.bpm = bpm;
        this.serializedMidiNotes = serializedMidiNotes;
        this.serializedAvgMfcc = serializedAvgMfcc;
        this.owner = owner;
        this.registeredAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getArtistName() { return artistName; }
    public String getOriginalFileName() { return originalFileName; }
    public double getBpm() { return bpm; }
    public String getSerializedMidiNotes() { return serializedMidiNotes; }
    public String getSerializedAvgMfcc() { return serializedAvgMfcc; }
    public AppUser getOwner() { return owner; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
}
