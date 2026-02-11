package org.example.collegeenrollmentsystem.repository;

import java.util.Optional;

import org.example.collegeenrollmentsystem.model.Quarter;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuarterRepository extends JpaRepository<Quarter, Long> {
    Optional<Quarter> findByCode(String code);
}
