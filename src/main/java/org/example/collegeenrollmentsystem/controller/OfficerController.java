package org.example.collegeenrollmentsystem.controller;

import java.util.List;

import org.example.collegeenrollmentsystem.model.Quarter;
import org.example.collegeenrollmentsystem.model.QuarterState;
import org.example.collegeenrollmentsystem.repository.QuarterRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/officer")
public class OfficerController {
    private final QuarterRepository quarterRepository;

    public OfficerController(QuarterRepository quarterRepository) {
        this.quarterRepository = quarterRepository;
    }

    @GetMapping("/quarters")
    public String quarters(Model model) {
        List<Quarter> quarters = quarterRepository.findAll();
        model.addAttribute("quarters", quarters);
        model.addAttribute("states", QuarterState.values());
        model.addAttribute("quarterForm", new QuarterForm());
        return "officer/quarters";
    }

    @PostMapping("/quarters")
    public String createQuarter(@ModelAttribute("quarterForm") QuarterForm form, Model model) {
        String trimmedCode = form.getCode() == null ? null : form.getCode().trim();
        if (trimmedCode == null || trimmedCode.isEmpty()) {
            return renderWithError(model, "Quarter code is required.");
        }
        if (quarterRepository.findByCode(trimmedCode).isPresent()) {
            return renderWithError(model, "Quarter code already exists.");
        }

        Quarter quarter = new Quarter();
        quarter.setCode(trimmedCode);
        quarter.setAcademicYear(form.getAcademicYear());
        quarter.setTerm(form.getTerm());
        quarter.setState(QuarterState.HIDDEN);
        quarter.setSortKey(form.getAcademicYear() * 10 + form.getTerm());
        quarterRepository.save(quarter);

        return "redirect:/officer/quarters";
    }

    @PostMapping("/quarters/{id}/state")
    public String updateQuarterState(@PathVariable Long id, @RequestParam("state") QuarterState state) {
        Quarter quarter = quarterRepository.findById(id)
            .orElseThrow(() -> new IllegalArgumentException("Quarter not found"));
        quarter.setState(state);
        quarterRepository.save(quarter);
        return "redirect:/officer/quarters";
    }

    private String renderWithError(Model model, String error) {
        model.addAttribute("quarters", quarterRepository.findAll());
        model.addAttribute("states", QuarterState.values());
        model.addAttribute("quarterForm", new QuarterForm());
        model.addAttribute("error", error);
        return "officer/quarters";
    }

    public static class QuarterForm {
        private String code;
        private int academicYear;
        private int term;

        public String getCode() {
            return code;
        }

        public void setCode(String code) {
            this.code = code;
        }

        public int getAcademicYear() {
            return academicYear;
        }

        public void setAcademicYear(int academicYear) {
            this.academicYear = academicYear;
        }

        public int getTerm() {
            return term;
        }

        public void setTerm(int term) {
            this.term = term;
        }
    }
}
