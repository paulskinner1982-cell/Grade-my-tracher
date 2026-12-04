package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GradeTeacherRepository
import com.example.data.InstructionLanguage
import com.example.data.Review
import com.example.data.SavedTeacher
import com.example.data.School
import com.example.data.SchoolLevel
import com.example.data.Teacher
import com.example.data.TeacherStats
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class DirectoryFilters(
    val query: String = "",
    val selectedProvince: String = "ALL",
    val selectedLanguage: String = "ALL",
    val selectedLevel: String = "ALL"
)

data class TeacherWithStats(
    val teacher: Teacher,
    val stats: TeacherStats,
    val reviews: List<Review>,
    val isBookmarked: Boolean
)

data class DirectorySnapshot(
    val schools: List<School>,
    val filteredSchools: List<School>,
    val teachers: List<TeacherWithStats>,
    val filteredTeachers: List<TeacherWithStats>,
    val savedTeachers: List<TeacherWithStats>,
    val teacherCountBySchool: Map<String, Int>
)

class GradeTeacherViewModel(
    private val repository: GradeTeacherRepository,
    val currentUserId: String,
    private val bundledSchools: List<School>
) : ViewModel() {

    private val _filters = MutableStateFlow(DirectoryFilters())
    val filters: StateFlow<DirectoryFilters> = _filters.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val communitySchoolsFlow = repository.observeCommunitySchools()
    private val teachersFlow = repository.observeTeachers()
    private val reviewsFlow = repository.observeReviews()
    private val savedFlow = repository.observeSavedTeachers(currentUserId)

    val directoryState: StateFlow<UiState<DirectorySnapshot>> = combine(
        communitySchoolsFlow,
        teachersFlow,
        reviewsFlow,
        savedFlow,
        _filters
    ) { communitySchools, teachers, reviews, saved, activeFilters ->
        val mergedSchools = (bundledSchools + communitySchools)
            .distinctBy { it.id }
            .sortedWith(compareBy<School> { it.province }.thenBy { it.name.lowercase() })

        val savedIds = saved.map { it.teacherId }.toSet()
        val reviewsByTeacher = reviews
            .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            .groupBy { it.teacherId }

        val teachersWithStats = teachers.map { teacher ->
            val tReviews = reviewsByTeacher[teacher.id].orEmpty()
            TeacherWithStats(
                teacher = teacher,
                stats = TeacherStats.compute(tReviews),
                reviews = tReviews,
                isBookmarked = teacher.id in savedIds
            )
        }.sortedWith(
            compareByDescending<TeacherWithStats> { it.stats.reviewCount > 0 }
                .thenByDescending { it.stats.overallAvg }
                .thenBy { it.teacher.fullName.lowercase() }
        )

        val q = activeFilters.query.trim().lowercase()
        val filteredSchools = mergedSchools.filter { school ->
            val matchesProv = activeFilters.selectedProvince == "ALL" ||
                school.province.equals(activeFilters.selectedProvince, ignoreCase = true)
            val matchesLang = activeFilters.selectedLanguage == "ALL" ||
                school.language.equals(activeFilters.selectedLanguage, ignoreCase = true)
            val matchesLevel = activeFilters.selectedLevel == "ALL" ||
                school.level.equals(activeFilters.selectedLevel, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                school.name.lowercase().contains(q) ||
                school.city.lowercase().contains(q) ||
                school.board.lowercase().contains(q) ||
                school.province.lowercase().contains(q)
            matchesProv && matchesLang && matchesLevel && matchesQuery
        }

        val schoolLangMap = mergedSchools.associate { it.id to it.language }
        val filteredTeachers = teachersWithStats.filter { item ->
            val t = item.teacher
            val lang = schoolLangMap[t.schoolId] ?: "English"
            val matchesProv = activeFilters.selectedProvince == "ALL" ||
                t.province.equals(activeFilters.selectedProvince, ignoreCase = true)
            val matchesLang = activeFilters.selectedLanguage == "ALL" ||
                lang.equals(activeFilters.selectedLanguage, ignoreCase = true)
            val matchesQuery = q.isEmpty() ||
                t.fullName.lowercase().contains(q) ||
                t.department.lowercase().contains(q) ||
                t.courses.lowercase().contains(q) ||
                t.schoolName.lowercase().contains(q)
            matchesProv && matchesLang && matchesQuery
        }

        val teacherCountBySchool = teachers.groupingBy { it.schoolId }.eachCount()
        val savedList = teachersWithStats.filter { it.isBookmarked }

        DirectorySnapshot(
            schools = mergedSchools,
            filteredSchools = filteredSchools,
            teachers = teachersWithStats,
            filteredTeachers = filteredTeachers,
            savedTeachers = savedList,
            teacherCountBySchool = teacherCountBySchool
        )
    }
        .map<DirectorySnapshot, UiState<DirectorySnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing directory", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to sync Canadian directory"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun updateQuery(query: String) {
        _filters.value = _filters.value.copy(query = query)
    }

    fun selectProvince(code: String) {
        _filters.value = _filters.value.copy(selectedProvince = code)
    }

    fun selectLanguage(language: String) {
        _filters.value = _filters.value.copy(selectedLanguage = language)
    }

    fun selectLevel(level: String) {
        _filters.value = _filters.value.copy(selectedLevel = level)
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun addSchool(
        name: String,
        city: String,
        province: String,
        level: SchoolLevel,
        language: InstructionLanguage,
        board: String,
        onCreated: (School) -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addSchool(name, city, province, level, language, board)
            _isSubmitting.value = false
            result.onSuccess { school ->
                _actionMessage.value = "${school.name} added to directory."
                onCreated(school)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not add school."
            }
        }
    }

    fun addTeacher(
        school: School,
        fullName: String,
        department: String,
        courses: String,
        onCreated: (Teacher) -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addTeacher(school, fullName, department, courses)
            _isSubmitting.value = false
            result.onSuccess { teacher ->
                _actionMessage.value = "${teacher.fullName} added at ${school.name}."
                onCreated(teacher)
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not add teacher."
            }
        }
    }

    fun submitReview(
        teacher: Teacher,
        authorName: String,
        courseCode: String,
        overallScore: Int,
        clarityScore: Int,
        fairnessScore: Int,
        helpfulnessScore: Int,
        engagementScore: Int,
        difficulty: Int,
        wouldTakeAgain: Boolean,
        comment: String,
        tags: List<String>,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitReview(
                teacher = teacher,
                authorName = authorName,
                courseCode = courseCode,
                overallScore = overallScore,
                clarityScore = clarityScore,
                fairnessScore = fairnessScore,
                helpfulnessScore = helpfulnessScore,
                engagementScore = engagementScore,
                difficulty = difficulty,
                wouldTakeAgain = wouldTakeAgain,
                comment = comment,
                tags = tags
            )
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "Grade posted for ${teacher.fullName}."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not submit review."
            }
        }
    }

    fun deleteReview(reviewId: String) {
        viewModelScope.launch {
            val result = repository.deleteReview(reviewId)
            result.onSuccess {
                _actionMessage.value = "Review removed."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Unable to delete review."
            }
        }
    }

    fun toggleSaveTeacher(teacher: Teacher, currentlySaved: Boolean) {
        viewModelScope.launch {
            val result = repository.toggleSaveTeacher(teacher, currentlySaved)
            result.onSuccess {
                _actionMessage.value = if (currentlySaved) "Removed from Saved." else "Saved ${teacher.fullName}."
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not update saved list."
            }
        }
    }

    fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.submitReport(targetType, targetId, reason, details)
            _isSubmitting.value = false
            result.onSuccess {
                _actionMessage.value = "Thank you. Report submitted for review."
                onSuccess()
            }.onFailure { err ->
                _actionMessage.value = err.message ?: "Could not submit report."
            }
        }
    }

    private companion object {
        const val TAG = "GradeTeacherVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
