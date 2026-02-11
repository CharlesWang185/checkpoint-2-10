package org.example.collegeenrollmentsystem.repository;

import org.example.collegeenrollmentsystem.model.TeacherProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TeacherProfileRepository extends JpaRepository<TeacherProfile, Long> {
}
