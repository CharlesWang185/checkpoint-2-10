package org.example.collegeenrollmentsystem.model;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
    name = "course_offerings",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"quarter_id", "catalog_course_id"})
    }
)
public class CourseOffering {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "quarter_id", nullable = false)
    private Quarter quarter;

    @ManyToOne(optional = false)
    @JoinColumn(name = "catalog_course_id", nullable = false)
    private CourseCatalog catalogCourse;

    @Column(nullable = false)
    private int credits;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Quarter getQuarter() {
        return quarter;
    }

    public void setQuarter(Quarter quarter) {
        this.quarter = quarter;
    }

    public CourseCatalog getCatalogCourse() {
        return catalogCourse;
    }

    public void setCatalogCourse(CourseCatalog catalogCourse) {
        this.catalogCourse = catalogCourse;
    }

    public int getCredits() {
        return credits;
    }

    public void setCredits(int credits) {
        this.credits = credits;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
