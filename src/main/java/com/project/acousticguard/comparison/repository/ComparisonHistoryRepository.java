package com.project.acousticguard.comparison.repository;

import com.project.acousticguard.auth.entity.AppUser;
import com.project.acousticguard.comparison.entity.ComparisonHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ComparisonHistoryRepository extends JpaRepository<ComparisonHistory, Long> {
    // Automatically fetches newest comparisons first
    List<ComparisonHistory> findAllByOrderByComparedAtDesc();
    List<ComparisonHistory> findByOwnerOrderByComparedAtDesc(AppUser owner);
    Optional<ComparisonHistory> findByIdAndOwner(Long id, AppUser owner);

}
