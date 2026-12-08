package com.project.acousticguard.comparison.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.project.acousticguard.auth.entity.AppUser;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "comparison_history")
public class ComparisonHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String originalFileName;
    private String suspectFileName;

    private double melodySimilarityPercent;
    private double timbreSimilarityPercent;
    private double originalBpm;
    private double suspectBpm;

    private String verdict;
    private int matchedSegmentsCount;

    @Column(columnDefinition = "TEXT")
    private String aiSummary;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "owner_id")
    private AppUser owner;

    private LocalDateTime comparedAt;

    public ComparisonHistory() {}

    public ComparisonHistory(String originalFileName, String suspectFileName,
                             double melodySimilarityPercent, double timbreSimilarityPercent,
                             double originalBpm, double suspectBpm,
                             String verdict, int matchedSegmentsCount,
                             String aiSummary, AppUser owner) {
        this.originalFileName = originalFileName;
        this.suspectFileName = suspectFileName;
        this.melodySimilarityPercent = melodySimilarityPercent;
        this.timbreSimilarityPercent = timbreSimilarityPercent;
        this.originalBpm = originalBpm;
        this.suspectBpm = suspectBpm;
        this.verdict = verdict;
        this.matchedSegmentsCount = matchedSegmentsCount;
        this.aiSummary = aiSummary;
        this.owner = owner;
        this.comparedAt = LocalDateTime.now();
    }

    // Getters
    public Long getId() { return id; }
    public String getOriginalFileName() { return originalFileName; }
    public String getSuspectFileName() { return suspectFileName; }
    public double getMelodySimilarityPercent() { return melodySimilarityPercent; }
    public double getTimbreSimilarityPercent() { return timbreSimilarityPercent; }
    public double getOriginalBpm() { return originalBpm; }
    public double getSuspectBpm() { return suspectBpm; }
    public String getVerdict() { return verdict; }
    public int getMatchedSegmentsCount() { return matchedSegmentsCount; }
    public String getAiSummary() { return aiSummary; }
    public AppUser getOwner() { return owner; }
    public LocalDateTime getComparedAt() { return comparedAt; }
}
