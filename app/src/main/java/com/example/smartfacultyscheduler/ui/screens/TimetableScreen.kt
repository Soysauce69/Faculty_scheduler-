package com.example.smartfacultyscheduler.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartfacultyscheduler.data.model.*
import com.example.smartfacultyscheduler.domain.Conflict
import com.example.smartfacultyscheduler.ui.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen(
    timetableViewModel: TimetableViewModel,
    facultyViewModel: FacultyViewModel,
    courseViewModel: CourseViewModel,
    sectionViewModel: SectionViewModel,
    currentUser: User?,
    modifier: Modifier = Modifier,
    triggerAutoGenerate: Boolean = false,
    onAutoGenerateHandled: () -> Unit = {}
) {
    val timetables by timetableViewModel.timetablesList.collectAsState()
    val currentTimetable by timetableViewModel.currentTimetable.collectAsState()
    val generationResult by timetableViewModel.generationResult.collectAsState()
    val conflicts by timetableViewModel.conflicts.collectAsState()
    val error by timetableViewModel.error.collectAsState()

    val faculties by facultyViewModel.facultyList.collectAsState()
    val courses by courseViewModel.courseList.collectAsState()
    val sections by sectionViewModel.sectionList.collectAsState()

    var showNamingDialog by remember { mutableStateOf(false) }
    var showCellEditDialog by remember { mutableStateOf<Pair<String, Int>?>(null) } // Day to Period
    var selectedSectionId by remember { mutableStateOf("") }
    var selectedFacultyId by remember { mutableStateOf("") }

    var showTimetableDropdown by remember { mutableStateOf(false) }
    var viewMode by remember { mutableStateOf("SECTION") } // SECTION or FACULTY view

    // Trigger auto-generate from Dashboard quick action
    LaunchedEffect(triggerAutoGenerate) {
        if (triggerAutoGenerate) {
            showNamingDialog = true
            onAutoGenerateHandled()
        }
    }

    // Initialize default selections
    LaunchedEffect(sections, faculties) {
        if (selectedSectionId.isEmpty() && sections.isNotEmpty()) {
            selectedSectionId = sections.first().id
        }
        if (selectedFacultyId.isEmpty() && faculties.isNotEmpty()) {
            selectedFacultyId = faculties.first().id
        }
    }

    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    val periods = 1..8

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Timetable Selector Dropdown
                    ExposedDropdownMenuBox(
                        expanded = showTimetableDropdown,
                        onExpandedChange = { showTimetableDropdown = !showTimetableDropdown },
                        modifier = Modifier.weight(1f)
                    ) {
                        OutlinedTextField(
                            value = currentTimetable?.name ?: "No Timetable Selected",
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Timetable Schedule") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = showTimetableDropdown) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = showTimetableDropdown,
                            onDismissRequest = { showTimetableDropdown = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("+ Create Empty Timetable") },
                                onClick = {
                                    showNamingDialog = true
                                    showTimetableDropdown = false
                                }
                            )
                            if (timetables.isNotEmpty()) {
                                Divider()
                            }
                            timetables.forEach { t ->
                                DropdownMenuItem(
                                    text = { Text(t.name) },
                                    onClick = {
                                        timetableViewModel.selectTimetable(t)
                                        showTimetableDropdown = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Action Buttons
                    Row {
                        IconButton(
                            onClick = { showNamingDialog = true },
                            colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Auto-Generate", tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                timetableViewModel.saveTimetable {
                                    // Saved successfully!
                                }
                            },
                            enabled = currentTimetable != null && conflicts.isEmpty()
                        ) {
                            Text("Save")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // View Mode Toggle (Filter by Section vs Filter by Faculty)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(modifier = Modifier.weight(1f)) {
                        FilterChip(
                            selected = viewMode == "SECTION",
                            onClick = { viewMode = "SECTION" },
                            label = { Text("By Section") }
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilterChip(
                            selected = viewMode == "FACULTY",
                            onClick = { viewMode = "FACULTY" },
                            label = { Text("By Faculty") }
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    // Filter dropdown (either Sections list or Faculty list)
                    if (viewMode == "SECTION") {
                        var sectionDropdownExpanded by remember { mutableStateOf(false) }
                        val selectedSection = sections.find { it.id == selectedSectionId }
                        ExposedDropdownMenuBox(
                            expanded = sectionDropdownExpanded,
                            onExpandedChange = { sectionDropdownExpanded = !sectionDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedSection?.name ?: "Select Section",
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.menuAnchor().width(160.dp),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = sectionDropdownExpanded) },
                                shape = RoundedCornerShape(8.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = sectionDropdownExpanded,
                                onDismissRequest = { sectionDropdownExpanded = false }
                            ) {
                                sections.forEach { sec ->
                                    DropdownMenuItem(
                                        text = { Text(sec.name) },
                                        onClick = {
                                            selectedSectionId = sec.id
                                            sectionDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        var facultyDropdownExpanded by remember { mutableStateOf(false) }
                        val selectedFaculty = faculties.find { it.id == selectedFacultyId }
                        ExposedDropdownMenuBox(
                            expanded = facultyDropdownExpanded,
                            onExpandedChange = { facultyDropdownExpanded = !facultyDropdownExpanded }
                        ) {
                            OutlinedTextField(
                                value = selectedFaculty?.name ?: "Select Faculty",
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier.menuAnchor().width(160.dp),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = facultyDropdownExpanded) },
                                shape = RoundedCornerShape(8.dp)
                            )
                            ExposedDropdownMenu(
                                expanded = facultyDropdownExpanded,
                                onDismissRequest = { facultyDropdownExpanded = false }
                            ) {
                                faculties.forEach { fac ->
                                    DropdownMenuItem(
                                        text = { Text(fac.name) },
                                        onClick = {
                                            selectedFacultyId = fac.id
                                            facultyDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Live Error / Conflict Message Banner
            AnimatedVisibility(visible = error != null || conflicts.isNotEmpty()) {
                Column(modifier = Modifier.padding(bottom = 16.dp)) {
                    if (error != null) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Warning, contentDescription = "Error", tint = MaterialTheme.colorScheme.error)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = error ?: "", color = MaterialTheme.colorScheme.onErrorContainer)
                                Spacer(modifier = Modifier.weight(1f))
                                IconButton(onClick = { timetableViewModel.clearError() }) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", tint = MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                        }
                    }

                    if (conflicts.isNotEmpty()) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Warning, contentDescription = "Conflict Warning", tint = MaterialTheme.colorScheme.error)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Faculty/Workload Conflicts Detected (${conflicts.size})",
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                conflicts.forEach { conflict ->
                                    Text(
                                        text = "• ${conflict.message}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Timetable Generator Unallocated Warnings
            AnimatedVisibility(visible = generationResult?.unallocatedCourses?.isNotEmpty() == true) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Info, contentDescription = "Unallocated Courses", tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Some courses could not be scheduled fully:",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        generationResult?.unallocatedCourses?.forEach { info ->
                            Text(
                                text = "• ${info.course.name} (${info.course.id}): ${info.remainingHours} hrs unallocated. Reason: ${info.reason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            if (currentTimetable == null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.DateRange,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.size(64.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Active Timetable",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = { showNamingDialog = true }) {
                            Text("Create or Generate Timetable")
                        }
                    }
                }
            } else {
                // Horizontal scrollable schedule grid
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    Column {
                        // Headers Row: Monday - Saturday
                        Row {
                            // Empty corner cell
                            Box(
                                modifier = Modifier
                                    .width(80.dp)
                                    .height(48.dp)
                                    .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Period",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            days.forEach { day ->
                                Box(
                                    modifier = Modifier
                                        .width(140.dp)
                                        .height(48.dp)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = day,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        // Periods Rows 1 to 8
                        periods.forEach { period ->
                            Row {
                                // Period Label Cell
                                Box(
                                    modifier = Modifier
                                        .width(80.dp)
                                        .height(72.dp)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                        .background(MaterialTheme.colorScheme.surfaceVariant),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$period",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                // Day slots
                                days.forEach { day ->
                                    val cellAllocation = currentTimetable?.allocations?.find { alloc ->
                                        alloc.day == day && alloc.period == period && 
                                        if (viewMode == "SECTION") alloc.sectionId == selectedSectionId 
                                        else alloc.facultyId == selectedFacultyId
                                    }

                                    val cellCourse = cellAllocation?.let { alloc -> courses.find { it.id == alloc.courseId } }
                                    val cellFaculty = cellAllocation?.let { alloc -> faculties.find { it.id == alloc.facultyId } }
                                    val cellSection = cellAllocation?.let { alloc -> sections.find { it.id == alloc.sectionId } }

                                    val isHodLocked = currentUser?.role == "HOD"

                                    Box(
                                        modifier = Modifier
                                            .width(140.dp)
                                            .height(72.dp)
                                            .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant)
                                            .background(
                                                if (cellAllocation != null) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                                                else Color.Transparent
                                            )
                                            .clickable(enabled = !isHodLocked || viewMode == "SECTION") {
                                                // Only allow editing in Section View, and for Admin or authorized HOD
                                                showCellEditDialog = day to period
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (cellAllocation != null) {
                                            Column(
                                                modifier = Modifier.padding(6.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Text(
                                                    text = cellCourse?.name ?: cellAllocation.courseId,
                                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = if (viewMode == "SECTION") "Prof: ${cellFaculty?.name ?: cellAllocation.facultyId}"
                                                           else "Sec: ${cellSection?.name ?: cellAllocation.sectionId}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                                                    textAlign = TextAlign.Center,
                                                    maxLines = 1
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "+ Assign",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Auto-Generate / Create Naming Dialog
    if (showNamingDialog) {
        var timetableName by remember { mutableStateOf("") }
        var isGeneration by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { showNamingDialog = false },
            title = { Text(if (isGeneration) "Auto-Generate Timetable" else "Create Empty Timetable") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = isGeneration, onClick = { isGeneration = true })
                        Text("Auto-Generate schedule using AI algorithm")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = !isGeneration, onClick = { isGeneration = false })
                        Text("Start with a blank schedule")
                    }
                    OutlinedTextField(
                        value = timetableName,
                        onValueChange = { timetableName = it },
                        label = { Text("Timetable Name (e.g. Fall 2026)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (timetableName.isNotBlank()) {
                            if (isGeneration) {
                                timetableViewModel.generateTimetable(timetableName, faculties, courses, sections)
                            } else {
                                timetableViewModel.createEmptyTimetable(timetableName)
                            }
                            showNamingDialog = false
                        }
                    }
                ) {
                    Text("Create")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNamingDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Interactive Cell Edit Dialog (Choose Course to schedule in this cell)
    if (showCellEditDialog != null) {
        val (day, period) = showCellEditDialog!!
        val filteredCoursesForSection = courses.filter { it.sectionId == selectedSectionId }
        val currentCellAllocation = currentTimetable?.allocations?.find { it.day == day && it.period == period && it.sectionId == selectedSectionId }

        AlertDialog(
            onDismissRequest = { showCellEditDialog = null },
            title = { Text("Edit Allocation - $day Period $period") },
            text = {
                Column(modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                    Text(
                        text = "Select a course to allocate for Section: ${sections.find { it.id == selectedSectionId }?.name ?: selectedSectionId}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )

                    // Clear Option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                timetableViewModel.updateAllocation(day, period, "", "", selectedSectionId)
                                showCellEditDialog = null
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = "Clear", tint = MaterialTheme.colorScheme.error)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text("Clear Timeslot (Unassign)", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                    Divider()

                    // Course list options
                    filteredCoursesForSection.forEach { course ->
                        val courseFaculty = faculties.find { it.id == course.facultyId }
                        val isSelected = currentCellAllocation?.courseId == course.id

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    timetableViewModel.updateAllocation(
                                        day = day,
                                        period = period,
                                        facultyId = course.facultyId,
                                        courseId = course.id,
                                        sectionId = selectedSectionId
                                    )
                                    showCellEditDialog = null
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = course.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Instructor: ${courseFaculty?.name ?: course.facultyId}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Divider()
                    }

                    if (filteredCoursesForSection.isEmpty()) {
                        Text(
                            text = "No courses linked to this section in Faculty Management.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCellEditDialog = null }) {
                    Text("Close")
                }
            }
        )
    }
}
