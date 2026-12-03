package com.hc05.companion.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hc05.companion.AppContainer
import com.hc05.companion.core.ai.ModelAvailability
import com.hc05.companion.core.designsystem.HcBottomNavBar
import com.hc05.companion.core.designsystem.HcBottomNavItem
import com.hc05.companion.core.designsystem.HcColors
import com.hc05.companion.core.designsystem.HcIcons
import com.hc05.companion.core.designsystem.HcMotion
import com.hc05.companion.core.designsystem.LocalHcReducedMotion
import com.hc05.companion.core.localization.R as LocR
import com.hc05.companion.core.localization.hcString
import com.hc05.companion.ui.screens.AssistantScreen
import com.hc05.companion.ui.screens.EmergencyReferralSheet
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
    const val MAIN = "main"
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
fun Hc05Root(
    container: AppContainer,
    homeResetSignal: Int = 0,
    onReplayDemoOnboarding: () -> Unit = {}
) {
    val navController = rememberNavController()
    val factory = remember(container) { HcViewModelFactory(container) }

    val homeViewModel: HomeViewModel = viewModel(factory = factory)
    val visitsViewModel: VisitsViewModel = viewModel(factory = factory)
    val assistantViewModel: AssistantViewModel = viewModel(factory = factory)
    val householdsViewModel: HouseholdsViewModel = viewModel(factory = factory)
    val protocolLibraryViewModel: ProtocolLibraryViewModel = viewModel(factory = factory)
    val profileViewModel: ProfileViewModel = viewModel(factory = factory)

    var selectedTabRoute by rememberSaveable { mutableStateOf(HcRoutes.HOME) }
    val visitedTabs = remember { mutableStateListOf(HcRoutes.HOME) }

    fun selectTab(route: String) {
        if (route !in visitedTabs) {
            visitedTabs.add(route)
        }
        selectedTabRoute = route
        if (navController.currentDestination?.route != HcRoutes.MAIN) {
            navController.popBackStack(HcRoutes.MAIN, inclusive = false)
        }
    }

    LaunchedEffect(homeResetSignal) {
        if (homeResetSignal > 0) {
            selectTab(HcRoutes.HOME)
        }
    }

    val reducedMotion = LocalHcReducedMotion.current
    val detailEnter = remember(reducedMotion) {
        slideInHorizontally(HcMotion.screenSpec(reducedMotion)) { it / 8 } +
            fadeIn(HcMotion.selectionSpec(reducedMotion))
    }
    val detailExit = remember(reducedMotion) {
        slideOutHorizontally(HcMotion.screenExitSpec(reducedMotion)) { -it / 16 } +
            fadeOut(HcMotion.tapSpec(reducedMotion))
    }
    val detailPopEnter = remember(reducedMotion) {
        slideInHorizontally(HcMotion.screenSpec(reducedMotion)) { -it / 16 } +
            fadeIn(HcMotion.selectionSpec(reducedMotion))
    }
    val detailPopExit = remember(reducedMotion) {
        slideOutHorizontally(HcMotion.screenSpec(reducedMotion)) { it / 8 } +
            fadeOut(HcMotion.selectionSpec(reducedMotion))
    }

    Scaffold(
        containerColor = HcColors.Background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            HcNavBottomBarHost(
                navController = navController,
                selectedTabRoute = selectedTabRoute,
                onSelectRoute = ::selectTab
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = HcRoutes.MAIN,
                enterTransition = { fadeIn(HcMotion.selectionSpec(reducedMotion)) },
                exitTransition = { fadeOut(HcMotion.tapSpec(reducedMotion)) },
                popEnterTransition = { fadeIn(HcMotion.selectionSpec(reducedMotion)) },
                popExitTransition = { fadeOut(HcMotion.tapSpec(reducedMotion)) }
            ) {
                composable(HcRoutes.MAIN) {
                    BackHandler(enabled = selectedTabRoute != HcRoutes.HOME) {
                        selectTab(HcRoutes.HOME)
                    }

                    // Smooth, non-blocking GPU fade on tab selection while keeping visited tab compositions alive
                    val tabAlpha = remember { Animatable(1f) }
                    LaunchedEffect(selectedTabRoute, reducedMotion) {
                        if (reducedMotion) {
                            tabAlpha.snapTo(1f)
                        } else {
                            tabAlpha.snapTo(0.86f)
                            tabAlpha.animateTo(1f, HcMotion.buttonSpec(false))
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (HcRoutes.HOME in visitedTabs) {
                            TabSlot(
                                active = selectedTabRoute == HcRoutes.HOME,
                                alphaProvider = { tabAlpha.value }
                            ) {
                                val state by homeViewModel.uiState.collectAsStateWithLifecycle()
                                HomeScreen(
                                    uiState = state,
                                    onOpenVisits = {
                                        visitsViewModel.setSectionMode(VisitsSectionMode.DAILY_VISITS)
                                        visitsViewModel.setFilter(VisitFilter.ALL)
                                        selectTab(HcRoutes.VISITS)
                                    },
                                    onOpenVisitsPending = {
                                        visitsViewModel.setSectionMode(VisitsSectionMode.DAILY_VISITS)
                                        visitsViewModel.setFilter(VisitFilter.PENDING)
                                        selectTab(HcRoutes.VISITS)
                                    },
                                    onOpenVisitsUrgent = {
                                        visitsViewModel.setSectionMode(VisitsSectionMode.DAILY_VISITS)
                                        visitsViewModel.setFilter(VisitFilter.URGENT)
                                        selectTab(HcRoutes.VISITS)
                                    },
                                    onOpenAssistant = { selectTab(HcRoutes.ASSISTANT) },
                                    onOpenFindHousehold = { selectTab(HcRoutes.HOUSEHOLDS) },
                                    onOpenProtocols = { navController.navigate(HcRoutes.protocols()) },
                                    onOpenHouseholdDetail = { householdId ->
                                        navController.navigate(HcRoutes.householdDetail(householdId))
                                    },
                                    onRecordVisit = homeViewModel::recordVisitUpdate,
                                    onUndoVisit = homeViewModel::restoreVisitSnapshot,
                                    onSaveEmergencyReferral = homeViewModel::saveEmergencyReferral,
                                    onUpdateSmsStatus = homeViewModel::updateSmsStatus,
                                    onDeleteSms = homeViewModel::deleteSms
                                )
                            }
                        }

                        if (HcRoutes.VISITS in visitedTabs) {
                            TabSlot(
                                active = selectedTabRoute == HcRoutes.VISITS,
                                alphaProvider = { tabAlpha.value }
                            ) {
                                val state by visitsViewModel.uiState.collectAsStateWithLifecycle()
                                VisitsScreen(
                                    uiState = state,
                                    onSectionModeChange = visitsViewModel::setSectionMode,
                                    onFilterChange = visitsViewModel::setFilter,
                                    onCareCategoryChange = visitsViewModel::setCareCategory,
                                    onSearchChange = visitsViewModel::setSearchQuery,
                                    onRecordVisit = visitsViewModel::recordVisitOutcome,
                                    onUndoVisit = visitsViewModel::restoreVisitSnapshot,
                                    onScheduleVisit = visitsViewModel::scheduleNewVisit,
                                    onToggleCareCompleted = visitsViewModel::toggleCareAppointment,
                                    onAddCareMilestone = visitsViewModel::addCareAppointment,
                                    onOpenHouseholdDetail = { householdId ->
                                        navController.navigate(HcRoutes.householdDetail(householdId))
                                    }
                                )
                            }
                        }

                        if (HcRoutes.ASSISTANT in visitedTabs) {
                            TabSlot(
                                active = selectedTabRoute == HcRoutes.ASSISTANT,
                                alphaProvider = { tabAlpha.value }
                            ) {
                                val state by assistantViewModel.uiState.collectAsStateWithLifecycle()
                                val homeState by homeViewModel.uiState.collectAsStateWithLifecycle()
                                var showAssistantReferralSheet by remember { mutableStateOf(false) }
                                val isAssistantActive = selectedTabRoute == HcRoutes.ASSISTANT
                                LaunchedEffect(isAssistantActive, state.engineStatus.modelAvailability) {
                                    if (isAssistantActive &&
                                        state.isDebugProviderConfigurable &&
                                        state.engineStatus.modelAvailability == ModelAvailability.ERROR
                                    ) {
                                        assistantViewModel.retryConnection()
                                    }
                                }
                                AssistantScreen(
                                    uiState = state,
                                    onDraftChange = assistantViewModel::updateDraft,
                                    onSubmitQuery = assistantViewModel::submitQuery,
                                    onCancelGeneration = assistantViewModel::cancelGeneration,
                                    onRetryConnection = assistantViewModel::retryConnection,
                                    onUpdateDebugConfig = assistantViewModel::updateDebugOllamaConfig,
                                    onImportModelUri = assistantViewModel::installModelFromUri,
                                    onRemoveInstalledModel = assistantViewModel::removeInstalledModel,
                                    onClearMessages = assistantViewModel::clearConversation,
                                    onOpenProtocolLibrary = { protocolId ->
                                        navController.navigate(HcRoutes.protocols(protocolId))
                                    },
                                    onOpenEmergencyReferralWorkflow = {
                                        showAssistantReferralSheet = true
                                    }
                                )
                                if (showAssistantReferralSheet) {
                                    val defaultHouseholdId = homeState.households.firstOrNull()?.id ?: "HH-101"
                                    EmergencyReferralSheet(
                                        pendingSmsList = homeState.pendingSmsList,
                                        onDismiss = { showAssistantReferralSheet = false },
                                        onSaveReferral = { patientName, reason, facility, transport, recipient ->
                                            homeViewModel.saveEmergencyReferral(
                                                householdId = defaultHouseholdId,
                                                patientName = patientName,
                                                reason = reason,
                                                facility = facility,
                                                transportType = transport,
                                                recipientNumber = recipient
                                            )
                                        },
                                        onUpdateSmsStatus = homeViewModel::updateSmsStatus,
                                        onDeleteSms = homeViewModel::deleteSms
                                    )
                                }
                            }
                        }

                        if (HcRoutes.HOUSEHOLDS in visitedTabs) {
                            TabSlot(
                                active = selectedTabRoute == HcRoutes.HOUSEHOLDS,
                                alphaProvider = { tabAlpha.value }
                            ) {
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
                        }

                        if (HcRoutes.PROFILE in visitedTabs) {
                            TabSlot(
                                active = selectedTabRoute == HcRoutes.PROFILE,
                                alphaProvider = { tabAlpha.value }
                            ) {
                                val state by profileViewModel.uiState.collectAsStateWithLifecycle()
                                ProfileScreen(
                                    uiState = state,
                                    onOpenProtocolLibrary = { navController.navigate(HcRoutes.protocols()) },
                                    onOpenLanguageSettings = { navController.navigate(HcRoutes.LANGUAGE) },
                                    onSelectTheme = profileViewModel::selectTheme,
                                    onUpdateWorkerProfile = profileViewModel::updateWorkerProfile,
                                    onUpdateSmsStatus = profileViewModel::updateSmsStatus,
                                    onDeleteSms = profileViewModel::deleteSms,
                                    onResetDemoData = profileViewModel::resetDemoData,
                                    onReplayDemoOnboarding = onReplayDemoOnboarding
                                )
                            }
                        }
                    }
                }

                composable(
                    route = HcRoutes.PROTOCOLS,
                    arguments = listOf(
                        navArgument("expand") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        }
                    ),
                    enterTransition = { detailEnter },
                    exitTransition = { detailExit },
                    popEnterTransition = { detailPopEnter },
                    popExitTransition = { detailPopExit }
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

                composable(
                    route = HcRoutes.LANGUAGE,
                    enterTransition = { detailEnter },
                    exitTransition = { detailExit },
                    popEnterTransition = { detailPopEnter },
                    popExitTransition = { detailPopExit }
                ) {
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
                    ),
                    enterTransition = { detailEnter },
                    exitTransition = { detailExit },
                    popEnterTransition = { detailPopEnter },
                    popExitTransition = { detailPopExit }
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

/**
 * Keeps visited top-level tabs alive in Composition (preserving LazyListState & inputs)
 * while skipping measure/layout/draw entirely when inactive.
 */
@Composable
private fun TabSlot(
    active: Boolean,
    alphaProvider: () -> Float,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .layout { measurable, constraints ->
                if (!active) {
                    layout(0, 0) {}
                } else {
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height) {
                        placeable.placeRelative(0, 0)
                    }
                }
            }
            .graphicsLayer {
                alpha = if (active) alphaProvider() else 0f
            }
    ) {
        content()
    }
}

@Composable
private fun HcNavBottomBarHost(
    navController: NavHostController,
    selectedTabRoute: String,
    onSelectRoute: (String) -> Unit
) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    if (currentRoute != HcRoutes.MAIN) return

    val homeLabel = hcString(LocR.string.nav_home)
    val visitsLabel = hcString(LocR.string.nav_visits)
    val assistantLabel = hcString(LocR.string.nav_assistant)
    val householdsLabel = hcString(LocR.string.nav_households)
    val profileLabel = hcString(LocR.string.nav_profile)

    val navItems = remember(homeLabel, visitsLabel, assistantLabel, householdsLabel, profileLabel) {
        listOf(
            HcBottomNavItem(HcRoutes.HOME, homeLabel, HcIcons.HomeWorkspace, HcIcons.HomeWorkspace),
            HcBottomNavItem(HcRoutes.VISITS, visitsLabel, HcIcons.VisitsClipboard, HcIcons.VisitsClipboard),
            HcBottomNavItem(HcRoutes.ASSISTANT, assistantLabel, HcIcons.AssistantNode, HcIcons.AssistantNode),
            HcBottomNavItem(HcRoutes.HOUSEHOLDS, householdsLabel, HcIcons.HouseholdsGroup, HcIcons.HouseholdsGroup),
            HcBottomNavItem(HcRoutes.PROFILE, profileLabel, HcIcons.WorkerProfile, HcIcons.WorkerProfile)
        )
    }

    HcBottomNavBar(
        items = navItems,
        selectedRoute = selectedTabRoute,
        onItemSelected = onSelectRoute
    )
}
