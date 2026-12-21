package com.placement.repository;

import com.placement.model.AcademicDetails;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface AcademicDetailsRepository extends JpaRepository<AcademicDetails, Long> {
    Optional<AcademicDetails> findByStudentProfileId(Long studentProfileId);
}
