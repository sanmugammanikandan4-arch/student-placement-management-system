package com.placement.repository;

import com.placement.model.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {

    @Query("SELECT sp FROM StudentProfile sp JOIN FETCH sp.user LEFT JOIN FETCH sp.academicDetails WHERE sp.user.id = :userId")
    Optional<StudentProfile> findByUserIdWithDetails(@Param("userId") Long userId);

    @Query("SELECT sp FROM StudentProfile sp JOIN FETCH sp.user LEFT JOIN FETCH sp.academicDetails WHERE sp.id = :id")
    Optional<StudentProfile> findByIdWithDetails(@Param("id") Long id);

    @Query("SELECT sp FROM StudentProfile sp JOIN FETCH sp.user LEFT JOIN FETCH sp.academicDetails ORDER BY sp.user.fullName ASC")
    List<StudentProfile> findAllWithDetails();

    boolean existsByRollNumberIgnoreCase(String rollNumber);
    boolean existsByRollNumberIgnoreCaseAndIdNot(String rollNumber, Long id);
}
