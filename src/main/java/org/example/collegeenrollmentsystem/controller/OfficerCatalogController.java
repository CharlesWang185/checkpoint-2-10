package org.example.collegeenrollmentsystem.controller;

import java.util.List;

import org.example.collegeenrollmentsystem.model.CourseCatalog;
import org.example.collegeenrollmentsystem.repository.CourseCatalogRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/officer/catalog")
public class OfficerCatalogController {
    private final CourseCatalogRepository courseCatalogRepository;

    public OfficerCatalogController(CourseCatalogRepository courseCatalogRepository) {
        this.courseCatalogRepository = courseCatalogRepository;
    }

    @GetMapping
    public String catalog(@RequestParam(value = "q", required = false) String query, Model model) {
        List<CourseCatalog> courses;
        if (query == null || query.trim().isEmpty()) {
            courses = courseCatalogRepository.findAll();
        } else {
            courses = courseCatalogRepository.searchByKeyword(query.trim());
        }

        model.addAttribute("courses", courses);
        model.addAttribute("query", query == null ? "" : query.trim());
        model.addAttribute("catalogForm", new CatalogForm());
        return "officer/catalog";
    }

    @PostMapping
    public String createCatalog(@ModelAttribute("catalogForm") CatalogForm form, Model model) {
        NormalizedCourse normalized = normalize(form.getDeptOrCode());
        if (normalized == null) {
            return renderWithError(model, "Department and number are required.");
        }

        if (courseCatalogRepository.existsByCanonicalCode(normalized.canonicalCode)) {
            return renderWithError(model, "Course already exists in catalog.");
        }

        if (form.getTitle() == null || form.getTitle().trim().isEmpty()) {
            return renderWithError(model, "Title is required.");
        }

        CourseCatalog course = new CourseCatalog();
        course.setDept(normalized.dept);
        course.setNumber(normalized.number);
        course.setCanonicalCode(normalized.canonicalCode);
        course.setTitle(form.getTitle().trim());
        course.setActive(true);
        courseCatalogRepository.save(course);

        return "redirect:/officer/catalog";
    }

    @PostMapping("/{id}/toggle-active")
    public String toggleActive(@PathVariable Long id) {
        CourseCatalog course = courseCatalogRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Course not found"));
        course.setActive(!course.isActive());
        courseCatalogRepository.save(course);
        return "redirect:/officer/catalog";
    }

    private String renderWithError(Model model, String error) {
        model.addAttribute("courses", courseCatalogRepository.findAll());
        model.addAttribute("query", "");
        model.addAttribute("catalogForm", new CatalogForm());
        model.addAttribute("error", error);
        return "officer/catalog";
    }

    private NormalizedCourse normalize(String deptOrCode) {
        if (deptOrCode == null) {
            return null;
        }
        String compact = deptOrCode.replaceAll("\\s+", "").toUpperCase();
        if (compact.isEmpty()) {
            return null;
        }

        StringBuilder deptBuilder = new StringBuilder();
        StringBuilder numberBuilder = new StringBuilder();
        for (int i = 0; i < compact.length(); i++) {
            char ch = compact.charAt(i);
            if (Character.isLetter(ch)) {
                if (numberBuilder.length() > 0) {
                    return null;
                }
                deptBuilder.append(ch);
            } else if (Character.isDigit(ch)) {
                numberBuilder.append(ch);
            }
        }

        if (deptBuilder.length() == 0 || numberBuilder.length() == 0) {
            return null;
        }

        String dept = deptBuilder.toString();
        String number = numberBuilder.toString();
        return new NormalizedCourse(dept, number, dept + " " + number);
    }

    public static class CatalogForm {
        private String deptOrCode;
        private String title;

        public String getDeptOrCode() {
            return deptOrCode;
        }

        public void setDeptOrCode(String deptOrCode) {
            this.deptOrCode = deptOrCode;
        }

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }
    }

    private static class NormalizedCourse {
        private final String dept;
        private final String number;
        private final String canonicalCode;

        private NormalizedCourse(String dept, String number, String canonicalCode) {
            this.dept = dept;
            this.number = number;
            this.canonicalCode = canonicalCode;
        }
    }
}
