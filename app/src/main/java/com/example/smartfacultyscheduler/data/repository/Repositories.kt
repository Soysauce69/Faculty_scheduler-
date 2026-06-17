package com.example.smartfacultyscheduler.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.smartfacultyscheduler.data.model.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

// ==========================================
// REPOSITORY INTERFACES
// ==========================================

interface AuthRepository {
    suspend fun login(email: String, password: String): Result<User>
    suspend fun register(email: String, password: String, role: String, department: String): Result<User>
    suspend fun getCurrentUser(): User?
    suspend fun logout()
    fun isUserLoggedIn(): Boolean
}

interface FacultyRepository {
    fun getFaculty(): Flow<List<Faculty>>
    suspend fun addFaculty(faculty: Faculty): Result<Unit>
    suspend fun updateFaculty(faculty: Faculty): Result<Unit>
    suspend fun deleteFaculty(facultyId: String): Result<Unit>
}

interface CourseRepository {
    fun getCourses(): Flow<List<Course>>
    suspend fun addCourse(course: Course): Result<Unit>
    suspend fun updateCourse(course: Course): Result<Unit>
    suspend fun deleteCourse(courseId: String): Result<Unit>
}

interface SectionRepository {
    fun getSections(): Flow<List<Section>>
    suspend fun addSection(section: Section): Result<Unit>
    suspend fun updateSection(section: Section): Result<Unit>
    suspend fun deleteSection(sectionId: String): Result<Unit>
}

interface TimetableRepository {
    fun getTimetables(): Flow<List<Timetable>>
    suspend fun saveTimetable(timetable: Timetable): Result<Unit>
    suspend fun deleteTimetable(timetableId: String): Result<Unit>
}

// ==========================================
// MOCK SHAPED REPOSITORIES
// ==========================================

class MockAuthRepository(private val context: Context) : AuthRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("mock_auth_prefs", Context.MODE_PRIVATE)
    private var currentUser: User? = null

    init {
        // Pre-populate default users
        val usersJson = prefs.getString("users", null)
        if (usersJson == null) {
            val defaultUsers = listOf(
                User("admin_uid", "admin@scheduler.com", "ADMIN", ""),
                User("cse_hod_uid", "cse_hod@scheduler.com", "HOD", "CSE"),
                User("it_hod_uid", "it_hod@scheduler.com", "HOD", "IT")
            )
            prefs.edit().putString("users", Json.encodeToString(defaultUsers)).apply()
        }

        // Restore user session if remembered
        val savedUid = prefs.getString("current_user_uid", null)
        if (savedUid != null) {
            val allUsers = getAllUsers()
            currentUser = allUsers.find { it.uid == savedUid }
        }
    }

    private fun getAllUsers(): List<User> {
        val usersJson = prefs.getString("users", null) ?: return emptyList()
        return try {
            Json.decodeFromString(usersJson)
        } catch (e: Exception) {
            emptyList()
        }
    }

    override suspend fun login(email: String, password: String): Result<User> {
        if (password.length < 6) {
            return Result.failure(Exception("Password must be at least 6 characters"))
        }
        val users = getAllUsers()
        val user = users.find { it.email.equals(email, ignoreCase = true) }
        return if (user != null) {
            currentUser = user
            prefs.edit().putString("current_user_uid", user.uid).apply()
            Result.success(user)
        } else {
            // Register as HOD or Admin for simplicity if user types a new email
            val role = if (email.startsWith("admin")) "ADMIN" else "HOD"
            val dept = if (role == "HOD") email.substringBefore("@").substringAfter("_").uppercase() else ""
            val newUser = User(uid = "uid_${System.currentTimeMillis()}", email = email, role = role, department = dept)
            val updatedList = users + newUser
            prefs.edit().putString("users", Json.encodeToString(updatedList)).apply()
            currentUser = newUser
            prefs.edit().putString("current_user_uid", newUser.uid).apply()
            Result.success(newUser)
        }
    }

    override suspend fun register(email: String, password: String, role: String, department: String): Result<User> {
        val users = getAllUsers().toMutableList()
        if (users.any { it.email.equals(email, ignoreCase = true) }) {
            return Result.failure(Exception("User already exists"))
        }
        val newUser = User(uid = "uid_${System.currentTimeMillis()}", email = email, role = role, department = department)
        users.add(newUser)
        prefs.edit().putString("users", Json.encodeToString(users)).apply()
        currentUser = newUser
        prefs.edit().putString("current_user_uid", newUser.uid).apply()
        return Result.success(newUser)
    }

    override suspend fun getCurrentUser(): User? {
        return currentUser
    }

    override suspend fun logout() {
        currentUser = null
        prefs.edit().remove("current_user_uid").apply()
    }

    override fun isUserLoggedIn(): Boolean {
        return currentUser != null
    }
}

