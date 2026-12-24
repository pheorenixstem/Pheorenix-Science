package com.example.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.ViewInAr
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.data.AccountRepository
import com.example.data.BookmarkItemType
import com.example.data.CosmosCatalog
import com.example.data.PhysicsCatalog
import com.example.data.ProfileUiState
import com.example.data.VoiceCatalog
import com.example.gammabruster.DeepSeekGammaBrusterEngine
import com.example.gammabruster.GammaBrusterChatSheet
import com.example.gammabruster.GammaBrusterConfig
import com.example.gammabruster.GammaBrusterOverlay
import com.example.gammabruster.GammaBrusterTriggerButton
import com.example.ui.auth.signOutUser
import com.example.ui.components.BotCustomizationSheet
import com.example.ui.components.LanguagePickerSheet
import com.example.ui.screens.AtlasScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.CosmosDetailScreen
import com.example.ui.screens.GuestProfileScreen
import com.example.ui.screens.PhysicsDetailScreen
import com.example.ui.screens.ProblemSolverScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SimulationsScreen
import com.example.ui.screens.VoiceLiveScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val tag: String,
)

private val navItems = listOf(
    NavDestination(AppTab.ATLAS, "Atlas", Icons.Rounded.AutoStories, Icons.Outlined.AutoStories, "nav_atlas"),
    NavDestination(AppTab.LAB, "3D Lab", Icons.Rounded.ViewInAr, Icons.Outlined.ViewInAr, "nav_lab"),
    NavDestination(AppTab.LIVE, "Live", Icons.Rounded.GraphicEq, Icons.Outlined.GraphicEq, "nav_live"),
    NavDestination(AppTab.SOLVE, "Solve", Icons.Rounded.Psychology, Icons.Outlined.Psychology, "nav_solve"),
    NavDestination(AppTab.CALC, "Calc", Icons.Rounded.Calculate, Icons.Outlined.Calculate, "nav_calc"),
)

@Composable
fun PhysicaApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestMode by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestMode = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        user != null -> {
            key(user.uid) {
                AuthenticatedPhysicaContent(user = user)
            }
        }
        isGuestMode -> {
            key("guest_session") {
                GuestPhysicaContent(
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                        isGuestMode = false
                    },
                    onExitGuest = { isGuestMode = false },
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestMode = false
                },
                onContinueAsGuest = { isGuestMode = true },
            )
        }
    }
}

