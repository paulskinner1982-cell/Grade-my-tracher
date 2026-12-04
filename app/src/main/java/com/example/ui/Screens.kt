package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.signOutUser
import com.example.data.CanadianProvinces
import com.example.data.InstructionLanguage
import com.example.data.School
import com.example.data.SchoolLevel
import com.example.data.Teacher
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.GradeTeal
import java.util.Locale

enum class DirectoryTab(val label: String) {
    SCHOOLS("Schools"),
    TEACHERS("Teachers"),
    SAVED("Saved")
}

private sealed interface ScreenRoute {
    data object Home : ScreenRoute
    data class SchoolDetail(val schoolId: String) : ScreenRoute
    data class TeacherDetail(val teacherId: String) : ScreenRoute
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GradeMyTeacherApp(
    viewModel: GradeTeacherViewModel,
    userDisplayName: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val uiState by viewModel.directoryState.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(DirectoryTab.SCHOOLS) }
    var currentRoute by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }
    var previousRoute by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Home) }

    var showAddSchoolDialog by remember { mutableStateOf(false) }
    var addTeacherForSchool by remember { mutableStateOf<School?>(null) }
    var reviewTeacher by remember { mutableStateOf<Teacher?>(null) }
    var reportTarget by remember { mutableStateOf<Triple<String, String, String>?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(actionMessage) {
        val msg = actionMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearActionMessage()
    }

    if (currentRoute !is ScreenRoute.Home) {
        BackHandler {
            currentRoute = if (currentRoute is ScreenRoute.TeacherDetail && previousRoute is ScreenRoute.SchoolDetail) {
                previousRoute
            } else {
                ScreenRoute.Home
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.navigationBars,
            topBar = {
                when (val route = currentRoute) {
                    ScreenRoute.Home -> {
                        TopAppBar(
                            title = {
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                    Text(
                                        text = stringResource(R.string.tagline_canada),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = {
                                        signOutUser(credentialManager, scope, onSignedOut)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("sign_out_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = stringResource(R.string.sign_out_label)
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                    is ScreenRoute.SchoolDetail, is ScreenRoute.TeacherDetail -> {
                        val title = when (route) {
                            is ScreenRoute.SchoolDetail -> "School Profile"
                            is ScreenRoute.TeacherDetail -> "Teacher Report Card"
                            else -> ""
                        }
                        TopAppBar(
                            title = { Text(title, style = MaterialTheme.typography.titleLarge) },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        currentRoute = if (route is ScreenRoute.TeacherDetail && previousRoute is ScreenRoute.SchoolDetail) {
                                            previousRoute
                                        } else {
                                            ScreenRoute.Home
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                }
            },
            bottomBar = {
                if (!useRail && currentRoute == ScreenRoute.Home) {
                    NavigationBar(windowInsets = WindowInsets.navigationBars) {
                        DirectoryTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentRoute == ScreenRoute.Home && currentTab == DirectoryTab.SCHOOLS) {
                    ExtendedFloatingActionButton(
                        onClick = { showAddSchoolDialog = true },
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Add School") },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("add_school_fab")
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .padding(innerPadding)
            ) {
                if (useRail && currentRoute == ScreenRoute.Home) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        DirectoryTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = { TabIcon(tab, selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    when (val state = uiState) {
                        UiState.Loading -> {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        }
                        is UiState.Error -> {
                            EmptyStateCard(
                                title = "Sync interrupted",
                                subtitle = state.message,
                                modifier = Modifier
                                    .widthIn(max = 560.dp)
                                    .padding(24.dp)
                            )
                        }
                        is UiState.Success -> {
                            val snapshot = state.data
                            Box(
                                modifier = Modifier
                                    .widthIn(max = 840.dp)
                                    .fillMaxSize()
                            ) {
                                when (val route = currentRoute) {
                                    ScreenRoute.Home -> {
                                        when (currentTab) {
                                            DirectoryTab.SCHOOLS -> SchoolsTabContent(
                                                snapshot = snapshot,
                                                filters = filters,
                                                onQueryChange = viewModel::updateQuery,
                                                onProvinceSelect = viewModel::selectProvince,
                                                onLanguageSelect = viewModel::selectLanguage,
                                                onLevelSelect = viewModel::selectLevel,
                                                onSchoolClick = { school ->
                                                    previousRoute = ScreenRoute.Home
                                                    currentRoute = ScreenRoute.SchoolDetail(school.id)
                                                },
                                                onShareSchool = { school, count ->
                                                    ShareHelper.shareSchool(context, school, count)
                                                },
                                                onAddMissingSchool = { showAddSchoolDialog = true }
                                            )
                                            DirectoryTab.TEACHERS -> TeachersTabContent(
                                                snapshot = snapshot,
                                                filters = filters,
                                                onQueryChange = viewModel::updateQuery,
                                                onProvinceSelect = viewModel::selectProvince,
                                                onLanguageSelect = viewModel::selectLanguage,
                                                onTeacherClick = { item ->
                                                    previousRoute = ScreenRoute.Home
                                                    currentRoute = ScreenRoute.TeacherDetail(item.teacher.id)
                                                },
                                                onToggleSave = { item ->
                                                    viewModel.toggleSaveTeacher(item.teacher, item.isBookmarked)
                                                },
                                                onBrowseSchools = { currentTab = DirectoryTab.SCHOOLS }
                                            )
                                            DirectoryTab.SAVED -> SavedTabContent(
                                                savedTeachers = snapshot.savedTeachers,
                                                onTeacherClick = { item ->
                                                    previousRoute = ScreenRoute.Home
                                                    currentRoute = ScreenRoute.TeacherDetail(item.teacher.id)
                                                },
                                                onToggleSave = { item ->
                                                    viewModel.toggleSaveTeacher(item.teacher, item.isBookmarked)
                                                }
                                            )
                                        }
                                    }
                                    is ScreenRoute.SchoolDetail -> {
                                        val school = snapshot.schools.firstOrNull { it.id == route.schoolId }
                                        if (school == null) {
                                            EmptyStateCard(
                                                title = "School not found",
                                                subtitle = "This school may have been removed.",
                                                modifier = Modifier.padding(24.dp)
                                            )
                                        } else {
                                            val schoolTeachers = snapshot.teachers.filter { it.teacher.schoolId == school.id }
                                            SchoolDetailScreen(
                                                school = school,
                                                teachers = schoolTeachers,
                                                onAddTeacher = { addTeacherForSchool = school },
                                                onShareSchool = {
                                                    ShareHelper.shareSchool(context, school, schoolTeachers.size)
                                                },
                                                onTeacherClick = { item ->
                                                    previousRoute = ScreenRoute.SchoolDetail(school.id)
                                                    currentRoute = ScreenRoute.TeacherDetail(item.teacher.id)
                                                },
                                                onToggleSave = { item ->
                                                    viewModel.toggleSaveTeacher(item.teacher, item.isBookmarked)
                                                },
                                                onReportSchool = {
                                                    reportTarget = Triple("school", school.id, school.name)
                                                }
                                            )
                                        }
                                    }
                                    is ScreenRoute.TeacherDetail -> {
                                        val item = snapshot.teachers.firstOrNull { it.teacher.id == route.teacherId }
                                        if (item == null) {
                                            EmptyStateCard(
                                                title = "Teacher not found",
                                                subtitle = "This profile may have been removed.",
                                                modifier = Modifier.padding(24.dp)
                                            )
                                        } else {
                                            TeacherDetailScreen(
                                                item = item,
                                                currentUserId = viewModel.currentUserId,
                                                onGradeTeacher = { reviewTeacher = item.teacher },
                                                onToggleSave = {
                                                    viewModel.toggleSaveTeacher(item.teacher, item.isBookmarked)
                                                },
                                                onShare = {
                                                    ShareHelper.shareTeacher(context, item.teacher, item.stats)
                                                },
                                                onDeleteReview = { reviewId ->
                                                    viewModel.deleteReview(reviewId)
                                                },
                                                onReportReview = { review ->
                                                    reportTarget = Triple("review", review.id, "review for ${item.teacher.fullName}")
                                                },
                                                onReportTeacher = {
                                                    reportTarget = Triple("teacher", item.teacher.id, item.teacher.fullName)
                                                }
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

    if (showAddSchoolDialog) {
        AddSchoolDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddSchoolDialog = false },
            onSubmit = { name, city, province, level, language, board ->
                viewModel.addSchool(name, city, province, level, language, board) { created ->
                    showAddSchoolDialog = false
                    previousRoute = ScreenRoute.Home
                    currentRoute = ScreenRoute.SchoolDetail(created.id)
                }
            }
        )
    }

    addTeacherForSchool?.let { targetSchool ->
        AddTeacherDialog(
            school = targetSchool,
            isSubmitting = isSubmitting,
            onDismiss = { addTeacherForSchool = null },
            onSubmit = { fullName, department, courses ->
                viewModel.addTeacher(targetSchool, fullName, department, courses) { created ->
                    addTeacherForSchool = null
                    previousRoute = ScreenRoute.SchoolDetail(targetSchool.id)
                    currentRoute = ScreenRoute.TeacherDetail(created.id)
                }
            }
        )
    }

    reviewTeacher?.let { targetTeacher ->
        WriteReviewDialog(
            teacher = targetTeacher,
            defaultAuthorName = userDisplayName,
            isSubmitting = isSubmitting,
            onDismiss = { reviewTeacher = null },
            onSubmit = { authorName, courseCode, overall, clarity, fairness, helpfulness, engagement, difficulty, again, comment, tags ->
                viewModel.submitReview(
                    teacher = targetTeacher,
                    authorName = authorName,
                    courseCode = courseCode,
                    overallScore = overall,
                    clarityScore = clarity,
                    fairnessScore = fairness,
                    helpfulnessScore = helpfulness,
                    engagementScore = engagement,
                    difficulty = difficulty,
                    wouldTakeAgain = again,
                    comment = comment,
                    tags = tags
                ) {
                    reviewTeacher = null
                }
            }
        )
    }

    reportTarget?.let { (type, id, label) ->
        ReportContentDialog(
            targetLabel = label,
            isSubmitting = isSubmitting,
            onDismiss = { reportTarget = null },
            onSubmit = { reason, details ->
                viewModel.submitReport(type, id, reason, details) {
                    reportTarget = null
                }
            }
        )
    }
}

@Composable
private fun TabIcon(tab: DirectoryTab, selected: Boolean) {
    val icon = when (tab) {
        DirectoryTab.SCHOOLS -> if (selected) Icons.Rounded.School else Icons.Outlined.School
        DirectoryTab.TEACHERS -> if (selected) Icons.Rounded.Person else Icons.Outlined.Person
        DirectoryTab.SAVED -> if (selected) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}

@Composable
private fun SchoolsTabContent(
    snapshot: DirectorySnapshot,
    filters: DirectoryFilters,
    onQueryChange: (String) -> Unit,
    onProvinceSelect: (String) -> Unit,
    onLanguageSelect: (String) -> Unit,
    onLevelSelect: (String) -> Unit,
    onSchoolClick: (School) -> Unit,
    onShareSchool: (School, Int) -> Unit,
    onAddMissingSchool: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(142.dp)
                    .clip(MaterialTheme.shapes.large)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_canada_campus_hero_1796422004257),
                    contentDescription = "Canadian campus banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(Color.Black.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "${snapshot.schools.size} Canadian Schools",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White
                    )
                    Text(
                        text = "English, French & Bilingual • Add any school in Canada",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            DirectorySearchBar(
                query = filters.query,
                hint = stringResource(R.string.search_schools_hint),
                onQueryChange = onQueryChange
            )
        }

        item {
            FilterRails(
                selectedProvince = filters.selectedProvince,
                selectedLanguage = filters.selectedLanguage,
                selectedLevel = filters.selectedLevel,
                showLevels = true,
                onProvinceSelect = onProvinceSelect,
                onLanguageSelect = onLanguageSelect,
                onLevelSelect = onLevelSelect
            )
        }

        if (snapshot.filteredSchools.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching Canadian schools",
                    subtitle = "Can't find your English or French school? Add it to the shared directory in seconds.",
                    actionLabel = "Add Missing School",
                    onAction = onAddMissingSchool
                )
            }
        } else {
            items(snapshot.filteredSchools, key = { it.id }) { school ->
                val count = snapshot.teacherCountBySchool[school.id] ?: 0
                SchoolCard(
                    school = school,
                    teacherCount = count,
                    onClick = { onSchoolClick(school) },
                    onShare = { onShareSchool(school, count) }
                )
            }
        }
    }
}

@Composable
private fun TeachersTabContent(
    snapshot: DirectorySnapshot,
    filters: DirectoryFilters,
    onQueryChange: (String) -> Unit,
    onProvinceSelect: (String) -> Unit,
    onLanguageSelect: (String) -> Unit,
    onTeacherClick: (TeacherWithStats) -> Unit,
    onToggleSave: (TeacherWithStats) -> Unit,
    onBrowseSchools: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            DirectorySearchBar(
                query = filters.query,
                hint = stringResource(R.string.search_teachers_hint),
                onQueryChange = onQueryChange
            )
        }

        item {
            FilterRails(
                selectedProvince = filters.selectedProvince,
                selectedLanguage = filters.selectedLanguage,
                selectedLevel = filters.selectedLevel,
                showLevels = false,
                onProvinceSelect = onProvinceSelect,
                onLanguageSelect = onLanguageSelect,
                onLevelSelect = {}
            )
        }

        if (snapshot.filteredTeachers.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No educators listed yet",
                    subtitle = "Select any Canadian school from the Schools tab to add a teacher and submit the first report card.",
                    actionLabel = "Browse Canadian Schools",
                    onAction = onBrowseSchools
                )
            }
        } else {
            items(snapshot.filteredTeachers, key = { it.teacher.id }) { item ->
                TeacherCard(
                    item = item,
                    onClick = { onTeacherClick(item) },
                    onToggleSave = { onToggleSave(item) }
                )
            }
        }
    }
}

@Composable
private fun SavedTabContent(
    savedTeachers: List<TeacherWithStats>,
    onTeacherClick: (TeacherWithStats) -> Unit,
    onToggleSave: (TeacherWithStats) -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (savedTeachers.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No saved teachers yet",
                    subtitle = "Tap the bookmark icon on any teacher profile to keep their report card handy."
                )
            }
        } else {
            items(savedTeachers, key = { it.teacher.id }) { item ->
                TeacherCard(
                    item = item,
                    onClick = { onTeacherClick(item) },
                    onToggleSave = { onToggleSave(item) }
                )
            }
        }
    }
}

@Composable
private fun SchoolDetailScreen(
    school: School,
    teachers: List<TeacherWithStats>,
    onAddTeacher: () -> Unit,
    onShareSchool: () -> Unit,
    onTeacherClick: (TeacherWithStats) -> Unit,
    onToggleSave: (TeacherWithStats) -> Unit,
    onReportSchool: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "${CanadianProvinces.nameFor(school.province)} • ${school.level}",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        LanguageBadge(school.language)
                    }
                    Text(
                        text = school.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = buildString {
                            append(school.city)
                            append(", ")
                            append(school.province)
                            if (school.board.isNotBlank()) {
                                append(" • ")
                                append(school.board)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onAddTeacher,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("add_teacher_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Add Teacher")
                        }
                        OutlinedButton(
                            onClick = onShareSchool,
                            modifier = Modifier.testTag("share_school_detail_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share")
                        }
                        if (!school.isBundled) {
                            IconButton(
                                onClick = onReportSchool,
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Flag,
                                    contentDescription = "Report school"
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Educators (${teachers.size})",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (teachers.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No teachers added here yet",
                    subtitle = "Add a teacher at ${school.name} to start grading clarity, fairness, and helpfulness.",
                    actionLabel = "Add First Teacher",
                    onAction = onAddTeacher
                )
            }
        } else {
            items(teachers, key = { it.teacher.id }) { item ->
                TeacherCard(
                    item = item,
                    onClick = { onTeacherClick(item) },
                    onToggleSave = { onToggleSave(item) }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TeacherDetailScreen(
    item: TeacherWithStats,
    currentUserId: String,
    onGradeTeacher: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onDeleteReview: (String) -> Unit,
    onReportReview: (com.example.data.Review) -> Unit,
    onReportTeacher: () -> Unit
) {
    val teacher = item.teacher
    val stats = item.stats

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        GradeBadge(
                            letterGrade = stats.letterGrade,
                            averageScore = stats.overallAvg,
                            hasReviews = stats.reviewCount > 0,
                            modifier = Modifier.size(width = 74.dp, height = 74.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = teacher.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = teacher.department,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "${teacher.schoolName} (${teacher.province})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (teacher.courses.isNotBlank()) {
                                Text(
                                    text = "Courses: ${teacher.courses}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (stats.reviewCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatPill("Reviews", "${stats.reviewCount}")
                            StatPill("Take Again", "${stats.wouldTakeAgainPercent}%")
                            StatPill("Difficulty", String.format(Locale.CANADA, "%.1f/5", stats.difficultyAvg))
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MetricBar("Teaching Clarity", stats.clarityAvg, GradeEmerald)
                            MetricBar("Grading Fairness", stats.fairnessAvg, GradeTeal)
                            MetricBar("Helpfulness", stats.helpfulnessAvg, MaterialTheme.colorScheme.secondary)
                            MetricBar("Engagement", stats.engagementAvg, GradeAmber)
                        }

                        if (stats.topTags.isNotEmpty()) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                stats.topTags.forEach { tag ->
                                    Surface(
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        shape = RoundedCornerShape(999.dp)
                                    ) {
                                        Text(
                                            text = tag,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = onGradeTeacher,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("grade_teacher_button")
                        ) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Grade Teacher")
                        }
                        IconButton(
                            onClick = onToggleSave,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("save_teacher_detail_button")
                        ) {
                            Icon(
                                imageVector = if (item.isBookmarked) Icons.Rounded.Bookmark else Icons.Outlined.BookmarkBorder,
                                contentDescription = "Bookmark teacher",
                                tint = if (item.isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = onShare,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("share_teacher_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = stringResource(R.string.share_teacher_label)
                            )
                        }
                        IconButton(
                            onClick = onReportTeacher,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Flag,
                                contentDescription = "Report teacher profile"
                            )
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "Student Reviews (${item.reviews.size})",
                style = MaterialTheme.typography.titleLarge
            )
        }

        if (item.reviews.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No grades posted yet",
                    subtitle = "Be the first student to share a constructive grade for ${teacher.fullName}.",
                    actionLabel = "Post First Grade",
                    onAction = onGradeTeacher
                )
            }
        } else {
            items(item.reviews, key = { it.id }) { review ->
                ReviewCard(
                    review = review,
                    isOwnReview = review.authorUid == currentUserId,
                    onDelete = { onDeleteReview(review.id) },
                    onReport = { onReportReview(review) }
                )
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium)
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DirectorySearchBar(
    query: String,
    hint: String,
    onQueryChange: (String) -> Unit
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = { Text(hint) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(Icons.Rounded.Clear, contentDescription = "Clear search")
                }
            }
        },
        singleLine = true,
        shape = MaterialTheme.shapes.medium,
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("directory_search_input")
    )
}

@Composable
private fun FilterRails(
    selectedProvince: String,
    selectedLanguage: String,
    selectedLevel: String,
    showLevels: Boolean,
    onProvinceSelect: (String) -> Unit,
    onLanguageSelect: (String) -> Unit,
    onLevelSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedLanguage == "ALL",
                    onClick = { onLanguageSelect("ALL") },
                    label = { Text("All Languages") }
                )
            }
            items(InstructionLanguage.entries) { lang ->
                FilterChip(
                    selected = selectedLanguage == lang.value,
                    onClick = { onLanguageSelect(lang.value) },
                    label = { Text(lang.value) }
                )
            }
        }

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                FilterChip(
                    selected = selectedProvince == "ALL",
                    onClick = { onProvinceSelect("ALL") },
                    label = { Text("All Canada") }
                )
            }
            items(CanadianProvinces.all) { prov ->
                FilterChip(
                    selected = selectedProvince == prov.code,
                    onClick = { onProvinceSelect(prov.code) },
                    label = { Text("${prov.code} • ${prov.name}") }
                )
            }
        }

        if (showLevels) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = selectedLevel == "ALL",
                        onClick = { onLevelSelect("ALL") },
                        label = { Text("All Levels") }
                    )
                }
                items(SchoolLevel.entries) { lvl ->
                    FilterChip(
                        selected = selectedLevel == lvl.value,
                        onClick = { onLevelSelect(lvl.value) },
                        label = { Text(lvl.displayLabel) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.School,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    modifier = Modifier.testTag("empty_state_action_button")
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
