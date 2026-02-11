package org.example.collegeenrollmentsystem.repository;

import java.util.List;

import org.example.collegeenrollmentsystem.model.OfferingPrerequisite;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OfferingPrerequisiteRepository extends JpaRepository<OfferingPrerequisite, Long> {
    List<OfferingPrerequisite> findByOfferingIdIn(List<Long> offeringIds);
}