@Composable
private fun AuthenticatedPhysicaContent(
    user: FirebaseUser,
    viewModel: PhysicsViewModel = viewModel(key = "physics_${user.uid}"),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()

    val profileViewModel: ProfileViewModel = viewModel(
        key = "profile_${user.uid}",
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    userId = user.uid,
                    repository = AccountRepository(context.applicationContext),
                    initialLanguageName = selectedLanguage.name,
                )
            }
        },
    )

    var showProfile by remember { mutableStateOf(false) }

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val filteredLaws by viewModel.filteredLaws.collectAsStateWithLifecycle()
    val filteredCosmos by viewModel.filteredCosmos.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDomain by viewModel.selectedDomain.collectAsStateWithLifecycle()
    val selectedCosmosCategory by viewModel.selectedCosmosCategory.collectAsStateWithLifecycle()
    val showLanguageSheet by viewModel.showLanguageSheet.collectAsStateWithLifecycle()
    val selectedPhysicsEntry by viewModel.selectedPhysicsEntry.collectAsStateWithLifecycle()
    val selectedPhenomenon by viewModel.selectedPhenomenon.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val deepDiveState by viewModel.deepDiveState.collectAsStateWithLifecycle()
    val selectedSim by viewModel.selectedSim.collectAsStateWithLifecycle()
    val selectedSolverId by viewModel.selectedSolverId.collectAsStateWithLifecycle()
    val graphLaunchRequest by viewModel.graphLaunchRequest.collectAsStateWithLifecycle()
    val calcExpression by viewModel.calcExpression.collectAsStateWithLifecycle()
    val calcHistory by viewModel.calcHistory.collectAsStateWithLifecycle()
    val useDegrees by viewModel.useDegrees.collectAsStateWithLifecycle()
    val solverPrompt by viewModel.solverPrompt.collectAsStateWithLifecycle()
    val selectedDeepSeekModel by viewModel.selectedDeepSeekModel.collectAsStateWithLifecycle()
    val problemSolverState by viewModel.problemSolverState.collectAsStateWithLifecycle()
    val solvedHistory by viewModel.solvedHistory.collectAsStateWithLifecycle()
    val botCustomization by viewModel.botCustomization.collectAsStateWithLifecycle()
    val savedBotPresets by viewModel.savedBotPresets.collectAsStateWithLifecycle()
    val showBotCustomizeSheet by viewModel.showBotCustomizeSheet.collectAsStateWithLifecycle()

    val profileState by profileViewModel.profileState.collectAsStateWithLifecycle()
    val bookmarks by profileViewModel.bookmarks.collectAsStateWithLifecycle()
    val savedCalculations by profileViewModel.savedCalculations.collectAsStateWithLifecycle()
    val savedGraphs by profileViewModel.savedGraphs.collectAsStateWithLifecycle()
    val isSavingProfile by profileViewModel.isSaving.collectAsStateWithLifecycle()
    val profileStatus by profileViewModel.statusMessage.collectAsStateWithLifecycle()
    val profileError by profileViewModel.errorMessage.collectAsStateWithLifecycle()

    val loadedProfile = (profileState as? ProfileUiState.Success)?.profile
    val fallbackName = user.displayName?.takeIf { it.isNotBlank() }
        ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
        ?: "Physica Learner"
    val avatarInitial = (loadedProfile?.displayName?.ifBlank { fallbackName } ?: fallbackName).take(1)
    val avatarPhotoUrl = loadedProfile?.photoUrl?.takeIf { it.isNotBlank() } ?: user.photoUrl?.toString()

    if (showLanguageSheet) {
        LanguagePickerSheet(
            currentLanguage = selectedLanguage,
            onSelect = { viewModel.chooseLanguage(it) },
            onDismiss = { viewModel.openLanguageSheet(false) },
        )
    }

    if (showBotCustomizeSheet) {
        BotCustomizationSheet(
            character = VoiceCatalog.characters.first(),
            current = botCustomization,
            savedPresets = savedBotPresets,
            onSave = viewModel::saveBotCustomization,
            onSavePreset = viewModel::saveBotPreset,
            onDeletePreset = viewModel::deleteBotPreset,
            onReset = viewModel::resetBotCustomization,
            onDismiss = { viewModel.openBotCustomizeSheet(false) },
        )
    }

    val currentPhysics = selectedPhysicsEntry
    val currentCosmos = selectedPhenomenon

    when {
        showProfile -> {
            ProfileScreen(
                profileState = profileState,
                bookmarks = bookmarks,
                savedCalculations = savedCalculations,
                savedGraphs = savedGraphs,
                fallbackEmail = user.email.orEmpty(),
                fallbackName = fallbackName,
                fallbackPhotoUrl = user.photoUrl?.toString(),
                language = selectedLanguage,
                isSaving = isSavingProfile,
                statusMessage = profileStatus,
                errorMessage = profileError,
                onBack = { showProfile = false },
                onSaveProfile = { name, bio, institution, focusArea ->
                    profileViewModel.saveProfile(
                        displayName = name,
                        bio = bio,
                        institution = institution,
                        focusArea = focusArea,
                        preferredLanguage = selectedLanguage.name,
                    )
                },
                onOpenBookmark = { bm ->
                    showProfile = false
                    if (BookmarkItemType.fromRaw(bm.itemType) == BookmarkItemType.LAW) {
                        PhysicsCatalog.entries.firstOrNull { it.id == bm.itemId }?.let {
                            viewModel.openPhysicsDetail(it)
                        }
                    } else {
                        CosmosCatalog.phenomena.firstOrNull { it.id == bm.itemId }?.let {
                            viewModel.openCosmosDetail(it)
                        }
                    }
                },
                onRemoveBookmark = profileViewModel::removeBookmark,
                onOpenSavedCalculation = { calc ->
                    showProfile = false
                    viewModel.openExpressionInCalc(calc.expression)
                },
                onDeleteSavedCalculation = profileViewModel::deleteSavedCalculation,
                onOpenSavedGraph = { g ->
                    showProfile = false
                    if (g.equations.isNotEmpty()) {
                        viewModel.openGraph(
                            com.example.ui.screens.graph.GraphLaunchRequest(
                                expression = g.equations.first(),
                                viewport = com.example.ui.screens.graph.GraphViewport(g.xMin, g.xMax, g.yMin, g.yMax),
                                extraEquations = g.equations,
                                paramA = g.paramA,
                                paramB = g.paramB,
                                paramK = g.paramK,
                                useDegrees = g.useDegrees,
                            )
                        )
                    }
                },
                onDeleteSavedGraph = profileViewModel::deleteSavedGraph,
                onOpenBotCustomizer = { viewModel.openBotCustomizeSheet(true) },
                onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                onSignOut = {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                    )
                },
                onClearFeedback = profileViewModel::clearFeedback,
            )
        }
        currentPhysics != null -> {
            val isSaved = bookmarks.any { it.itemId == currentPhysics.id && it.itemType == BookmarkItemType.LAW.name }
            val physicsGammaConfig = remember(currentPhysics.id, selectedLanguage, botCustomization, selectedDeepSeekModel) {
                buildPhysicsGammaConfig(currentPhysics, selectedLanguage, botCustomization, selectedDeepSeekModel)
            }
            GammaBrusterOverlay(config = physicsGammaConfig) {
                PhysicsDetailScreen(
                    entry = currentPhysics,
                    language = selectedLanguage,
                    translationState = translationState,
                    deepDiveState = deepDiveState,
                    onBack = { viewModel.closePhysicsDetail() },
                    onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                    onTranslate = { force -> viewModel.translatePhysicsEntry(currentPhysics, selectedLanguage, force) },
                    onDeepDive = { viewModel.requestPhysicsDeepDive(currentPhysics) },
                    onOpenSolver = { viewModel.openSolver(it) },
                    onOpenCalcExpr = { viewModel.openExpressionInCalc(it) },
                    onLaunchSim = { viewModel.launchSimulation(it) },
                    onOpenProblemSolver = { prompt -> viewModel.openProblemSolverWithPrompt(prompt) },
                    onPlotGraph = { req -> viewModel.openGraph(req) },
                    isBookmarked = isSaved,
                    onToggleBookmark = {
                        profileViewModel.toggleBookmark(
                            itemId = currentPhysics.id,
                            itemType = BookmarkItemType.LAW,
                            title = currentPhysics.title,
                            formula = currentPhysics.formula,
                        )
                    },
                )
            }
        }
        currentCosmos != null -> {
            val isSaved = bookmarks.any { it.itemId == currentCosmos.id && it.itemType == BookmarkItemType.COSMOS.name }
            val cosmosGammaConfig = remember(currentCosmos.id, selectedLanguage, botCustomization, selectedDeepSeekModel) {
                buildCosmosGammaConfig(currentCosmos, selectedLanguage, botCustomization, selectedDeepSeekModel)
            }
            GammaBrusterOverlay(config = cosmosGammaConfig) {
                CosmosDetailScreen(
                    item = currentCosmos,
                    language = selectedLanguage,
                    translationState = translationState,
                    deepDiveState = deepDiveState,
                    onBack = { viewModel.closeCosmosDetail() },
                    onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                    onTranslate = { force -> viewModel.translateCosmosPhenomenon(currentCosmos, selectedLanguage, force) },
                    onDeepDive = { viewModel.requestCosmosDeepDive(currentCosmos) },
                    onOpenSolver = { viewModel.openSolver(it) },
                    onLaunchSim = { viewModel.launchSimulation(it) },
                    onOpenProblemSolver = { prompt -> viewModel.openProblemSolverWithPrompt(prompt) },
                    isBookmarked = isSaved,
                    onToggleBookmark = {
                        profileViewModel.toggleBookmark(
                            itemId = currentCosmos.id,
                            itemType = BookmarkItemType.COSMOS,
                            title = currentCosmos.title,
                            formula = currentCosmos.keyEquation,
                        )
                    },
                )
            }
        }
        else -> {
            MainScaffoldTabs(
                activeTab = activeTab,
                filteredLaws = filteredLaws,
                filteredCosmos = filteredCosmos,
                searchQuery = searchQuery,
                selectedDomain = selectedDomain,
                selectedCosmosCategory = selectedCosmosCategory,
                selectedLanguage = selectedLanguage,
                selectedSim = selectedSim,
                selectedSolverId = selectedSolverId,
                graphLaunchRequest = graphLaunchRequest,
                calcExpression = calcExpression,
                calcHistory = calcHistory,
                useDegrees = useDegrees,
                solverPrompt = solverPrompt,
                selectedDeepSeekModel = selectedDeepSeekModel,
                problemSolverState = problemSolverState,
                solvedHistory = solvedHistory,
                botCustomization = botCustomization,
                avatarInitial = avatarInitial,
                avatarPhotoUrl = avatarPhotoUrl,
                viewModel = viewModel,
                onOpenProfile = { showProfile = true },
                savedCalculations = savedCalculations,
                savedGraphs = savedGraphs,
                isGuest = false,
                onSaveCalculation = { expr, res, deg, done ->
                    profileViewModel.saveCalculation(expr, res, deg, onComplete = done)
                },
                onDeleteSavedCalculation = profileViewModel::deleteSavedCalculation,
                onSaveGraph = { title, eqs, vp, a, b, k, deg, done ->
                    profileViewModel.saveGraph(title, eqs, vp.xMin, vp.xMax, vp.yMin, vp.yMax, a, b, k, deg, done)
                },
                onDeleteSavedGraph = profileViewModel::deleteSavedGraph,
            )
        }
    }
}

