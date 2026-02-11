package org.example.collegeenrollmentsystem.repository;

import org.example.collegeenrollmentsystem.model.PlanItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PlanItemRepository extends JpaRepository<PlanItem, Long> {
}
