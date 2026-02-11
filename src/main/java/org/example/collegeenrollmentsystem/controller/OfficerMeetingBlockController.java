package org.example.collegeenrollmentsystem.controller;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.example.collegeenrollmentsystem.model.Classroom;
import org.example.collegeenrollmentsystem.model.CourseOffering;
import org.example.collegeenrollmentsystem.model.MeetingBlock;
import org.example.collegeenrollmentsystem.model.MeetingType;
import org.example.collegeenrollmentsystem.model.Series;
import org.example.collegeenrollmentsystem.model.TeacherProfile;
import org.example.collegeenrollmentsystem.repository.ClassroomRepository;
import org.example.collegeenrollmentsystem.repository.MeetingBlockRepository;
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
@RequestMapping("/officer/series")
public class OfficerMeetingBlockController {
    private final SeriesRepository seriesRepository;
    private final MeetingBlockRepository meetingBlockRepository;
    private final ClassroomRepository classroomRepository;
    private final TeacherProfileRepository teacherProfileRepository;

    public OfficerMeetingBlockController(SeriesRepository seriesRepository,
                                         MeetingBlockRepository meetingBlockRepository,
                                         ClassroomRepository classroomRepository,
                                         TeacherProfileRepository teacherProfileRepository) {
        this.seriesRepository = seriesRepository;
        this.meetingBlockRepository = meetingBlockRepository;
        this.classroomRepository = classroomRepository;
        this.teacherProfileRepository = teacherProfileRepository;
    }

    @GetMapping("/{seriesId}/meetingblocks")
    public String meetingBlocks(@PathVariable Long seriesId, Model model) {
        Series series = seriesRepository.findById(seriesId)
            .orElseThrow(() -> new IllegalArgumentException("Series not found"));
        List<MeetingBlock> blocks = meetingBlockRepository.findBySeriesId(seriesId);
        List<Classroom> classrooms = classroomRepository.findAll();
        List<TeacherProfile> teachers = teacherProfileRepository.findAll();

        model.addAttribute("series", series);
        model.addAttribute("blocks", blocks);
        model.addAttribute("classrooms", classrooms);
        model.addAttribute("teachers", teachers);
        model.addAttribute("types", MeetingType.values());
        model.addAttribute("blockForm", new MeetingBlockForm());
        return "officer/meetingblocks/list";
    }

    @PostMapping("/{seriesId}/meetingblocks")
    public String createMeetingBlock(@PathVariable Long seriesId,
                                     @ModelAttribute("blockForm") MeetingBlockForm form,
                                     Model model) {
        Series series = seriesRepository.findById(seriesId)
            .orElseThrow(() -> new IllegalArgumentException("Series not found"));

        MeetingBlock block = new MeetingBlock();
        block.setSeries(series);
        if (!applyForm(series, block, form, model)) {
            return renderWithError(model, series, "Unable to create meeting block.");
        }

        meetingBlockRepository.save(block);
        return "redirect:/officer/series/" + seriesId + "/meetingblocks";
    }

    @PostMapping("/meetingblocks/{blockId}")
    public String updateMeetingBlock(@PathVariable Long blockId,
                                     @ModelAttribute("blockForm") MeetingBlockForm form,
                                     Model model) {
        MeetingBlock block = meetingBlockRepository.findById(blockId)
            .orElseThrow(() -> new IllegalArgumentException("Meeting block not found"));
        Series series = block.getSeries();

        if (!applyForm(series, block, form, model)) {
            return renderWithError(model, series, "Unable to update meeting block.");
        }

        meetingBlockRepository.save(block);
        return "redirect:/officer/series/" + series.getId() + "/meetingblocks";
    }

    private boolean applyForm(Series series, MeetingBlock block, MeetingBlockForm form, Model model) {
        if (form.getType() == null) {
            model.addAttribute("error", "Meeting type is required.");
            return false;
        }

        block.setType(form.getType());
        block.setDaysOfWeekMask(form.getDaysOfWeekMask());
        block.setStartTime(form.getStartTime());
        block.setEndTime(form.getEndTime());
        block.setFinalDate(form.getFinalDate());

        if (form.getClassroomId() != null) {
            Classroom classroom = classroomRepository.findById(form.getClassroomId())
                .orElseThrow(() -> new IllegalArgumentException("Classroom not found"));
            if (series.getCapacity() > classroom.getCapacity()) {
                model.addAttribute("error", "Series capacity exceeds classroom capacity.");
                return false;
            }
            block.setClassroom(classroom);
        } else {
            block.setClassroom(null);
        }

        if (form.getTeacherId() != null) {
            TeacherProfile teacher = teacherProfileRepository.findById(form.getTeacherId())
                .orElseThrow(() -> new IllegalArgumentException("Teacher not found"));
            series.setTeacher(teacher);
        }

        if (!passesConflicts(series, block)) {
            model.addAttribute("error", "Teacher or classroom conflict detected.");
            return false;
        }

        return true;
    }

