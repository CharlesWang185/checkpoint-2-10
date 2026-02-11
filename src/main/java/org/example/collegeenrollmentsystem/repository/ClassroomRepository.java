package org.example.collegeenrollmentsystem.repository;

import org.example.collegeenrollmentsystem.model.Classroom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClassroomRepository extends JpaRepository<Classroom, Long> {
}
