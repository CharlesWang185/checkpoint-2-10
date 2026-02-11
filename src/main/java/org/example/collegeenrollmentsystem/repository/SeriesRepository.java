package org.example.collegeenrollmentsystem.repository;

import java.util.List;

import org.example.collegeenrollmentsystem.model.Series;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SeriesRepository extends JpaRepository<Series, Long> {
    List<Series> findByOfferingIdOrderBySeriesLetterAsc(Long offeringId);

    long countByOfferingId(Long offeringId);
}
