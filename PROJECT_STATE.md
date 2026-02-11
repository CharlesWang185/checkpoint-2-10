## PROJECT_STATE.md (Implementation Blueprint)
Aligned with the locked project spec.

## Current Progress Checkpoint (2026-02-10)

Working pages/routes:
- /login (DB auth)
- /officer/quarters (create quarter + update state)
- /officer/catalog (course catalog)
- /officer/offerings (offerings + prereqs)
- /officer/series/{seriesId}/meetingblocks (meeting blocks UI reachable via direct URL)

Notes:
- Navigation links between officer pages are not fully wired yet (manual URL typing may be needed).
- Meeting blocks currently testable for CRUD/time fields; teacher/classroom conflict testing requires seed/creation of teachers + classrooms.

---

# 0) Implementation Defaults (Locked)

These defaults are chosen to maximize correctness and reduce scope creep.

## Authentication
- Email + password login only.
- No self-signup: OFFICER creates TEACHER/STUDENT accounts.

## Capacity
- `Series.capacity` is set by OFFICER.
- Validation: `Series.capacity` must be ≤ the classroom capacity of **every** MeetingBlock in the series that has an assigned classroom (lecture/discussion/lab/final).
  - If a MeetingBlock has no classroom yet, skip validation for that block until a classroom is assigned.

## Concurrent Officer Edits
- “Last save wins”, but every save must re-run:
  - teacher conflict check
  - room conflict check
  - capacity validation

## Timezone
- Single campus timezone; no timezone conversion.

## Seed / Demo Data
- Provide initial seed data for development:
  - 1 OFFICER
  - 2 TEACHERS
  - 3+ STUDENTS
  - multiple quarters (at least one ENROLLMENT_OPEN and one LOCKED)
  - sample courses, offerings, series, meeting blocks, and a final exam

---

# 1) Data model spec

## 1.1 Enums

### `Role`
- `OFFICER`
- `TEACHER`
- `STUDENT`

### `QuarterState`
- `HIDDEN`
- `VIEW_ONLY`
- `ENROLLMENT_OPEN`
- `LOCKED`

### `EnrollmentStatus`
- `ENROLLED`
- `WAITLISTED`
- `DROPPED`
- `COMPLETED`
- `CANCELED_BY_ADMIN`
- `WAITLIST_EXPIRED` (internal/audit; hidden from student history)

### `MeetingType`
- `LECTURE`
- `DISCUSSION`
- `LAB`
- `FINAL`

---

## 1.2 Entities (fields + constraints)

### `User`
- `id` (PK)
- `email` (unique, not null)
- `passwordHash` (not null)
- `role` (Role, not null)
- `createdAt`

**Notes**
- Officers create accounts (no self-signup).

---

### `StudentProfile`
- `id` (PK)
- `userId` (FK → User, unique)
- `maxCreditsDefault` (int, e.g., 22)

### `TeacherProfile`
- `id` (PK)
- `userId` (FK → User, unique)
- `department` (string, optional)

---

### `Quarter`
- `id` (PK)
- `code` (string, unique, e.g., `FA26`, `SP26`)
- `state` (QuarterState)
- `displayName` (string, optional)
- `year` (int)
- `term` (int or enum)
- `sortKey` (int; derived from year+term, used for prerequisite “previous quarter” ordering)
- `createdAt`

---

### `CourseCatalog`
Represents canonical course identity across quarters.

- `id` (PK)
- `dept` (string, e.g., `CSE`)
- `number` (string, e.g., `12`)
- `canonicalCode` (string, unique, e.g., `CSE 12`)
- `title` (string)
- `createdAt`

**Canonicalization**
- User inputs like `cse12`, `CSe 12`, `csE12` normalize to canonical `CSE 12` by:
  - strip spaces, uppercase, split letters+digits, render as `DEPT + " " + NUMBER`.

---

### `CourseOffering`
A specific course in a specific quarter (appears once per quarter per catalog course).

- `id` (PK)
- `quarterId` (FK → Quarter, not null)
- `catalogCourseId` (FK → CourseCatalog, not null)
- `credits` (int, not null; set by officer)
- `createdAt`

**Constraint**
- Unique(`quarterId`, `catalogCourseId`)

