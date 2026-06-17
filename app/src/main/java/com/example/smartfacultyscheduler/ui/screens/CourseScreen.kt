package com.example.smartfacultyscheduler.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.smartfacultyscheduler.data.model.Course
import com.example.smartfacultyscheduler.data.model.Faculty
import com.example.smartfacultyscheduler.data.model.Section
import com.example.smartfacultyscheduler.data.model.User
import com.example.smartfacultyscheduler.ui.viewmodel.CourseViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseScreen(
    courseViewModel: CourseViewModel,
    faculties: List<Faculty>,
    sections: List<Section>,
    currentUser: User?,
    modifier: Modifier = Modifier,
    triggerAddDialog: Boolean = false,
    onAddDialogDismissed: () -> Unit = {}
) {
    val courseList by courseViewModel.courseList.collectAsState()
    val error by courseViewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCourseForEdit by remember { mutableStateOf<Course?>(null) }

    LaunchedEffect(triggerAddDialog) {
        if (triggerAddDialog) {
            showAddDialog = true
            onAddDialogDismissed()
        }
    }

    val isHod = currentUser?.role == "HOD"
    val hodDepartment = currentUser?.department ?: ""

    // Filter course list based on search query and department role restriction
    val filteredCourses = courseList.filter { course ->
        val matchesSearch = course.name.contains(searchQuery, ignoreCase = true) || course.id.contains(searchQuery, ignoreCase = true)
        val matchesDepartment = !isHod || course.department.equals(hodDepartment, ignoreCase = true)
        matchesSearch && matchesDepartment
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Course", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search by course code or name...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Error display
            AnimatedVisibility(visible = error != null) {
                error?.let {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                        modifier = Modifier.padding(bottom = 12.dp).fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = it, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            // List of Courses
            if (filteredCourses.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No courses found" else "No search results found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredCourses, key = { it.id }) { course ->
                        val assignedFaculty = faculties.find { it.id == course.facultyId }
                        val assignedSection = sections.find { it.id == course.sectionId }
                        
                        CourseCard(
                            course = course,
                            facultyName = assignedFaculty?.name ?: "Unassigned Faculty",
                            sectionName = assignedSection?.name ?: "Unassigned Section",
                            onEditClick = { selectedCourseForEdit = course },
                            onDeleteClick = { courseViewModel.deleteCourse(course.id) }
                        )
                    }
                }
            }
        }
    }

    // Add dialog
    if (showAddDialog) {
        CourseDialog(
            title = "Add Course",
            initialDepartment = if (isHod) hodDepartment else "",
            isDepartmentLocked = isHod,
            faculties = faculties,
            sections = sections,
            onDismiss = { showAddDialog = false },
            onConfirm = { course ->
                courseViewModel.addCourse(course) {
                    showAddDialog = false
                }
            }
        )
    }

    // Edit dialog
    if (selectedCourseForEdit != null) {
        CourseDialog(
            title = "Edit Course",
            course = selectedCourseForEdit,
            isDepartmentLocked = isHod,
            faculties = faculties,
            sections = sections,
            onDismiss = { selectedCourseForEdit = null },
            onConfirm = { course ->
                courseViewModel.updateCourse(course) {
                    selectedCourseForEdit = null
                }
            }
        )
    }
}

