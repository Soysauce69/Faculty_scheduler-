package com.example.smartfacultyscheduler.domain

import com.example.smartfacultyscheduler.data.model.*

data class UnallocatedCourseInfo(
    val course: Course,
    val remainingHours: Int,
    val reason: String
)

data class GenerationResult(
    val allocations: List<Allocation>,
    val unallocatedCourses: List<UnallocatedCourseInfo>
)

object TimetableGenerator {
    val DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val PERIODS = 1..8

    fun generate(
        faculties: List<Faculty>,
        courses: List<Course>,
        sections: List<Section>
    ): GenerationResult {
        val allocations = mutableListOf<Allocation>()
        val unallocatedCourses = mutableListOf<UnallocatedCourseInfo>()
        
        // Track faculty workloads during generation
        val facultyWorkloads = faculties.associate { it.id to 0 }.toMutableMap()
        
        // Sort courses: prioritize courses with higher hours per week (harder to place)
        val sortedCourses = courses.sortedByDescending { it.hoursPerWeek }

        for (course in sortedCourses) {
            val facultyId = course.facultyId
            val sectionId = course.sectionId
            
            if (facultyId.isEmpty() || sectionId.isEmpty()) {
                unallocatedCourses.add(
                    UnallocatedCourseInfo(
                        course,
                        course.hoursPerWeek,
                        "Missing faculty or section assignment"
                    )
                )
                continue
            }

            val faculty = faculties.find { it.id == facultyId }
            val maxHours = faculty?.maxWeeklyHours ?: 0
            
            var allocatedHours = 0
            val targetHours = course.hoursPerWeek

            // Generate all possible slots (day x period)
            val slots = mutableListOf<Pair<String, Int>>()
            for (day in DAYS) {
                for (period in PERIODS) {
                    slots.add(day to period)
                }
            }

            // Heuristic sorting: spread slots so we try to schedule on different days first.
            // E.g., Period 1 Monday, Period 1 Tuesday, Period 1 Wednesday...
            slots.sortWith(compareBy({ it.second }, { it.first }))

            // Pass 1: Strict allocation (no double booking, workload limits, and try to avoid same course twice in one day)
            for ((day, period) in slots) {
                if (allocatedHours >= targetHours) break

                // Check faculty workload limit
                val currentWorkload = facultyWorkloads[facultyId] ?: 0
                if (currentWorkload >= maxHours) break

                // Check section availability in this slot
                val isSectionBusy = allocations.any { it.day == day && it.period == period && it.sectionId == sectionId }
                if (isSectionBusy) continue

                // Check faculty availability in this slot
                val isFacultyBusy = allocations.any { it.day == day && it.period == period && it.facultyId == facultyId }
                if (isFacultyBusy) continue

                // Soft constraint: Avoid scheduling the same course twice in the same section on the same day if possible
                val isCourseOnDay = allocations.any { it.day == day && it.courseId == course.id && it.sectionId == sectionId }
                if (isCourseOnDay) continue

                // Allocate slot!
                allocations.add(Allocation(day, period, facultyId, course.id, sectionId))
                facultyWorkloads[facultyId] = currentWorkload + 1
                allocatedHours++
            }

            // Pass 2: Relaxed allocation (allow same course on same day if required to meet hoursPerWeek target)
            if (allocatedHours < targetHours) {
                for ((day, period) in slots) {
                    if (allocatedHours >= targetHours) break

                    val currentWorkload = facultyWorkloads[facultyId] ?: 0
                    if (currentWorkload >= maxHours) break

                    val isSectionBusy = allocations.any { it.day == day && it.period == period && it.sectionId == sectionId }
                    if (isSectionBusy) continue

                    val isFacultyBusy = allocations.any { it.day == day && it.period == period && it.facultyId == facultyId }
                    if (isFacultyBusy) continue

                    // Check if this slot was already allocated in Pass 1 to this course-section (redundancy check)
                    val isSlotAllocatedToThis = allocations.any { it.day == day && it.period == period && it.courseId == course.id && it.sectionId == sectionId }
                    if (isSlotAllocatedToThis) continue

                    // Allocate slot!
                    allocations.add(Allocation(day, period, facultyId, course.id, sectionId))
                    facultyWorkloads[facultyId] = currentWorkload + 1
                    allocatedHours++
                }
            }

            // If we still could not allocate all weekly hours
            if (allocatedHours < targetHours) {
                val remaining = targetHours - allocatedHours
                val reason = if ((facultyWorkloads[facultyId] ?: 0) >= maxHours) {
                    "Faculty workload limit ($maxHours hrs) reached"
                } else {
                    "No free conflict-free slots found for section/faculty"
                }
                unallocatedCourses.add(UnallocatedCourseInfo(course, remaining, reason))
            }
        }

        return GenerationResult(allocations, unallocatedCourses)
    }
}