@Composable
private fun GuestPhysicaContent(
    onAuthSuccess: () -> Unit,
    onExitGuest: () -> Unit,
    viewModel: PhysicsViewModel = viewModel(key = "physics_guest"),
) {
    var showGuestProfile by remember { mutableStateOf(false) }
    var showSignInForBookmarkDialog by remember { mutableStateOf(false) }

    val activeTab by viewModel.activeTab.collectAsStateWithLifecycle()
    val filteredLaws by viewModel.filteredLaws.collectAsStateWithLifecycle()
    val filteredCosmos by viewModel.filteredCosmos.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedDomain by viewModel.selectedDomain.collectAsStateWithLifecycle()
    val selectedCosmosCategory by viewModel.selectedCosmosCategory.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val showLanguageSheet by viewModel.showLanguageSheet.collectAsStateWithLifecycle()
    val selectedPhysicsEntry by viewModel.selectedPhysicsEntry.collectAsStateWithLifecycle()
    val selectedPhenomenon by viewModel.selectedPhenomenon.collectAsStateWithLifecycle()
    val translationState by viewModel.translationState.collectAsStateWithLifecycle()
    val deepDiveState by viewModel.deepDiveState.collectAsStateWithLifecycle()
    val selectedSim by viewModel.selectedSim.collectAsStateWithLifecycle()
    val selectedSolverId by viewModel.selectedSolverId.collectAsStateWithLifecycle()
    val graphLaunchRequest by viewModel.graphLaunchRequest.collectAsStateWithLifecycle()
    val calcExpression by viewModel.calcExpression.collectAsStateWithLifecycle()
    val calcHistory by viewModel.calcHistory.collectAsStateWithLifecycle()
    val useDegrees by viewModel.useDegrees.collectAsStateWithLifecycle()
    val solverPrompt by viewModel.solverPrompt.collectAsStateWithLifecycle()
    val selectedDeepSeekModel by viewModel.selectedDeepSeekModel.collectAsStateWithLifecycle()
    val problemSolverState by viewModel.problemSolverState.collectAsStateWithLifecycle()
    val solvedHistory by viewModel.solvedHistory.collectAsStateWithLifecycle()
    val botCustomization by viewModel.botCustomization.collectAsStateWithLifecycle()
    val savedBotPresets by viewModel.savedBotPresets.collectAsStateWithLifecycle()
    val showBotCustomizeSheet by viewModel.showBotCustomizeSheet.collectAsStateWithLifecycle()

    if (showLanguageSheet) {
        LanguagePickerSheet(
            currentLanguage = selectedLanguage,
            onSelect = { viewModel.chooseLanguage(it) },
            onDismiss = { viewModel.openLanguageSheet(false) },
        )
    }

    if (showBotCustomizeSheet) {
        BotCustomizationSheet(
            character = VoiceCatalog.characters.first(),
            current = botCustomization,
            savedPresets = savedBotPresets,
            onSave = viewModel::saveBotCustomization,
            onSavePreset = viewModel::saveBotPreset,
            onDeletePreset = viewModel::deleteBotPreset,
            onReset = viewModel::resetBotCustomization,
            onDismiss = { viewModel.openBotCustomizeSheet(false) },
        )
    }

    if (showSignInForBookmarkDialog) {
        AlertDialog(
            onDismissRequest = { showSignInForBookmarkDialog = false },
            title = { Text("Save to a Free Account") },
            text = {
                Text("Sign in from your Guest Profile to bookmark physics laws and cosmic phenomena across sessions.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSignInForBookmarkDialog = false
                        viewModel.closePhysicsDetail()
                        viewModel.closeCosmosDetail()
                        showGuestProfile = true
                    },
                ) {
                    Text("Open Guest Profile")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignInForBookmarkDialog = false }) {
                    Text("Keep Browsing")
                }
            },
        )
    }

    val currentPhysics = selectedPhysicsEntry
    val currentCosmos = selectedPhenomenon

    when {
        showGuestProfile -> {
            GuestProfileScreen(
                language = selectedLanguage,
                onBack = { showGuestProfile = false },
                onAuthSuccess = onAuthSuccess,
                onOpenBotCustomizer = { viewModel.openBotCustomizeSheet(true) },
                onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                onExitGuest = onExitGuest,
            )
        }
        currentPhysics != null -> {
            val physicsGammaConfig = remember(currentPhysics.id, selectedLanguage, botCustomization, selectedDeepSeekModel) {
                buildPhysicsGammaConfig(currentPhysics, selectedLanguage, botCustomization, selectedDeepSeekModel)
            }
            GammaBrusterOverlay(config = physicsGammaConfig) {
                PhysicsDetailScreen(
                    entry = currentPhysics,
                    language = selectedLanguage,
                    translationState = translationState,
                    deepDiveState = deepDiveState,
                    onBack = { viewModel.closePhysicsDetail() },
                    onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                    onTranslate = { force -> viewModel.translatePhysicsEntry(currentPhysics, selectedLanguage, force) },
                    onDeepDive = { viewModel.requestPhysicsDeepDive(currentPhysics) },
                    onOpenSolver = { viewModel.openSolver(it) },
                    onOpenCalcExpr = { viewModel.openExpressionInCalc(it) },
                    onLaunchSim = { viewModel.launchSimulation(it) },
                    onOpenProblemSolver = { prompt -> viewModel.openProblemSolverWithPrompt(prompt) },
                    onPlotGraph = { req -> viewModel.openGraph(req) },
                    isBookmarked = false,
                    onToggleBookmark = { showSignInForBookmarkDialog = true },
                )
            }
        }
        currentCosmos != null -> {
            val cosmosGammaConfig = remember(currentCosmos.id, selectedLanguage, botCustomization, selectedDeepSeekModel) {
                buildCosmosGammaConfig(currentCosmos, selectedLanguage, botCustomization, selectedDeepSeekModel)
            }
            GammaBrusterOverlay(config = cosmosGammaConfig) {
                CosmosDetailScreen(
                    item = currentCosmos,
                    language = selectedLanguage,
                    translationState = translationState,
                    deepDiveState = deepDiveState,
                    onBack = { viewModel.closeCosmosDetail() },
                    onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                    onTranslate = { force -> viewModel.translateCosmosPhenomenon(currentCosmos, selectedLanguage, force) },
                    onDeepDive = { viewModel.requestCosmosDeepDive(currentCosmos) },
                    onOpenSolver = { viewModel.openSolver(it) },
                    onLaunchSim = { viewModel.launchSimulation(it) },
                    onOpenProblemSolver = { prompt -> viewModel.openProblemSolverWithPrompt(prompt) },
                    isBookmarked = false,
                    onToggleBookmark = { showSignInForBookmarkDialog = true },
                )
            }
        }
        else -> {
            MainScaffoldTabs(
                activeTab = activeTab,
                filteredLaws = filteredLaws,
                filteredCosmos = filteredCosmos,
                searchQuery = searchQuery,
                selectedDomain = selectedDomain,
                selectedCosmosCategory = selectedCosmosCategory,
                selectedLanguage = selectedLanguage,
                selectedSim = selectedSim,
                selectedSolverId = selectedSolverId,
                graphLaunchRequest = graphLaunchRequest,
                calcExpression = calcExpression,
                calcHistory = calcHistory,
                useDegrees = useDegrees,
                solverPrompt = solverPrompt,
                selectedDeepSeekModel = selectedDeepSeekModel,
                problemSolverState = problemSolverState,
                solvedHistory = solvedHistory,
                botCustomization = botCustomization,
                avatarInitial = "G",
                avatarPhotoUrl = null,
                viewModel = viewModel,
                onOpenProfile = { showGuestProfile = true },
                isGuest = true,
                onPromptSignIn = { showSignInForBookmarkDialog = true },
            )
        }
    }
}

