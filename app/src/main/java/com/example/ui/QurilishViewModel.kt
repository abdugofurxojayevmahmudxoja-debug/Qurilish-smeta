package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.calc.BrickThickness
import com.example.calc.CalcNorm
import com.example.calc.ConcreteRoute
import com.example.calc.ConstructionCalcEngine
import com.example.calc.DetailedCalcInputs
import com.example.calc.EstimateResult
import com.example.calc.LineItemPrice
import com.example.calc.StandardCalcInputs
import com.example.calc.WallOpening
import com.example.data.ADMIN_EMAIL
import com.example.data.AppRole
import com.example.data.CalendarEventRecord
import com.example.data.ChatMessageLocal
import com.example.data.EstimateRecord
import com.example.data.ExtractedHouseParams
import com.example.data.JobListing
import com.example.data.MarketProduct
import com.example.data.MemberTier
import com.example.data.PlannerRoom
import com.example.data.QurilishAiService
import com.example.data.QurilishRepository
import com.example.data.QuoteRequest
import com.example.data.RoleStatus
import com.example.data.SeedData
import com.example.data.TrackingStageRecord
import com.example.data.UserProfile
import com.example.data.UserRoleRecord
import com.example.data.UserSettings
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.content
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val VM_TAG = "QurilishVM"

sealed interface AiExtractUiState {
    data object Idle : AiExtractUiState
    data object Loading : AiExtractUiState
    data class Success(val params: ExtractedHouseParams) : AiExtractUiState
    data class Error(val message: String) : AiExtractUiState
}

data class AssistantMessage(
    val id: String,
    val fromUser: Boolean,
    val text: String
)

data class AppUiState(
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val emailVerified: Boolean = false,
    val isRealAdmin: Boolean = false,
    val profile: UserProfile? = null,
    val myRoles: List<UserRoleRecord> = emptyList(),
    val allRolesAdmin: List<UserRoleRecord> = emptyList(),
    val activeRole: AppRole = AppRole.CLIENT,
    val needsRoleOnboarding: Boolean = false,
    val rolesLoaded: Boolean = false,
    val settings: UserSettings = UserSettings(),
    val norms: List<CalcNorm> = ConstructionCalcEngine.defaultNorms(),
    val standardInputs: StandardCalcInputs = StandardCalcInputs(),
    val detailedInputs: DetailedCalcInputs = DetailedCalcInputs(),
    val prices: Map<String, LineItemPrice> = emptyMap(),
    val standardResult: EstimateResult = ConstructionCalcEngine.calculateStandard(StandardCalcInputs()),
    val detailedResult: EstimateResult = ConstructionCalcEngine.calculateDetailed(DetailedCalcInputs()),
    val savedEstimates: List<EstimateRecord> = emptyList(),
    val products: List<MarketProduct> = SeedData.demoProducts,
    val listings: List<JobListing> = SeedData.demoListings,
    val trackingStages: List<TrackingStageRecord> = SeedData.defaultTrackingStages,
    val calendarEvents: List<CalendarEventRecord> = listOf(
        CalendarEventRecord("demo_ev_1", "", "Foundation S3 Rebar Inspection", "milestone", "2026-12-26", "1 day before", true),
        CalendarEventRecord("demo_ev_2", "", "Supplier Quote Review (Cement)", "meeting", "2026-12-28", "3 hours before", true)
    ),
    val chatMessages: List<ChatMessageLocal> = SeedData.demoChatMessages,
    val plannerRooms: List<PlannerRoom> = listOf(
        PlannerRoom("r1", "Living", 0f, 0f, 6f, 5f, 38),
        PlannerRoom("r2", "Kitchen", 6f, 0f, 4f, 4f, 38),
        PlannerRoom("r3", "Bedroom 1", 0f, 5f, 5f, 4f, 38),
        PlannerRoom("r4", "Bedroom 2", 5f, 5f, 5f, 4f, 38)
    ),
    val plannerHistory: List<List<PlannerRoom>> = emptyList(),
    val plannerWallHeightM: Double = 3.0,
    val commissionPct: Double = 3.0,
    val aiExtractState: AiExtractUiState = AiExtractUiState.Idle,
    val assistantMessages: List<AssistantMessage> = listOf(
        AssistantMessage(
            id = "welcome",
            fromUser = false,
            text = "Assalomu alaykum! I am the Qurilish Smeta AI Estimator. Ask me to explain any formula (N1–N6), [CHECK] / [VERIFY] / [NORM NEEDED] tags, or how to plan your BOQ. I never invent market prices."
        )
    ),
    val assistantLoading: Boolean = false,
    val assistantError: String? = null,
    val snackbarMessage: String? = null,
    val darkThemeOverride: Boolean? = null,
    val languageCode: String = "uz"
)

