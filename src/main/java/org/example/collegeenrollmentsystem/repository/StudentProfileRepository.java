package org.example.collegeenrollmentsystem.repository;

import org.example.collegeenrollmentsystem.model.StudentProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StudentProfileRepository extends JpaRepository<StudentProfile, Long> {
}
