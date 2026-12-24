package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.calc.MathExpressionParser
import com.example.data.AiTranslationRepository
import com.example.data.BotCustomization
import com.example.data.BotPreferences
import com.example.data.BotPreset
import com.example.data.CosmicPhenomenon
import com.example.data.CosmosCatalog
import com.example.data.CosmosCategory
import com.example.data.DeepSeekModel
import com.example.data.DeepSeekRepository
import com.example.data.LanguageOption
import com.example.data.LanguagePreferences
import com.example.data.MissingDeepSeekKeyException
import com.example.data.PhysicaDatabase
import com.example.data.PhysicsCatalog
import com.example.data.PhysicsDomain
import com.example.data.PhysicsEntry
import com.example.data.ProblemSolverUiState
import com.example.data.SimType
import com.example.data.SolvedProblemRecord
import com.example.data.TranslationCacheEntity
import com.example.data.TranslationUiState
import com.example.gammabruster.GammaAttachment
import com.example.ui.screens.graph.GraphLaunchRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "PhysicsViewModel"

enum class AppTab { ATLAS, LAB, LIVE, SOLVE, CALC }

data class CalcHistoryItem(
    val expression: String,
    val result: String,
)

class PhysicsViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = LanguagePreferences(application)
    private val botPrefs = BotPreferences(application)
    private val translationDao = PhysicaDatabase.getInstance(application).translationDao()
    private val aiRepo = AiTranslationRepository()
    private val deepSeekRepo = DeepSeekRepository()
    private var solveJob: Job? = null

    val botCustomization: StateFlow<BotCustomization> = botPrefs.customization.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = BotCustomization(),
    )

    val savedBotPresets: StateFlow<List<BotPreset>> = botPrefs.savedPresets.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = emptyList(),
    )

    private val _showBotCustomizeSheet = MutableStateFlow(false)
    val showBotCustomizeSheet: StateFlow<Boolean> = _showBotCustomizeSheet.asStateFlow()

    val selectedLanguage: StateFlow<LanguageOption> = prefs.selectedLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = LanguageOption("en", "English", "English"),
    )

    val useDegrees: StateFlow<Boolean> = prefs.useDegrees.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = true,
    )

    private val _activeTab = MutableStateFlow(AppTab.ATLAS)
    val activeTab: StateFlow<AppTab> = _activeTab.asStateFlow()

    private val _selectedSim = MutableStateFlow(SimType.SPACETIME)
    val selectedSim: StateFlow<SimType> = _selectedSim.asStateFlow()

    private val _selectedSolverId = MutableStateFlow<String?>(null)
    val selectedSolverId: StateFlow<String?> = _selectedSolverId.asStateFlow()

    private val _graphLaunchRequest = MutableStateFlow<GraphLaunchRequest?>(null)
    val graphLaunchRequest: StateFlow<GraphLaunchRequest?> = _graphLaunchRequest.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedDomain = MutableStateFlow<PhysicsDomain?>(null)
    val selectedDomain: StateFlow<PhysicsDomain?> = _selectedDomain.asStateFlow()

    private val _selectedCosmosCategory = MutableStateFlow<CosmosCategory?>(null)
    val selectedCosmosCategory: StateFlow<CosmosCategory?> = _selectedCosmosCategory.asStateFlow()

    private val _selectedPhysicsEntry = MutableStateFlow<PhysicsEntry?>(null)
    val selectedPhysicsEntry: StateFlow<PhysicsEntry?> = _selectedPhysicsEntry.asStateFlow()

    private val _selectedPhenomenon = MutableStateFlow<CosmicPhenomenon?>(null)
    val selectedPhenomenon: StateFlow<CosmicPhenomenon?> = _selectedPhenomenon.asStateFlow()

    private val _showLanguageSheet = MutableStateFlow(false)
    val showLanguageSheet: StateFlow<Boolean> = _showLanguageSheet.asStateFlow()

    private val _translationState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val translationState: StateFlow<TranslationUiState> = _translationState.asStateFlow()

    private val _deepDiveState = MutableStateFlow<TranslationUiState>(TranslationUiState.Idle)
    val deepDiveState: StateFlow<TranslationUiState> = _deepDiveState.asStateFlow()

    private val _calcExpression = MutableStateFlow("2 * pi * sqrt(1 / 9.81)")
    val calcExpression: StateFlow<String> = _calcExpression.asStateFlow()

    private val _calcHistory = MutableStateFlow<List<CalcHistoryItem>>(emptyList())
    val calcHistory: StateFlow<List<CalcHistoryItem>> = _calcHistory.asStateFlow()

    // DeepSeek Complex Problem Solver state
    val deepSeekKeyConfigured: Boolean
        get() = deepSeekRepo.isApiKeyConfigured()

    private val _solverPrompt = MutableStateFlow("")
    val solverPrompt: StateFlow<String> = _solverPrompt.asStateFlow()

    private val _selectedDeepSeekModel = MutableStateFlow(DeepSeekModel.V4_PRO)
    val selectedDeepSeekModel: StateFlow<DeepSeekModel> = _selectedDeepSeekModel.asStateFlow()

    private val _problemSolverState = MutableStateFlow<ProblemSolverUiState>(ProblemSolverUiState.Idle)
    val problemSolverState: StateFlow<ProblemSolverUiState> = _problemSolverState.asStateFlow()

    private val _solvedHistory = MutableStateFlow<List<SolvedProblemRecord>>(emptyList())
    val solvedHistory: StateFlow<List<SolvedProblemRecord>> = _solvedHistory.asStateFlow()

    private val _solverAttachments = MutableStateFlow<List<GammaAttachment>>(emptyList())
    val solverAttachments: StateFlow<List<GammaAttachment>> = _solverAttachments.asStateFlow()

    val filteredLaws: StateFlow<List<PhysicsEntry>> = combine(
        _searchQuery,
        _selectedDomain,
    ) { query, domain ->
        val q = query.trim().lowercase()
        PhysicsCatalog.entries.filter { entry ->
            val domainMatch = domain == null || entry.domain == domain
            val queryMatch = q.isEmpty() ||
                entry.title.lowercase().contains(q) ||
                entry.formula.lowercase().contains(q) ||
                entry.summary.lowercase().contains(q) ||
                entry.author.lowercase().contains(q) ||
                entry.domain.label.lowercase().contains(q)
            domainMatch && queryMatch
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, PhysicsCatalog.entries)

    val filteredCosmos: StateFlow<List<CosmicPhenomenon>> = _selectedCosmosCategory.combine(
        _searchQuery,
    ) { category, query ->
        val q = query.trim().lowercase()
        CosmosCatalog.phenomena.filter { item ->
            val catMatch = category == null || item.category == category
            val qMatch = q.isEmpty() ||
                item.title.lowercase().contains(q) ||
                item.summary.lowercase().contains(q) ||
                item.theoreticalCause.lowercase().contains(q)
            catMatch && qMatch
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, CosmosCatalog.phenomena)

    fun setTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun selectDomain(domain: PhysicsDomain?) {
        _selectedDomain.value = domain
    }

    fun selectCosmosCategory(category: CosmosCategory?) {
        _selectedCosmosCategory.value = category
    }

    fun openLanguageSheet(show: Boolean) {
        _showLanguageSheet.value = show
    }

    fun openBotCustomizeSheet(show: Boolean) {
        _showBotCustomizeSheet.value = show
    }

    fun saveBotCustomization(value: BotCustomization) {
        viewModelScope.launch {
            botPrefs.save(value)
        }
    }

    fun saveBotPreset(name: String, settings: BotCustomization) {
        viewModelScope.launch {
            botPrefs.savePreset(name, settings)
        }
    }

    fun deleteBotPreset(id: String) {
        viewModelScope.launch {
            botPrefs.deletePreset(id)
        }
    }

    fun resetBotCustomization() {
        viewModelScope.launch {
            botPrefs.reset()
        }
    }

    fun chooseLanguage(option: LanguageOption) {
        _showLanguageSheet.value = false
        viewModelScope.launch {
            prefs.setLanguage(option)
            if (option.code.lowercase() == "en") {
                _translationState.value = TranslationUiState.Idle
            } else {
                // Instantly auto-translate whatever detail item is open
                val physics = _selectedPhysicsEntry.value
                val cosmos = _selectedPhenomenon.value
                when {
                    physics != null -> translatePhysicsEntry(physics, option)
                    cosmos != null -> translateCosmosPhenomenon(cosmos, option)
                }
            }
        }
    }

    fun openPhysicsDetail(entry: PhysicsEntry) {
        _selectedPhenomenon.value = null
        _selectedPhysicsEntry.value = entry
        _translationState.value = TranslationUiState.Idle
        _deepDiveState.value = TranslationUiState.Idle
        val lang = selectedLanguage.value
        if (lang.code.lowercase() != "en") {
            translatePhysicsEntry(entry, lang)
        }
    }

    fun closePhysicsDetail() {
        _selectedPhysicsEntry.value = null
        _translationState.value = TranslationUiState.Idle
        _deepDiveState.value = TranslationUiState.Idle
    }

    fun openCosmosDetail(item: CosmicPhenomenon) {
        _selectedPhysicsEntry.value = null
        _selectedPhenomenon.value = item
        _translationState.value = TranslationUiState.Idle
        _deepDiveState.value = TranslationUiState.Idle
        val lang = selectedLanguage.value
        if (lang.code.lowercase() != "en") {
            translateCosmosPhenomenon(item, lang)
        }
    }

    fun closeCosmosDetail() {
        _selectedPhenomenon.value = null
        _translationState.value = TranslationUiState.Idle
        _deepDiveState.value = TranslationUiState.Idle
    }

    fun launchSimulation(simType: SimType) {
        _selectedSim.value = simType
        _selectedPhysicsEntry.value = null
        _selectedPhenomenon.value = null
        _activeTab.value = AppTab.LAB
    }

    fun selectSim(simType: SimType) {
        _selectedSim.value = simType
    }

    fun openSolver(solverId: String) {
        _selectedSolverId.value = solverId
        _selectedPhysicsEntry.value = null
        _selectedPhenomenon.value = null
        _activeTab.value = AppTab.CALC
    }

    fun openExpressionInCalc(expression: String) {
        _calcExpression.value = expression
        _selectedSolverId.value = null
        _selectedPhysicsEntry.value = null
        _selectedPhenomenon.value = null
        _activeTab.value = AppTab.CALC
    }

    fun setCalcExpression(expr: String) {
        _calcExpression.value = expr
    }

    fun clearSelectedSolver() {
        _selectedSolverId.value = null
    }

    fun openGraph(request: GraphLaunchRequest) {
        _graphLaunchRequest.value = request
        _selectedSolverId.value = null
        _selectedPhysicsEntry.value = null
        _selectedPhenomenon.value = null
        _activeTab.value = AppTab.CALC
    }

    fun clearGraphLaunchRequest() {
        _graphLaunchRequest.value = null
    }

    fun toggleAngleMode() {
        viewModelScope.launch {
            prefs.setUseDegrees(!useDegrees.value)
        }
    }

    fun commitCalcEvaluation(expr: String): Result<String> {
        return try {
            val value = MathExpressionParser.evaluate(expr, useDegrees.value)
            val formatted = MathExpressionParser.formatResult(value)
            val item = CalcHistoryItem(expr, formatted)
            _calcHistory.value = listOf(item) + _calcHistory.value.take(19)
            Result.success(formatted)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun clearCalcHistory() {
        _calcHistory.value = emptyList()
    }

    fun updateSolverPrompt(text: String) {
        _solverPrompt.value = text
    }

    fun selectDeepSeekModel(model: DeepSeekModel) {
        _selectedDeepSeekModel.value = model
    }

    fun openProblemSolverWithPrompt(promptText: String) {
        _solverPrompt.value = promptText
        _selectedPhysicsEntry.value = null
        _selectedPhenomenon.value = null
        _activeTab.value = AppTab.SOLVE
    }

    fun addSolverAttachments(items: List<GammaAttachment>) {
        if (items.isEmpty()) return
        val existing = _solverAttachments.value
        val unique = items.filter { item -> existing.none { it.id == item.id } }
        _solverAttachments.value = (existing + unique).take(6)
    }

    fun removeSolverAttachment(id: String) {
        _solverAttachments.value = _solverAttachments.value.filterNot { it.id == id }
    }

    fun toggleSolverAttachmentPin(id: String) {
        _solverAttachments.value = _solverAttachments.value.map { att ->
            if (att.id == id) att.copy(isPinned = !att.isPinned) else att
        }
    }

    fun solveComplexProblem() {
        val attachments = _solverAttachments.value
        val question = _solverPrompt.value.trim()
        if (question.isEmpty() && attachments.isEmpty()) return
        if (!deepSeekRepo.isApiKeyConfigured()) {
            _problemSolverState.value = ProblemSolverUiState.MissingApiKey
            return
        }

        val combinedProblem = if (attachments.isEmpty()) {
            question
        } else {
            buildString {
                attachments.take(5).forEach { att ->
                    append(att.toPromptBlock())
                    append("\n\n")
                }
                append(question.ifBlank { "Analyze and solve the problem contained in the attached file(s)." })
            }
        }
        val historyDisplayPrompt = if (question.isNotBlank()) question else "Attached: ${attachments.joinToString { it.displayName }}"

        solveJob?.cancel()
        val model = _selectedDeepSeekModel.value
        val language = selectedLanguage.value
        val startedAtMs = System.currentTimeMillis()
        _problemSolverState.value = ProblemSolverUiState.Streaming(
            reasoning = "",
            solution = "",
            modelLabel = model.label,
        )

        solveJob = viewModelScope.launch {
            try {
                val (reasoning, solution) = deepSeekRepo.streamSolveProblem(
                    problem = combinedProblem,
                    model = model,
                    targetLanguage = language,
                    botCustomization = botCustomization.value,
                ) { r, s ->
                    _problemSolverState.value = ProblemSolverUiState.Streaming(
                        reasoning = r,
                        solution = s,
                        modelLabel = model.label,
                    )
                }
                val elapsedSec = (System.currentTimeMillis() - startedAtMs) / 1000.0
                _problemSolverState.value = ProblemSolverUiState.Success(
                    reasoning = reasoning,
                    solution = solution,
                    modelLabel = model.label,
                    durationSeconds = elapsedSec,
                )
                val record = SolvedProblemRecord(
                    problem = historyDisplayPrompt,
                    modelLabel = model.label,
                    languageName = language.name,
                    reasoning = reasoning,
                    solution = solution,
                    durationSeconds = elapsedSec,
                )
                _solvedHistory.value = listOf(record) + _solvedHistory.value.take(14)
            } catch (_: MissingDeepSeekKeyException) {
                _problemSolverState.value = ProblemSolverUiState.MissingApiKey
            } catch (e: CancellationException) {
                _problemSolverState.value = ProblemSolverUiState.Idle
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "DeepSeek complex problem solving failed", e)
                _problemSolverState.value = ProblemSolverUiState.Error(
                    e.localizedMessage ?: "Failed to connect to DeepSeek API."
                )
            }
        }
    }

    fun cancelComplexProblem() {
        solveJob?.cancel()
        solveJob = null
        val current = _problemSolverState.value
        if (current is ProblemSolverUiState.Streaming && (current.solution.isNotBlank() || current.reasoning.isNotBlank())) {
            _problemSolverState.value = ProblemSolverUiState.Success(
                reasoning = current.reasoning,
                solution = current.solution,
                modelLabel = current.modelLabel,
                durationSeconds = 0.0,
            )
        } else {
            _problemSolverState.value = ProblemSolverUiState.Idle
        }
    }

    fun loadSolvedRecord(record: SolvedProblemRecord) {
        _solverPrompt.value = record.problem
        _problemSolverState.value = ProblemSolverUiState.Success(
            reasoning = record.reasoning,
            solution = record.solution,
            modelLabel = record.modelLabel,
            durationSeconds = record.durationSeconds,
        )
    }

    fun clearSolvedHistory() {
        _solvedHistory.value = emptyList()
    }

    fun translatePhysicsEntry(
        entry: PhysicsEntry,
        targetLanguage: LanguageOption = selectedLanguage.value,
        forceRefresh: Boolean = false,
    ) {
        val key = "law:${entry.id}|${targetLanguage.name.lowercase()}"
        val varsBlock = entry.variables.joinToString("\n") { "- ${it.symbol}: ${it.meaning} (${it.unit})" }
        val prompt = buildString {
            appendLine("Translate the following physics law/theory accurately and clearly into ${targetLanguage.name} (${targetLanguage.nativeName}).")
            appendLine("Keep all mathematical equations and symbols exact.")
            appendLine()
            appendLine("Title: ${entry.title}")
            appendLine("Formula: ${entry.formula}")
            entry.secondaryFormula?.let { appendLine("Related Formula: $it") }
            appendLine("Author / Year: ${entry.author} (${entry.year})")
            appendLine("Summary: ${entry.summary}")
            appendLine("Explanation: ${entry.explanation}")
            appendLine("Derivation Note: ${entry.derivationNote}")
            appendLine("Variables:")
            appendLine(varsBlock)
            appendLine("Real-World Example: ${entry.realWorldExample}")
        }
        runCachedTranslation(
            cacheKey = key,
            entryId = entry.id,
            languageName = targetLanguage.name,
            prompt = prompt,
            forceRefresh = forceRefresh,
            targetState = _translationState,
        )
    }

    fun translateCosmosPhenomenon(
        item: CosmicPhenomenon,
        targetLanguage: LanguageOption = selectedLanguage.value,
        forceRefresh: Boolean = false,
    ) {
        val key = "cosmos:${item.id}|${targetLanguage.name.lowercase()}"
        val stepsBlock = item.mechanismSteps.mapIndexed { idx, s -> "${idx + 1}. $s" }.joinToString("\n")
        val prompt = buildString {
            appendLine("Translate the following cosmic phenomenon explanation accurately and vividly into ${targetLanguage.name} (${targetLanguage.nativeName}).")
            appendLine("Preserve all physics formulas and constants.")
            appendLine()
            appendLine("Phenomenon: ${item.title}")
            appendLine("Key Equation: ${item.keyEquation}")
            appendLine("Summary: ${item.summary}")
            appendLine("Theoretical Cause: ${item.theoreticalCause}")
            appendLine("Physical Mechanism:")
            appendLine(stepsBlock)
            appendLine("Observational Evidence: ${item.observationalEvidence}")
            appendLine("Open Questions: ${item.openQuestions}")
        }
        runCachedTranslation(
            cacheKey = key,
            entryId = item.id,
            languageName = targetLanguage.name,
            prompt = prompt,
            forceRefresh = forceRefresh,
            targetState = _translationState,
        )
    }

    fun requestPhysicsDeepDive(entry: PhysicsEntry) {
        val lang = selectedLanguage.value
        val key = "deep_law:${entry.id}|${lang.name.lowercase()}"
        val prompt = "Provide a crystal-clear step-by-step derivation, intuitive analogy, and one worked numerical example for '${entry.title}' (${entry.formula}). Respond completely in ${lang.name} (${lang.nativeName}). Keep equations exact and use clean plain text headings."
        runCachedTranslation(
            cacheKey = key,
            entryId = entry.id,
            languageName = lang.name,
            prompt = prompt,
            forceRefresh = false,
            targetState = _deepDiveState,
        )
    }

    fun requestCosmosDeepDive(item: CosmicPhenomenon) {
        val lang = selectedLanguage.value
        val key = "deep_cosmos:${item.id}|${lang.name.lowercase()}"
        val prompt = "Explain the deeper theoretical astrophysics behind '${item.title}' (${item.keyEquation}), including the competing scientific hypotheses, order-of-magnitude scales, and how physicists test it today. Respond completely in ${lang.name} (${lang.nativeName}). Use clean plain text headings."
        runCachedTranslation(
            cacheKey = key,
            entryId = item.id,
            languageName = lang.name,
            prompt = prompt,
            forceRefresh = false,
            targetState = _deepDiveState,
        )
    }

    private fun runCachedTranslation(
        cacheKey: String,
        entryId: String,
        languageName: String,
        prompt: String,
        forceRefresh: Boolean,
        targetState: MutableStateFlow<TranslationUiState>,
    ) {
        viewModelScope.launch {
            targetState.value = TranslationUiState.Loading
            try {
                if (!forceRefresh) {
                    val cached = translationDao.getByKey(cacheKey)
                    if (cached != null) {
                        targetState.value = TranslationUiState.Success(
                            text = cached.translatedText,
                            languageName = cached.languageName,
                            fromCache = true,
                        )
                        return@launch
                    }
                }
                val result = aiRepo.streamTranslation(prompt) { accumulated ->
                    targetState.value = TranslationUiState.Streaming(
                        text = accumulated,
                        languageName = languageName,
                    )
                }
                translationDao.insert(
                    TranslationCacheEntity(
                        cacheKey = cacheKey,
                        entryId = entryId,
                        languageName = languageName,
                        translatedText = result,
                    ),
                )
                targetState.value = TranslationUiState.Success(
                    text = result,
                    languageName = languageName,
                    fromCache = false,
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Translation timed out", e)
                targetState.value = TranslationUiState.Error(
                    "Translation timed out. Please check connection and tap Retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Translation failed", e)
                targetState.value = TranslationUiState.Error(
                    e.localizedMessage ?: "Unable to reach translation service."
                )
            }
        }
    }
}
