package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.export.BackupExportManager
import com.example.data.export.CardImageStorage
import com.example.data.local.CardEntity
import com.example.data.local.FinanceRepository
import com.example.data.local.PreferencesDataStore
import com.example.data.local.SakuKuDatabase
import com.example.data.local.TransactionEntity
import com.example.data.remote.CloudSyncRepository
import com.example.model.AppThemePreset
import com.example.model.CardType
import com.example.model.LOCAL_GUEST_USER_ID
import com.example.model.ThemeMode
import com.example.model.TransactionType
import com.example.ui.AuthScreen
import com.example.ui.MainViewModel
import com.example.ui.components.CardEditorBottomSheet
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupSettingsScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.CategoryManagerScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.TransactionRecorderScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.signOut
import com.example.ui.theme.SakuKuTheme
import com.example.util.AppIconManager
import com.example.widget.SakuKuWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

enum class SakuKuTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    OVERVIEW("overview", "Ringkasan", Icons.Rounded.Home, Icons.Outlined.Home),
    TRANSACTIONS(
        "transactions",
        "Transaksi",
        Icons.AutoMirrored.Rounded.ReceiptLong,
        Icons.AutoMirrored.Outlined.ReceiptLong
    ),
    CARDS("cards", "Aset", Icons.Rounded.CreditCard, Icons.Outlined.CreditCard),
    ANALYTICS("analytics", "Analisis", Icons.Rounded.BarChart, Icons.Outlined.BarChart),
    BACKUP("backup", "Cadangan", Icons.Rounded.CloudSync, Icons.Outlined.CloudSync)
}

class MainActivity : ComponentActivity() {
    private val quickActionFlow = MutableStateFlow<TransactionType?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }
        quickActionFlow.value = parseQuickAction(intent)
        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val prefs = remember(context) { PreferencesDataStore(context.applicationContext) }
            val themeMode by prefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
            val themePreset by prefs.themePresetFlow.collectAsStateWithLifecycle(initialValue = AppThemePreset.EMERALD)
            val pendingQuickAction by quickActionFlow.collectAsStateWithLifecycle()

            SakuKuTheme(themeMode = themeMode, themePreset = themePreset) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    SakuKuAppRoot(
                        prefs = prefs,
                        quickAction = pendingQuickAction,
                        onConsumeQuickAction = { quickActionFlow.value = null }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseQuickAction(intent)?.let { quickActionFlow.value = it }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            AppIconManager.applyPendingIfNeeded(applicationContext)
        }
    }

    private fun parseQuickAction(intent: Intent?): TransactionType? {
        val raw = intent?.getStringExtra(SakuKuWidgetProvider.EXTRA_QUICK_ACTION) ?: return null
        return TransactionType.entries.firstOrNull { it.name == raw }
    }
}

@Composable
private fun SakuKuAppRoot(
    prefs: PreferencesDataStore,
    quickAction: TransactionType?,
    onConsumeQuickAction: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val skippedAuth by prefs.skippedAuthFlow.collectAsStateWithLifecycle(initialValue = null)

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null && skippedAuth == null) {
        Box(modifier = Modifier.fillMaxSize())
        return
    }
    if (user == null && skippedAuth == false) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser },
            onSkipLogin = {
                scope.launch { prefs.setSkippedAuth(true) }
            }
        )
    } else {
        val activeUserId = user?.uid ?: LOCAL_GUEST_USER_ID
        val displayName = if (user != null) user.displayName.orEmpty() else "Mode Lokal"
        val email = if (user != null) user.email.orEmpty() else ""

        key(activeUserId) {
            SakuKuMainShell(
                prefs = prefs,
                currentUserId = activeUserId,
                userDisplayName = displayName,
                userEmail = email,
                quickAction = quickAction,
                onConsumeQuickAction = onConsumeQuickAction,
                onRequestGoogleSignIn = {
                    scope.launch { prefs.setSkippedAuth(false) }
                },
                onSignedOut = {
                    scope.launch { prefs.setSkippedAuth(false) }
                    currentUser = null
                }
            )
        }
    }
}