@Composable
private fun MainScaffoldTabs(
    activeTab: AppTab,
    filteredLaws: List<com.example.data.PhysicsEntry>,
    filteredCosmos: List<com.example.data.CosmicPhenomenon>,
    searchQuery: String,
    selectedDomain: com.example.data.PhysicsDomain?,
    selectedCosmosCategory: com.example.data.CosmosCategory?,
    selectedLanguage: com.example.data.LanguageOption,
    selectedSim: com.example.data.SimType,
    selectedSolverId: String?,
    graphLaunchRequest: com.example.ui.screens.graph.GraphLaunchRequest?,
    calcExpression: String,
    calcHistory: List<CalcHistoryItem>,
    useDegrees: Boolean,
    solverPrompt: String,
    selectedDeepSeekModel: com.example.data.DeepSeekModel,
    problemSolverState: com.example.data.ProblemSolverUiState,
    solvedHistory: List<com.example.data.SolvedProblemRecord>,
    botCustomization: com.example.data.BotCustomization,
    avatarInitial: String,
    avatarPhotoUrl: String?,
    viewModel: PhysicsViewModel,
    onOpenProfile: () -> Unit,
    savedCalculations: List<com.example.data.SavedCalculation> = emptyList(),
    savedGraphs: List<com.example.data.SavedGraph> = emptyList(),
    isGuest: Boolean = false,
    onSaveCalculation: (String, String, Boolean, (Boolean) -> Unit) -> Unit = { _, _, _, d -> d(false) },
    onDeleteSavedCalculation: (String) -> Unit = {},
    onSaveGraph: (
        String,
        List<String>,
        com.example.ui.screens.graph.GraphViewport,
        Double,
        Double,
        Double,
        Boolean,
        (Boolean) -> Unit,
    ) -> Unit = { _, _, _, _, _, _, _, d -> d(false) },
    onDeleteSavedGraph: (String) -> Unit = {},
    onPromptSignIn: () -> Unit = {},
) {
    var showGammaSheet by remember { mutableStateOf(false) }
    val gammaEngine = remember { DeepSeekGammaBrusterEngine() }
    val gammaConfig = remember(activeTab, selectedLanguage, botCustomization, selectedDeepSeekModel) {
        buildTabGammaConfig(activeTab, selectedLanguage, botCustomization, selectedDeepSeekModel)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                GammaBrusterTriggerButton(
                    config = gammaConfig,
                    onClick = { showGammaSheet = true },
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        navItems.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.setTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        navItems.forEach { dest ->
                            val selected = activeTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.setTab(dest.tab) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label,
                                    )
                                },
                                label = { Text(dest.label) },
                                modifier = Modifier.testTag(dest.tag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab) {
                        AppTab.ATLAS -> AtlasScreen(
                            laws = filteredLaws,
                            cosmos = filteredCosmos,
                            searchQuery = searchQuery,
                            selectedDomain = selectedDomain,
                            selectedCosmosCategory = selectedCosmosCategory,
                            language = selectedLanguage,
                            onSearchChange = viewModel::updateSearchQuery,
                            onSelectDomain = viewModel::selectDomain,
                            onSelectCosmosCategory = viewModel::selectCosmosCategory,
                            onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                            onSelectLaw = viewModel::openPhysicsDetail,
                            onSelectPhenomenon = viewModel::openCosmosDetail,
                            userInitial = avatarInitial,
                            userPhotoUrl = avatarPhotoUrl,
                            onOpenProfile = onOpenProfile,
                        )
                        AppTab.LAB -> SimulationsScreen(
                            selectedSim = selectedSim,
                            onSelectSim = viewModel::selectSim,
                        )
                        AppTab.LIVE -> VoiceLiveScreen(
                            language = selectedLanguage,
                            onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                        )
                        AppTab.SOLVE -> {
                            val solverAttachments by viewModel.solverAttachments.collectAsStateWithLifecycle()
                            ProblemSolverScreen(
                                prompt = solverPrompt,
                                selectedModel = selectedDeepSeekModel,
                                language = selectedLanguage,
                                apiKeyConfigured = viewModel.deepSeekKeyConfigured,
                                solverState = problemSolverState,
                                history = solvedHistory,
                                botCustomization = botCustomization,
                                attachments = solverAttachments,
                                onAddAttachments = viewModel::addSolverAttachments,
                                onRemoveAttachment = viewModel::removeSolverAttachment,
                                onToggleAttachmentPin = viewModel::toggleSolverAttachmentPin,
                                onOpenCustomize = { viewModel.openBotCustomizeSheet(true) },
                                onPromptChange = viewModel::updateSolverPrompt,
                                onSelectModel = viewModel::selectDeepSeekModel,
                                onOpenLanguageSheet = { viewModel.openLanguageSheet(true) },
                                onSolve = viewModel::solveComplexProblem,
                                onCancel = viewModel::cancelComplexProblem,
                                onLoadHistoryItem = viewModel::loadSolvedRecord,
                                onClearHistory = viewModel::clearSolvedHistory,
                            )
                        }
                        AppTab.CALC -> CalculatorScreen(
                            expression = calcExpression,
                            useDegrees = useDegrees,
                            history = calcHistory,
                            initialSolverId = selectedSolverId,
                            graphLaunchRequest = graphLaunchRequest,
                            savedCalculations = savedCalculations,
                            savedGraphs = savedGraphs,
                            isGuest = isGuest,
                            onExpressionChange = viewModel::setCalcExpression,
                            onToggleDegrees = viewModel::toggleAngleMode,
                            onEvaluateCommit = viewModel::commitCalcEvaluation,
                            onClearHistory = viewModel::clearCalcHistory,
                            onClearInitialSolver = viewModel::clearSelectedSolver,
                            onConsumeGraphRequest = viewModel::clearGraphLaunchRequest,
                            onSaveCalculation = onSaveCalculation,
                            onDeleteSavedCalculation = onDeleteSavedCalculation,
                            onSaveGraph = onSaveGraph,
                            onDeleteSavedGraph = onDeleteSavedGraph,
                            onPromptSignIn = onPromptSignIn,
                        )
                    }
                }
            }
        }

        if (showGammaSheet) {
            GammaBrusterChatSheet(
                config = gammaConfig,
                engine = gammaEngine,
                onDismiss = { showGammaSheet = false },
            )
        }
    }
}

