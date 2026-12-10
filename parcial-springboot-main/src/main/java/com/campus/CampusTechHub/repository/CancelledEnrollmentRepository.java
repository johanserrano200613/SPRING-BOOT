package com.campus.CampusTechHub.repository;

import com.campus.CampusTechHub.entity.CancelledEnrollment;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CancelledEnrollmentRepository extends JpaRepository<CancelledEnrollment, Long> {
    @EntityGraph(attributePaths = "workshop")
    List<CancelledEnrollment> findAllByUser_Id(Long userId);
}
