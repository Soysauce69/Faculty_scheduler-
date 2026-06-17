package com.example.smartfacultyscheduler.data.model

import kotlinx.serialization.Serializable

@Serializable
data class User(
    val uid: String = "",
    val email: String = "",
    val role: String = "", // "ADMIN" or "HOD"
    val department: String = "" // E.g., "CSE" (if HOD)
)

@Serializable
data class Faculty(
    val id: String = "",
    val name: String = "",
    val department: String = "",
    val designation: String = "",
    val maxWeeklyHours: Int = 0
)

@Serializable
data class Course(
    val id: String = "",
    val name: String = "",
    val department: String = "",
    val hoursPerWeek: Int = 0,
    val facultyId: String = "",
    val sectionId: String = ""
)

@Serializable
data class Section(
    val id: String = "",
    val name: String = "",
    val semester: String = ""
)

@Serializable
data class Allocation(
    val day: String = "",       // "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"
    val period: Int = 1,        // 1 to 8
    val facultyId: String = "",
    val courseId: String = "",
    val sectionId: String = ""
)

@Serializable
data class Timetable(
    val id: String = "",
    val name: String = "",
    val createdAt: Long = 0L,
    val allocations: List<Allocation> = emptyList()
)