    private boolean passesConflicts(Series series, MeetingBlock candidate) {
        CourseOffering offering = series.getOffering();
        Long quarterId = offering.getQuarter().getId();
        List<MeetingBlock> blocks = meetingBlockRepository.findByQuarterId(quarterId);

        for (MeetingBlock other : blocks) {
            if (candidate.getId() != null && candidate.getId().equals(other.getId())) {
                continue;
            }
            if (!overlaps(candidate, other)) {
                continue;
            }

            if (candidate.getClassroom() != null && other.getClassroom() != null
                && candidate.getClassroom().getId().equals(other.getClassroom().getId())) {
                return false;
            }

            if (series.getTeacher() != null && other.getSeries().getTeacher() != null
                && series.getTeacher().getId().equals(other.getSeries().getTeacher().getId())) {
                return false;
            }
        }

        return true;
    }

    private boolean overlaps(MeetingBlock a, MeetingBlock b) {
        if (a.getStartTime() == null || a.getEndTime() == null || b.getStartTime() == null || b.getEndTime() == null) {
            return false;
        }

        if (!timeOverlap(a.getStartTime(), a.getEndTime(), b.getStartTime(), b.getEndTime())) {
            return false;
        }

        boolean aFinal = a.getType() == MeetingType.FINAL;
        boolean bFinal = b.getType() == MeetingType.FINAL;

        if (aFinal && bFinal) {
            return a.getFinalDate() != null && a.getFinalDate().equals(b.getFinalDate());
        }

        if (aFinal) {
            return overlapsFinalWithRecurring(a.getFinalDate(), b.getDaysOfWeekMask());
        }

        if (bFinal) {
            return overlapsFinalWithRecurring(b.getFinalDate(), a.getDaysOfWeekMask());
        }

        return (a.getDaysOfWeekMask() & b.getDaysOfWeekMask()) != 0;
    }

    private boolean overlapsFinalWithRecurring(LocalDate finalDate, int daysMask) {
        if (finalDate == null || daysMask == 0) {
            return false;
        }
        int bit = dayToMask(finalDate.getDayOfWeek());
        return (daysMask & bit) != 0;
    }

    private int dayToMask(DayOfWeek day) {
        return switch (day) {
            case MONDAY -> 1;
            case TUESDAY -> 2;
            case WEDNESDAY -> 4;
            case THURSDAY -> 8;
            case FRIDAY -> 16;
            case SATURDAY -> 32;
            case SUNDAY -> 64;
        };
    }

    private boolean timeOverlap(LocalTime startA, LocalTime endA, LocalTime startB, LocalTime endB) {
        return startA.isBefore(endB) && startB.isBefore(endA);
    }

    private String renderWithError(Model model, Series series, String error) {
        List<MeetingBlock> blocks = meetingBlockRepository.findBySeriesId(series.getId());
        List<Classroom> classrooms = classroomRepository.findAll();
        List<TeacherProfile> teachers = teacherProfileRepository.findAll();

        model.addAttribute("series", series);
        model.addAttribute("blocks", blocks);
        model.addAttribute("classrooms", classrooms);
        model.addAttribute("teachers", teachers);
        model.addAttribute("types", MeetingType.values());
        model.addAttribute("blockForm", new MeetingBlockForm());
        model.addAttribute("error", error);
        return "officer/meetingblocks/list";
    }

    public static class MeetingBlockForm {
        private MeetingType type;
        private Long classroomId;
        private Long teacherId;
        private int daysOfWeekMask;
        private LocalTime startTime;
        private LocalTime endTime;
        private LocalDate finalDate;

        public MeetingType getType() {
            return type;
        }

        public void setType(MeetingType type) {
            this.type = type;
        }

        public Long getClassroomId() {
            return classroomId;
        }

        public void setClassroomId(Long classroomId) {
            this.classroomId = classroomId;
        }

        public Long getTeacherId() {
            return teacherId;
        }

        public void setTeacherId(Long teacherId) {
            this.teacherId = teacherId;
        }

        public int getDaysOfWeekMask() {
            return daysOfWeekMask;
        }

        public void setDaysOfWeekMask(int daysOfWeekMask) {
            this.daysOfWeekMask = daysOfWeekMask;
        }

        public LocalTime getStartTime() {
            return startTime;
        }

        public void setStartTime(LocalTime startTime) {
            this.startTime = startTime;
        }

        public LocalTime getEndTime() {
            return endTime;
        }

        public void setEndTime(LocalTime endTime) {
            this.endTime = endTime;
        }

        public LocalDate getFinalDate() {
            return finalDate;
        }

        public void setFinalDate(LocalDate finalDate) {
            this.finalDate = finalDate;
        }
    }
}