private fun buildBaseGammaSystemPrompt(botCustomization: com.example.data.BotCustomization): String {
    val personaDirectives = botCustomization.buildPromptDirectives(VoiceCatalog.characters.first())
    return buildString {
        append(
            "You are Gamma Bruster, an embeddable AI chatbot powered by the DeepSeek Engine. " +
                "Provide rigorous, accurate, scientific explanations using standard SI notation without filler or raw markdown hashtags."
        )
        if (personaDirectives.isNotBlank()) {
            append("\n\nUser customization preferences:\n")
            append(personaDirectives)
        }
    }
}

private fun buildPhysicsGammaConfig(
    entry: com.example.data.PhysicsEntry,
    language: com.example.data.LanguageOption,
    botCustomization: com.example.data.BotCustomization,
    model: com.example.data.DeepSeekModel,
): GammaBrusterConfig = GammaBrusterConfig(
    botName = "Gamma Bruster",
    tagline = "DeepSeek Engine · ${entry.domain.label}",
    systemPrompt = buildBaseGammaSystemPrompt(botCustomization),
    defaultModel = model,
    hostContextLabel = entry.title,
    hostContextText = buildString {
        append("Title: ${entry.title}\n")
        append("Type: ${entry.kind.name}, Domain: ${entry.domain.label}\n")
        append("Primary Equation: ${entry.formula}\n")
        entry.secondaryFormula?.let { append("Secondary Equation: $it\n") }
        append("Summary: ${entry.summary}\n")
        append("Regime of Validity: ${entry.domainOfValidity}\n")
        append("Derivation Note: ${entry.derivationNote}")
    },
    starterPrompts = listOf(
        "Derive ${entry.title} step by step",
        "Check limiting cases and regime of validity for ${entry.title}",
        "Solve a worked SI numerical problem using ${entry.formula}",
    ),
    languageName = language.name,
)

