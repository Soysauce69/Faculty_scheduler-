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
import com.example.smartfacultyscheduler.data.model.Faculty
import com.example.smartfacultyscheduler.data.model.User
import com.example.smartfacultyscheduler.ui.viewmodel.FacultyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FacultyScreen(
    facultyViewModel: FacultyViewModel,
    currentUser: User?,
    modifier: Modifier = Modifier,
    triggerAddDialog: Boolean = false,
    onAddDialogDismissed: () -> Unit = {}
) {
    val facultyList by facultyViewModel.facultyList.collectAsState()
    val error by facultyViewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFacultyForEdit by remember { mutableStateOf<Faculty?>(null) }
    
    // Support triggering the add dialog from Dashboard quick action
    LaunchedEffect(triggerAddDialog) {
        if (triggerAddDialog) {
            showAddDialog = true
            onAddDialogDismissed()
        }
    }

    val isHod = currentUser?.role == "HOD"
    val hodDepartment = currentUser?.department ?: ""

    // Filter faculty list based on search query and department role restriction
    val filteredFaculty = facultyList.filter { faculty ->
        val matchesSearch = faculty.name.contains(searchQuery, ignoreCase = true) || faculty.id.contains(searchQuery, ignoreCase = true)
        val matchesDepartment = !isHod || faculty.department.equals(hodDepartment, ignoreCase = true)
        matchesSearch && matchesDepartment
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Faculty", tint = MaterialTheme.colorScheme.onPrimary)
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
                placeholder = { Text("Search by name or ID...") },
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

            // List of Faculty members
            if (filteredFaculty.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No faculty members found" else "No search results found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredFaculty, key = { it.id }) { faculty ->
                        FacultyCard(
                            faculty = faculty,
                            onEditClick = { selectedFacultyForEdit = faculty },
                            onDeleteClick = { facultyViewModel.deleteFaculty(faculty.id) }
                        )
                    }
                }
            }
        }
    }

    // Add dialog
    if (showAddDialog) {
        FacultyDialog(
            title = "Add Faculty",
            initialDepartment = if (isHod) hodDepartment else "",
            isDepartmentLocked = isHod,
            onDismiss = { showAddDialog = false },
            onConfirm = { faculty ->
                facultyViewModel.addFaculty(faculty) {
                    showAddDialog = false
                }
            }
        )
    }

    // Edit dialog
    if (selectedFacultyForEdit != null) {
        FacultyDialog(
            title = "Edit Faculty",
            faculty = selectedFacultyForEdit,
            isDepartmentLocked = isHod,
            onDismiss = { selectedFacultyForEdit = null },
            onConfirm = { faculty ->
                facultyViewModel.updateFaculty(faculty) {
                    selectedFacultyForEdit = null
                }
            }
        )
    }
}

@Composable
fun FacultyCard(
    faculty: Faculty,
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
                        text = faculty.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    SuggestionChip(
                        onClick = {},
                        label = { Text(faculty.department) },
                        modifier = Modifier.height(24.dp)
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${faculty.designation} • ID: ${faculty.id}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Workload limit",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Max Workload: ${faculty.maxWeeklyHours} hrs/week",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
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
fun FacultyDialog(
    title: String,
    faculty: Faculty? = null,
    initialDepartment: String = "",
    isDepartmentLocked: Boolean = false,
    onDismiss: () -> Unit,
    onConfirm: (Faculty) -> Unit
) {
    var id by remember { mutableStateOf(faculty?.id ?: "") }
    var name by remember { mutableStateOf(faculty?.name ?: "") }
    var department by remember { mutableStateOf(faculty?.department ?: initialDepartment) }
    var designation by remember { mutableStateOf(faculty?.designation ?: "") }
    var maxWeeklyHours by remember { mutableStateOf(faculty?.maxWeeklyHours?.toString() ?: "16") }

    val departments = listOf("CSE", "IT", "ECE", "ME", "EE")
    var deptExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Faculty ID (Locked if editing)
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text("Faculty ID") },
                    enabled = faculty == null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Faculty Name") },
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
                                    }
                                )
                            }
                        }
                    }
                }

                // Designation
                OutlinedTextField(
                    value = designation,
                    onValueChange = { designation = it },
                    label = { Text("Designation (e.g. Professor)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Max Weekly Hours
                OutlinedTextField(
                    value = maxWeeklyHours,
                    onValueChange = { maxWeeklyHours = it },
                    label = { Text("Max Weekly Hours") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (id.isNotBlank() && name.isNotBlank() && department.isNotBlank() && designation.isNotBlank()) {
                        val hours = maxWeeklyHours.toIntOrNull() ?: 16
                        onConfirm(Faculty(id, name, department, designation, hours))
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
