package com.example.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CanadianProvinces
import com.example.data.InstructionLanguage
import com.example.data.ReviewTagCatalog
import com.example.data.School
import com.example.data.SchoolLevel
import com.example.data.Teacher
import com.example.ui.theme.HonourGold

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddSchoolDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        name: String,
        city: String,
        province: String,
        level: SchoolLevel,
        language: InstructionLanguage,
        board: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var board by remember { mutableStateOf("") }
    var selectedProvince by remember { mutableStateOf(CanadianProvinces.all.first()) }
    var provinceExpanded by remember { mutableStateOf(false) }
    var selectedLevel by remember { mutableStateOf(SchoolLevel.SECONDARY) }
    var selectedLanguage by remember { mutableStateOf(InstructionLanguage.ENGLISH) }

    val canSubmit = name.trim().length >= 2 && city.trim().length >= 2 && !isSubmitting

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Add a Canadian School", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 120) name = it },
                    label = { Text("School Name") },
                    placeholder = { Text("e.g., École secondaire De La Salle") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_school_name_input")
                )
                OutlinedTextField(
                    value = city,
                    onValueChange = { if (it.length <= 80) city = it },
                    label = { Text("City / Municipality") },
                    placeholder = { Text("e.g., Ottawa") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_school_city_input")
                )

                ExposedDropdownMenuBox(
                    expanded = provinceExpanded,
                    onExpandedChange = { provinceExpanded = it }
                ) {
                    OutlinedTextField(
                        value = "${selectedProvince.name} (${selectedProvince.code})",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Province / Territory") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = provinceExpanded) },
                        modifier = Modifier
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = provinceExpanded,
                        onDismissRequest = { provinceExpanded = false }
                    ) {
                        CanadianProvinces.all.forEach { prov ->
                            DropdownMenuItem(
                                text = { Text("${prov.name} (${prov.code})") },
                                onClick = {
                                    selectedProvince = prov
                                    provinceExpanded = false
                                }
                            )
                        }
                    }
                }

                Text("Instruction Language", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InstructionLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage == lang,
                            onClick = { selectedLanguage = lang },
                            label = { Text(lang.value) }
                        )
                    }
                }

                Text("School Level", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SchoolLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl },
                            label = { Text(lvl.displayLabel) }
                        )
                    }
                }

                OutlinedTextField(
                    value = board,
                    onValueChange = { if (it.length <= 100) board = it },
                    label = { Text("School Board / CSS (Optional)") },
                    placeholder = { Text("e.g., TDSB, CSS de Montréal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, city, selectedProvince.code, selectedLevel, selectedLanguage, board) },
                enabled = canSubmit,
                modifier = Modifier.testTag("confirm_add_school_button")
            ) {
                Text(if (isSubmitting) "Saving..." else "Add School")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddTeacherDialog(
    school: School,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (fullName: String, department: String, courses: String) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var department by remember { mutableStateOf("") }
    var courses by remember { mutableStateOf("") }

    val canSubmit = fullName.trim().length >= 2 && department.trim().length >= 2 && !isSubmitting

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Add Teacher", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "${school.name} (${school.city}, ${school.province})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { if (it.length <= 80) fullName = it },
                    label = { Text("Teacher Full Name") },
                    placeholder = { Text("e.g., Mme Sophie Gagnon") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_teacher_name_input")
                )
                OutlinedTextField(
                    value = department,
                    onValueChange = { if (it.length <= 80) department = it },
                    label = { Text("Subject / Department") },
                    placeholder = { Text("e.g., Mathematics, Français") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_teacher_dept_input")
                )
                OutlinedTextField(
                    value = courses,
                    onValueChange = { if (it.length <= 160) courses = it },
                    label = { Text("Courses / Grades (Optional)") },
                    placeholder = { Text("e.g., MCV4U, Grade 12 Calculus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(fullName, department, courses) },
                enabled = canSubmit,
                modifier = Modifier.testTag("confirm_add_teacher_button")
            ) {
                Text(if (isSubmitting) "Saving..." else "Add Teacher")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WriteReviewDialog(
    teacher: Teacher,
    defaultAuthorName: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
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
    ) -> Unit
) {
    var authorName by remember { mutableStateOf(defaultAuthorName.ifBlank { "Student" }.take(40)) }
    var courseCode by remember { mutableStateOf("") }
    var overallScore by remember { mutableIntStateOf(5) }
    var clarityScore by remember { mutableIntStateOf(5) }
    var fairnessScore by remember { mutableIntStateOf(5) }
    var helpfulnessScore by remember { mutableIntStateOf(5) }
    var engagementScore by remember { mutableIntStateOf(5) }
    var difficulty by remember { mutableIntStateOf(3) }
    var wouldTakeAgain by remember { mutableStateOf(true) }
    var comment by remember { mutableStateOf("") }
    val selectedTags = remember { mutableStateListOf<String>() }

    val canSubmit = courseCode.trim().isNotEmpty() && comment.trim().length >= 10 && !isSubmitting

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Grade ${teacher.fullName}", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Keep feedback constructive, respectful, and focused on teaching.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { if (it.length <= 40) courseCode = it },
                    label = { Text("Course / Grade Level *") },
                    placeholder = { Text("e.g., Grade 11 Bio, MAT137") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_course_input")
                )
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { if (it.length <= 40) authorName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                StarScoreRow("Overall Grade", overallScore) { overallScore = it }
                StarScoreRow("Clarity", clarityScore) { clarityScore = it }
                StarScoreRow("Grading Fairness", fairnessScore) { fairnessScore = it }
                StarScoreRow("Helpfulness", helpfulnessScore) { helpfulnessScore = it }
                StarScoreRow("Engagement", engagementScore) { engagementScore = it }
                StarScoreRow("Difficulty", difficulty) { difficulty = it }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Would take this teacher again?", style = MaterialTheme.typography.bodyMedium)
                    Switch(
                        checked = wouldTakeAgain,
                        onCheckedChange = { wouldTakeAgain = it }
                    )
                }

                Text("Tags (up to 5)", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ReviewTagCatalog.options.forEach { tag ->
                        val isSelected = tag in selectedTags
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedTags.remove(tag)
                                else if (selectedTags.size < 5) selectedTags.add(tag)
                            },
                            label = { Text(tag, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { if (it.length <= 600) comment = it },
                    label = { Text("Constructive Review (min 10 chars) *") },
                    placeholder = { Text("Share what worked well, teaching style, and study tips...") },
                    minLines = 3,
                    maxLines = 5,
                    supportingText = { Text("${comment.trim().length}/600") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("review_comment_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        authorName,
                        courseCode,
                        overallScore,
                        clarityScore,
                        fairnessScore,
                        helpfulnessScore,
                        engagementScore,
                        difficulty,
                        wouldTakeAgain,
                        comment,
                        selectedTags.toList()
                    )
                },
                enabled = canSubmit,
                modifier = Modifier.testTag("submit_review_button")
            ) {
                Text(if (isSubmitting) "Posting..." else "Post Grade")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}

@Composable
private fun StarScoreRow(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row {
            for (star in 1..5) {
                IconButton(
                    onClick = { onValueChange(star) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (star <= value) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "$label $star out of 5",
                        tint = if (star <= value) HonourGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportContentDialog(
    targetLabel: String,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (reason: String, details: String) -> Unit
) {
    val reasons = listOf(
        "Harassment or disrespectful",
        "Spam or off-topic",
        "Personal / private info",
        "Incorrect school or teacher"
    )
    var selectedReason by remember { mutableStateOf(reasons.first()) }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = { Text("Report $targetLabel", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Help keep Grade My Teacher constructive and safe.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    reasons.forEach { reason ->
                        FilterChip(
                            selected = selectedReason == reason,
                            onClick = { selectedReason = reason },
                            label = { Text(reason, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                OutlinedTextField(
                    value = details,
                    onValueChange = { if (it.length <= 300) details = it },
                    label = { Text("Additional details (Optional)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(selectedReason, details) },
                enabled = !isSubmitting,
                modifier = Modifier.testTag("confirm_report_button")
            ) {
                Text(if (isSubmitting) "Sending..." else "Submit Report")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancel")
            }
        }
    )
}
