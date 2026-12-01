package com.hc05.companion.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hc05.companion.AppContainer
import com.hc05.companion.core.designsystem.HcBottomNavBar
import com.hc05.companion.core.designsystem.HcBottomNavItem
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.ui.screens.AssistantScreen
import com.hc05.companion.ui.screens.HomeScreen
import com.hc05.companion.ui.screens.HouseholdDetailScreen
import com.hc05.companion.ui.screens.HouseholdsScreen
import com.hc05.companion.ui.screens.LanguageSettingsScreen
import com.hc05.companion.ui.screens.ProfileScreen
import com.hc05.companion.ui.screens.ProtocolLibraryScreen
import com.hc05.companion.ui.screens.VisitsScreen
import com.hc05.companion.ui.viewmodel.AssistantViewModel
import com.hc05.companion.ui.viewmodel.HcViewModelFactory
import com.hc05.companion.ui.viewmodel.HomeViewModel
import com.hc05.companion.ui.viewmodel.HouseholdDetailViewModel
import com.hc05.companion.ui.viewmodel.HouseholdsViewModel
import com.hc05.companion.ui.viewmodel.ProfileViewModel
import com.hc05.companion.ui.viewmodel.ProtocolLibraryViewModel
import com.hc05.companion.ui.viewmodel.VisitFilter
import com.hc05.companion.ui.viewmodel.VisitsSectionMode
import com.hc05.companion.ui.viewmodel.VisitsViewModel

object HcRoutes {
    const val HOME = "home"
    const val VISITS = "visits"
    const val ASSISTANT = "assistant"
    const val HOUSEHOLDS = "households"
    const val PROFILE = "profile"

    const val PROTOCOLS = "protocols?expand={expand}"
    const val LANGUAGE = "language"
    const val HOUSEHOLD_DETAIL = "household/{householdId}"

    fun protocols(expandId: String? = null): String =
        if (expandId.isNullOrBlank()) "protocols" else "protocols?expand=$expandId"

    fun householdDetail(householdId: String): String = "household/$householdId"
}