class MockFacultyRepository(private val context: Context) : FacultyRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("mock_faculty_prefs", Context.MODE_PRIVATE)
    private val _facultyFlow = MutableStateFlow<List<Faculty>>(emptyList())

    init {
        loadData()
    }

    private fun loadData() {
        val json = prefs.getString("faculty", null)
        if (json == null) {
            val defaultFaculty = listOf(
                Faculty("F001", "Dr. Sharma", "CSE", "Professor", 16),
                Faculty("F002", "Prof. Verma", "CSE", "Associate Professor", 12),
                Faculty("F003", "Dr. Patel", "IT", "Professor", 16),
                Faculty("F004", "Mrs. Gupta", "CSE", "Assistant Professor", 8)
            )
            prefs.edit().putString("faculty", Json.encodeToString(defaultFaculty)).apply()
            _facultyFlow.value = defaultFaculty
        } else {
            _facultyFlow.value = try {
                Json.decodeFromString(json)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun getFaculty(): Flow<List<Faculty>> = _facultyFlow.asStateFlow()

    override suspend fun addFaculty(faculty: Faculty): Result<Unit> {
        val currentList = _facultyFlow.value.toMutableList()
        if (currentList.any { it.id == faculty.id }) {
            return Result.failure(Exception("Faculty with ID ${faculty.id} already exists"))
        }
        currentList.add(faculty)
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun updateFaculty(faculty: Faculty): Result<Unit> {
        val currentList = _facultyFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == faculty.id }
        if (index == -1) {
            return Result.failure(Exception("Faculty not found"))
        }
        currentList[index] = faculty
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun deleteFaculty(facultyId: String): Result<Unit> {
        val currentList = _facultyFlow.value.toMutableList()
        currentList.removeAll { it.id == facultyId }
        saveList(currentList)
        return Result.success(Unit)
    }

    private fun saveList(list: List<Faculty>) {
        prefs.edit().putString("faculty", Json.encodeToString(list)).apply()
        _facultyFlow.value = list
    }
}

class MockCourseRepository(private val context: Context) : CourseRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("mock_course_prefs", Context.MODE_PRIVATE)
    private val _coursesFlow = MutableStateFlow<List<Course>>(emptyList())

    init {
        loadData()
    }

    private fun loadData() {
        val json = prefs.getString("courses", null)
        if (json == null) {
            val defaultCourses = listOf(
                Course("C001", "Data Structures", "CSE", 4, "F001", "SEC_CSE1A"),
                Course("C002", "Algorithms", "CSE", 4, "F002", "SEC_CSE1A"),
                Course("C003", "Web Technology", "IT", 3, "F003", "SEC_IT1A"),
                Course("C004", "Computer Networks", "CSE", 3, "F001", "SEC_CSE1B")
            )
            prefs.edit().putString("courses", Json.encodeToString(defaultCourses)).apply()
            _coursesFlow.value = defaultCourses
        } else {
            _coursesFlow.value = try {
                Json.decodeFromString(json)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun getCourses(): Flow<List<Course>> = _coursesFlow.asStateFlow()

    override suspend fun addCourse(course: Course): Result<Unit> {
        val currentList = _coursesFlow.value.toMutableList()
        if (currentList.any { it.id == course.id }) {
            return Result.failure(Exception("Course with ID ${course.id} already exists"))
        }
        currentList.add(course)
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun updateCourse(course: Course): Result<Unit> {
        val currentList = _coursesFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == course.id }
        if (index == -1) {
            return Result.failure(Exception("Course not found"))
        }
        currentList[index] = course
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun deleteCourse(courseId: String): Result<Unit> {
        val currentList = _coursesFlow.value.toMutableList()
        currentList.removeAll { it.id == courseId }
        saveList(currentList)
        return Result.success(Unit)
    }

    private fun saveList(list: List<Course>) {
        prefs.edit().putString("courses", Json.encodeToString(list)).apply()
        _coursesFlow.value = list
    }
}

class MockSectionRepository(private val context: Context) : SectionRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("mock_section_prefs", Context.MODE_PRIVATE)
    private val _sectionsFlow = MutableStateFlow<List<Section>>(emptyList())

    init {
        loadData()
    }

    private fun loadData() {
        val json = prefs.getString("sections", null)
        if (json == null) {
            val defaultSections = listOf(
                Section("SEC_CSE1A", "BTech CSE 1A", "1"),
                Section("SEC_CSE1B", "BTech CSE 1B", "1"),
                Section("SEC_IT1A", "BTech IT 1A", "1")
            )
            prefs.edit().putString("sections", Json.encodeToString(defaultSections)).apply()
            _sectionsFlow.value = defaultSections
        } else {
            _sectionsFlow.value = try {
                Json.decodeFromString(json)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun getSections(): Flow<List<Section>> = _sectionsFlow.asStateFlow()

    override suspend fun addSection(section: Section): Result<Unit> {
        val currentList = _sectionsFlow.value.toMutableList()
        if (currentList.any { it.id == section.id }) {
            return Result.failure(Exception("Section with ID ${section.id} already exists"))
        }
        currentList.add(section)
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun updateSection(section: Section): Result<Unit> {
        val currentList = _sectionsFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == section.id }
        if (index == -1) {
            return Result.failure(Exception("Section not found"))
        }
        currentList[index] = section
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun deleteSection(sectionId: String): Result<Unit> {
        val currentList = _sectionsFlow.value.toMutableList()
        currentList.removeAll { it.id == sectionId }
        saveList(currentList)
        return Result.success(Unit)
    }

    private fun saveList(list: List<Section>) {
        prefs.edit().putString("sections", Json.encodeToString(list)).apply()
        _sectionsFlow.value = list
    }
}

class MockTimetableRepository(private val context: Context) : TimetableRepository {
    private val prefs: SharedPreferences = context.getSharedPreferences("mock_timetable_prefs", Context.MODE_PRIVATE)
    private val _timetablesFlow = MutableStateFlow<List<Timetable>>(emptyList())

    init {
        loadData()
    }

    private fun loadData() {
        val json = prefs.getString("timetables", null)
        if (json == null) {
            _timetablesFlow.value = emptyList()
        } else {
            _timetablesFlow.value = try {
                Json.decodeFromString(json)
            } catch (e: Exception) {
                emptyList()
            }
        }
    }

    override fun getTimetables(): Flow<List<Timetable>> = _timetablesFlow.asStateFlow()

    override suspend fun saveTimetable(timetable: Timetable): Result<Unit> {
        val currentList = _timetablesFlow.value.toMutableList()
        val index = currentList.indexOfFirst { it.id == timetable.id }
        if (index != -1) {
            currentList[index] = timetable
        } else {
            currentList.add(timetable)
        }
        saveList(currentList)
        return Result.success(Unit)
    }

    override suspend fun deleteTimetable(timetableId: String): Result<Unit> {
        val currentList = _timetablesFlow.value.toMutableList()
        currentList.removeAll { it.id == timetableId }
        saveList(currentList)
        return Result.success(Unit)
    }

    private fun saveList(list: List<Timetable>) {
        prefs.edit().putString("timetables", Json.encodeToString(list)).apply()
        _timetablesFlow.value = list
    }
}

// ==========================================
// FIRESTORE PRODUCTION REPOSITORIES
// ==========================================

class FirestoreAuthRepository : AuthRepository {
    private val firebaseAuth: FirebaseAuth get() = FirebaseAuth.getInstance()
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()

    override suspend fun login(email: String, password: String): Result<User> {
        return try {
            val authResult = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid ?: throw Exception("Auth failed: Uid is null")
            val snapshot = firestore.collection("users").document(uid).get().await()
            val user = snapshot.toObject(User::class.java) ?: User(uid, email, "HOD", "")
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun register(email: String, password: String, role: String, department: String): Result<User> {
        return try {
            val authResult = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            val uid = authResult.user?.uid ?: throw Exception("Registration failed: Uid is null")
            val user = User(uid, email, role, department)
            firestore.collection("users").document(uid).set(user).await()
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun getCurrentUser(): User? {
        val firebaseUser = firebaseAuth.currentUser ?: return null
        return try {
            val snapshot = firestore.collection("users").document(firebaseUser.uid).get().await()
            snapshot.toObject(User::class.java) ?: User(firebaseUser.uid, firebaseUser.email ?: "", "HOD", "")
        } catch (e: Exception) {
            User(firebaseUser.uid, firebaseUser.email ?: "", "HOD", "")
        }
    }

    override suspend fun logout() {
        firebaseAuth.signOut()
    }

    override fun isUserLoggedIn(): Boolean {
        return firebaseAuth.currentUser != null
    }
}

class FirestoreFacultyRepository : FacultyRepository {
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val _facultyFlow = MutableStateFlow<List<Faculty>>(emptyList())

    init {
        try {
            firestore.collection("faculty").addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val list = snapshot.toObjects(Faculty::class.java)
                    _facultyFlow.value = list
                }
            }
        } catch (e: Exception) {
            // Ignored for offline simulation
        }
    }

    override fun getFaculty(): Flow<List<Faculty>> = _facultyFlow.asStateFlow()

    override suspend fun addFaculty(faculty: Faculty): Result<Unit> {
        return try {
            firestore.collection("faculty").document(faculty.id).set(faculty).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateFaculty(faculty: Faculty): Result<Unit> {
        return addFaculty(faculty)
    }

    override suspend fun deleteFaculty(facultyId: String): Result<Unit> {
        return try {
            firestore.collection("faculty").document(facultyId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class FirestoreCourseRepository : CourseRepository {
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val _coursesFlow = MutableStateFlow<List<Course>>(emptyList())

    init {
        try {
            firestore.collection("courses").addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val list = snapshot.toObjects(Course::class.java)
                    _coursesFlow.value = list
                }
            }
        } catch (e: Exception) {
            // Offline
        }
    }

    override fun getCourses(): Flow<List<Course>> = _coursesFlow.asStateFlow()

    override suspend fun addCourse(course: Course): Result<Unit> {
        return try {
            firestore.collection("courses").document(course.id).set(course).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateCourse(course: Course): Result<Unit> {
        return addCourse(course)
    }

    override suspend fun deleteCourse(courseId: String): Result<Unit> {
        return try {
            firestore.collection("courses").document(courseId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class FirestoreSectionRepository : SectionRepository {
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val _sectionsFlow = MutableStateFlow<List<Section>>(emptyList())

    init {
        try {
            firestore.collection("sections").addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val list = snapshot.toObjects(Section::class.java)
                    _sectionsFlow.value = list
                }
            }
        } catch (e: Exception) {
            // Offline
        }
    }

    override fun getSections(): Flow<List<Section>> = _sectionsFlow.asStateFlow()

    override suspend fun addSection(section: Section): Result<Unit> {
        return try {
            firestore.collection("sections").document(section.id).set(section).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun updateSection(section: Section): Result<Unit> {
        return addSection(section)
    }

    override suspend fun deleteSection(sectionId: String): Result<Unit> {
        return try {
            firestore.collection("sections").document(sectionId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

class FirestoreTimetableRepository : TimetableRepository {
    private val firestore: FirebaseFirestore get() = FirebaseFirestore.getInstance()
    private val _timetablesFlow = MutableStateFlow<List<Timetable>>(emptyList())

    init {
        try {
            firestore.collection("timetables").addSnapshotListener { snapshot, error ->
                if (error == null && snapshot != null) {
                    val list = snapshot.toObjects(Timetable::class.java)
                    _timetablesFlow.value = list
                }
            }
        } catch (e: Exception) {
            // Offline
        }
    }

    override fun getTimetables(): Flow<List<Timetable>> = _timetablesFlow.asStateFlow()

    override suspend fun saveTimetable(timetable: Timetable): Result<Unit> {
        return try {
            firestore.collection("timetables").document(timetable.id).set(timetable).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun deleteTimetable(timetableId: String): Result<Unit> {
        return try {
            firestore.collection("timetables").document(timetableId).delete().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// ==========================================
// PROVIDER & CONFIGURATION
// ==========================================

object RepositoryProvider {
    private var useMock = true // Default to Mock for immediate runtime success in sandbox

    private lateinit var authRepository: AuthRepository
    private lateinit var facultyRepository: FacultyRepository
    private lateinit var courseRepository: CourseRepository
    private lateinit var sectionRepository: SectionRepository
    private lateinit var timetableRepository: TimetableRepository

    fun initialize(context: Context) {
        // Automatically check if Firebase is initialized.
        // We catch exception if it's not (e.g. no google-services config, or missing connection)
        var firebaseAvailable = false
        try {
            val app = com.google.firebase.FirebaseApp.getInstance()
            firebaseAvailable = app != null && !app.options.apiKey.contains("mock")
        } catch (e: Exception) {
            // FirebaseApp is not initialized
        }

        useMock = !firebaseAvailable

        if (useMock) {
            authRepository = MockAuthRepository(context.applicationContext)
            facultyRepository = MockFacultyRepository(context.applicationContext)
            courseRepository = MockCourseRepository(context.applicationContext)
            sectionRepository = MockSectionRepository(context.applicationContext)
            timetableRepository = MockTimetableRepository(context.applicationContext)
        } else {
            authRepository = FirestoreAuthRepository()
            facultyRepository = FirestoreFacultyRepository()
            courseRepository = FirestoreCourseRepository()
            sectionRepository = FirestoreSectionRepository()
            timetableRepository = FirestoreTimetableRepository()
        }
    }

    fun getAuthRepository(): AuthRepository = authRepository
    fun getFacultyRepository(): FacultyRepository = facultyRepository
    fun getCourseRepository(): CourseRepository = courseRepository
    fun getSectionRepository(): SectionRepository = sectionRepository
    fun getTimetableRepository(): TimetableRepository = timetableRepository
    
    fun setMode(mock: Boolean, context: Context) {
        useMock = mock
        initialize(context)
    }

    fun isMockMode(): Boolean = useMock
}
