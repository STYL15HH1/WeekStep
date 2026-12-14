package com.weekstep.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.weekstep.R

@Composable fun WeekStepApp(viewModel: WeekStepViewModel, addRequest: Int) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val baseContext = LocalContext.current
    val configuration = LocalConfiguration.current
    val localizedConfiguration = remember(configuration, state.preferences.language) { configuration.withLanguage(state.preferences.language) }
    val context = remember(baseContext, localizedConfiguration) { baseContext.createConfigurationContext(localizedConfiguration) }
    CompositionLocalProvider(LocalContext provides context, LocalConfiguration provides localizedConfiguration) {
    val busy by viewModel.busy.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf("Home") }
    var initialType by rememberSaveable { mutableStateOf("WALKING") }
    var editId by rememberSaveable { mutableLongStateOf(0L) }
    var handledRequest by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(addRequest) { if (addRequest > handledRequest) { editId = 0; initialType = "WALKING"; page = "Add"; handledRequest = addRequest } }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(error) { error?.let { snackbar.showSnackbar(context.getString(it)); viewModel.clearError() } }
    BackHandler(page != "Home") { if (!busy) page = if (page in setOf("Widget", "About", "Treadmill")) "Settings" else "Home" }
    WeekStepTheme {
        Scaffold(snackbarHost = { SnackbarHost(snackbar) }, bottomBar = {
            if (page != "Add") NavigationBar {
                listOf("Home", "History", "Statistics", "Settings").forEach { item ->
                    NavigationBarItem(selected = page == item || (item == "Home" && page == "Controls") || (item == "Settings" && page in setOf("Widget", "About", "Treadmill")), onClick = { page = item }, icon = {
                        Icon(when(item) { "Home" -> Icons.Default.Home; "History" -> Icons.Default.History; "Statistics" -> Icons.Default.BarChart; else -> Icons.Default.Settings }, contentDescription = null)
                    }, label = { Text(stringResource(when(item) { "Home" -> R.string.home; "History" -> R.string.history; "Statistics" -> R.string.statistics; else -> R.string.settings })) })
                }
            }
        }) { padding ->
            Box(Modifier.fillMaxSize().padding(padding).imePadding(), contentAlignment = Alignment.TopCenter) {
                Box(Modifier.widthIn(max = androidx.compose.ui.unit.Dp(600f)).fillMaxSize()) {
                    when {
                        state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                        state.loadError != null -> Text(stringResource(state.loadError!!), Modifier.align(Alignment.Center))
                        page == "Add" -> ActivityForm(state.entries.firstOrNull { it.id == editId }, busy,
                            { viewModel.save(it) { page = "Home" } }, { page = "Home" }, initialType)
                        page == "Statistics" -> StatisticsScreen(state, busy,
                            { state.insights.suggestedTargetMeters?.let { viewModel.acceptGoalSuggestion(state.summary.weekStart.plusWeeks(1), it) } },
                            { viewModel.dismissGoalSuggestion(state.summary.weekStart.plusWeeks(1)) })
                        page == "History" -> HistoryScreen(state.entries, busy, { editId = it.id; page = "Add" }, viewModel::delete)
                        page == "Settings" -> SettingsScreen(state, busy, viewModel, { page = "Widget" }, { page = "Treadmill" }, { page = "About" })
                        page == "Widget" -> WidgetSettingsScreen(state.preferences, busy, viewModel) { page = "Settings" }
                        page == "About" -> AboutScreen { page = "Settings" }
                        page == "Treadmill" -> com.weekstep.treadmill.ui.TreadmillScreen(onBack = { page = "Settings" }, onControls = { page = "Controls" })
                        page == "Controls" -> com.weekstep.treadmill.ui.TreadmillControlsScreen(onBack = { page = "Home" })
                        else -> Dashboard(state.summary, state.entries.take(3), { editId = 0; initialType = "WALKING"; page = "Add" }, { page = "History" }, { editId = it.id; page = "Add" },
                            treadmillCard = { com.weekstep.treadmill.ui.HomeTreadmillCard(onManage = { page = "Treadmill" }, onControls = { page = "Controls" }) }, stats = state.stats, today = state.today,
                            onRun = { editId = 0; initialType = "RUNNING"; page = "Add" })
                    }
                }
            }
        }
    }
    }
}
