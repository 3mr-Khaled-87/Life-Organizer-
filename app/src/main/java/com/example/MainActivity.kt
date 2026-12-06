package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.ThemePreferences
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.LifeRepository
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DietScreen
import com.example.ui.screens.FinanceScreen
import com.example.ui.screens.ModulesHubScreen
import com.example.ui.screens.ProjectsScreen
import com.example.ui.screens.QuranScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.WorkoutsScreen
import com.example.ui.theme.AmrAppTheme
import com.example.viewmodel.AmrAppViewModel
import com.example.viewmodel.DataUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

private enum class AppDestination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val inBottomBar: Boolean
) {
    HOME("الرئيسية", Icons.Filled.Home, Icons.Outlined.Home, true),
    TASKS("المهام", Icons.Filled.CheckCircle, Icons.Outlined.CheckCircle, true),
    QURAN("القرآن", Icons.Filled.MenuBook, Icons.Outlined.MenuBook, true),
    AI("الذكي", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, true),
    MODULES("الأقسام", Icons.Filled.GridView, Icons.Outlined.GridView, true),
    WORKOUTS("التمارين", Icons.Filled.GridView, Icons.Outlined.GridView, false),
    DIET("الغذاء", Icons.Filled.GridView, Icons.Outlined.GridView, false),
    FINANCE("الماليات", Icons.Filled.GridView, Icons.Outlined.GridView, false),
    PROJECTS("المشروعات", Icons.Filled.GridView, Icons.Outlined.GridView, false)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Mandatory Firebase App Check wiring with launch intent BEFORE Compose / ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val themePrefs = remember(context) { ThemePreferences(context.applicationContext) }
            val storedDarkMode by themePrefs.isDarkMode.collectAsStateWithLifecycle(initialValue = null)
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = storedDarkMode ?: systemDark

            val onToggleTheme: () -> Unit = {
                scope.launch { themePrefs.setDarkMode(!isDarkTheme) }
            }

            AmrAppTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AmrAppRoot(
                        isDarkTheme = isDarkTheme,
                        onToggleTheme = onToggleTheme
                    )
                }
            }
        }
    }
}

