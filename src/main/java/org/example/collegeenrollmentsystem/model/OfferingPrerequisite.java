package org.example.collegeenrollmentsystem.model;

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
    name = "offering_prerequisites",
    uniqueConstraints = {
        @UniqueConstraint(columnNames = {"offering_id", "required_catalog_course_id"})
    }
)
public class OfferingPrerequisite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "offering_id", nullable = false)
    private CourseOffering offering;

    @ManyToOne(optional = false)
    @JoinColumn(name = "required_catalog_course_id", nullable = false)
    private CourseCatalog requiredCatalogCourse;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public CourseOffering getOffering() {
        return offering;
    }

    public void setOffering(CourseOffering offering) {
        this.offering = offering;
    }

    public CourseCatalog getRequiredCatalogCourse() {
        return requiredCatalogCourse;
    }

    public void setRequiredCatalogCourse(CourseCatalog requiredCatalogCourse) {
        this.requiredCatalogCourse = requiredCatalogCourse;
    }
}
