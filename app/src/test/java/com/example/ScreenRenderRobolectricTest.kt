package com.example

import android.widget.RemoteViews
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.CardEntity
import com.example.data.local.TransactionEntity
import com.example.model.AppIconStyle
import com.example.model.AppThemePreset
import com.example.model.CardType
import com.example.model.CardWithBalance
import com.example.model.CategoryBreakdown
import com.example.model.CurrencyCode
import com.example.model.MonthlyAnalytics
import com.example.model.MonthlyChartPoint
import com.example.model.ThemeMode
import com.example.model.TransactionType
import com.example.model.TransactionWithDetails
import com.example.ui.MainUiState
import com.example.ui.RemoteSyncUiState
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.BackupSettingsScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.CategoryManagerScreen
import com.example.ui.screens.OverviewScreen
import com.example.ui.screens.TransactionRecorderScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.SakuKuTheme
import com.example.util.DefaultCategories
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ScreenRenderRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun sampleState(): MainUiState {
        val card1 = CardEntity(
            id = "card_1",
            userId = "uid_1",
            name = "BCA Utama",
            bankName = "BCA",
            lastFourDigits = "4321",
            cardType = CardType.DEBIT.name,
            currency = CurrencyCode.IDR.code,
            initialBalance = 5_000_000.0,
            gradientPresetId = 0
        )
        val card2 = CardEntity(
            id = "card_2",
            userId = "uid_1",
            name = "GoPay",
            bankName = "GoPay",
            lastFourDigits = "",
            cardType = CardType.EWALLET.name,
            currency = CurrencyCode.IDR.code,
            initialBalance = 500_000.0,
            gradientPresetId = 2
        )
        val tx = TransactionEntity(
            id = "tx_1",
            userId = "uid_1",
            cardId = "card_1",
            type = TransactionType.EXPENSE.name,
            amount = 75_000.0,
            currency = CurrencyCode.IDR.code,
            categoryId = "cat_food",
            categoryName = "Makanan & Minuman",
            subCategoryId = "cat_food_sub_lunch",
            subCategoryName = "Makan Siang",
            title = "Makan Siang",
            timestamp = 1_765_000_000_000L
        )
        return MainUiState(
            isLoading = false,
            cards = listOf(
                CardWithBalance(
                    card = card1,
                    currentBalance = 4_925_000.0,
                    totalIncome = 0.0,
                    totalExpense = 75_000.0,
                    transactionCount = 1
                ),
                CardWithBalance(
                    card = card2,
                    currentBalance = 500_000.0,
                    totalIncome = 0.0,
                    totalExpense = 0.0,
                    transactionCount = 0
                )
            ),
            transactions = listOf(
                TransactionWithDetails(
                    transaction = tx,
                    cardName = "BCA Utama",
                    targetCardName = null,
                    categoryIconKey = "restaurant",
                    categoryColorHex = 0xFF059669L,
                    categoryEmoji = "🍜"
                )
            ),
            categories = DefaultCategories.defaultsForUser("uid_1"),
            selectedYear = 2026,
            selectedMonth = 12,
            analytics = MonthlyAnalytics(
                year = 2026,
                month = 12,
                currencyCode = CurrencyCode.IDR,
                totalIncome = 8_000_000.0,
                totalExpense = 75_000.0,
                netCashFlow = 7_925_000.0,
                dailyAverageExpense = 12_500.0,
                sixMonthTrend = listOf(
                    MonthlyChartPoint(2026, 11, "Nov", 7_000_000.0, 2_000_000.0),
                    MonthlyChartPoint(2026, 12, "Des", 8_000_000.0, 75_000.0)
                ),
                dailyTrend = emptyList(),
                categoryBreakdowns = listOf(
                    CategoryBreakdown(
                        categoryId = "cat_food",
                        categoryName = "Makanan & Minuman",
                        iconKey = "restaurant",
                        colorHex = 0xFF059669L,
                        amount = 75_000.0,
                        percentage = 1f,
                        transactionCount = 1
                    )
                )
            )
        )
    }

    @Test
    fun overviewScreen_rendersLightWithoutCrash() {
        val state = sampleState()
        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.LIGHT, themePreset = AppThemePreset.EMERALD) {
                OverviewScreen(
                    uiState = state,
                    remoteSyncState = RemoteSyncUiState.Active(1),
                    userDisplayName = "Budi",
                    onSyncNow = {},
                    onAddCardClick = {},
                    onEditCardClick = {},
                    onViewAllCards = {},
                    onViewAllTransactions = {},
                    onEditTransaction = {},
                    onQuickAddTransaction = {},
                    onOpenThemeSettings = {}
                )
            }
        }
        composeRule.onNodeWithText("Halo, Budi").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_theme_button").assertIsDisplayed()
        composeRule.onNodeWithTag("overview_sync_button").assertIsDisplayed()
    }

    @Test
    fun analyticsScreen_rendersDarkWithoutCrash() {
        val state = sampleState()
        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.DARK, themePreset = AppThemePreset.LAVENDER) {
                AnalyticsScreen(
                    uiState = state,
                    onShiftMonth = {},
                    onSelectCurrency = {}
                )
            }
        }
        composeRule.onNodeWithText("Grafik Analisis").assertIsDisplayed()
    }

    @Test
    fun cardsScreen_rendersExpandedAssetTypesAndVisibilityControls() {
        val base = sampleState()
        val cryptoCard = CardEntity(
            id = "card_crypto",
            userId = "uid_1",
            name = "Bitcoin Pintu",
            bankName = "Pintu",
            lastFourDigits = "",
            cardType = CardType.CRYPTO.name,
            currency = CurrencyCode.IDR.code,
            initialBalance = 2_000_000.0,
            gradientPresetId = 3,
            isHidden = true
        )
        val state = base.copy(
            cards = base.cards + CardWithBalance(cryptoCard, 2_000_000.0, 0.0, 0.0, 0),
            hiddenCardTypes = setOf(CardType.COIN)
        )
        assertEquals(2, state.visibleCards.size)

        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.LIGHT, themePreset = AppThemePreset.OCEAN) {
                CardsScreen(
                    uiState = state,
                    onAddCardClick = {},
                    onEditCardClick = {},
                    onViewCardTransactions = {}
                )
            }
        }
        composeRule.onNodeWithTag("add_card_button").assertIsDisplayed()
        composeRule.onNodeWithTag("manage_asset_visibility_button").assertIsDisplayed()
        composeRule.onNodeWithTag("asset_type_filter_row")
            .performScrollToNode(hasTestTag("filter_asset_type_CRYPTO"))
        composeRule.onNodeWithTag("filter_asset_type_CRYPTO").assertIsDisplayed()
        composeRule.onNodeWithTag("asset_type_filter_row")
            .performScrollToNode(hasTestTag("filter_asset_type_STOCK"))
        composeRule.onNodeWithTag("filter_asset_type_STOCK").assertIsDisplayed()
    }

    @Test
    fun transactionsScreen_rendersWithoutCrash() {
        val state = sampleState()
        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.LIGHT) {
                TransactionsScreen(
                    uiState = state,
                    onShiftMonth = {},
                    onEditTransaction = {},
                    onOpenCategoryManager = {}
                )
            }
        }
        composeRule.onNodeWithTag("tx_search_input").assertIsDisplayed()
        composeRule.onNodeWithTag("transactions_category_manager_button").assertIsDisplayed()
    }

    @Test
    fun backupSettingsScreen_rendersThemePresetsIconSwitcherWidgetAndGuestLogin() {
        val state = sampleState().copy(isGuestMode = true)
        var chosenPreset: AppThemePreset? = null
        var chosenIcon: AppIconStyle? = null
        var pinClicked = false
        var guestSignInClicked = false
        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.LIGHT) {
                BackupSettingsScreen(
                    uiState = state,
                    remoteSyncState = RemoteSyncUiState.LocalOnly,
                    userEmail = "",
                    restorePreviewState = null,
                    onSyncNow = {},
                    onSignOut = {},
                    onExport = { _, _ -> },
                    onPickRestoreFile = {},
                    onConfirmRestore = {},
                    onDismissRestore = {},
                    onSetThemeMode = {},
                    onSetDefaultCurrency = {},
                    onSetThemePreset = { chosenPreset = it },
                    onSetAppIconStyle = { chosenIcon = it },
                    onSignInGoogle = { guestSignInClicked = true },
                    onPinWidget = { pinClicked = true }
                )
            }
        }
        composeRule.onNodeWithTag("theme_preset_OCEAN").performClick()
        assertEquals(AppThemePreset.OCEAN, chosenPreset)
        composeRule.onNodeWithTag("backup_settings_list")
            .performScrollToNode(hasTestTag("app_icon_row"))
        composeRule.onNodeWithTag("app_icon_row")
            .performScrollToNode(hasTestTag("app_icon_GOLD"))
        composeRule.onNodeWithTag("app_icon_GOLD").performClick()
        assertEquals(AppIconStyle.GOLD, chosenIcon)
        composeRule.onNodeWithTag("backup_settings_list")
            .performScrollToNode(hasTestTag("pin_widget_button"))
        composeRule.onNodeWithTag("pin_widget_button").performClick()
        assertTrue(pinClicked)
        composeRule.onNodeWithTag("backup_settings_list")
            .performScrollToNode(hasTestTag("guest_sign_in_button"))
        composeRule.onNodeWithTag("guest_sign_in_button").performClick()
        assertTrue(guestSignInClicked)
    }

    @Test
    fun homeWidgetLayout_inflatesProperly() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val views = RemoteViews(context.packageName, R.layout.widget_sakuku)
        views.setTextViewText(R.id.widget_balance_text, "Rp5.000.000")
        val inflated = views.apply(context, android.widget.FrameLayout(context))
        assertTrue(inflated.findViewById<android.widget.TextView>(R.id.widget_balance_text) != null)
        assertTrue(inflated.findViewById<android.widget.TextView>(R.id.widget_btn_expense) != null)
        assertTrue(inflated.findViewById<android.widget.TextView>(R.id.widget_btn_income) != null)
    }

    @Test
    fun transactionRecorderScreen_keypadAndSubCategorySaveWork() {
        val state = sampleState()
        var savedAmount = 0.0
        var savedType: TransactionType? = null
        var savedSubName: String? = null
        var savedClose = false

        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.DARK) {
                TransactionRecorderScreen(
                    existing = null,
                    cards = state.cards,
                    categories = state.categories,
                    defaultCurrency = CurrencyCode.IDR,
                    subCategoryEnabled = true,
                    onDismiss = {},
                    onOpenCategoryManager = {},
                    onOpenAddCard = {},
                    onQuickAddSubCategory = { _, _ -> },
                    onSave = { _, _, type, amount, _, _, _, _, subName, _, _, _, _, closeAfter ->
                        savedType = type
                        savedAmount = amount
                        savedSubName = subName
                        savedClose = closeAfter
                    },
                    onDelete = null
                )
            }
        }

        // Verify tabs and enter 25,000 via calculator keypad
        composeRule.onNodeWithTag("type_tab_EXPENSE").assertIsDisplayed()
        composeRule.onNodeWithTag("type_tab_INCOME").assertIsDisplayed()
        composeRule.onNodeWithTag("type_tab_TRANSFER").assertIsDisplayed()

        composeRule.onNodeWithTag("keypad_2").performClick()
        composeRule.onNodeWithTag("keypad_5").performClick()
        composeRule.onNodeWithTag("keypad_000").performClick()
        composeRule.onNodeWithTag("keypad_done").performClick()

        // After Done on Total, Category Split picker appears with sub-categories
        composeRule.onNodeWithText("🍽️ Makan Siang").performClick()

        // Save transaction
        composeRule.onNodeWithTag("save_tx_button").performClick()

        assertEquals(TransactionType.EXPENSE, savedType)
        assertEquals(25_000.0, savedAmount, 0.01)
        assertEquals("Makan Siang", savedSubName)
        assertTrue(savedClose)
    }

    @Test
    fun categoryManagerScreen_displaysParentsSubCategoriesAndToggle() {
        val state = sampleState()
        var toggleCalledWith: Boolean? = null

        composeRule.setContent {
            SakuKuTheme(themeMode = ThemeMode.LIGHT) {
                CategoryManagerScreen(
                    initialType = TransactionType.EXPENSE,
                    categories = state.categories,
                    subCategoryEnabled = true,
                    onToggleSubCategory = { toggleCalledWith = it },
                    onSaveCategory = { _, _, _, _, _ -> },
                    onDeleteCategory = {},
                    onDismiss = {}
                )
            }
        }

        composeRule.onNodeWithText("Kategori Pengeluaran").assertIsDisplayed()
        composeRule.onNodeWithTag("add_main_category_button").assertIsDisplayed()
        composeRule.onNodeWithTag("subcategory_toggle_switch").performClick()
        assertEquals(false, toggleCalledWith)
    }
}