@Composable
private fun AmrAppRoot(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val user = currentUser!!
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "عمرو"
        val userEmail = user.email.orEmpty()

        key(uid) {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val credentialManager = remember(context) { CredentialManager.create(context) }

            val vm: AmrAppViewModel = viewModel(
                key = uid,
                factory = viewModelFactory {
                    initializer {
                        AmrAppViewModel(repository = LifeRepository(context.applicationContext))
                    }
                }
            )

            AuthenticatedAmrShell(
                viewModel = vm,
                userName = displayName,
                userEmail = userEmail,
                isDarkTheme = isDarkTheme,
                onToggleTheme = onToggleTheme,
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedAmrShell(
    viewModel: AmrAppViewModel,
    userName: String,
    userEmail: String,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignOut: () -> Unit
) {
    var destination by remember { mutableStateOf(AppDestination.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val workoutsState by viewModel.workoutsState.collectAsStateWithLifecycle()
    val mealsState by viewModel.mealsState.collectAsStateWithLifecycle()
    val hydrationState by viewModel.hydrationState.collectAsStateWithLifecycle()
    val quranState by viewModel.quranState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val projectsState by viewModel.projectsState.collectAsStateWithLifecycle()
    val aiMessagesState by viewModel.aiMessagesState.collectAsStateWithLifecycle()
    val latestPlanState by viewModel.latestPlanState.collectAsStateWithLifecycle()
    val selectedAiDomain by viewModel.selectedAiDomain.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val plannerState by viewModel.plannerState.collectAsStateWithLifecycle()
    val feedback by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedback) {
        val msg = feedback
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    val tasks = (tasksState as? DataUiState.Success)?.data.orEmpty()
    val workouts = (workoutsState as? DataUiState.Success)?.data.orEmpty()
    val meals = (mealsState as? DataUiState.Success)?.data.orEmpty()
    val hydration = (hydrationState as? DataUiState.Success)?.data
    val quranWirds = (quranState as? DataUiState.Success)?.data.orEmpty()
    val transactions = (transactionsState as? DataUiState.Success)?.data.orEmpty()
    val projects = (projectsState as? DataUiState.Success)?.data.orEmpty()
    val aiMessages = (aiMessagesState as? DataUiState.Success)?.data.orEmpty()
    val latestPlan = (latestPlanState as? DataUiState.Success)?.data

    val primaryTabs = remember { AppDestination.entries.filter { it.inBottomBar } }
    val activeNavTab = when (destination) {
        AppDestination.WORKOUTS, AppDestination.DIET, AppDestination.FINANCE, AppDestination.PROJECTS -> AppDestination.MODULES
        else -> destination
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 680.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = activeNavTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { destination = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        primaryTabs.forEach { tab ->
                            val selected = activeNavTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { destination = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        when (destination) {
                            AppDestination.HOME -> DashboardScreen(
                                userName = userName,
                                tasks = tasks,
                                workouts = workouts,
                                meals = meals,
                                hydration = hydration,
                                quranWirds = quranWirds,
                                transactions = transactions,
                                projects = projects,
                                latestPlan = latestPlan,
                                plannerState = plannerState,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onSignOut = onSignOut,
                                onGenerateDailyPlan = viewModel::generateDailyPlan,
                                onApplyPlanToTasks = viewModel::applyPlanToTasks,
                                onToggleTask = viewModel::toggleTask,
                                onNavigateToTasks = { destination = AppDestination.TASKS },
                                onNavigateToQuran = { destination = AppDestination.QURAN },
                                onNavigateToAi = { destination = AppDestination.AI },
                                onNavigateToWorkouts = { destination = AppDestination.WORKOUTS },
                                onNavigateToDiet = { destination = AppDestination.DIET },
                                onNavigateToFinance = { destination = AppDestination.FINANCE },
                                onNavigateToProjects = { destination = AppDestination.PROJECTS }
                            )

                            AppDestination.TASKS -> TasksScreen(
                                tasks = tasks,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onAddTask = viewModel::addTask,
                                onToggleTask = viewModel::toggleTask,
                                onDeleteTask = viewModel::deleteTask
                            )

                            AppDestination.QURAN -> QuranScreen(
                                wirds = quranWirds,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onAddWird = viewModel::addQuranWird,
                                onStepProgress = viewModel::stepQuranProgress,
                                onToggleComplete = viewModel::completeQuranWird,
                                onDeleteWird = viewModel::deleteQuranWird
                            )

                            AppDestination.AI -> AiCoachScreen(
                                messages = aiMessages,
                                selectedDomain = selectedAiDomain,
                                chatState = chatState,
                                latestPlan = latestPlan,
                                plannerState = plannerState,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onSelectDomain = viewModel::selectAiDomain,
                                onSendMessage = viewModel::sendChatMessage,
                                onClearChat = viewModel::clearChatHistory,
                                onGeneratePlan = viewModel::generateDailyPlan,
                                onApplyPlanToTasks = viewModel::applyPlanToTasks
                            )

                            AppDestination.MODULES -> {
                                val income = transactions.filter { it.txType == "INCOME" }.sumOf { it.amount }
                                val expense = transactions.filter { it.txType == "EXPENSE" }.sumOf { it.amount }
                                ModulesHubScreen(
                                    userEmail = userEmail,
                                    workoutsSummary = "${workouts.count { it.completed }} مكتمل من ${workouts.size} تمرين",
                                    dietSummary = "${meals.sumOf { it.calories }} سعرة · ${hydration?.cups ?: 0} أكواب ماء",
                                    financeSummary = "الرصيد الصافي: ${"%.0f".format(income - expense)}",
                                    projectsSummary = "${projects.count { it.status == "ACTIVE" }} مشروع نشط من ${projects.size}",
                                    isDarkTheme = isDarkTheme,
                                    onToggleTheme = onToggleTheme,
                                    onOpenWorkouts = { destination = AppDestination.WORKOUTS },
                                    onOpenDiet = { destination = AppDestination.DIET },
                                    onOpenFinance = { destination = AppDestination.FINANCE },
                                    onOpenProjects = { destination = AppDestination.PROJECTS },
                                    onSignOut = onSignOut
                                )
                            }

                            AppDestination.WORKOUTS -> WorkoutsScreen(
                                workouts = workouts,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onBack = { destination = AppDestination.MODULES },
                                onAddWorkout = viewModel::addWorkout,
                                onToggleWorkout = viewModel::toggleWorkout,
                                onDeleteWorkout = viewModel::deleteWorkout
                            )

                            AppDestination.DIET -> DietScreen(
                                meals = meals,
                                hydration = hydration,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onBack = { destination = AppDestination.MODULES },
                                onAddMeal = viewModel::addMeal,
                                onDeleteMeal = viewModel::deleteMeal,
                                onAdjustWater = viewModel::adjustWaterCups
                            )

                            AppDestination.FINANCE -> FinanceScreen(
                                transactions = transactions,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onBack = { destination = AppDestination.MODULES },
                                onAddTransaction = viewModel::addTransaction,
                                onDeleteTransaction = viewModel::deleteTransaction
                            )

                            AppDestination.PROJECTS -> ProjectsScreen(
                                projects = projects,
                                isDarkTheme = isDarkTheme,
                                onToggleTheme = onToggleTheme,
                                onBack = { destination = AppDestination.MODULES },
                                onAddProject = viewModel::addProject,
                                onToggleMilestone = viewModel::toggleProjectMilestone,
                                onSetStatus = viewModel::setProjectStatus,
                                onDeleteProject = viewModel::deleteProject
                            )
                        }
                    }
                }
            }
        }
    }
}
