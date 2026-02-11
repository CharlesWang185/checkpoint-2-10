package org.example.collegeenrollmentsystem.repository;

import java.util.List;

import org.example.collegeenrollmentsystem.model.CourseOffering;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CourseOfferingRepository extends JpaRepository<CourseOffering, Long> {
    boolean existsByQuarterIdAndCatalogCourseId(Long quarterId, Long catalogCourseId);

    List<CourseOffering> findByQuarterId(Long quarterId);
}