class QurilishViewModel(
    private val repository: QurilishRepository,
    private val aiService: QurilishAiService,
    private val firebaseUser: FirebaseUser
) : ViewModel() {

    private val isRealAdmin =
        firebaseUser.email.equals(ADMIN_EMAIL, ignoreCase = true) && firebaseUser.isEmailVerified

    private val _uiState = MutableStateFlow(
        AppUiState(
            userId = firebaseUser.uid,
            email = firebaseUser.email.orEmpty(),
            displayName = firebaseUser.displayName ?: firebaseUser.email?.substringBefore("@") ?: "User",
            emailVerified = firebaseUser.isEmailVerified,
            isRealAdmin = isRealAdmin
        )
    )
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    private val aiHistory = mutableListOf<Content>()

    init {
        startObserving()
        viewModelScope.launch {
            repository.ensureDefaultNorms()
        }
    }

    private fun handleStreamError(tag: String, error: Throwable) {
        val fsError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsError == null && error is CancellationException) throw error
        Log.w(VM_TAG, "$tag stream error", fsError ?: error)
    }

    private fun startObserving() {
        val uid = firebaseUser.uid
        viewModelScope.launch {
            repository.observeProfile(uid)
                .catch { handleStreamError("profile", it) }
                .collect { profile ->
                    _uiState.update {
                        it.copy(
                            profile = profile,
                            displayName = profile?.displayName?.ifBlank { it.displayName } ?: it.displayName
                        )
                    }
                }
        }
        viewModelScope.launch {
            repository.observeMyRoles(uid)
                .catch { handleStreamError("myRoles", it) }
                .collect { roles ->
                    _uiState.update { state ->
                        val held = roles.map { AppRole.fromKey(it.role) }
                        val active = if (state.activeRole == AppRole.ADMIN && state.isRealAdmin) {
                            AppRole.ADMIN
                        } else if (state.activeRole in held) {
                            state.activeRole
                        } else {
                            held.firstOrNull() ?: if (state.isRealAdmin) AppRole.ADMIN else AppRole.CLIENT
                        }
                        state.copy(
                            myRoles = roles,
                            activeRole = active,
                            needsRoleOnboarding = roles.isEmpty(),
                            rolesLoaded = true
                        )
                    }
                }
        }
        if (isRealAdmin) {
            viewModelScope.launch {
                repository.observeAllRolesForAdmin()
                    .catch { handleStreamError("adminRoles", it) }
                    .collect { all -> _uiState.update { it.copy(allRolesAdmin = all) } }
            }
        }
        viewModelScope.launch {
            repository.observeSettings(uid)
                .catch { handleStreamError("settings", it) }
                .collect { settings ->
                    if (settings != null) {
                        _uiState.update { st ->
                            val darkOverride = when (settings.darkMode) {
                                "dark" -> true
                                "light" -> false
                                else -> null
                            }
                            val updatedInputs = st.standardInputs.copy(
                                wastePct = settings.wastePct,
                                cementBagKg = settings.defaultBagKg
                            )
                            st.copy(
                                settings = settings,
                                languageCode = settings.languageCode,
                                darkThemeOverride = darkOverride,
                                standardInputs = updatedInputs,
                                standardResult = ConstructionCalcEngine.calculateStandard(updatedInputs, st.norms, st.prices)
                            )
                        }
                    }
                }
        }
        viewModelScope.launch {
            repository.observeNorms(uid)
                .catch { handleStreamError("norms", it) }
                .collect { norms ->
                    if (norms.isNotEmpty()) {
                        val mapped = norms.map { n ->
                            CalcNorm(
                                code = n.code,
                                description = n.description,
                                value = n.value,
                                unit = n.unit,
                                appliesTo = n.appliesTo,
                                underReview = n.underReview,
                                reviewNote = if (n.code == "N2") ConstructionCalcEngine.N2_REVIEW_NOTE else ""
                            )
                        }.sortedBy { it.code }
                        _uiState.update { st ->
                            st.copy(
                                norms = mapped,
                                standardResult = ConstructionCalcEngine.calculateStandard(st.standardInputs, mapped, st.prices),
                                detailedResult = ConstructionCalcEngine.calculateDetailed(st.detailedInputs, mapped, st.prices)
                            )
                        }
                    }
                }
        }
        viewModelScope.launch {
            repository.observeEstimates(uid)
                .catch { handleStreamError("estimates", it) }
                .collect { est -> _uiState.update { it.copy(savedEstimates = est) } }
        }
        viewModelScope.launch {
            repository.observeActiveProducts()
                .catch { handleStreamError("products", it) }
                .collect { remote ->
                    _uiState.update { it.copy(products = remote + SeedData.demoProducts) }
                }
        }
        viewModelScope.launch {
            repository.observeOpenListings()
                .catch { handleStreamError("listings", it) }
                .collect { remote ->
                    _uiState.update { it.copy(listings = remote + SeedData.demoListings) }
                }
        }
        viewModelScope.launch {
            repository.observeTrackingStages(uid)
                .catch { handleStreamError("tracking", it) }
                .collect { remote ->
                    if (remote.isNotEmpty()) {
                        val merged = SeedData.defaultTrackingStages.map { base ->
                            remote.firstOrNull { it.stageCode == base.stageCode } ?: base
                        }
                        _uiState.update { it.copy(trackingStages = merged) }
                    }
                }
        }
        viewModelScope.launch {
            repository.observeCalendarEvents(uid)
                .catch { handleStreamError("events", it) }
                .collect { remote ->
                    if (remote.isNotEmpty()) {
                        _uiState.update { it.copy(calendarEvents = remote) }
                    }
                }
        }
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }
    private fun showMsg(msg: String) = _uiState.update { it.copy(snackbarMessage = msg) }

    // --- Role & Profile ---
    fun selectInitialRole(role: AppRole) {
        viewModelScope.launch {
            val st = _uiState.value
            val result = repository.requestRole(role, st.displayName, st.email)
            repository.upsertProfile(
                UserProfile(
                    userId = st.userId,
                    displayName = st.displayName,
                    email = st.email,
                    region = st.profile?.region ?: "Toshkent shahri"
                )
            )
            if (result.isSuccess) {
                val badgeMsg = if (role == AppRole.CLIENT) "Homeowner role active!" else "Role requested (Unverified — awaiting Admin approval)."
                showMsg(badgeMsg)
                _uiState.update { it.copy(needsRoleOnboarding = false, activeRole = role) }
            } else {
                showMsg(result.exceptionOrNull()?.localizedMessage ?: "Failed to save role.")
            }
        }
    }

    fun switchActiveRole(role: AppRole) {
        val held = _uiState.value.myRoles.map { AppRole.fromKey(it.role) }
        if (role in held || (role == AppRole.ADMIN && _uiState.value.isRealAdmin)) {
            _uiState.update { it.copy(activeRole = role) }
        }
    }

    fun saveProfile(displayName: String, phone: String, region: String, bio: String, specialty: String, education: String, portfolio: String) {
        viewModelScope.launch {
            val res = repository.upsertProfile(
                UserProfile(
                    displayName = displayName.trim(),
                    phone = phone.trim(),
                    region = region,
                    bio = bio.trim(),
                    specialty = specialty.trim(),
                    education = education.trim(),
                    portfolioNote = portfolio.trim()
                )
            )
            showMsg(if (res.isSuccess) "Profile saved" else res.exceptionOrNull()?.localizedMessage ?: "Failed to save profile")
        }
    }

    fun adminApproveRole(roleDocId: String, approve: Boolean, rating: Double, tier: MemberTier) {
        viewModelScope.launch {
            val res = repository.adminReviewRole(
                roleDocId = roleDocId,
                newStatus = if (approve) RoleStatus.VERIFIED else RoleStatus.REJECTED,
                rating = if (approve) rating else null,
                tier = tier
            )
            showMsg(if (res.isSuccess) "Role updated" else res.exceptionOrNull()?.localizedMessage ?: "Admin action failed")
        }
    }

    fun adminSetCommission(pct: Double) {
        val clamped = pct.coerceIn(2.0, 5.0)
        _uiState.update { it.copy(commissionPct = clamped) }
        viewModelScope.launch {
            val res = repository.updateCommissionPct(clamped)
            showMsg(if (res.isSuccess) "Commission updated to ${"%.1f".format(clamped)}%" else res.exceptionOrNull()?.localizedMessage ?: "Update failed")
        }
    }

    // --- Settings, Language, Theme, Norms ---
    fun toggleDarkTheme(isCurrentlyDark: Boolean) {
        val next = !isCurrentlyDark
        _uiState.update { it.copy(darkThemeOverride = next) }
        viewModelScope.launch {
            repository.saveSettings(_uiState.value.settings.copy(darkMode = if (next) "dark" else "light"))
        }
    }

    fun setLanguage(code: String) {
        _uiState.update { it.copy(languageCode = code) }
        viewModelScope.launch {
            repository.saveSettings(_uiState.value.settings.copy(languageCode = code))
        }
    }

    fun updateSettings(wastePct: Double, varianceThresholdPct: Double, bagKg: Double, soundEnabled: Boolean) {
        val updated = _uiState.value.settings.copy(
            wastePct = wastePct.coerceIn(0.0, 50.0),
            varianceThresholdPct = varianceThresholdPct.coerceIn(1.0, 50.0),
            defaultBagKg = bagKg.coerceIn(10.0, 100.0),
            soundEnabled = soundEnabled
        )
        _uiState.update { st ->
            val newInputs = st.standardInputs.copy(wastePct = updated.wastePct, cementBagKg = updated.defaultBagKg)
            st.copy(
                settings = updated,
                standardInputs = newInputs,
                standardResult = ConstructionCalcEngine.calculateStandard(newInputs, st.norms, st.prices)
            )
        }
        viewModelScope.launch {
            val res = repository.saveSettings(updated)
            showMsg(if (res.isSuccess) "Settings saved" else "Saved locally; cloud sync failed")
        }
    }

    fun updateNormValue(code: String, newValue: Double) {
        val updated = _uiState.value.norms.map { n ->
            if (n.code == code) n.copy(value = newValue.coerceAtLeast(0.0)) else n
        }
        _uiState.update { st ->
            st.copy(
                norms = updated,
                standardResult = ConstructionCalcEngine.calculateStandard(st.standardInputs, updated, st.prices),
                detailedResult = ConstructionCalcEngine.calculateDetailed(st.detailedInputs, updated, st.prices)
            )
        }
        updated.firstOrNull { it.code == code }?.let { norm ->
            viewModelScope.launch {
                val res = repository.saveNorm(norm)
                showMsg(if (res.isSuccess) "Norm $code updated" else "Failed to sync norm $code")
            }
        }
    }

    // --- Calculator ---
    fun updateStandardInputs(transform: (StandardCalcInputs) -> StandardCalcInputs) {
        _uiState.update { st ->
            val next = transform(st.standardInputs)
            st.copy(
                standardInputs = next,
                standardResult = ConstructionCalcEngine.calculateStandard(next, st.norms, st.prices)
            )
        }
    }

    fun updateDetailedInputs(transform: (DetailedCalcInputs) -> DetailedCalcInputs) {
        _uiState.update { st ->
            val next = transform(st.detailedInputs)
            st.copy(
                detailedInputs = next,
                detailedResult = ConstructionCalcEngine.calculateDetailed(next, st.norms, st.prices)
            )
        }
    }

    fun setLineItemPrice(lineItemId: String, priceUzs: Double?, supplierName: String, validDays: Int = 30) {
        val now = System.currentTimeMillis()
        val validUntilMs = if (priceUzs != null) now + validDays * 86_400_000L else null
        val todayLabel = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(now))
        val validLabel = validUntilMs?.let {
            java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(it))
        }
        _uiState.update { st ->
            val nextPrices = st.prices.toMutableMap()
            if (priceUzs == null) {
                nextPrices.remove(lineItemId)
            } else {
                nextPrices[lineItemId] = LineItemPrice(
                    unitPriceUzs = priceUzs,
                    source = "manual",
                    supplierName = supplierName.ifBlank { "Manual entry" },
                    priceDate = todayLabel,
                    validUntilEpochMs = validUntilMs,
                    validUntilLabel = validLabel
                )
            }
            st.copy(
                prices = nextPrices,
                standardResult = ConstructionCalcEngine.calculateStandard(st.standardInputs, st.norms, nextPrices),
                detailedResult = ConstructionCalcEngine.calculateDetailed(st.detailedInputs, st.norms, nextPrices)
            )
        }
        showMsg(if (priceUzs == null) "$lineItemId reverted to [CHECK]" else "Price attached to $lineItemId")
    }

    fun saveEstimateVersion(name: String, mode: String) {
        viewModelScope.launch {
            val st = _uiState.value
            val nextVersion = (st.savedEstimates.maxOfOrNull { it.version } ?: 0) + 1
            val inp = st.standardInputs
            val res = repository.saveEstimate(
                EstimateRecord(
                    projectId = "demo_120m2",
                    name = name.ifBlank { "Estimate v$nextVersion" },
                    version = nextVersion,
                    mode = mode,
                    wallAreaM2 = st.standardResult.effectiveWallAreaM2,
                    concreteVolumeM3 = inp.concreteVolumeM3,
                    wastePct = inp.wastePct,
                    brickThickness = inp.brickThickness.name,
                    concreteRoute = inp.concreteRoute.name,
                    bagKg = inp.cementBagKg,
                    lineCount = st.standardResult.lineItems.size,
                    notes = "Saved with norms N1-N6"
                )
            )
            showMsg(if (res.isSuccess) "Saved version v$nextVersion" else res.exceptionOrNull()?.localizedMessage ?: "Failed to save version")
        }
    }

    fun deleteEstimate(id: String) {
        viewModelScope.launch {
            val res = repository.deleteEstimate(id)
            showMsg(if (res.isSuccess) "Estimate deleted" else "Delete failed")
        }
    }

    fun copyBoqJson(context: Context, detailed: Boolean = false) {
        val st = _uiState.value
        val items = if (detailed) st.detailedResult.lineItems else st.standardResult.lineItems
        val version = (st.savedEstimates.maxOfOrNull { it.version } ?: 0) + 1
        val json = ConstructionCalcEngine.exportLineItemsJson("demo_120m2", version, items)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Qurilish Smeta BOQ JSON", json))
        showMsg("Copied ${items.size} BOQ line items as JSON")
    }

    // --- AI Mode 2 Parameter Extraction ---
    fun runAiParameterExtraction(text: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(aiExtractState = AiExtractUiState.Loading) }
            val result = aiService.extractParameters(text)
            result.onSuccess { params ->
                _uiState.update { it.copy(aiExtractState = AiExtractUiState.Success(params)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(aiExtractState = AiExtractUiState.Error(err.localizedMessage ?: "AI extraction failed."))
                }
            }
        }
    }

    fun applyExtractedParams(params: ExtractedHouseParams) {
        val thickness = when (params.brickThickness?.trim()) {
            "1" -> BrickThickness.ONE
            "2" -> BrickThickness.TWO
            else -> BrickThickness.ONE_AND_HALF
        }
        updateStandardInputs { current ->
            current.copy(
                netWallAreaM2 = params.netWallAreaM2 ?: current.netWallAreaM2,
                wallHeightM = params.wallHeightM ?: current.wallHeightM,
                concreteVolumeM3 = params.concreteVolumeM3 ?: current.concreteVolumeM3,
                totalAreaM2 = params.totalAreaM2 ?: current.totalAreaM2,
                brickThickness = thickness
            )
        }
        showMsg("Extracted dimensions applied to deterministic engine.")
    }

    // --- Global AI Assistant ---
    fun sendAssistantMessage(userText: String) {
        if (userText.isBlank()) return
        val userMsg = AssistantMessage("u_${System.currentTimeMillis()}", true, userText.trim())
        val botId = "a_${System.currentTimeMillis() + 1}"
        _uiState.update {
            it.copy(
                assistantMessages = it.assistantMessages + userMsg,
                assistantLoading = true,
                assistantError = null
            )
        }
        viewModelScope.launch {
            val res = aiService.chatStream(
                history = aiHistory.toList(),
                userMessage = userText.trim()
            ) { accumulated ->
                _uiState.update { st ->
                    val existing = st.assistantMessages.any { it.id == botId }
                    val updatedList = if (existing) {
                        st.assistantMessages.map { if (it.id == botId) it.copy(text = accumulated) else it }
                    } else {
                        st.assistantMessages + AssistantMessage(botId, false, accumulated)
                    }
                    st.copy(assistantMessages = updatedList, assistantLoading = false)
                }
            }
            res.onSuccess { finalReply ->
                aiHistory.add(content("user") { text(userText.trim()) })
                aiHistory.add(content("model") { text(finalReply) })
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        assistantLoading = false,
                        assistantError = err.localizedMessage ?: "Assistant failed to respond."
                    )
                }
            }
        }
    }

    // --- Marketplace & RFQ ---
    fun publishProduct(name: String, category: String, region: String, unit: String, priceUzs: Double?, stockNote: String) {
        viewModelScope.launch {
            val st = _uiState.value
            val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
            val res = repository.publishProduct(
                MarketProduct(
                    sellerName = st.displayName,
                    name = name.trim(),
                    category = category,
                    region = region,
                    unit = unit.trim(),
                    priceUzs = priceUzs,
                    priceDate = if (priceUzs != null) today else null,
                    validUntil = if (priceUzs != null) "30 days" else null,
                    sourceLabel = st.displayName,
                    stockNote = stockNote.trim(),
                    demoFlag = false
                )
            )
            showMsg(if (res.isSuccess) "Product published to Marketplace" else res.exceptionOrNull()?.localizedMessage ?: "Publish failed")
        }
    }

    fun requestQuoteForLineItem(lineItemId: String, name: String, category: String, qty: Double, unit: String, region: String) {
        viewModelScope.launch {
            val res = repository.createRfq(
                QuoteRequest(
                    lineItemId = lineItemId,
                    materialName = name,
                    category = category,
                    buyQty = qty,
                    buyUnit = unit,
                    region = region
                )
            )
            showMsg(if (res.isSuccess) "RFQ sent for $lineItemId ($qty $unit)" else res.exceptionOrNull()?.localizedMessage ?: "RFQ failed")
        }
    }

    // --- E'lonlar, Live Tracking, Chat, Calendar ---
    fun createListing(title: String, desc: String, region: String, stage: String, listingType: String) {
        viewModelScope.launch {
            val st = _uiState.value
            val res = repository.createListing(
                JobListing(
                    authorName = st.displayName,
                    authorRole = st.activeRole.key,
                    listingType = listingType,
                    title = title.trim(),
                    description = desc.trim(),
                    region = region,
                    stageNeeded = stage,
                    budgetNote = "[CHECK — Negotiable]"
                )
            )
            showMsg(if (res.isSuccess) "Listing posted to E'lonlar" else res.exceptionOrNull()?.localizedMessage ?: "Post failed")
        }
    }

    fun updateTrackingStage(stageCode: String, progressPct: Int, usedQty: Double?, evidenceNote: String, markDone: Boolean) {
        viewModelScope.launch {
            val existing = _uiState.value.trackingStages.firstOrNull { it.stageCode == stageCode } ?: return@launch
            val nextStatus = when {
                markDone -> "done"
                progressPct > 0 -> "in_progress"
                else -> "not_started"
            }
            val updated = existing.copy(
                progressPct = if (markDone) 100 else progressPct.coerceIn(0, 99),
                status = nextStatus,
                usedQty = usedQty,
                evidenceNote = evidenceNote.trim(),
                eta = if (markDone) "Done" else existing.eta
            )
            val res = repository.saveTrackingStage(updated)
            if (res.isSuccess) {
                _uiState.update { st ->
                    st.copy(trackingStages = st.trackingStages.map { if (it.stageCode == stageCode) updated else it })
                }
                showMsg(if (markDone) "$stageCode closed with evidence" else "$stageCode progress saved")
            } else {
                showMsg(res.exceptionOrNull()?.localizedMessage ?: "Evidence note required to close stage")
            }
        }
    }

    fun sendChatMessage(text: String, dailyReport: Boolean, stageCode: String? = null, progressPct: Int? = null) {
        if (text.isBlank()) return
        val st = _uiState.value
        val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date())
        val msg = ChatMessageLocal(
            id = "msg_${System.currentTimeMillis()}",
            author = st.displayName,
            roleLabel = st.activeRole.labelUz,
            text = text.trim(),
            timeLabel = now,
            dailyReport = dailyReport,
            stageCode = stageCode,
            progressPct = progressPct
        )
        _uiState.update { it.copy(chatMessages = it.chatMessages + msg) }
    }

    fun addCalendarEvent(title: String, type: String, dateLabel: String, reminderLabel: String, soundEnabled: Boolean) {
        viewModelScope.launch {
            val ev = CalendarEventRecord(
                id = "ev_${System.currentTimeMillis()}",
                userId = _uiState.value.userId,
                title = title.trim(),
                eventType = type,
                dateLabel = dateLabel.ifBlank { "2026-12-28" },
                reminderLabel = reminderLabel,
                soundEnabled = soundEnabled
            )
            _uiState.update { it.copy(calendarEvents = it.calendarEvents + ev) }
            val res = repository.addCalendarEvent(ev)
            showMsg(if (res.isSuccess) "Reminder saved" else "Saved in session")
        }
    }

    // --- 2D/3D House Planner ---
    fun addPlannerRoom(label: String, widthM: Float, heightM: Float) {
        _uiState.update { st ->
            val maxX = st.plannerRooms.maxOfOrNull { it.xM + it.widthM } ?: 0f
            val newX = if (maxX + widthM <= 14f) maxX else 0f
            val newY = if (maxX + widthM <= 14f) 0f else (st.plannerRooms.maxOfOrNull { it.yM + it.heightM } ?: 0f)
            val newRoom = PlannerRoom("r_${System.currentTimeMillis()}", label.ifBlank { "Room" }, newX, newY, widthM, heightM, 38)
            st.copy(
                plannerHistory = st.plannerHistory + listOf(st.plannerRooms),
                plannerRooms = st.plannerRooms + newRoom
            )
        }
    }

    fun undoPlanner() {
        _uiState.update { st ->
            val prev = st.plannerHistory.lastOrNull() ?: return@update st
            st.copy(plannerRooms = prev, plannerHistory = st.plannerHistory.dropLast(1))
        }
    }

    fun updatePlannerWallHeight(heightM: Double) {
        _uiState.update { it.copy(plannerWallHeightM = heightM.coerceIn(2.2, 6.0)) }
    }

    fun transferPlanToCalculator() {
        val st = _uiState.value
        val rooms = st.plannerRooms
        if (rooms.isEmpty()) return
        val minX = rooms.minOf { it.xM }
        val maxX = rooms.maxOf { it.xM + it.widthM }
        val minY = rooms.minOf { it.yM }
        val maxY = rooms.maxOf { it.yM + it.heightM }
        val lengthM = (maxX - minX).toDouble().coerceAtLeast(1.0)
        val widthM = (maxY - minY).toDouble().coerceAtLeast(1.0)
        val floorArea = rooms.sumOf { (it.widthM * it.heightM).toDouble() }
        val pExt = 2.0 * (lengthM + widthM)
        val grossExtWall = pExt * st.plannerWallHeightM
        val sampleOpenings = listOf(WallOpening("plan_win", "Planned windows", "ext", 1.5, 1.4, rooms.size.coerceAtLeast(2)))
        updateStandardInputs {
            it.copy(
                totalAreaM2 = floorArea,
                wallHeightM = st.plannerWallHeightM,
                useGrossPlusOpenings = true,
                grossWallAreaM2 = grossExtWall,
                openings = sampleOpenings
            )
        }
        updateDetailedInputs {
            it.copy(
                footprintLengthM = lengthM,
                footprintWidthM = widthM,
                totalAreaM2 = floorArea,
                wallHeightM = st.plannerWallHeightM
            )
        }
        showMsg("Transferred ${"%.1f".format(lengthM)}×${"%.1f".format(widthM)} m plan to Estimator")
    }
}
