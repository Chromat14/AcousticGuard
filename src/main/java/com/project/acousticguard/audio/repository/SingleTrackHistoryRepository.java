package com.project.acousticguard.audio.repository;

import com.project.acousticguard.audio.entity.SingleTrackHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SingleTrackHistoryRepository extends JpaRepository<SingleTrackHistory, Long> {
    List<SingleTrackHistory> findAllByOrderByAnalyzedAtDesc();
}
