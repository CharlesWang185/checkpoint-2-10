package org.example.collegeenrollmentsystem.repository;

import org.example.collegeenrollmentsystem.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
}