@Composable
fun CourseCard(
    course: Course,
    facultyName: String,
    sectionName: String,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = course.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SuggestionChip(
                        onClick = {},
                        label = { Text(course.department) },
                        modifier = Modifier.height(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Code: ${course.id} • Weekly Hours: ${course.hoursPerWeek} hrs",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                
                // Show Assigned Faculty & Section
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AssistChip(
                        onClick = {},
                        label = { Text("Teacher: $facultyName") },
                        leadingIcon = { Icon(Icons.Default.Person, null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = {},
                        label = { Text("Class: $sectionName") },
                        leadingIcon = { Icon(Icons.Default.Home, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }
            
            Row {
                IconButton(onClick = onEditClick) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.outline)
                }
                IconButton(onClick = onDeleteClick) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseDialog(
    title: String,
    course: Course? = null,
    initialDepartment: String = "",
    isDepartmentLocked: Boolean = false,
    faculties: List<Faculty>,
    sections: List<Section>,
    onDismiss: () -> Unit,
    onConfirm: (Course) -> Unit
) {
    var id by remember { mutableStateOf(course?.id ?: "") }
    var name by remember { mutableStateOf(course?.name ?: "") }
    var department by remember { mutableStateOf(course?.department ?: initialDepartment) }
    var hoursPerWeek by remember { mutableStateOf(course?.hoursPerWeek?.toString() ?: "4") }
    var facultyId by remember { mutableStateOf(course?.facultyId ?: "") }
    var sectionId by remember { mutableStateOf(course?.sectionId ?: "") }

    val departments = listOf("CSE", "IT", "ECE", "ME", "EE")
    var deptExpanded by remember { mutableStateOf(false) }
    var facultyExpanded by remember { mutableStateOf(false) }
    var sectionExpanded by remember { mutableStateOf(false) }

    // Filter faculty members based on department if set
    val filteredFaculties = faculties.filter {
        department.isEmpty() || it.department.equals(department, ignoreCase = true)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Course ID
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text("Course Code (e.g. CS-101)") },
                    enabled = course == null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Course Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Course Name") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Department
                if (isDepartmentLocked) {
                    OutlinedTextField(
                        value = department,
                        onValueChange = {},
                        label = { Text("Department") },
                        enabled = false,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                } else {
                    ExposedDropdownMenuBox(
                        expanded = deptExpanded,
                        onExpandedChange = { deptExpanded = !deptExpanded }
                    ) {
                        OutlinedTextField(
                            value = department,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Department") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = deptExpanded,
                            onDismissRequest = { deptExpanded = false }
                        ) {
                            departments.forEach { dept ->
                                DropdownMenuItem(
                                    text = { Text(dept) },
                                    onClick = {
                                        department = dept
                                        deptExpanded = false
                                        // Clear faculty if department changes
                                        facultyId = ""
                                    }
                                )
                            }
                        }
                    }
                }

                // Hours Per Week
                OutlinedTextField(
                    value = hoursPerWeek,
                    onValueChange = { hoursPerWeek = it },
                    label = { Text("Hours Per Week") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Faculty Dropdown
                ExposedDropdownMenuBox(
                    expanded = facultyExpanded,
                    onExpandedChange = { facultyExpanded = !facultyExpanded }
                ) {
                    val currentFaculty = faculties.find { it.id == facultyId }
                    OutlinedTextField(
                        value = currentFaculty?.name ?: "Select Faculty",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Faculty") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = facultyExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = facultyExpanded,
                        onDismissRequest = { facultyExpanded = false }
                    ) {
                        filteredFaculties.forEach { faculty ->
                            DropdownMenuItem(
                                text = { Text("${faculty.name} (${faculty.designation})") },
                                onClick = {
                                    facultyId = faculty.id
                                    facultyExpanded = false
                                }
                            )
                        }
                    }
                }

                // Section Dropdown
                ExposedDropdownMenuBox(
                    expanded = sectionExpanded,
                    onExpandedChange = { sectionExpanded = !sectionExpanded }
                ) {
                    val currentSection = sections.find { it.id == sectionId }
                    OutlinedTextField(
                        value = currentSection?.name ?: "Select Class Section",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Class Section") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionExpanded) },
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = sectionExpanded,
                        onDismissRequest = { sectionExpanded = false }
                    ) {
                        sections.forEach { sec ->
                            DropdownMenuItem(
                                text = { Text(sec.name) },
                                onClick = {
                                    sectionId = sec.id
                                    sectionExpanded = false
                                }
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (id.isNotBlank() && name.isNotBlank() && department.isNotBlank() && facultyId.isNotBlank() && sectionId.isNotBlank()) {
                        val hours = hoursPerWeek.toIntOrNull() ?: 4
                        onConfirm(Course(id, name, department, hours, facultyId, sectionId))
                    }
                }
            ) {
                Text("Confirm")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
