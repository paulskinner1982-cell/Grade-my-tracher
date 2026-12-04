package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class GradeTeacherRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeCommunitySchools(): Flow<List<School>> = flow {
        val uid = requireUserId()
        val path = "schools"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(School::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeTeachers(): Flow<List<Teacher>> = flow {
        val uid = requireUserId()
        val path = "teachers"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Teacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeReviews(): Flow<List<Review>> = flow {
        val uid = requireUserId()
        val path = "reviews"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(Review::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeSavedTeachers(userId: String): Flow<List<SavedTeacher>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$userId/savedTeachers"
        emitAll(
            db.collection("users").document(userId).collection("savedTeachers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedTeacher::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun addSchool(
        name: String,
        city: String,
        province: String,
        level: SchoolLevel,
        language: InstructionLanguage,
        board: String
    ): Result<School> {
        var path = "schools"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanCity = city.trim()
            val cleanBoard = board.trim()
            require(cleanName.length in 2..120) { "School name must be 2–120 characters." }
            require(cleanCity.length in 2..80) { "City must be 2–80 characters." }
            require(cleanBoard.length <= 100) { "Board name must be at most 100 characters." }

            val docRef = db.collection("schools").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("name", cleanName)
                put("city", cleanCity)
                put("province", province)
                put("level", level.value)
                put("language", language.value)
                if (cleanBoard.isNotEmpty()) put("board", cleanBoard)
                put("visibility", "public")
                put("createdByUid", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(
                School(
                    id = docRef.id,
                    name = cleanName,
                    city = cleanCity,
                    province = province,
                    level = level.value,
                    language = language.value,
                    board = cleanBoard,
                    visibility = "public",
                    createdByUid = uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTeacher(
        school: School,
        fullName: String,
        department: String,
        courses: String
    ): Result<Teacher> {
        var path = "teachers"
        return try {
            val uid = requireUserId()
            val cleanName = fullName.trim()
            val cleanDept = department.trim()
            val cleanCourses = courses.trim()
            require(school.id.isNotBlank()) { "Please select a school." }
            require(cleanName.length in 2..80) { "Teacher name must be 2–80 characters." }
            require(cleanDept.length in 2..80) { "Subject or department must be 2–80 characters." }
            require(cleanCourses.length <= 160) { "Courses text must be 160 characters or less." }

            val docRef = db.collection("teachers").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("schoolId", school.id)
                put("schoolName", school.name.take(120))
                put("province", school.province)
                put("fullName", cleanName)
                put("department", cleanDept)
                if (cleanCourses.isNotEmpty()) put("courses", cleanCourses)
                put("visibility", "public")
                put("createdByUid", uid)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(
                Teacher(
                    id = docRef.id,
                    schoolId = school.id,
                    schoolName = school.name,
                    province = school.province,
                    fullName = cleanName,
                    department = cleanDept,
                    courses = cleanCourses,
                    visibility = "public",
                    createdByUid = uid
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReview(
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
        tags: List<String>
    ): Result<Unit> {
        var path = "reviews"
        return try {
            val uid = requireUserId()
            val cleanAuthor = authorName.trim().ifEmpty { "Student" }.take(40)
            val cleanCourse = courseCode.trim()
            val cleanComment = comment.trim()
            val cleanTags = tags.map { it.trim().take(32) }.filter { it.isNotEmpty() }.take(5)

            require(teacher.id.isNotBlank()) { "Teacher ID required." }
            require(cleanCourse.length in 1..40) { "Course or grade must be 1–40 characters." }
            require(cleanComment.length in 10..600) { "Review comment must be 10–600 characters." }
            listOf(overallScore, clarityScore, fairnessScore, helpfulnessScore, engagementScore, difficulty)
                .forEach { score -> require(score in 1..5) { "Ratings must be between 1 and 5." } }

            val docRef = db.collection("reviews").document()
            path = docRef.path
            val payload = mapOf(
                "teacherId" to teacher.id,
                "schoolId" to teacher.schoolId,
                "authorUid" to uid,
                "authorName" to cleanAuthor,
                "courseCode" to cleanCourse,
                "overallScore" to overallScore.toLong(),
                "clarityScore" to clarityScore.toLong(),
                "fairnessScore" to fairnessScore.toLong(),
                "helpfulnessScore" to helpfulnessScore.toLong(),
                "engagementScore" to engagementScore.toLong(),
                "difficulty" to difficulty.toLong(),
                "wouldTakeAgain" to wouldTakeAgain,
                "comment" to cleanComment,
                "tags" to cleanTags,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteReview(reviewId: String): Result<Unit> {
        val path = "reviews/$reviewId"
        return try {
            requireUserId()
            require(reviewId.isNotBlank()) { "Review ID required." }
            db.collection("reviews").document(reviewId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSaveTeacher(teacher: Teacher, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val path = "users/$uid/savedTeachers/${teacher.id}"
        return try {
            require(teacher.id.isNotBlank()) { "Teacher ID required." }
            val docRef = db.collection("users").document(uid).collection("savedTeachers").document(teacher.id)
            if (currentlySaved) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "teacherId" to teacher.id,
                    "schoolId" to teacher.schoolId,
                    "teacherName" to teacher.fullName.take(80),
                    "schoolName" to teacher.schoolName.take(120),
                    "province" to teacher.province,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitReport(
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> {
        var path = "reports"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            val cleanDetails = details.trim()
            require(targetType in listOf("review", "teacher", "school")) { "Invalid report target type." }
            require(targetId.isNotBlank()) { "Target ID required." }
            require(cleanReason.length in 3..80) { "Please choose a reason." }
            require(cleanDetails.length <= 300) { "Details must be 300 characters or less." }

            val docRef = db.collection("reports").document()
            path = docRef.path
            val payload = buildMap<String, Any> {
                put("reporterUid", uid)
                put("targetType", targetType)
                put("targetId", targetId)
                put("reason", cleanReason)
                if (cleanDetails.isNotEmpty()) put("details", cleanDetails)
                put("status", "open")
                put("createdAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamError(error: Throwable, op: OperationType, path: String, expectedUid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
