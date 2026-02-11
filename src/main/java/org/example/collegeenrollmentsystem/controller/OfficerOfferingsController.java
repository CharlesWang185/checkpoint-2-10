package org.example.collegeenrollmentsystem.controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.example.collegeenrollmentsystem.model.CourseCatalog;
import org.example.collegeenrollmentsystem.model.CourseOffering;
import org.example.collegeenrollmentsystem.model.OfferingPrerequisite;
import org.example.collegeenrollmentsystem.model.Quarter;
import org.example.collegeenrollmentsystem.repository.CourseCatalogRepository;
import org.example.collegeenrollmentsystem.repository.CourseOfferingRepository;
import org.example.collegeenrollmentsystem.repository.OfferingPrerequisiteRepository;
import org.example.collegeenrollmentsystem.repository.QuarterRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/officer/offerings")
public class OfficerOfferingsController {
    private final QuarterRepository quarterRepository;
    private final CourseCatalogRepository courseCatalogRepository;
    private final CourseOfferingRepository courseOfferingRepository;
    private final OfferingPrerequisiteRepository offeringPrerequisiteRepository;

    public OfficerOfferingsController(QuarterRepository quarterRepository,
                                      CourseCatalogRepository courseCatalogRepository,
                                      CourseOfferingRepository courseOfferingRepository,
                                      OfferingPrerequisiteRepository offeringPrerequisiteRepository) {
        this.quarterRepository = quarterRepository;
        this.courseCatalogRepository = courseCatalogRepository;
        this.courseOfferingRepository = courseOfferingRepository;
        this.offeringPrerequisiteRepository = offeringPrerequisiteRepository;
    }

    @GetMapping
    public String offerings(@RequestParam(value = "quarterId", required = false) Long quarterId, Model model) {
        List<Quarter> quarters = quarterRepository.findAll();
        quarters.sort(Comparator.comparingInt(Quarter::getSortKey));

        Long selectedQuarterId = quarterId;
        if (selectedQuarterId == null && !quarters.isEmpty()) {
            selectedQuarterId = quarters.get(quarters.size() - 1).getId();
        }

        List<CourseOffering> offerings = selectedQuarterId == null
            ? courseOfferingRepository.findAll()
            : courseOfferingRepository.findByQuarterId(selectedQuarterId);

        Map<Long, List<String>> prereqMap = loadPrerequisites(offerings);

        model.addAttribute("quarters", quarters);
        model.addAttribute("selectedQuarterId", selectedQuarterId);
        model.addAttribute("offerings", offerings);
        model.addAttribute("prereqMap", prereqMap);
        return "officer/offerings";
    }

    @GetMapping("/new")
    public String newOffering(@RequestParam(value = "quarterId", required = false) Long quarterId, Model model) {
        List<Quarter> quarters = quarterRepository.findAll();
        quarters.sort(Comparator.comparingInt(Quarter::getSortKey));
        List<CourseCatalog> activeCourses = courseCatalogRepository.findByActiveTrueOrderByCanonicalCodeAsc();

        model.addAttribute("quarters", quarters);
        model.addAttribute("activeCourses", activeCourses);
        model.addAttribute("selectedQuarterId", quarterId);
        model.addAttribute("offeringForm", new OfferingForm());
        return "officer/offerings-new";
    }

    @PostMapping
    public String createOffering(@ModelAttribute("offeringForm") OfferingForm form, Model model) {
        if (form.getQuarterId() == null || form.getCatalogCourseId() == null) {
            return renderOfferingError(model, "Quarter and course are required.", form.getQuarterId());
        }
        if (courseOfferingRepository.existsByQuarterIdAndCatalogCourseId(form.getQuarterId(), form.getCatalogCourseId())) {
            return renderOfferingError(model, "Offering already exists for this quarter.", form.getQuarterId());
        }

        Quarter quarter = quarterRepository.findById(form.getQuarterId())
            .orElseThrow(() -> new IllegalArgumentException("Quarter not found"));
        CourseCatalog catalog = courseCatalogRepository.findById(form.getCatalogCourseId())
            .orElseThrow(() -> new IllegalArgumentException("Course not found"));

        CourseOffering offering = new CourseOffering();
        offering.setQuarter(quarter);
        offering.setCatalogCourse(catalog);
        offering.setCredits(form.getCredits());
        offering = courseOfferingRepository.save(offering);

        List<Long> prereqIds = form.getPrerequisiteIds() == null ? Collections.emptyList() : form.getPrerequisiteIds();
        for (Long prereqId : prereqIds) {
            if (prereqId.equals(form.getCatalogCourseId())) {
                continue;
            }
            CourseCatalog prereq = courseCatalogRepository.findById(prereqId)
                .orElseThrow(() -> new IllegalArgumentException("Prerequisite not found"));
            OfferingPrerequisite link = new OfferingPrerequisite();
            link.setOffering(offering);
            link.setRequiredCatalogCourse(prereq);
            offeringPrerequisiteRepository.save(link);
        }

        return "redirect:/officer/offerings?quarterId=" + form.getQuarterId();
    }

    private String renderOfferingError(Model model, String error, Long quarterId) {
        List<Quarter> quarters = quarterRepository.findAll();
        quarters.sort(Comparator.comparingInt(Quarter::getSortKey));
        List<CourseCatalog> activeCourses = courseCatalogRepository.findByActiveTrueOrderByCanonicalCodeAsc();

        model.addAttribute("quarters", quarters);
        model.addAttribute("activeCourses", activeCourses);
        model.addAttribute("selectedQuarterId", quarterId);
        model.addAttribute("offeringForm", new OfferingForm());
        model.addAttribute("error", error);
        return "officer/offerings-new";
    }

    private Map<Long, List<String>> loadPrerequisites(List<CourseOffering> offerings) {
        if (offerings.isEmpty()) {
            return Collections.emptyMap();
        }

        List<Long> offeringIds = offerings.stream().map(CourseOffering::getId).toList();
        List<OfferingPrerequisite> prereqs = offeringPrerequisiteRepository.findByOfferingIdIn(offeringIds);
        Map<Long, List<String>> prereqMap = new HashMap<>();
        for (OfferingPrerequisite prereq : prereqs) {
            Long offeringId = prereq.getOffering().getId();
            String code = prereq.getRequiredCatalogCourse().getCanonicalCode();
            prereqMap.computeIfAbsent(offeringId, key -> new ArrayList<>()).add(code);
        }
        for (List<String> codes : prereqMap.values()) {
            codes.sort(String::compareToIgnoreCase);
        }
        return prereqMap;
    }

    public static class OfferingForm {
        private Long quarterId;
        private Long catalogCourseId;
        private int credits;
        private List<Long> prerequisiteIds;

        public Long getQuarterId() {
            return quarterId;
        }

        public void setQuarterId(Long quarterId) {
            this.quarterId = quarterId;
        }

        public Long getCatalogCourseId() {
            return catalogCourseId;
        }

        public void setCatalogCourseId(Long catalogCourseId) {
            this.catalogCourseId = catalogCourseId;
        }

        public int getCredits() {
            return credits;
        }

        public void setCredits(int credits) {
            this.credits = credits;
        }

        public List<Long> getPrerequisiteIds() {
            return prerequisiteIds;
        }

        public void setPrerequisiteIds(List<Long> prerequisiteIds) {
            this.prerequisiteIds = prerequisiteIds;
        }
    }
}
