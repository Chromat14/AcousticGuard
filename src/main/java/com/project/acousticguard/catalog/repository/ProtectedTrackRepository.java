package com.project.acousticguard.catalog.repository;

import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.catalog.entity.ProtectedTrack;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProtectedTrackRepository extends JpaRepository<ProtectedTrack, Long> {

    List<ProtectedTrack> findAllByOrderByRegisteredAtDesc();
    List<ProtectedTrack> findByOwnerOrderByRegisteredAtDesc(AppUser owner);
    Optional<ProtectedTrack> findByIdAndOwner(Long id, AppUser owner);

}
