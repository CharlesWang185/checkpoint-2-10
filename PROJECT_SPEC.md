# Web Registration System Project Specification

(UCSD WebReg--Inspired)

This document captures the current agreed system design. It serves as
the single source of truth for implementation and future discussions.

------------------------------------------------------------------------

## 1. System Overview

A university-style course registration system supporting three user
roles:

-   Registration Officers
-   Teachers
-   Students

The system supports course offerings per quarter, package-based section
enrollment, planning, waitlisting, prerequisites, and quarter lifecycle
control.

------------------------------------------------------------------------

## 2. Roles and Permissions

### Registration Officers

Can: - Create accounts for teachers and students. - Manage course
catalog and offerings. - Create course series (sections). - Assign
teachers, classrooms, meeting times, finals. - Control quarter
visibility and enrollment windows. - Modify schedules while respecting
clash rules. - Delete sections or offerings (with cascading effects).

### Teachers

Can: - View assigned sections. - View student rosters.

### Students

Can: - Browse offerings in visible quarters. - Plan courses anytime a
quarter is visible. - Enroll or drop courses when enrollment is open. -
View timetable and enrollment history.

------------------------------------------------------------------------

## 3. Course Offering Structure

Each quarter contains offerings of catalog courses.

Example: Quarter FA26 → Course Offering: CSE 12

Each offering may contain multiple **Series** (A, B, C...).

Students enroll in a **series package**, not individual components.

------------------------------------------------------------------------

## 4. Section ID Scheme

For each course series:

-   First created series → A
-   Next → B, then C, etc.

Within each series:

  Type         ID
  ------------ -----
  Lecture      A00
  Discussion   A01
  Lab          A02

Discussion and lab are optional but appear at most once per series.

All components share the same student roster.

------------------------------------------------------------------------

## 5. Enrollment Model

Students enroll in a series package.

Enrollment automatically includes all components: - Lecture - Discussion
(if exists) - Lab (if exists) - Final exam (if exists)

Capacity applies to the series as a whole.
- Series capacity is set by the officer and must not exceed the capacity of any assigned classroom used by the series components.

------------------------------------------------------------------------

## 6. Clash Rules

### Teachers

Cannot teach overlapping meeting blocks in the same quarter.

### Classrooms

Cannot host two classes at the same time in the same quarter.

### Students

May enroll in overlapping courses; conflicts are shown visually.

### Finals

Final exams also participate in clash checking for rooms and teachers.

------------------------------------------------------------------------

## 7. Credits and Limits

-   Each course has officer-defined credits (e.g., 4).
-   Students have a max credit limit per quarter (e.g., 22).
-   Credits counted:
    -   ENROLLED
    -   WAITLISTED
-   Planned courses do not count.
-   If limit exceeded:
    -   Enroll and waitlist options are disabled.

------------------------------------------------------------------------

## 8. Waitlist Rules

-   Waitlist acts as FIFO queue.
-   Waitlisted students count toward credit limit.
-   Seat opening automatically promotes earliest waitlisted student.
-   When quarter locks:
    -   ENROLLED → COMPLETED
    -   WAITLISTED → removed (not completed).

------------------------------------------------------------------------

## 9. Quarter Lifecycle States

Each quarter has one state:

### HIDDEN

Students cannot see the quarter.

### VIEW_ONLY

Students may browse and plan but not enroll.

### ENROLLMENT_OPEN

Students may enroll, drop, and waitlist.

### LOCKED

Enrollment changes stop. ENROLLED becomes COMPLETED.

Prerequisites are satisfied using COMPLETED courses.

------------------------------------------------------------------------

## 10. Prerequisite Rule

A course may require prerequisites.

Student must have completed prerequisite courses in previous quarters.

Completion occurs when a quarter becomes LOCKED while student is
enrolled.

Concurrent enrollment does not satisfy prerequisites.

------------------------------------------------------------------------

## 11. Planning and Enrollment UI Flow

Browsing shows: - Plan - Enroll (disabled in VIEW_ONLY)

After planning: - Remove plan - Enroll

After enrollment: - Drop

Planning is always allowed when quarter is visible.

------------------------------------------------------------------------

## 12. Schedule Updates

When officers modify meeting times or assignments: - Changes propagate
automatically. - Teacher and room clashes prevent invalid edits. -
Student schedules update immediately.

------------------------------------------------------------------------

## 13. Final Exams

A series may optionally include one final exam: - Occurs once in final
week. - Time manually set by officer. - Part of enrollment package.

------------------------------------------------------------------------

## 14. Deletion Behavior

If a section or offering is deleted: - Students are de-enrolled. -
Records marked canceled (not erased). - Teachers unassigned. - History
remains auditable.

------------------------------------------------------------------------

## 15. History Rules

Students see historical enrollments only for: - Completed courses.
Dropped or canceled enrollments are excluded.

------------------------------------------------------------------------

## 16. Search Behavior

Students browse offerings within a visible quarter.

Search supports: - Department filter - Keyword search ignoring case and
spaces.

Example inputs: cse12, CSe 12, csE12 → canonical form: CSE 12

------------------------------------------------------------------------

## 17. System Design Principles

-   Enrollment is package-based.
-   Timetables are computed, not stored.
-   All updates propagate automatically.
-   Clash rules strictly enforced for teachers and rooms.

------------------------------------------------------------------------

End of current locked specification.