---

### `OfferingPrerequisite`
Many-to-many link from offering to required catalog courses.

- `id` (PK)
- `offeringId` (FK → CourseOffering)
- `requiredCatalogCourseId` (FK → CourseCatalog)

**Constraint**
- Unique(`offeringId`, `requiredCatalogCourseId`)

---

### `Series`
The package enrollment unit (A/B/C…).

- `id` (PK)
- `offeringId` (FK → CourseOffering)
- `seriesLetter` (string length 1: `A`, `B`, …)
- `teacherId` (FK → TeacherProfile, nullable until assigned)
- `capacity` (int, not null; set by OFFICER)
- `createdAt`

**Constraint**
- Unique(`offeringId`, `seriesLetter`)

**Auto-ID mapping**
- Component codes are implied:
  - Lecture: `A00`
  - Discussion: `A01`
  - Lab: `A02`

---

### `Classroom`
- `id` (PK)
- `building` (string)
- `roomNumber` (string)
- `capacity` (int)
- Unique(`building`, `roomNumber`)

---

### `MeetingBlock`
Represents schedule blocks for the series (lecture/discussion/lab recurring; final one-time).

- `id` (PK)
- `seriesId` (FK → Series, not null)
- `type` (MeetingType)
- `classroomId` (FK → Classroom, nullable until assigned)
- `startTime` (LocalTime)
- `endTime` (LocalTime)
- `daysOfWeekMask` (int bitmask; used for recurring types; 0 for FINAL)
- `finalDate` (LocalDate; only for FINAL; null otherwise)
- `createdAt`

**Constraints**
- At most one FINAL per series (enforce in service layer).
- For recurring types (LECTURE/DISCUSSION/LAB):
  - `daysOfWeekMask != 0`
  - `startTime < endTime`
- For FINAL:
  - `finalDate != null`
  - `startTime < endTime`

---

### `PlanItem`
- `id` (PK)
- `studentId` (FK → StudentProfile)
- `seriesId` (FK → Series)
- `createdAt`

**Constraint**
- Unique(`studentId`, `seriesId`)

Planning does not count toward credits.

---

### `Enrollment`
Enrollment attaches to Series (package), not individual components.

- `id` (PK)
- `studentId` (FK → StudentProfile)
- `seriesId` (FK → Series)
- `status` (EnrollmentStatus)
- `createdAt`
- `updatedAt`
- `waitlistEnqueuedAt` (timestamp; used for FIFO when WAITLISTED)

**Constraints**
- Unique(`studentId`, `seriesId`)
- Student cannot take two series of the same offering in the same quarter (enforce in service layer).

**Indexes**
- (`seriesId`, `status`, `waitlistEnqueuedAt`) for promotions
- (`studentId`, `status`) for schedules and credit sums

---

# 2) Core service contract (business logic)

All student actions depend on `QuarterState`.

## 2.1 Query helpers

### `getVisibleQuartersForStudent(studentId) -> List<Quarter>`
- Return quarters where `state != HIDDEN`.

### `searchOfferings(quarterId, dept?, keyword?) -> List<CourseOfferingView>`
- Allowed only if quarter is visible (not HIDDEN).
- Keyword search ignores spaces and case using canonicalization.

### `getStudentSchedule(quarterId, studentId) -> ScheduleView`
- Include:
  - PLANNED series (if quarter visible)
  - ENROLLED + WAITLISTED
- Render conflicts (student overlaps) by detecting overlaps among meeting blocks.

---

## 2.2 Planning

### `planSeries(studentId, seriesId)`
Allowed when quarter state is `VIEW_ONLY` or `ENROLLMENT_OPEN`.

### `removePlan(studentId, seriesId)`
Allowed when quarter state is `VIEW_ONLY` or `ENROLLMENT_OPEN`.

UI mapping:
- NONE: Plan + Enroll (Enroll disabled in VIEW_ONLY)
- PLANNED: Remove + Enroll
- ENROLLED/WAITLISTED: Drop

---

## 2.3 Enrollment (credit cap + prereqs + waitlist)

