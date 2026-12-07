package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupExportManager
import com.example.data.export.CardImageStorage
import com.example.data.local.CardEntity
import com.example.data.local.CategoryEntity
import com.example.data.local.FinanceRepository
import com.example.data.local.PreferencesDataStore
import com.example.data.local.TransactionEntity
import com.example.data.remote.CloudSyncRepository
import com.example.model.AppIconStyle
import com.example.model.AppThemePreset
import com.example.model.BackgroundCustomization
import com.example.model.BackupFormat
import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CurrencyCode
import com.example.model.LOCAL_GUEST_USER_ID
import com.example.model.MonthlyAnalytics
import com.example.model.RestorePreview
import com.example.model.ThemeMode
import com.example.model.TransactionType
import com.example.model.TransactionWithDetails
import com.example.util.AppIconManager
import com.example.widget.SakuKuWidgetProvider
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

sealed interface RemoteSyncUiState {
    data object Idle : RemoteSyncUiState
    data object LocalOnly : RemoteSyncUiState
    data object Syncing : RemoteSyncUiState
    data class Active(val remoteTransactionCount: Int) : RemoteSyncUiState
    data class Error(val message: String) : RemoteSyncUiState
}

data class MainUiState(
    val isLoading: Boolean = true,
    val isGuestMode: Boolean = false,
    val cards: List<CardWithBalance> = emptyList(),
    val transactions: List<TransactionWithDetails> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val selectedYear: Int = Calendar.getInstance().get(Calendar.YEAR),
    val selectedMonth: Int = Calendar.getInstance().get(Calendar.MONTH) + 1,
    val analyticsCurrency: CurrencyCode = CurrencyCode.IDR,
    val defaultCurrency: CurrencyCode = CurrencyCode.IDR,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themePreset: AppThemePreset = AppThemePreset.EMERALD,
    val appIconStyle: AppIconStyle = AppIconStyle.EMERALD,
    val hiddenCardTypes: Set<CardType> = emptySet(),
    val subCategoryEnabled: Boolean = true,
    val backgroundCustomization: BackgroundCustomization = BackgroundCustomization(),
    val lastSyncAt: Long? = null,
    val analytics: MonthlyAnalytics? = null,
    val isBusy: Boolean = false
) {
    val visibleCards: List<CardWithBalance>
        get() = cards.filter { cw ->
            !cw.card.isHidden && CardType.fromName(cw.card.cardType) !in hiddenCardTypes
        }
}

