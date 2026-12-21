package com.placement.repository;

import com.placement.model.ApplicationStatus;
import com.placement.model.JobApplication;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {

    boolean existsByStudentProfileIdAndJobListingId(Long studentProfileId, Long jobListingId);

    Optional<JobApplication> findByStudentProfileIdAndJobListingId(Long studentProfileId, Long jobListingId);

    @Query("""
        SELECT a FROM JobApplication a
        JOIN FETCH a.jobListing j
        JOIN FETCH j.company
        JOIN FETCH a.studentProfile sp
        JOIN FETCH sp.user
        LEFT JOIN FETCH sp.academicDetails
        WHERE sp.id = :studentProfileId
        ORDER BY a.appliedAt DESC
        """)
    List<JobApplication> findByStudentProfileIdWithDetails(@Param("studentProfileId") Long studentProfileId);

    @Query("""
        SELECT a FROM JobApplication a
        JOIN FETCH a.jobListing j
        JOIN FETCH j.company
        JOIN FETCH a.studentProfile sp
        JOIN FETCH sp.user
        LEFT JOIN FETCH sp.academicDetails
        ORDER BY a.appliedAt DESC
        """)
    List<JobApplication> findAllWithDetails();

    @Query("""
        SELECT a FROM JobApplication a
        JOIN FETCH a.jobListing j
        JOIN FETCH j.company
        JOIN FETCH a.studentProfile sp
        JOIN FETCH sp.user
        LEFT JOIN FETCH sp.academicDetails
        WHERE a.id = :id
        """)
    Optional<JobApplication> findByIdWithDetails(@Param("id") Long id);

    long countByJobListingId(Long jobListingId);

    long countByStatus(ApplicationStatus status);
}
