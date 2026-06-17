package com.example.smartfacultyscheduler.ui.main

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.smartfacultyscheduler.ui.screens.*
import com.example.smartfacultyscheduler.ui.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val currentUser by authViewModel.currentUser.collectAsState()

    // Instantiate ViewModels
    val dashboardViewModel: DashboardViewModel = viewModel()
    val facultyViewModel: FacultyViewModel = viewModel()
    val courseViewModel: CourseViewModel = viewModel()
    val sectionViewModel: SectionViewModel = viewModel()
    val timetableViewModel: TimetableViewModel = viewModel()

    // Nav Bar State
    var selectedTab by remember { mutableStateOf("dashboard") }

    // Quick Action Triggers from Dashboard
    var triggerFacultyAdd by remember { mutableStateOf(false) }
    var triggerCourseAdd by remember { mutableStateOf(false) }
    var triggerTimetableGenerate by remember { mutableStateOf(false) }

    // Log out redirection
    LaunchedEffect(currentUser) {
        if (currentUser == null) {
            onLogout()
        }
    }

    val faculties by facultyViewModel.facultyList.collectAsState()
    val courses by courseViewModel.courseList.collectAsState()
    val sections by sectionViewModel.sectionList.collectAsState()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == "dashboard",
                    onClick = { selectedTab = "dashboard" },
                    icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                    label = { Text("Dashboard") }
                )
                NavigationBarItem(
                    selected = selectedTab == "faculty",
                    onClick = { selectedTab = "faculty" },
                    icon = { Icon(Icons.Default.Person, contentDescription = "Faculty") },
                    label = { Text("Faculty") }
                )
                NavigationBarItem(
                    selected = selectedTab == "courses",
                    onClick = { selectedTab = "courses" },
                    icon = { Icon(Icons.Default.Menu, contentDescription = "Courses") },
                    label = { Text("Courses") }
                )
                NavigationBarItem(
                    selected = selectedTab == "sections",
                    onClick = { selectedTab = "sections" },
                    icon = { Icon(Icons.Default.Star, contentDescription = "Sections") },
                    label = { Text("Sections") }
                )
                NavigationBarItem(
                    selected = selectedTab == "scheduler",
                    onClick = { selectedTab = "scheduler" },
                    icon = { Icon(Icons.Default.DateRange, contentDescription = "Scheduler") },
                    label = { Text("Scheduler") }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (selectedTab) {
                "dashboard" -> {
                    DashboardScreen(
                        dashboardViewModel = dashboardViewModel,
                        authViewModel = authViewModel,
                        onQuickAction = { action ->
                            when (action) {
                                "faculty_add" -> {
                                    selectedTab = "faculty"
                                    triggerFacultyAdd = true
                                }
                                "course_add" -> {
                                    selectedTab = "courses"
                                    triggerCourseAdd = true
                                }
                                "timetable_generate" -> {
                                    selectedTab = "scheduler"
                                    triggerTimetableGenerate = true
                                }
                                "timetable_view" -> {
                                    selectedTab = "scheduler"
                                }
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                "faculty" -> {
                    FacultyScreen(
                        facultyViewModel = facultyViewModel,
                        currentUser = currentUser,
                        triggerAddDialog = triggerFacultyAdd,
                        onAddDialogDismissed = { triggerFacultyAdd = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                "courses" -> {
                    CourseScreen(
                        courseViewModel = courseViewModel,
                        faculties = faculties,
                        sections = sections,
                        currentUser = currentUser,
                        triggerAddDialog = triggerCourseAdd,
                        onAddDialogDismissed = { triggerCourseAdd = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                "sections" -> {
                    SectionScreen(
                        sectionViewModel = sectionViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                "scheduler" -> {
                    TimetableScreen(
                        timetableViewModel = timetableViewModel,
                        facultyViewModel = facultyViewModel,
                        courseViewModel = courseViewModel,
                        sectionViewModel = sectionViewModel,
                        currentUser = currentUser,
                        triggerAutoGenerate = triggerTimetableGenerate,
                        onAutoGenerateHandled = { triggerTimetableGenerate = false },
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}
