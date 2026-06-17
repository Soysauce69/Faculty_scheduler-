package com.example.smartfacultyscheduler.domain

import com.example.smartfacultyscheduler.data.model.*

sealed class Conflict {
    abstract val message: String

    data class FacultyConflict(
        val day: String,
        val period: Int,
        val facultyId: String,
        val facultyName: String,
        val sections: List<String>
    ) : Conflict() {
        override val message: String
            get() = "$facultyName is assigned to multiple sections (${sections.joinToString()}) on $day at Period $period"
    }

    data class SectionConflict(
        val day: String,
        val period: Int,
        val sectionId: String,
        val sectionName: String,
        val courses: List<String>
    ) : Conflict() {
        override val message: String
            get() = "Section $sectionName has multiple classes (${courses.joinToString()}) on $day at Period $period"
    }

    data class WorkloadConflict(
        val facultyId: String,
        val facultyName: String,
        val currentHours: Int,
        val maxHours: Int
    ) : Conflict() {
        override val message: String
            get() = "Workload limit exceeded for $facultyName: current assignment of $currentHours hours exceeds maximum allowed $maxHours hours per week"
    }
}

object ConflictDetector {
    fun detectConflicts(
        allocations: List<Allocation>,
        faculties: List<Faculty>,
        courses: List<Course>,
        sections: List<Section>
    ): List<Conflict> {
        val conflicts = mutableListOf<Conflict>()

        // 1. Faculty Conflicts: Faculty teaching 2 sections at the same day & period
        val facultyGroups = allocations.filter { it.facultyId.isNotEmpty() }
            .groupBy { Triple(it.day, it.period, it.facultyId) }

        for ((key, allocList) in facultyGroups) {
            if (allocList.size > 1) {
                val (day, period, facultyId) = key
                val faculty = faculties.find { it.id == facultyId }
                val facultyName = faculty?.name ?: "Faculty ($facultyId)"
                val sectionNames = allocList.map { alloc ->
                    sections.find { it.id == alloc.sectionId }?.name ?: alloc.sectionId
                }
                conflicts.add(Conflict.FacultyConflict(day, period, facultyId, facultyName, sectionNames))
            }
        }

        // 2. Section Conflicts: Section having 2 classes at the same day & period
        val sectionGroups = allocations.filter { it.sectionId.isNotEmpty() }
            .groupBy { Triple(it.day, it.period, it.sectionId) }

        for ((key, allocList) in sectionGroups) {
            if (allocList.size > 1) {
                val (day, period, sectionId) = key
                val section = sections.find { it.id == sectionId }
                val sectionName = section?.name ?: "Section ($sectionId)"
                val courseNames = allocList.map { alloc ->
                    courses.find { it.id == alloc.courseId }?.name ?: alloc.courseId
                }
                conflicts.add(Conflict.SectionConflict(day, period, sectionId, sectionName, courseNames))
            }
        }

        // 3. Faculty Workload Limits
        val workloadMap = allocations.filter { it.facultyId.isNotEmpty() }
            .groupBy { it.facultyId }
            .mapValues { (_, list) -> list.size }

        for ((facultyId, hours) in workloadMap) {
            val faculty = faculties.find { it.id == facultyId } ?: continue
            if (hours > faculty.maxWeeklyHours) {
                conflicts.add(Conflict.WorkloadConflict(facultyId, faculty.name, hours, faculty.maxWeeklyHours))
            }
        }

        return conflicts
    }
}
