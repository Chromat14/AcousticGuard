package com.project.acousticguard.catalog.repository;

import com.project.acousticguard.catalog.entity.ProtectedTrack;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProtectedTrackRepository extends JpaRepository<ProtectedTrack, Long> {
    List<ProtectedTrack> findAllByOrderByRegisteredAtDesc();
}
