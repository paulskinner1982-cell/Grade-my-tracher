package com.example.ui

import android.content.Context
import android.content.Intent
import com.example.data.CanadianProvinces
import com.example.data.School
import com.example.data.Teacher
import com.example.data.TeacherStats
import java.util.Locale

object ShareHelper {
    fun shareTeacher(context: Context, teacher: Teacher, stats: TeacherStats) {
        val provinceName = CanadianProvinces.nameFor(teacher.province)
        val summary = if (stats.reviewCount > 0) {
            val avg = String.format(Locale.CANADA, "%.1f", stats.overallAvg)
            val tags = if (stats.topTags.isNotEmpty()) "\nTop tags: ${stats.topTags.joinToString(", ")}" else ""
            """
            |Grade My Teacher — Canada
            |${teacher.fullName} (${teacher.department})
            |${teacher.schoolName}, $provinceName
            |Grade: ${stats.letterGrade} ($avg / 5.0 from ${stats.reviewCount} reviews)
            |Would take again: ${stats.wouldTakeAgainPercent}%$tags
            """.trimMargin()
        } else {
            """
            |Grade My Teacher — Canada
            |${teacher.fullName} (${teacher.department})
            |${teacher.schoolName}, $provinceName
            |Be the first to grade this teacher on Grade My Teacher!
            """.trimMargin()
        }
        launchShareSheet(context, "Teacher Grade: ${teacher.fullName}", summary)
    }

    fun shareSchool(context: Context, school: School, teacherCount: Int) {
        val provinceName = CanadianProvinces.nameFor(school.province)
        val boardLine = if (school.board.isNotBlank()) "\nBoard: ${school.board}" else ""
        val summary = """
            |Grade My Teacher — Canada
            |${school.name}
            |${school.city}, $provinceName • ${school.level} (${school.language})$boardLine
            |$teacherCount educator(s) listed so far. Add and grade teachers in Grade My Teacher!
        """.trimMargin()
        launchShareSheet(context, school.name, summary)
    }

    private fun launchShareSheet(context: Context, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        val chooser = Intent.createChooser(intent, "Share via")
        chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(chooser)
    }
}