@Composable
fun Hc05Root(container: AppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val factory = HcViewModelFactory(container)
    val homeViewModel: HomeViewModel = viewModel(factory = factory)
    val visitsViewModel: VisitsViewModel = viewModel(factory = factory)
    val assistantViewModel: AssistantViewModel = viewModel(factory = factory)
    val householdsViewModel: HouseholdsViewModel = viewModel(factory = factory)
    val protocolLibraryViewModel: ProtocolLibraryViewModel = viewModel(factory = factory)
    val profileViewModel: ProfileViewModel = viewModel(factory = factory)

    val topLevelRoutes = setOf(
        HcRoutes.HOME,
        HcRoutes.VISITS,
        HcRoutes.ASSISTANT,
        HcRoutes.HOUSEHOLDS,
        HcRoutes.PROFILE
    )

    val navItems = listOf(
        HcBottomNavItem(
            route = HcRoutes.HOME,
            label = hcString(LocR.string.nav_home),
            icon = HcIcons.HomeWorkspace,
            selectedIcon = HcIcons.HomeWorkspace
        ),
        HcBottomNavItem(
            route = HcRoutes.VISITS,
            label = hcString(LocR.string.nav_visits),
            icon = HcIcons.VisitsClipboard,
            selectedIcon = HcIcons.VisitsClipboard
        ),
        HcBottomNavItem(
            route = HcRoutes.ASSISTANT,
            label = hcString(LocR.string.nav_assistant),
            icon = HcIcons.AssistantNode,
            selectedIcon = HcIcons.AssistantNode
        ),
        HcBottomNavItem(
            route = HcRoutes.HOUSEHOLDS,
            label = hcString(LocR.string.nav_households),
            icon = HcIcons.HouseholdsGroup,
            selectedIcon = HcIcons.HouseholdsGroup
        ),
        HcBottomNavItem(
            route = HcRoutes.PROFILE,
            label = hcString(LocR.string.nav_profile),
            icon = HcIcons.WorkerProfile,
            selectedIcon = HcIcons.WorkerProfile
        )
    )

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        containerColor = HcColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (currentRoute in topLevelRoutes) {
                HcBottomNavBar(
                    items = navItems,
                    selectedRoute = currentRoute ?: HcRoutes.HOME,
                    onItemSelected = ::navigateTopLevel
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = HcRoutes.HOME,
                enterTransition = { fadeIn(animationSpec = tween(150)) },
                exitTransition = { fadeOut(animationSpec = tween(110)) },
                popEnterTransition = { fadeIn(animationSpec = tween(150)) },
                popExitTransition = { fadeOut(animationSpec = tween(110)) }
            ) {
                composable(HcRoutes.HOME) {
                    val state by homeViewModel.uiState.collectAsStateWithLifecycle()
                    HomeScreen(
                        uiState = state,
                        onOpenVisits = {
                            visitsViewModel.setSectionMode(VisitsSectionMode.DAILY_VISITS)
                            visitsViewModel.setFilter(VisitFilter.ALL)
                            navigateTopLevel(HcRoutes.VISITS)
                        },
                        onOpenVisitsUrgent = {
                            visitsViewModel.setSectionMode(VisitsSectionMode.DAILY_VISITS)
                            visitsViewModel.setFilter(VisitFilter.URGENT)
                            navigateTopLevel(HcRoutes.VISITS)
                        },
                        onOpenCareTracking = {
                            visitsViewModel.setSectionMode(VisitsSectionMode.CARE_TRACKING)
                            navigateTopLevel(HcRoutes.VISITS)
                        },
                        onOpenAssistant = { navigateTopLevel(HcRoutes.ASSISTANT) },
                        onOpenProtocols = { navController.navigate(HcRoutes.protocols()) },
                        onOpenHouseholdDetail = { householdId ->
                            navController.navigate(HcRoutes.householdDetail(householdId))
                        },
                        onRecordVisit = homeViewModel::recordVisitUpdate,
                        onSaveEmergencyReferral = homeViewModel::saveEmergencyReferral,
                        onUpdateSmsStatus = homeViewModel::updateSmsStatus,
                        onDeleteSms = homeViewModel::deleteSms
                    )
                }

                composable(HcRoutes.VISITS) {
                    val state by visitsViewModel.uiState.collectAsStateWithLifecycle()
                    VisitsScreen(
                        uiState = state,
                        onSectionModeChange = visitsViewModel::setSectionMode,
                        onFilterChange = visitsViewModel::setFilter,
                        onCareCategoryChange = visitsViewModel::setCareCategory,
                        onSearchChange = visitsViewModel::setSearchQuery,
                        onRecordVisit = visitsViewModel::recordVisitOutcome,
                        onScheduleVisit = visitsViewModel::scheduleNewVisit,
                        onToggleCareCompleted = visitsViewModel::toggleCareAppointment,
                        onAddCareMilestone = visitsViewModel::addCareAppointment,
                        onOpenHouseholdDetail = { householdId ->
                            navController.navigate(HcRoutes.householdDetail(householdId))
                        }
                    )
                }

                composable(HcRoutes.ASSISTANT) {
                    val state by assistantViewModel.uiState.collectAsStateWithLifecycle()
                    AssistantScreen(
                        uiState = state,
                        onDraftChange = assistantViewModel::updateDraft,
                        onSubmitQuery = assistantViewModel::submitQuery,
                        onClearMessages = assistantViewModel::clearConversation,
                        onOpenProtocolLibrary = { protocolId ->
                            navController.navigate(HcRoutes.protocols(protocolId))
                        }
                    )
                }

                composable(HcRoutes.HOUSEHOLDS) {
                    val state by householdsViewModel.uiState.collectAsStateWithLifecycle()
                    HouseholdsScreen(
                        uiState = state,
                        onFilterChange = householdsViewModel::setFilter,
                        onSearchChange = householdsViewModel::setSearchQuery,
                        onOpenHouseholdDetail = { householdId ->
                            navController.navigate(HcRoutes.householdDetail(householdId))
                        },
                        onAddHousehold = householdsViewModel::addSyntheticHousehold
                    )
                }

                composable(HcRoutes.PROFILE) {
                    val state by profileViewModel.uiState.collectAsStateWithLifecycle()
                    ProfileScreen(
                        uiState = state,
                        onOpenProtocolLibrary = { navController.navigate(HcRoutes.protocols()) },
                        onOpenLanguageSettings = { navController.navigate(HcRoutes.LANGUAGE) },
                        onSelectTheme = profileViewModel::selectTheme,
                        onUpdateWorkerProfile = profileViewModel::updateWorkerProfile,
                        onUpdateSmsStatus = profileViewModel::updateSmsStatus,
                        onDeleteSms = profileViewModel::deleteSms,
                        onResetDemoData = profileViewModel::resetDemoData
                    )
                }

                composable(
                    route = HcRoutes.PROTOCOLS,
                    arguments = listOf(
                        navArgument("expand") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    )
                ) { entry ->
                    val expandId = entry.arguments?.getString("expand")
                    val protoState by protocolLibraryViewModel.uiState.collectAsStateWithLifecycle()
                    ProtocolLibraryScreen(
                        uiState = protoState,
                        initialExpandedProtocolId = expandId,
                        onImportProtocol = protocolLibraryViewModel::importProtocol,
                        onDeleteImportedProtocol = protocolLibraryViewModel::deleteImportedProtocol,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(HcRoutes.LANGUAGE) {
                    val state by profileViewModel.uiState.collectAsStateWithLifecycle()
                    LanguageSettingsScreen(
                        selectedLanguage = state.currentLanguage,
                        onSelectLanguage = profileViewModel::selectLanguage,
                        onBackClick = { navController.popBackStack() }
                    )
                }

                composable(
                    route = HcRoutes.HOUSEHOLD_DETAIL,
                    arguments = listOf(
                        navArgument("householdId") { type = NavType.StringType }
                    )
                ) { entry ->
                    val householdId = entry.arguments?.getString("householdId") ?: return@composable
                    val detailVm: HouseholdDetailViewModel = viewModel(
                        key = "hh_$householdId",
                        factory = HcViewModelFactory(container, householdId = householdId)
                    )
                    val detailState by detailVm.uiState.collectAsStateWithLifecycle()
                    HouseholdDetailScreen(
                        uiState = detailState,
                        onBackClick = { navController.popBackStack() },
                        onUpdateHousehold = detailVm::updateHousehold,
                        onUpsertMember = detailVm::upsertMember,
                        onDeleteMember = detailVm::deleteMember,
                        onRecordVisit = visitsViewModel::recordVisitOutcome
                    )
                }
            }
        }
    }
}
