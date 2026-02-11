package org.example.collegeenrollmentsystem.repository;

import java.util.List;

import org.example.collegeenrollmentsystem.model.CourseCatalog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourseCatalogRepository extends JpaRepository<CourseCatalog, Long> {
    @Query("select c from CourseCatalog c where lower(c.canonicalCode) like lower(concat('%', :keyword, '%')) "
        + "or lower(c.title) like lower(concat('%', :keyword, '%'))")
    List<CourseCatalog> searchByKeyword(@Param("keyword") String keyword);

    boolean existsByCanonicalCode(String canonicalCode);

    List<CourseCatalog> findByActiveTrueOrderByCanonicalCodeAsc();
}
