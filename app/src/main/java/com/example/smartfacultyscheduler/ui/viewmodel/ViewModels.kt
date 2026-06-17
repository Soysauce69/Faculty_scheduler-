package com.example.smartfacultyscheduler.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartfacultyscheduler.data.model.*
import com.example.smartfacultyscheduler.data.repository.RepositoryProvider
import com.example.smartfacultyscheduler.domain.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

// ==========================================
// AUTH VIEWMODEL
// ==========================================
class AuthViewModel : ViewModel() {
    private val authRepository = RepositoryProvider.getAuthRepository()

    private val _currentUser = MutableStateFlow<User?>(null)
    val currentUser: StateFlow<User?> = _currentUser.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init {
        checkSession()
    }

    fun checkSession() {
        viewModelScope.launch {
            _currentUser.value = authRepository.getCurrentUser()
        }
    }

    fun login(email: String, password: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _error.value = "Email and password cannot be empty"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            authRepository.login(email, password)
                .onSuccess { user ->
                    _currentUser.value = user
                    _isLoading.value = false
                    onSuccess()
                }
                .onFailure { exception ->
                    _error.value = exception.message ?: "Authentication failed"
                    _isLoading.value = false
                }
        }
    }

    fun register(email: String, password: String, role: String, department: String, onSuccess: () -> Unit) {
        if (email.isBlank() || password.isBlank()) {
            _error.value = "Email and password cannot be empty"
            return
        }
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            authRepository.register(email, password, role, department)
                .onSuccess { user ->
                    _currentUser.value = user
                    _isLoading.value = false
                    onSuccess()
                }
                .onFailure { exception ->
                    _error.value = exception.message ?: "Registration failed"
                    _isLoading.value = false
                }
        }
    }

    fun logout(onSuccess: () -> Unit) {
        viewModelScope.launch {
            authRepository.logout()
            _currentUser.value = null
            onSuccess()
        }
    }

    fun clearError() {
        _error.value = null
    }
}

// ==========================================
// FACULTY VIEWMODEL
// ==========================================
class FacultyViewModel : ViewModel() {
    private val facultyRepository = RepositoryProvider.getFacultyRepository()