### `canStudentAddSeries(studentId, seriesId) -> CanAddResult`
Checks:
1) Quarter state must be `ENROLLMENT_OPEN`.
2) Prerequisites satisfied.
3) Not already ENROLLED/WAITLISTED in another series of same offering.
4) Credit cap:
   - creditsCount = sum credits of ENROLLED + WAITLISTED in this quarter
   - if creditsCount + seriesCredits > maxCredits => false (block both enroll and waitlist; UI greys Enroll)

### `enrollSeries(studentId, seriesId) -> EnrollmentOutcome`
- If capacity available -> ENROLLED
- Else -> WAITLISTED (FIFO by `waitlistEnqueuedAt`)
- Optional: remove matching PlanItem.

### `dropSeries(studentId, seriesId)`
- Set status to DROPPED
- If dropped from ENROLLED, promote earliest WAITLISTED to ENROLLED
- All enroll/drop operations must be transactional to avoid race conditions in waitlist promotion.


---

## 2.4 Prerequisites (no concurrent)

### `isPrereqSatisfied(studentId, offeringId) -> boolean`
For each required catalog course:
- Must exist prior-quarter enrollment with status COMPLETED.
Concurrent (same quarter) never counts.

---

## 2.5 Quarter state transitions

### `setQuarterState(officerId, quarterId, newState)`
If `newState == LOCKED`:
- ENROLLED -> COMPLETED
- WAITLISTED -> WAITLIST_EXPIRED (hidden from student history)

---

# 3) Officer operations (creation + edits + clash rules)

## 3.1 Account creation
### `createUser(officerId, email, role, profileData, initialPassword)`

## 3.2 Catalog & offering
### `createCatalogCourse(officerId, dept, number, title)`
### `createOffering(officerId, quarterId, catalogCourseId, credits, prereqCatalogCourseIds[])`

## 3.3 Series creation (auto-lettering)
### `createSeries(officerId, offeringId) -> Series`
- next letter A, then B, then C…

## 3.4 Meeting blocks & edits (with clash prevention)
### `upsertMeetingBlock(officerId, seriesId, type, classroomId, recurringDaysMask, startTime, endTime, finalDate?)`
- Include FINAL in conflict checking.
- Reject edits that cause teacher or room conflicts.
- After saving/changing any MeetingBlock classroom assignment, re-validate:
  - `Series.capacity <= classroom.capacity` for that MeetingBlock
- If validation fails, reject the change.


**Overlap rule**
- same quarter
- same day (recurring) or same date (final)
- `start < otherEnd && otherStart < end`

## 3.5 Deletion behavior
### `deleteSeries(officerId, seriesId)`
- Mark enrollments as CANCELED_BY_ADMIN; do not hard-delete.
### `deleteOffering(officerId, offeringId)`
- Cancel all enrollments under all series.

---

# 4) Pages / routes map (Thymeleaf MVC)

## Common
- `/login`
- `/` (redirect by role)
- `/logout`

## Officer (`/officer/**`)
- `/officer/quarters`
- `/officer/catalog`
- `/officer/offerings`
- `/officer/offerings/{id}`
- `/officer/offerings/{id}/series/create`
- `/officer/series/{id}`
- `/officer/series/{id}/delete`
- `/officer/users`

## Student (`/student/**`)
- `/student/quarters`
- `/student/quarter/{quarterId}/browse`
- `/student/series/{seriesId}`
- `/student/series/{seriesId}/plan`
- `/student/series/{seriesId}/remove-plan`
- `/student/series/{seriesId}/enroll`
- `/student/series/{seriesId}/drop`
- `/student/quarter/{quarterId}/schedule`
- `/student/history`

## Teacher (`/teacher/**`)
- `/teacher/quarters`
- `/teacher/sections?quarter=...`
- `/teacher/series/{id}/roster`

---

# 5) Testing checklist

- Credit cap blocks both enroll & waitlist; Enroll greys out.
- Waitlist FIFO promotion on drop.
- Waitlist counts credits.
- LOCKED converts ENROLLED->COMPLETED, WAITLISTED->WAITLIST_EXPIRED.
- Prereqs require COMPLETED in prior quarters; no concurrent.
- Teacher/room conflicts reject officer edits (including finals).
- Students allowed to enroll with time conflicts; schedule shows overlaps.
