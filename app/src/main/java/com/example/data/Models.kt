package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class SchoolLevel(val value: String, val displayLabel: String) {
    ELEMENTARY("Elementary", "Elementary"),
    SECONDARY("Secondary", "Secondary"),
    COLLEGE("College", "College / CÉGEP"),
    UNIVERSITY("University", "University");

    companion object {
        fun fromRaw(raw: String): SchoolLevel =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: SECONDARY
    }
}

enum class InstructionLanguage(val value: String, val badgeLabel: String) {
    ENGLISH("English", "EN"),
    FRENCH("French", "FR"),
    BILINGUAL("Bilingual", "EN / FR");

    companion object {
        fun fromRaw(raw: String): InstructionLanguage =
            entries.firstOrNull { it.value.equals(raw, ignoreCase = true) } ?: ENGLISH
    }
}

data class ProvinceOption(
    val code: String,
    val name: String
)

object CanadianProvinces {
    val all: List<ProvinceOption> = listOf(
        ProvinceOption("ON", "Ontario"),
        ProvinceOption("QC", "Québec"),
        ProvinceOption("BC", "British Columbia"),
        ProvinceOption("AB", "Alberta"),
        ProvinceOption("MB", "Manitoba"),
        ProvinceOption("SK", "Saskatchewan"),
        ProvinceOption("NS", "Nova Scotia"),
        ProvinceOption("NB", "New Brunswick"),
        ProvinceOption("NL", "Newfoundland & Labrador"),
        ProvinceOption("PE", "Prince Edward Island"),
        ProvinceOption("YT", "Yukon"),
        ProvinceOption("NT", "Northwest Territories"),
        ProvinceOption("NU", "Nunavut")
    )

    fun nameFor(code: String): String =
        all.firstOrNull { it.code.equals(code, ignoreCase = true) }?.name ?: code
}

object ReviewTagCatalog {
    val options: List<String> = listOf(
        "Clear Explanations",
        "Fair Grader",
        "Helpful Office Hours",
        "Engaging Lectures",
        "Respectful",
        "Well Organized",
        "Great Feedback",
        "Tough Exams",
        "Group Projects",
        "Bilingual Friendly"
    )
}

@Keep
@IgnoreExtraProperties
data class School(
    @DocumentId val id: String = "",
    val name: String = "",
    val city: String = "",
    val province: String = "ON",
    val level: String = "Secondary",
    val language: String = "English",
    val board: String = "",
    val visibility: String = "public",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val isBundled: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class Teacher(
    @DocumentId val id: String = "",
    val schoolId: String = "",
    val schoolName: String = "",
    val province: String = "ON",
    val fullName: String = "",
    val department: String = "",
    val courses: String = "",
    val visibility: String = "public",
    val createdByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Review(
    @DocumentId val id: String = "",
    val teacherId: String = "",
    val schoolId: String = "",
    val authorUid: String = "",
    val authorName: String = "Student",
    val courseCode: String = "",
    val overallScore: Long = 5L,
    val clarityScore: Long = 5L,
    val fairnessScore: Long = 5L,
    val helpfulnessScore: Long = 5L,
    val engagementScore: Long = 5L,
    val difficulty: Long = 3L,
    val wouldTakeAgain: Boolean = true,
    val comment: String = "",
    val tags: List<String> = emptyList(),
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedTeacher(
    @DocumentId val id: String = "",
    val userId: String = "",
    val teacherId: String = "",
    val schoolId: String = "",
    val teacherName: String = "",
    val schoolName: String = "",
    val province: String = "ON",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class TeacherStats(
    val reviewCount: Int = 0,
    val overallAvg: Double = 0.0,
    val clarityAvg: Double = 0.0,
    val fairnessAvg: Double = 0.0,
    val helpfulnessAvg: Double = 0.0,
    val engagementAvg: Double = 0.0,
    val difficultyAvg: Double = 0.0,
    val wouldTakeAgainPercent: Int = 0,
    val letterGrade: String = "N/A",
    val topTags: List<String> = emptyList()
) {
    companion object {
        fun compute(reviews: List<Review>): TeacherStats {
            if (reviews.isEmpty()) return TeacherStats()
            val n = reviews.size.toDouble()
            val overall = reviews.sumOf { it.overallScore } / n
            val clarity = reviews.sumOf { it.clarityScore } / n
            val fairness = reviews.sumOf { it.fairnessScore } / n
            val helpfulness = reviews.sumOf { it.helpfulnessScore } / n
            val engagement = reviews.sumOf { it.engagementScore } / n
            val difficulty = reviews.sumOf { it.difficulty } / n
            val takeAgainPct = ((reviews.count { it.wouldTakeAgain } / n) * 100.0).toInt()
            val topTags = reviews.flatMap { it.tags }
                .groupingBy { it }
                .eachCount()
                .entries
                .sortedByDescending { it.value }
                .take(4)
                .map { it.key }
            return TeacherStats(
                reviewCount = reviews.size,
                overallAvg = overall,
                clarityAvg = clarity,
                fairnessAvg = fairness,
                helpfulnessAvg = helpfulness,
                engagementAvg = engagement,
                difficultyAvg = difficulty,
                wouldTakeAgainPercent = takeAgainPct,
                letterGrade = toLetterGrade(overall),
                topTags = topTags
            )
        }

        fun toLetterGrade(score: Double): String = when {
            score >= 4.7 -> "A+"
            score >= 4.3 -> "A"
            score >= 4.0 -> "A-"
            score >= 3.7 -> "B+"
            score >= 3.3 -> "B"
            score >= 3.0 -> "B-"
            score >= 2.7 -> "C+"
            score >= 2.3 -> "C"
            score >= 2.0 -> "C-"
            score >= 1.5 -> "D"
            score > 0.0 -> "F"
            else -> "N/A"
        }
    }
}
