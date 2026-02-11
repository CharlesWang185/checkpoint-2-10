package org.example.collegeenrollmentsystem.controller;

import java.util.List;

import org.example.collegeenrollmentsystem.model.CourseOffering;
import org.example.collegeenrollmentsystem.model.Series;
import org.example.collegeenrollmentsystem.model.TeacherProfile;
import org.example.collegeenrollmentsystem.repository.CourseOfferingRepository;
import org.example.collegeenrollmentsystem.repository.SeriesRepository;
import org.example.collegeenrollmentsystem.repository.TeacherProfileRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/officer/offerings")
public class OfficerSeriesController {
    private final CourseOfferingRepository courseOfferingRepository;
    private final SeriesRepository seriesRepository;
    private final TeacherProfileRepository teacherProfileRepository;

    public OfficerSeriesController(CourseOfferingRepository courseOfferingRepository,
                                   SeriesRepository seriesRepository,
                                   TeacherProfileRepository teacherProfileRepository) {
        this.courseOfferingRepository = courseOfferingRepository;
        this.seriesRepository = seriesRepository;
        this.teacherProfileRepository = teacherProfileRepository;
    }

    @GetMapping("/{offeringId}/series")
    public String series(@PathVariable Long offeringId, Model model) {
        CourseOffering offering = courseOfferingRepository.findById(offeringId)
            .orElseThrow(() -> new IllegalArgumentException("Offering not found"));
        List<Series> seriesList = seriesRepository.findByOfferingIdOrderBySeriesLetterAsc(offeringId);
        List<TeacherProfile> teachers = teacherProfileRepository.findAll();

        model.addAttribute("offering", offering);
        model.addAttribute("seriesList", seriesList);
        model.addAttribute("teachers", teachers);
        model.addAttribute("seriesForm", new SeriesForm());
        return "officer/series/list";
    }

    @PostMapping("/{offeringId}/series")
    public String createSeries(@PathVariable Long offeringId, @ModelAttribute("seriesForm") SeriesForm form, Model model) {
        CourseOffering offering = courseOfferingRepository.findById(offeringId)
            .orElseThrow(() -> new IllegalArgumentException("Offering not found"));

        String nextLetter = nextSeriesLetter(offeringId);
        if (nextLetter == null) {
            return renderWithError(model, offering, "Series limit reached.");
        }

        Series series = new Series();
        series.setOffering(offering);
        series.setSeriesLetter(nextLetter);
        series.setCapacity(form.getCapacity());

        if (form.getTeacherId() != null) {
            TeacherProfile teacher = teacherProfileRepository.findById(form.getTeacherId())
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found"));
            series.setTeacher(teacher);
        }

        seriesRepository.save(series);
        return "redirect:/officer/offerings/" + offeringId + "/series";
    }

    private String nextSeriesLetter(Long offeringId) {
        long count = seriesRepository.countByOfferingId(offeringId);
        if (count >= 26) {
            return null;
        }
        return String.valueOf((char) ('A' + count));
    }

    private String renderWithError(Model model, CourseOffering offering, String error) {
        List<Series> seriesList = seriesRepository.findByOfferingIdOrderBySeriesLetterAsc(offering.getId());
        List<TeacherProfile> teachers = teacherProfileRepository.findAll();
        model.addAttribute("offering", offering);
        model.addAttribute("seriesList", seriesList);
        model.addAttribute("teachers", teachers);
        model.addAttribute("seriesForm", new SeriesForm());
        model.addAttribute("error", error);
        return "officer/series/list";
    }

    public static class SeriesForm {
        private Integer capacity;
        private Long teacherId;

        public Integer getCapacity() {
            return capacity;
        }

        public void setCapacity(Integer capacity) {
            this.capacity = capacity;
        }

        public Long getTeacherId() {
            return teacherId;
        }

        public void setTeacherId(Long teacherId) {
            this.teacherId = teacherId;
        }
    }
}