private fun buildCosmosGammaConfig(
    item: com.example.data.CosmicPhenomenon,
    language: com.example.data.LanguageOption,
    botCustomization: com.example.data.BotCustomization,
    model: com.example.data.DeepSeekModel,
): GammaBrusterConfig = GammaBrusterConfig(
    botName = "Gamma Bruster",
    tagline = "DeepSeek Engine · ${item.category.label}",
    systemPrompt = buildBaseGammaSystemPrompt(botCustomization),
    defaultModel = model,
    hostContextLabel = item.title,
    hostContextText = buildString {
        append("Phenomenon: ${item.title}\n")
        append("Category: ${item.category.label}, Scale: ${item.scaleLabel}\n")
        append("Key Equation: ${item.keyEquation}\n")
        append("Summary: ${item.summary}\n")
        append("Theoretical Cause: ${item.theoreticalCause}\n")
        append("Observational Evidence: ${item.observationalEvidence}")
    },
    starterPrompts = listOf(
        "Explain the governing equations of ${item.title}",
        "Summarize the strongest observational evidence for ${item.title}",
        "What open theoretical questions remain about ${item.title}?",
    ),
    languageName = language.name,
)

private fun buildTabGammaConfig(
    activeTab: AppTab,
    language: com.example.data.LanguageOption,
    botCustomization: com.example.data.BotCustomization,
    model: com.example.data.DeepSeekModel,
): GammaBrusterConfig {
    val (label, context, prompts) = when (activeTab) {
        AppTab.ATLAS -> Triple(
            "Physics & Cosmos Atlas",
            "User is browsing the scientific Atlas of physics laws, theories, equations, and cosmic phenomena.",
            listOf(
                "Compare Newtonian gravity and General Relativity rigorously",
                "Explain Maxwell's equations in differential form",
                "Outline the formation mechanism of neutron stars",
            ),
        )
        AppTab.LAB -> Triple(
            "3D Simulation Lab",
            "User is inspecting interactive 3D physics simulations including quantum and gravitational particle fields.",
            listOf(
                "Explain the equations governing orbital precession in 3D",
                "Describe quantum wave-packet dispersion physically",
                "How does spacetime curvature affect geodesic trajectories?",
            ),
        )
        AppTab.LIVE -> Triple(
            "Live Studio",
            "User is in the voice and live physics studio session.",
            listOf(
                "Summarize the four laws of thermodynamics concisely",
                "Explain the uncertainty principle rigorously",
                "Contrast bosonic and fermionic particle statistics",
            ),
        )
        AppTab.SOLVE -> Triple(
            "Problem Solver",
            "User is in the DeepSeek multi-step physics problem solver.",
            listOf(
                "Show how to set up dimensional analysis cleanly",
                "Walk through a Lagrangian mechanics derivation",
                "Check relativistic kinetic energy at v = 0.8c",
            ),
        )
        AppTab.CALC -> Triple(
            "Calculator & Equation Grapher",
            "User is using the scientific calculator, equation grapher, and law solvers.",
            listOf(
                "Suggest an interesting damped oscillation equation to plot",
                "How do parameters a, b, and k shift y = a*sin(b*x + k)?",
                "Explain root-finding and asymptotic behavior of tan(x)",
            ),
        )
    }

    return GammaBrusterConfig(
        botName = "Gamma Bruster",
        tagline = "DeepSeek Engine · Embeddable AI",
        systemPrompt = buildBaseGammaSystemPrompt(botCustomization),
        defaultModel = model,
        hostContextLabel = label,
        hostContextText = context,
        starterPrompts = prompts,
        languageName = language.name,
    )
}