    val facultyList: StateFlow<List<Faculty>> = facultyRepository.getFaculty()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun addFaculty(faculty: Faculty, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            facultyRepository.addFaculty(faculty)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun updateFaculty(faculty: Faculty, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            facultyRepository.updateFaculty(faculty)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun deleteFaculty(id: String) {
        viewModelScope.launch {
            _error.value = null
            facultyRepository.deleteFaculty(id)
                .onFailure { _error.value = it.message }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}

// ==========================================
// COURSE VIEWMODEL
// ==========================================
class CourseViewModel : ViewModel() {
    private val courseRepository = RepositoryProvider.getCourseRepository()

    val courseList: StateFlow<List<Course>> = courseRepository.getCourses()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun addCourse(course: Course, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            courseRepository.addCourse(course)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun updateCourse(course: Course, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            courseRepository.updateCourse(course)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun deleteCourse(id: String) {
        viewModelScope.launch {
            _error.value = null
            courseRepository.deleteCourse(id)
                .onFailure { _error.value = it.message }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}

// ==========================================
// SECTION VIEWMODEL
// ==========================================
class SectionViewModel : ViewModel() {
    private val sectionRepository = RepositoryProvider.getSectionRepository()

    val sectionList: StateFlow<List<Section>> = sectionRepository.getSections()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun addSection(section: Section, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            sectionRepository.addSection(section)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun updateSection(section: Section, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _error.value = null
            sectionRepository.updateSection(section)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun deleteSection(id: String) {
        viewModelScope.launch {
            _error.value = null
            sectionRepository.deleteSection(id)
                .onFailure { _error.value = it.message }
        }
    }
    
    fun clearError() {
        _error.value = null
    }
}

// ==========================================
// TIMETABLE VIEWMODEL
// ==========================================
class TimetableViewModel : ViewModel() {
    private val timetableRepository = RepositoryProvider.getTimetableRepository()
    private val facultyRepository = RepositoryProvider.getFacultyRepository()
    private val courseRepository = RepositoryProvider.getCourseRepository()
    private val sectionRepository = RepositoryProvider.getSectionRepository()

    val timetablesList: StateFlow<List<Timetable>> = timetableRepository.getTimetables()
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _currentTimetable = MutableStateFlow<Timetable?>(null)
    val currentTimetable: StateFlow<Timetable?> = _currentTimetable.asStateFlow()

    private val _generationResult = MutableStateFlow<GenerationResult?>(null)
    val generationResult: StateFlow<GenerationResult?> = _generationResult.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Conflicts list computed reactively from the current allocations
    val conflicts: StateFlow<List<Conflict>> = combine(
        _currentTimetable.filterNotNull(),
        facultyRepository.getFaculty(),
        courseRepository.getCourses(),
        sectionRepository.getSections()
    ) { timetable, faculties, courses, sections ->
        ConflictDetector.detectConflicts(timetable.allocations, faculties, courses, sections)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun selectTimetable(timetable: Timetable) {
        _currentTimetable.value = timetable
        _generationResult.value = null
    }

    fun createEmptyTimetable(name: String) {
        _currentTimetable.value = Timetable(
            id = "T_${System.currentTimeMillis()}",
            name = name,
            createdAt = System.currentTimeMillis(),
            allocations = emptyList()
        )
        _generationResult.value = null
    }

    fun generateTimetable(name: String, faculties: List<Faculty>, courses: List<Course>, sections: List<Section>) {
        val result = TimetableGenerator.generate(faculties, courses, sections)
        _generationResult.value = result
        _currentTimetable.value = Timetable(
            id = "T_${System.currentTimeMillis()}",
            name = name,
            createdAt = System.currentTimeMillis(),
            allocations = result.allocations
        )
    }

    fun updateAllocation(day: String, period: Int, facultyId: String, courseId: String, sectionId: String) {
        val timetable = _currentTimetable.value ?: return
        
        // Remove existing allocation for this section at this timeslot
        val cleanedAllocations = timetable.allocations.filterNot { 
            it.day == day && it.period == period && it.sectionId == sectionId 
        }.toMutableList()

        // If courseId is not empty, add the new allocation
        if (courseId.isNotEmpty() && facultyId.isNotEmpty()) {
            cleanedAllocations.add(
                Allocation(
                    day = day,
                    period = period,
                    facultyId = facultyId,
                    courseId = courseId,
                    sectionId = sectionId
                )
            )
        }

        _currentTimetable.value = timetable.copy(allocations = cleanedAllocations)
    }

    fun saveTimetable(onSuccess: () -> Unit) {
        val timetable = _currentTimetable.value ?: return
        
        // Block save if there are conflicts
        if (conflicts.value.isNotEmpty()) {
            _error.value = "Cannot save: timetable has unresolved conflicts"
            return
        }

        viewModelScope.launch {
            _error.value = null
            timetableRepository.saveTimetable(timetable)
                .onSuccess { onSuccess() }
                .onFailure { _error.value = it.message }
        }
    }

    fun deleteTimetable(id: String) {
        viewModelScope.launch {
            timetableRepository.deleteTimetable(id)
            if (_currentTimetable.value?.id == id) {
                _currentTimetable.value = null
            }
        }
    }

    fun clearError() {
        _error.value = null
    }
}

// ==========================================
// DASHBOARD VIEWMODEL
// ==========================================
class DashboardViewModel : ViewModel() {
    private val facultyRepository = RepositoryProvider.getFacultyRepository()
    private val courseRepository = RepositoryProvider.getCourseRepository()
    private val sectionRepository = RepositoryProvider.getSectionRepository()
    private val timetableRepository = RepositoryProvider.getTimetableRepository()

    val totalFaculty: StateFlow<Int> = facultyRepository.getFaculty()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalCourses: StateFlow<Int> = courseRepository.getCourses()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalSections: StateFlow<Int> = sectionRepository.getSections()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalTimetables: StateFlow<Int> = timetableRepository.getTimetables()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    // Detect conflicts in saved timetables to report count on dashboard
    val activeConflictsCount: StateFlow<Int> = combine(
        timetableRepository.getTimetables(),
        facultyRepository.getFaculty(),
        courseRepository.getCourses(),
        sectionRepository.getSections()
    ) { timetables, faculties, courses, sections ->
        timetables.sumOf { timetable ->
            ConflictDetector.detectConflicts(timetable.allocations, faculties, courses, sections).size
        }
    }.stateIn(viewModelScope, SharingStarted.Lazily, 0)
}
