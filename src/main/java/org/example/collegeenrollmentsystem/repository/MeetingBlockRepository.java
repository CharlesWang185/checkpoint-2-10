package org.example.collegeenrollmentsystem.repository;

import java.util.List;

import org.example.collegeenrollmentsystem.model.MeetingBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeetingBlockRepository extends JpaRepository<MeetingBlock, Long> {
    List<MeetingBlock> findBySeriesId(Long seriesId);

    @Query("select mb from MeetingBlock mb "
        + "join mb.series s "
        + "join s.offering o "
        + "join o.quarter q "
        + "where q.id = :quarterId")
    List<MeetingBlock> findByQuarterId(@Param("quarterId") Long quarterId);
}