class MainViewModel(
    private val currentUserId: String,
    private val financeRepository: FinanceRepository,
    private val cloudSyncRepository: CloudSyncRepository,
    private val backupExportManager: BackupExportManager,
    private val cardImageStorage: CardImageStorage,
    private val preferences: PreferencesDataStore,
    private val appContext: Context? = null
) : ViewModel() {

    private val isGuestMode: Boolean = (currentUserId == LOCAL_GUEST_USER_ID)

    private val _selectedYear = MutableStateFlow(Calendar.getInstance().get(Calendar.YEAR))
    private val _selectedMonth = MutableStateFlow(Calendar.getInstance().get(Calendar.MONTH) + 1)
    private val _analyticsCurrency = MutableStateFlow<CurrencyCode?>(null)
    private val _isBusy = MutableStateFlow(false)
    private val _isManualSyncing = MutableStateFlow(false)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _restorePreviewState = MutableStateFlow<Pair<Uri, RestorePreview>?>(null)
    val restorePreviewState: StateFlow<Pair<Uri, RestorePreview>?> = _restorePreviewState.asStateFlow()

    val remoteSyncState: StateFlow<RemoteSyncUiState> =
        if (isGuestMode) {
            flowOf(RemoteSyncUiState.LocalOnly).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = RemoteSyncUiState.LocalOnly
            )
        } else {
            combine(
                cloudSyncRepository.observeRemoteTransactionCount(currentUserId)
                    .mapToRemoteState(),
                _isManualSyncing
            ) { streamState, manualSyncing ->
                if (manualSyncing) RemoteSyncUiState.Syncing else streamState
            }.stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = RemoteSyncUiState.Idle
            )
        }

    private fun kotlinx.coroutines.flow.Flow<Int>.mapToRemoteState(): kotlinx.coroutines.flow.Flow<RemoteSyncUiState> =
        kotlinx.coroutines.flow.flow {
            this@mapToRemoteState
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    Log.w("MainVM", "Error observing remote transactions", rootError)
                    emit(RemoteSyncUiState.Error(rootError.localizedMessage ?: "Sinkronisasi cloud tertunda"))
                }
                .collect { count ->
                    emit(RemoteSyncUiState.Active(count))
                }
        }

    private data class PeriodSelection(
        val year: Int,
        val month: Int,
        val overrideCurrency: CurrencyCode?,
        val busy: Boolean
    )

    private val periodFlow = combine(
        _selectedYear,
        _selectedMonth,
        _analyticsCurrency,
        _isBusy
    ) { year, month, overrideCur, busy ->
        PeriodSelection(year, month, overrideCur, busy)
    }

    private data class AppearancePrefs(
        val subEnabled: Boolean,
        val bgCustom: BackgroundCustomization,
        val appIconStyle: AppIconStyle,
        val hiddenCardTypes: Set<CardType>
    )

    private data class PrefSnapshot(
        val theme: ThemeMode,
        val themePreset: AppThemePreset,
        val defaultCurrency: CurrencyCode,
        val lastSync: Long?,
        val subCategoryEnabled: Boolean,
        val backgroundCustomization: BackgroundCustomization,
        val appIconStyle: AppIconStyle,
        val hiddenCardTypes: Set<CardType>
    )

    private val appearanceFlow = combine(
        preferences.subCategoryEnabledFlow,
        preferences.backgroundCustomizationFlow,
        preferences.appIconStyleFlow,
        preferences.hiddenCardTypesFlow
    ) { subEnabled, bgCustom, iconStyle, hiddenTypes ->
        AppearancePrefs(subEnabled, bgCustom, iconStyle, hiddenTypes)
    }

    private val prefFlow = combine(
        preferences.themeModeFlow,
        preferences.themePresetFlow,
        preferences.defaultCurrencyFlow,
        preferences.lastSyncAtFlow,
        appearanceFlow
    ) { theme, preset, defCur, lastSync, appearance ->
        PrefSnapshot(
            theme = theme,
            themePreset = preset,
            defaultCurrency = defCur,
            lastSync = lastSync,
            subCategoryEnabled = appearance.subEnabled,
            backgroundCustomization = appearance.bgCustom,
            appIconStyle = appearance.appIconStyle,
            hiddenCardTypes = appearance.hiddenCardTypes
        )
    }

    val uiState: StateFlow<MainUiState> = combine(
        financeRepository.observeCardsWithBalances(currentUserId),
        financeRepository.observeTransactionsWithDetails(currentUserId),
        financeRepository.observeCategories(currentUserId),
        periodFlow,
        prefFlow
    ) { cards, transactions, categories, period, prefs ->
        val activeAnalyticsCur = period.overrideCurrency ?: prefs.defaultCurrency
        val analytics = financeRepository.computeMonthlyAnalytics(
            transactions = transactions,
            year = period.year,
            month = period.month,
            currencyCode = activeAnalyticsCur
        )
        MainUiState(
            isLoading = false,
            isGuestMode = isGuestMode,
            cards = cards,
            transactions = transactions,
            categories = categories,
            selectedYear = period.year,
            selectedMonth = period.month,
            analyticsCurrency = activeAnalyticsCur,
            defaultCurrency = prefs.defaultCurrency,
            themeMode = prefs.theme,
            themePreset = prefs.themePreset,
            appIconStyle = prefs.appIconStyle,
            hiddenCardTypes = prefs.hiddenCardTypes,
            subCategoryEnabled = prefs.subCategoryEnabled,
            backgroundCustomization = prefs.backgroundCustomization,
            lastSyncAt = prefs.lastSync,
            analytics = analytics,
            isBusy = period.busy
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = MainUiState(isGuestMode = isGuestMode)
    )

    init {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                if (!isGuestMode) {
                    financeRepository.migrateGuestDataIfNeeded(LOCAL_GUEST_USER_ID, currentUserId)
                }
                financeRepository.ensureDefaults(currentUserId)
                refreshWidget()
            }
            if (!isGuestMode) {
                syncNow(silent = true)
            }
        }
    }

    private fun refreshWidget() {
        appContext?.let { SakuKuWidgetProvider.refreshAll(it) }
    }

    fun shiftMonth(delta: Int) {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, _selectedYear.value)
            set(Calendar.MONTH, _selectedMonth.value - 1)
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, delta)
        }
        _selectedYear.value = cal.get(Calendar.YEAR)
        _selectedMonth.value = cal.get(Calendar.MONTH) + 1
    }

    fun setAnalyticsCurrency(currency: CurrencyCode) {
        _analyticsCurrency.value = currency
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setThemePreset(preset: AppThemePreset) {
        viewModelScope.launch { preferences.setThemePreset(preset) }
    }

    fun setAppIconStyle(style: AppIconStyle) {
        viewModelScope.launch {
            preferences.setAppIconStyle(style)
            AppIconManager.scheduleIconStyle(style)
            _snackbarEvents.emit("Ikon '${style.labelId}' dipilih & aktif saat keluar ke layar utama.")
        }
    }

    fun setCardHidden(cardId: String, hidden: Boolean) {
        viewModelScope.launch {
            financeRepository.setCardHidden(cardId, hidden)
            refreshWidget()
            val updated = uiState.value.cards.firstOrNull { it.card.id == cardId }?.card?.copy(
                isHidden = hidden,
                clientUpdatedAt = System.currentTimeMillis(),
                isSynced = false
            )
            if (updated != null && !isGuestMode) {
                pushCardToCloud(updated)
            }
        }
    }

    fun setCardTypeHidden(cardType: CardType, hidden: Boolean) {
        viewModelScope.launch {
            preferences.setCardTypeHidden(cardType, hidden)
            refreshWidget()
        }
    }

    fun setDefaultCurrency(currency: CurrencyCode) {
        viewModelScope.launch {
            preferences.setDefaultCurrency(currency)
            _analyticsCurrency.value = currency
            refreshWidget()
        }
    }

    fun setSubCategoryEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setSubCategoryEnabled(enabled) }
    }

    fun setBackgroundPhoto(uri: Uri) {
        viewModelScope.launch {
            runCatching {
                val oldPath = preferences.backgroundCustomizationFlow.first().photoPath
                val newPath = cardImageStorage.saveBackgroundPhoto(uri)
                preferences.setBackgroundPhotoPath(newPath)
                if (!oldPath.isNullOrBlank() && oldPath != newPath) {
                    cardImageStorage.deleteCardPhoto(oldPath)
                }
            }.onSuccess {
                _snackbarEvents.emit("Foto latar kustom diperbarui.")
            }.onFailure { err ->
                _snackbarEvents.emit("Gagal memuat foto latar: ${err.localizedMessage}")
            }
        }
    }

    fun clearBackgroundPhoto() {
        viewModelScope.launch {
            val oldPath = preferences.backgroundCustomizationFlow.first().photoPath
            cardImageStorage.deleteCardPhoto(oldPath)
            preferences.setBackgroundPhotoPath(null)
            _snackbarEvents.emit("Foto latar kustom dihapus.")
        }
    }

    fun updateBackgroundToggles(
        onOverviewHeader: Boolean? = null,
        onOverviewPage: Boolean? = null,
        onCardsPage: Boolean? = null,
        onAnalyticsPage: Boolean? = null,
        overlayAlpha: Float? = null
    ) {
        viewModelScope.launch {
            preferences.updateBackgroundToggles(
                onOverviewHeader = onOverviewHeader,
                onOverviewPage = onOverviewPage,
                onCardsPage = onCardsPage,
                onAnalyticsPage = onAnalyticsPage,
                overlayAlpha = overlayAlpha
            )
        }
    }

    fun saveTransaction(
        existingId: String?,
        cardId: String,
        targetCardId: String?,
        type: TransactionType,
        amount: Double,
        currency: CurrencyCode,
        categoryId: String,
        categoryName: String,
        subCategoryId: String?,
        subCategoryName: String?,
        feeAmount: Double,
        title: String,
        note: String,
        timestamp: Long
    ) {
        viewModelScope.launch {
            if (amount <= 0.0) {
                _snackbarEvents.emit("Nominal transaksi harus lebih dari 0.")
                return@launch
            }
            if (title.isBlank()) {
                _snackbarEvents.emit("Catatan/judul transaksi tidak boleh kosong.")
                return@launch
            }
            if (type == TransactionType.TRANSFER && (targetCardId == null || targetCardId == cardId)) {
                _snackbarEvents.emit("Pilih aset tujuan yang berbeda untuk transfer.")
                return@launch
            }
            val saved = financeRepository.saveTransaction(
                existingId = existingId,
                userId = currentUserId,
                cardId = cardId,
                targetCardId = targetCardId,
                type = type,
                amount = amount,
                currency = currency,
                categoryId = categoryId,
                categoryName = categoryName,
                subCategoryId = subCategoryId,
                subCategoryName = subCategoryName,
                feeAmount = feeAmount,
                title = title,
                note = note,
                timestamp = timestamp
            )
            refreshWidget()
            _snackbarEvents.emit(if (existingId == null) "Transaksi tersimpan." else "Transaksi diperbarui.")
            if (!isGuestMode) {
                pushTransactionToCloud(saved)
            }
        }
    }

    fun deleteTransaction(txId: String) {
        viewModelScope.launch {
            financeRepository.deleteTransaction(txId)
            refreshWidget()
            _snackbarEvents.emit("Transaksi dihapus.")
            if (!isGuestMode) {
                syncNow(silent = true)
            }
        }
    }

    fun saveCard(
        existing: CardEntity?,
        name: String,
        bankName: String,
        lastFourDigits: String,
        cardType: CardType,
        currency: CurrencyCode,
        initialBalance: Double,
        gradientPresetId: Int,
        pickedPhotoUri: Uri?,
        removeExistingPhoto: Boolean,
        isHidden: Boolean = existing?.isHidden ?: false
    ) {
        viewModelScope.launch {
            if (name.isBlank() || bankName.isBlank()) {
                _snackbarEvents.emit("Nama aset dan nama penerbit wajib diisi.")
                return@launch
            }
            var finalImagePath = existing?.customImagePath
            var finalPhotoKey = existing?.customPhotoKey

            if (removeExistingPhoto) {
                cardImageStorage.deleteCardPhoto(finalImagePath)
                finalImagePath = null
                finalPhotoKey = null
            }
            if (pickedPhotoUri != null) {
                runCatching {
                    cardImageStorage.saveCardPhoto(pickedPhotoUri)
                }.onSuccess { (path, key) ->
                    if (finalImagePath != null && finalImagePath != path) {
                        cardImageStorage.deleteCardPhoto(finalImagePath)
                    }
                    finalImagePath = path
                    finalPhotoKey = key
                }.onFailure {
                    _snackbarEvents.emit("Gagal memproses foto aset: ${it.localizedMessage}")
                }
            }

            val saved = financeRepository.saveCard(
                existingId = existing?.id,
                userId = currentUserId,
                name = name,
                bankName = bankName,
                lastFourDigits = lastFourDigits,
                cardType = cardType,
                currency = currency,
                initialBalance = initialBalance,
                gradientPresetId = gradientPresetId,
                customImagePath = finalImagePath,
                customPhotoKey = finalPhotoKey,
                isHidden = isHidden
            )
            refreshWidget()
            _snackbarEvents.emit(if (existing == null) "Aset berhasil ditambahkan." else "Aset diperbarui.")
            if (!isGuestMode) {
                pushCardToCloud(saved)
            }
        }
    }

    fun deleteCard(card: CardEntity) {
        viewModelScope.launch {
            cardImageStorage.deleteCardPhoto(card.customImagePath)
            financeRepository.deleteCard(card.id)
            refreshWidget()
            _snackbarEvents.emit("Aset '${card.name}' dihapus.")
            if (!isGuestMode) {
                syncNow(silent = true)
            }
        }
    }

    fun saveCategory(
        existingId: String?,
        name: String,
        type: TransactionType,
        emoji: String,
        parentId: String?,
        iconKey: String = "category",
        colorHex: Long = if (type == TransactionType.INCOME) 0xFF059669L else 0xFF0D9488L
    ) {
        viewModelScope.launch {
            if (name.isBlank()) return@launch
            val saved = financeRepository.saveCategory(
                existingId = existingId,
                userId = currentUserId,
                name = name,
                type = type,
                iconKey = iconKey,
                colorHex = colorHex,
                parentId = parentId,
                emoji = emoji
            )
            val label = if (parentId == null) "Kategori" else "Sub-kategori"
            _snackbarEvents.emit("$label '${saved.name}' disimpan.")
            if (!isGuestMode) {
                cloudSyncRepository.pushCategory(currentUserId, saved)
            }
        }
    }

    fun deleteCategory(categoryId: String) {
        viewModelScope.launch {
            financeRepository.deleteCategory(categoryId)
            _snackbarEvents.emit("Kategori dihapus.")
            if (!isGuestMode) {
                syncNow(silent = true)
            }
        }
    }

    fun syncNow(silent: Boolean = false) {
        if (isGuestMode) {
            if (!silent) {
                viewModelScope.launch {
                    _snackbarEvents.emit("Mode Lokal aktif. Masuk dengan Google di menu Cadangan untuk sinkronisasi cloud.")
                }
            }
            return
        }
        viewModelScope.launch {
            _isManualSyncing.value = true
            val result = cloudSyncRepository.syncAll(currentUserId)
            _isManualSyncing.value = false
            result.onSuccess { summary ->
                preferences.setLastSyncAt(summary.syncedAtMillis)
                refreshWidget()
                if (!silent) {
                    _snackbarEvents.emit(
                        "Sinkronisasi cloud selesai (${summary.pushedCount} dikirim, ${summary.pulledCount} diambil)."
                    )
                }
            }.onFailure { err ->
                if (!silent) {
                    _snackbarEvents.emit("Sinkronisasi gagal: ${err.localizedMessage ?: "Periksa koneksi internet"}")
                }
            }
        }
    }

    private fun pushTransactionToCloud(tx: TransactionEntity) {
        if (isGuestMode) return
        viewModelScope.launch {
            cloudSyncRepository.pushTransaction(currentUserId, tx)
                .onSuccess { preferences.setLastSyncAt(System.currentTimeMillis()) }
        }
    }

    private fun pushCardToCloud(card: CardEntity) {
        if (isGuestMode) return
        viewModelScope.launch {
            cloudSyncRepository.pushCard(currentUserId, card)
                .onSuccess { preferences.setLastSyncAt(System.currentTimeMillis()) }
        }
    }

    fun exportBackup(format: BackupFormat, uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val state = uiState.value
            val periodLabel = "${state.selectedMonth}/${state.selectedYear}"
            val result = when (format) {
                BackupFormat.PDF -> backupExportManager.exportPdf(
                    uri = uri,
                    transactions = state.transactions,
                    cards = state.cards,
                    periodLabel = periodLabel,
                    primaryCurrency = state.defaultCurrency
                )
                BackupFormat.CSV -> backupExportManager.exportCsv(
                    uri = uri,
                    transactions = state.transactions
                )
                BackupFormat.SQLITE -> backupExportManager.exportSqlite(uri = uri)
                BackupFormat.MMBAK -> backupExportManager.exportMmbak(uri = uri, userId = currentUserId)
            }
            _isBusy.value = false
            result.onSuccess {
                _snackbarEvents.emit("Berhasil mengekspor ${format.label}.")
            }.onFailure { err ->
                _snackbarEvents.emit("Gagal ekspor: ${err.localizedMessage ?: "Kesalahan tidak diketahui"}")
            }
        }
    }

    fun inspectBackupForRestore(uri: Uri) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = backupExportManager.inspectBackup(uri, currentUserId)
            _isBusy.value = false
            result.onSuccess { preview ->
                _restorePreviewState.value = uri to preview
            }.onFailure { err ->
                _snackbarEvents.emit("File tidak valid: ${err.localizedMessage ?: "Gagal membaca file"}")
            }
        }
    }

    fun dismissRestorePreview() {
        _restorePreviewState.value = null
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val pending = _restorePreviewState.value ?: return
        _restorePreviewState.value = null
        viewModelScope.launch {
            _isBusy.value = true
            val result = backupExportManager.restoreBackup(
                uri = pending.first,
                userId = currentUserId,
                replaceExisting = replaceExisting
            )
            _isBusy.value = false
            result.onSuccess { preview ->
                _snackbarEvents.emit(
                    "Restore berhasil: ${preview.cardCount} kartu & ${preview.transactionCount} transaksi dipulihkan."
                )
                syncNow(silent = true)
            }.onFailure { err ->
                _snackbarEvents.emit("Gagal memulihkan data: ${err.localizedMessage}")
            }
        }
    }
}