@Composable
private fun SakuKuMainShell(
    prefs: PreferencesDataStore,
    currentUserId: String,
    userDisplayName: String,
    userEmail: String,
    quickAction: TransactionType?,
    onConsumeQuickAction: () -> Unit,
    onRequestGoogleSignIn: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { runCatching { CredentialManager.create(context) }.getOrNull() }

    val viewModel: MainViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localDb = SakuKuDatabase.getInstance(app)
                MainViewModel(
                    currentUserId = currentUserId,
                    financeRepository = FinanceRepository(localDb),
                    cloudSyncRepository = CloudSyncRepository(firestore, localDb),
                    backupExportManager = BackupExportManager(app, localDb),
                    cardImageStorage = CardImageStorage(app),
                    preferences = prefs,
                    appContext = app.applicationContext
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val remoteSyncState by viewModel.remoteSyncState.collectAsStateWithLifecycle()
    val restorePreviewState by viewModel.restorePreviewState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    var currentTab by remember { mutableStateOf(SakuKuTab.OVERVIEW) }
    var cardFilterForTransactions by remember { mutableStateOf<String?>(null) }

    var showTransactionSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var quickActionRecorderType by remember { mutableStateOf<TransactionType?>(null) }

    var categoryManagerType by remember { mutableStateOf<TransactionType?>(null) }

    var showCardSheet by remember { mutableStateOf(false) }
    var editingCard by remember { mutableStateOf<CardEntity?>(null) }
    var initialCardTypeForSheet by remember { mutableStateOf(CardType.DEBIT) }

    LaunchedEffect(quickAction) {
        if (quickAction != null) {
            editingTransaction = null
            quickActionRecorderType = quickAction
            showTransactionSheet = true
            onConsumeQuickAction()
        }
    }

    BackHandler(enabled = currentTab != SakuKuTab.OVERVIEW && !showTransactionSheet && categoryManagerType == null) {
        currentTab = SakuKuTab.OVERVIEW
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar {
                        SakuKuTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab != SakuKuTab.BACKUP) {
                    FloatingActionButton(
                        onClick = {
                            editingTransaction = null
                            quickActionRecorderType = null
                            showTransactionSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Tambah transaksi")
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
                    NavigationRail {
                        SakuKuTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier
                        .widthIn(max = 840.dp)
                        .fillMaxSize()

                    when (currentTab) {
                        SakuKuTab.OVERVIEW -> OverviewScreen(
                            uiState = uiState,
                            remoteSyncState = remoteSyncState,
                            userDisplayName = userDisplayName,
                            onSyncNow = {
                                if (uiState.isGuestMode) {
                                    currentTab = SakuKuTab.BACKUP
                                } else {
                                    viewModel.syncNow(silent = false)
                                }
                            },
                            onAddCardClick = {
                                editingCard = null
                                initialCardTypeForSheet = CardType.DEBIT
                                showCardSheet = true
                            },
                            onEditCardClick = { card ->
                                editingCard = card
                                initialCardTypeForSheet = CardType.fromName(card.cardType)
                                showCardSheet = true
                            },
                            onViewAllCards = { currentTab = SakuKuTab.CARDS },
                            onViewAllTransactions = {
                                cardFilterForTransactions = null
                                currentTab = SakuKuTab.TRANSACTIONS
                            },
                            onEditTransaction = { tx ->
                                editingTransaction = tx
                                quickActionRecorderType = null
                                showTransactionSheet = true
                            },
                            onQuickAddTransaction = {
                                editingTransaction = null
                                quickActionRecorderType = null
                                showTransactionSheet = true
                            },
                            onOpenThemeSettings = { currentTab = SakuKuTab.BACKUP },
                            modifier = contentModifier
                        )

                        SakuKuTab.TRANSACTIONS -> TransactionsScreen(
                            uiState = uiState,
                            initialFilterCardId = cardFilterForTransactions,
                            onClearCardFilter = { cardFilterForTransactions = null },
                            onShiftMonth = viewModel::shiftMonth,
                            onEditTransaction = { tx ->
                                editingTransaction = tx
                                quickActionRecorderType = null
                                showTransactionSheet = true
                            },
                            onOpenCategoryManager = { categoryManagerType = TransactionType.EXPENSE },
                            modifier = contentModifier
                        )

                        SakuKuTab.CARDS -> CardsScreen(
                            uiState = uiState,
                            onAddCardClick = { requestedType ->
                                editingCard = null
                                initialCardTypeForSheet = requestedType ?: CardType.DEBIT
                                showCardSheet = true
                            },
                            onEditCardClick = { card ->
                                editingCard = card
                                initialCardTypeForSheet = CardType.fromName(card.cardType)
                                showCardSheet = true
                            },
                            onViewCardTransactions = { cardId ->
                                cardFilterForTransactions = cardId
                                currentTab = SakuKuTab.TRANSACTIONS
                            },
                            onToggleCardHidden = viewModel::setCardHidden,
                            onToggleTypeHidden = viewModel::setCardTypeHidden,
                            modifier = contentModifier
                        )

                        SakuKuTab.ANALYTICS -> AnalyticsScreen(
                            uiState = uiState,
                            onShiftMonth = viewModel::shiftMonth,
                            onSelectCurrency = viewModel::setAnalyticsCurrency,
                            modifier = contentModifier
                        )

                        SakuKuTab.BACKUP -> BackupSettingsScreen(
                            uiState = uiState,
                            remoteSyncState = remoteSyncState,
                            userEmail = userEmail,
                            restorePreviewState = restorePreviewState,
                            onSyncNow = { viewModel.syncNow(silent = false) },
                            onSignOut = {
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = onSignedOut
                                )
                            },
                            onExport = viewModel::exportBackup,
                            onPickRestoreFile = viewModel::inspectBackupForRestore,
                            onConfirmRestore = viewModel::confirmRestore,
                            onDismissRestore = viewModel::dismissRestorePreview,
                            onSetThemeMode = viewModel::setThemeMode,
                            onSetDefaultCurrency = viewModel::setDefaultCurrency,
                            onSetThemePreset = viewModel::setThemePreset,
                            onSetAppIconStyle = viewModel::setAppIconStyle,
                            onSetBackgroundPhoto = viewModel::setBackgroundPhoto,
                            onClearBackgroundPhoto = viewModel::clearBackgroundPhoto,
                            onUpdateBackgroundToggles = viewModel::updateBackgroundToggles,
                            onOpenCategoryManager = { categoryManagerType = TransactionType.EXPENSE },
                            onSignInGoogle = onRequestGoogleSignIn,
                            onPinWidget = {
                                val requested = SakuKuWidgetProvider.requestPinWidget(context)
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        if (requested) {
                                            "Permintaan pasang widget SakuKu dikirim ke launcher."
                                        } else {
                                            "Launcher perangkat tidak mendukung pin otomatis; tambahkan widget SakuKu secara manual dari layar utama."
                                        }
                                    )
                                }
                            },
                            modifier = contentModifier
                        )
                    }
                }
            }
        }
    }

    if (showTransactionSheet) {
        val recorderCards = remember(uiState.cards, uiState.visibleCards, editingTransaction) {
            val visible = uiState.visibleCards
            val existingCardId = editingTransaction?.cardId
            val existingTargetId = editingTransaction?.targetCardId
            val extra = uiState.cards.filter { cw ->
                (cw.card.id == existingCardId || cw.card.id == existingTargetId) &&
                    visible.none { it.card.id == cw.card.id }
            }
            visible + extra
        }

        TransactionRecorderScreen(
            existing = editingTransaction,
            initialType = quickActionRecorderType,
            cards = recorderCards,
            categories = uiState.categories,
            defaultCurrency = uiState.defaultCurrency,
            subCategoryEnabled = uiState.subCategoryEnabled,
            onDismiss = {
                showTransactionSheet = false
                quickActionRecorderType = null
            },
            onOpenCategoryManager = { requestedType ->
                categoryManagerType = requestedType
            },
            onOpenAddCard = {
                editingCard = null
                initialCardTypeForSheet = CardType.DEBIT
                showCardSheet = true
            },
            onQuickAddSubCategory = { parent, subName ->
                viewModel.saveCategory(
                    existingId = null,
                    name = subName,
                    type = TransactionType.fromName(parent.type),
                    emoji = "✨",
                    parentId = parent.id,
                    iconKey = parent.iconKey,
                    colorHex = parent.colorHex
                )
            },
            onSave = { cardId, targetCardId, type, amount, currency, catId, catName, subId, subName, feeAmount, title, note, timestamp, closeAfterSave ->
                viewModel.saveTransaction(
                    existingId = editingTransaction?.id,
                    cardId = cardId,
                    targetCardId = targetCardId,
                    type = type,
                    amount = amount,
                    currency = currency,
                    categoryId = catId,
                    categoryName = catName,
                    subCategoryId = subId,
                    subCategoryName = subName,
                    feeAmount = feeAmount,
                    title = title,
                    note = note,
                    timestamp = timestamp
                )
                if (closeAfterSave) {
                    showTransactionSheet = false
                    quickActionRecorderType = null
                } else {
                    editingTransaction = null
                }
            },
            onDelete = editingTransaction?.let { tx ->
                {
                    viewModel.deleteTransaction(tx.id)
                    showTransactionSheet = false
                    quickActionRecorderType = null
                }
            }
        )
    }

    val activeCategoryType = categoryManagerType
    if (activeCategoryType != null) {
        CategoryManagerScreen(
            initialType = activeCategoryType,
            categories = uiState.categories,
            subCategoryEnabled = uiState.subCategoryEnabled,
            onToggleSubCategory = viewModel::setSubCategoryEnabled,
            onSaveCategory = { existingId, name, type, emoji, parentId ->
                viewModel.saveCategory(
                    existingId = existingId,
                    name = name,
                    type = type,
                    emoji = emoji,
                    parentId = parentId
                )
            },
            onDeleteCategory = viewModel::deleteCategory,
            onDismiss = { categoryManagerType = null }
        )
    }

    if (showCardSheet) {
        CardEditorBottomSheet(
            existing = editingCard,
            initialCardType = initialCardTypeForSheet,
            defaultCurrency = uiState.defaultCurrency,
            onDismiss = { showCardSheet = false },
            onSave = { name, bankName, lastFour, cardType, currency, initialBalance, presetId, pickedUri, removePhoto, isHidden ->
                viewModel.saveCard(
                    existing = editingCard,
                    name = name,
                    bankName = bankName,
                    lastFourDigits = lastFour,
                    cardType = cardType,
                    currency = currency,
                    initialBalance = initialBalance,
                    gradientPresetId = presetId,
                    pickedPhotoUri = pickedUri,
                    removeExistingPhoto = removePhoto,
                    isHidden = isHidden
                )
                showCardSheet = false
            },
            onDelete = editingCard?.let { card ->
                {
                    viewModel.deleteCard(card)
                    showCardSheet = false
                }
            }
        )
    }
}

