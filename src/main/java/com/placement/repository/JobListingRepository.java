package com.placement.repository;

import com.placement.model.JobListing;
import com.placement.model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobListingRepository extends JpaRepository<JobListing, Long> {

    @Query("SELECT j FROM JobListing j JOIN FETCH j.company ORDER BY j.createdAt DESC")
    List<JobListing> findAllWithCompanyOrderByCreatedAtDesc();

    @Query("SELECT j FROM JobListing j JOIN FETCH j.company WHERE j.id = :id")
    Optional<JobListing> findByIdWithCompany(@Param("id") Long id);

    long countByStatus(JobStatus status);
    long countByCompanyId(Long companyId);
}
