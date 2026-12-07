package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CategoryBreakdown
import com.example.data.CenterProfile
import com.example.data.DailyClosing
import com.example.data.DailySummary
import com.example.data.DateUtils
import com.example.data.DayTrendPoint
import com.example.data.EntryType
import com.example.data.HisabCalculator
import com.example.data.HisabEntry
import com.example.data.HisabRepository
import com.example.data.PaymentMode
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class EntryFilter {
    ALL,
    SERVICE_INCOME,
    EXPENSE,
    WALLET_TOPUP,
    BAKI_ONLY,
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class HisabDashboardData(
    val profile: CenterProfile?,
    val selectedDateKey: String,
    val activeFilter: EntryFilter,
    val searchQuery: String,
    val daySummary: DailySummary,
    val dayEntries: List<HisabEntry>,
    val filteredDayEntries: List<HisabEntry>,
    val allPendingUdhaar: List<HisabEntry>,
    val totalPendingUdhaarAmount: Double,
    val last7DaysTrend: List<DayTrendPoint>,
    val last30DaysBreakdown: List<CategoryBreakdown>,
    val monthGrossBilled: Double,
    val monthPortalCost: Double,
    val monthExpenses: Double,
    val monthNetProfit: Double,
    val totalEntriesCount: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
class HisabViewModel(
    private val repository: HisabRepository,
    private val currentUserId: String,
) : ViewModel() {

    private val _selectedDateKey = MutableStateFlow(DateUtils.todayDateKey())
    val selectedDateKey: StateFlow<String> = _selectedDateKey.asStateFlow()

    private val _activeFilter = MutableStateFlow(EntryFilter.ALL)
    val activeFilter: StateFlow<EntryFilter> = _activeFilter.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _retryTrigger = MutableStateFlow(0)

    private val filterInputs = combine(_selectedDateKey, _activeFilter, _searchQuery) { dateKey, filter, query ->
        Triple(dateKey, filter, query)
    }

    val uiState: StateFlow<UiState<HisabDashboardData>> = _retryTrigger
        .flatMapLatest {
            combine(
                repository.observeProfile(currentUserId),
                repository.observeAllEntries(currentUserId),
                repository.observeDailyClosings(currentUserId),
                filterInputs,
            ) { profile, allEntries, closings, (dateKey, filter, query) ->
                buildDashboardData(
                    profile = profile,
                    allEntries = allEntries,
                    closings = closings,
                    dateKey = dateKey,
                    filter = filter,
                    query = query,
                )
            }
                .map<HisabDashboardData, UiState<HisabDashboardData>> { UiState.Success(it) }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w(TAG, "Error observing CSC Hisab data", rootError)
                    emit(
                        UiState.Error(
                            rootError.localizedMessage
                                ?: "Hisab data load karne mein samasya aayi. Kripya retry karein."
                        )
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private fun buildDashboardData(
        profile: CenterProfile?,
        allEntries: List<HisabEntry>,
        closings: List<DailyClosing>,
        dateKey: String,
        filter: EntryFilter,
        query: String,
    ): HisabDashboardData {
        val closingForDay = closings.firstOrNull { it.dateKey == dateKey }
        val dayEntries = allEntries.filter { it.dateKey == dateKey }
        val daySummary = HisabCalculator.computeDailySummary(dateKey, dayEntries, closingForDay)

        val trimmedQuery = query.trim().lowercase()
        val filteredDayEntries = dayEntries.filter { entry ->
            val matchesFilter = when (filter) {
                EntryFilter.ALL -> true
                EntryFilter.SERVICE_INCOME -> entry.type == EntryType.SERVICE_INCOME
                EntryFilter.EXPENSE -> entry.type == EntryType.EXPENSE
                EntryFilter.WALLET_TOPUP -> entry.type == EntryType.WALLET_TOPUP
                EntryFilter.BAKI_ONLY -> entry.pendingAmount > 0.0
            }
            val matchesQuery = if (trimmedQuery.isEmpty()) {
                true
            } else {
                entry.serviceCategory.lowercase().contains(trimmedQuery) ||
                    (entry.customerName?.lowercase()?.contains(trimmedQuery) == true) ||
                    (entry.customerPhone?.lowercase()?.contains(trimmedQuery) == true) ||
                    (entry.referenceNo?.lowercase()?.contains(trimmedQuery) == true) ||
                    (entry.notes?.lowercase()?.contains(trimmedQuery) == true)
            }
            matchesFilter && matchesQuery
        }

        val allPendingUdhaar = allEntries
            .filter { it.pendingAmount > 0.0 }
            .sortedByDescending { it.dateKey }

        val totalPendingUdhaarAmount = allPendingUdhaar.sumOf { it.pendingAmount }

        val currentMonthPrefix = dateKey.take(7) // "YYYY-MM"
        val monthEntries = allEntries.filter { it.dateKey.startsWith(currentMonthPrefix) }
        val monthGrossBilled = monthEntries
            .filter { it.type == EntryType.SERVICE_INCOME }
            .sumOf { it.amount }
        val monthPortalCost = monthEntries
            .filter { it.type == EntryType.SERVICE_INCOME }
            .sumOf { it.portalCost }
        val monthExpenses = monthEntries
            .filter { it.type == EntryType.EXPENSE }
            .sumOf { it.amount }
        val monthNetProfit = (monthGrossBilled - monthPortalCost) - monthExpenses

        return HisabDashboardData(
            profile = profile,
            selectedDateKey = dateKey,
            activeFilter = filter,
            searchQuery = query,
            daySummary = daySummary,
            dayEntries = dayEntries,
            filteredDayEntries = filteredDayEntries,
            allPendingUdhaar = allPendingUdhaar,
            totalPendingUdhaarAmount = totalPendingUdhaarAmount,
            last7DaysTrend = HisabCalculator.computeLast7DaysTrend(dateKey, allEntries),
            last30DaysBreakdown = HisabCalculator.computeServiceBreakdown(monthEntries),
            monthGrossBilled = monthGrossBilled,
            monthPortalCost = monthPortalCost,
            monthExpenses = monthExpenses,
            monthNetProfit = monthNetProfit,
            totalEntriesCount = allEntries.size,
        )
    }

    fun retryLoad() {
        _retryTrigger.value += 1
    }

    fun selectDate(dateKey: String) {
        if (DateUtils.isValidDateKey(dateKey)) {
            _selectedDateKey.value = dateKey
        }
    }

    fun shiftDate(deltaDays: Int) {
        _selectedDateKey.value = DateUtils.shiftDateKey(_selectedDateKey.value, deltaDays)
    }

    fun goToToday() {
        _selectedDateKey.value = DateUtils.todayDateKey()
    }

    fun setFilter(filter: EntryFilter) {
        _activeFilter.value = filter
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun consumeSnackbar() {
        _snackbarMessage.value = null
    }

    fun addEntry(
        dateKey: String,
        entryType: EntryType,
        serviceCategory: String,
        amount: Double,
        portalCost: Double,
        receivedAmount: Double,
        paymentMode: PaymentMode,
        customerName: String?,
        customerPhone: String?,
        referenceNo: String?,
        notes: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.addEntry(
                userId = currentUserId,
                dateKey = dateKey,
                entryType = entryType,
                serviceCategory = serviceCategory,
                amount = amount,
                portalCost = portalCost,
                receivedAmount = receivedAmount,
                paymentMode = paymentMode,
                customerName = customerName,
                customerPhone = customerPhone,
                referenceNo = referenceNo,
                notes = notes,
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Entry save ho gayi!"
                    onSuccess()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Entry save nahi ho saki"
                },
            )
        }
    }

    fun updateEntry(
        entryId: String,
        dateKey: String,
        entryType: EntryType,
        serviceCategory: String,
        amount: Double,
        portalCost: Double,
        receivedAmount: Double,
        paymentMode: PaymentMode,
        customerName: String?,
        customerPhone: String?,
        referenceNo: String?,
        notes: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateEntry(
                userId = currentUserId,
                entryId = entryId,
                dateKey = dateKey,
                entryType = entryType,
                serviceCategory = serviceCategory,
                amount = amount,
                portalCost = portalCost,
                receivedAmount = receivedAmount,
                paymentMode = paymentMode,
                customerName = customerName,
                customerPhone = customerPhone,
                referenceNo = referenceNo,
                notes = notes,
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Entry update ho gayi!"
                    onSuccess()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Update nahi ho saka"
                },
            )
        }
    }

    fun settleEntryBaki(
        entry: HisabEntry,
        paymentMode: PaymentMode,
        note: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.settleEntryBaki(
                userId = currentUserId,
                entry = entry,
                paymentMode = paymentMode,
                settlementNote = note,
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Baki jama mark ho gaya!"
                    onSuccess()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Baki update nahi ho saka"
                },
            )
        }
    }

    fun deleteEntry(entryId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.deleteEntry(currentUserId, entryId)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Entry delete ho gayi"
                    onSuccess()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Delete nahi ho saka"
                },
            )
        }
    }

    fun saveDailyClosing(
        dateKey: String,
        openingCash: Double,
        openingWallet: Double,
        closed: Boolean,
        closingNote: String?,
        onSuccess: () -> Unit,
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveDailyClosing(
                userId = currentUserId,
                dateKey = dateKey,
                openingCash = openingCash,
                openingWallet = openingWallet,
                closed = closed,
                closingNote = closingNote,
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = if (closed) "Aaj ka hisab close & verify ho gaya!" else "Opening balance save ho gaya!"
                    onSuccess()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Balance save nahi ho saka"
                },
            )
        }
    }

    fun saveProfile(
        centerName: String,
        operatorName: String,
        cscId: String?,
        onSuccess: () -> Unit = {},
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(
                userId = currentUserId,
                centerName = centerName,
                operatorName = operatorName,
                cscId = cscId,
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Center profile save ho gayi!"
                    onSuccess()
                },
                onFailure = { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Profile save nahi ho saki"
                },
            )
        }
    }

    private companion object {
        const val TAG = "HisabViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
