package com.example.smartfacultyscheduler.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartfacultyscheduler.data.model.Section
import com.example.smartfacultyscheduler.ui.viewmodel.SectionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionScreen(
    sectionViewModel: SectionViewModel,
    modifier: Modifier = Modifier
) {
    val sectionList by sectionViewModel.sectionList.collectAsState()
    val error by sectionViewModel.error.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedSectionForEdit by remember { mutableStateOf<Section?>(null) }

    val filteredSections = sectionList.filter { sec ->
        sec.name.contains(searchQuery, ignoreCase = true) || sec.id.contains(searchQuery, ignoreCase = true)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Section", tint = MaterialTheme.colorScheme.onPrimary)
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
                placeholder = { Text("Search by section code or name...") },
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

            // List of Sections
            if (filteredSections.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().weight(1f), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (searchQuery.isEmpty()) "No sections found" else "No search results found",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredSections, key = { it.id }) { section ->
                        SectionCard(
                            section = section,
                            onEditClick = { selectedSectionForEdit = section },
                            onDeleteClick = { sectionViewModel.deleteSection(section.id) }
                        )
                    }
                }
            }
        }
    }

    // Add dialog
    if (showAddDialog) {
        SectionDialog(
            title = "Add Section",
            onDismiss = { showAddDialog = false },
            onConfirm = { section ->
                sectionViewModel.addSection(section) {
                    showAddDialog = false
                }
            }
        )
    }

    // Edit dialog
    if (selectedSectionForEdit != null) {
        SectionDialog(
            title = "Edit Section",
            section = selectedSectionForEdit,
            onDismiss = { selectedSectionForEdit = null },
            onConfirm = { section ->
                sectionViewModel.updateSection(section) {
                    selectedSectionForEdit = null
                }
            }
        )
    }
}

@Composable
fun SectionCard(
    section: Section,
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
                Text(
                    text = section.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ID: ${section.id} • Semester: ${section.semester}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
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

@Composable
fun SectionDialog(
    title: String,
    section: Section? = null,
    onDismiss: () -> Unit,
    onConfirm: (Section) -> Unit
) {
    var id by remember { mutableStateOf(section?.id ?: "") }
    var name by remember { mutableStateOf(section?.name ?: "") }
    var semester by remember { mutableStateOf(section?.semester ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Section ID
                OutlinedTextField(
                    value = id,
                    onValueChange = { id = it },
                    label = { Text("Section ID (e.g. SEC_CSE1A)") },
                    enabled = section == null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Section Name
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Section Name (e.g. BTech CSE 1A)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )

                // Semester
                OutlinedTextField(
                    value = semester,
                    onValueChange = { semester = it },
                    label = { Text("Semester (e.g. 1)") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (id.isNotBlank() && name.isNotBlank() && semester.isNotBlank()) {
                        onConfirm(Section(id, name, semester))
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
