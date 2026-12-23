package com.marakalle.app.ui.money

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.marakalle.app.data.preferences.SettingsRepository
import com.marakalle.app.data.repository.MarakalleRepository
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.ExpenseAccount
import com.marakalle.app.domain.ExpenseCalculator
import com.marakalle.app.domain.ExpenseCategory
import com.marakalle.app.domain.ExpenseTransaction
import com.marakalle.app.domain.MoneyTab
import com.marakalle.app.domain.TransactionType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

data class CategoryBreakdownRow(
    val category: ExpenseCategory?,
    val categoryName: String,
    val iconKey: String,
    val colorHex: Long,
    val amountPaise: Long,
    val sharePercent: Float,
)

data class AccountWithBalance(
    val account: ExpenseAccount,
    val balancePaise: Long,
)

data class BudgetRow(
    val category: ExpenseCategory,
    val spentPaise: Long,
    val budgetPaise: Long?,
)

data class DailyTransactionGroup(
    val date: LocalDate,
    val transactions: List<ExpenseTransaction>,
    val netPaise: Long,
)

data class MoneyUiState(
    val settings: AppSettings = AppSettings(),
    val selectedMonth: YearMonth = YearMonth.now(),
    val selectedTab: MoneyTab = MoneyTab.RECORDS,
    val analysisType: TransactionType = TransactionType.EXPENSE,
    val accounts: List<AccountWithBalance> = emptyList(),
    val categories: List<ExpenseCategory> = emptyList(),
    val monthGroups: List<DailyTransactionGroup> = emptyList(),
    val monthIncomePaise: Long = 0L,
    val monthExpensePaise: Long = 0L,
    val netBalancePaise: Long = 0L,
    val analysisRows: List<CategoryBreakdownRow> = emptyList(),
    val analysisTotalPaise: Long = 0L,
    val budgetRows: List<BudgetRow> = emptyList(),
    val searchQuery: String = "",
)

class MoneyViewModel(
    private val repository: MarakalleRepository,
    private val settingsRepository: SettingsRepository,
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val selectedTabFlow = MutableStateFlow(MoneyTab.RECORDS)
    private val analysisTypeFlow = MutableStateFlow(TransactionType.EXPENSE)
    private val searchQueryFlow = MutableStateFlow("")
    private var lastDeletedTx: ExpenseTransaction? = null

    val uiState: StateFlow<MoneyUiState> = combine(
        combine(
            repository.expenseAccountsFlow,
            repository.expenseCategoriesFlow,
            repository.expenseTransactionsFlow,
        ) { a, c, tx -> Triple(a, c, tx) },
        settingsRepository.settingsFlow,
        combine(selectedMonthFlow, selectedTabFlow, analysisTypeFlow, searchQueryFlow) { m, t, at, q ->
            listOf(m, t, at, q)
        },
    ) { (accounts, categories, allTx), settings, uiParams ->
        val month = uiParams[0] as YearMonth
        val tab = uiParams[1] as MoneyTab
        val analysisType = uiParams[2] as TransactionType
        val query = (uiParams[3] as String).trim().lowercase()

        val startDay = month.atDay(1).toEpochDay()
        val endDay = month.atEndOfMonth().toEpochDay()
        val catById = categories.associateBy { it.id }

        val monthTxAll = allTx.filter { it.dateEpochDay in startDay..endDay }
        val monthIncome = ExpenseCalculator.totalIncomeForMonth(allTx, startDay, endDay)
        val monthExpense = ExpenseCalculator.totalSpentForMonth(allTx, startDay, endDay)

        val filteredMonthTx = if (query.isEmpty()) monthTxAll else {
            monthTxAll.filter { tx ->
                val catName = tx.categoryId?.let { catById[it]?.name.orEmpty() }.orEmpty().lowercase()
                tx.note.lowercase().contains(query) || catName.contains(query) || tx.type.label.lowercase().contains(query)
            }
        }

        val groups = filteredMonthTx
            .groupBy { it.date }
            .toSortedMap(compareByDescending { it })
            .map { (date, list) ->
                val sorted = list.sortedWith(
                    compareByDescending<ExpenseTransaction> { it.timeHour }
                        .thenByDescending { it.timeMinute }
                        .thenByDescending { it.id },
                )
                val net = sorted.sumOf {
                    when (it.type) {
                        TransactionType.INCOME -> it.amountPaise
                        TransactionType.EXPENSE -> -it.amountPaise
                        TransactionType.TRANSFER -> 0L
                    }
                }
                DailyTransactionGroup(date = date, transactions = sorted, netPaise = net)
            }

        val accountsWithBal = accounts.map { acc ->
            AccountWithBalance(acc, ExpenseCalculator.accountBalancePaise(acc, allTx))
        }
        val netBalance = accountsWithBal.sumOf { it.balancePaise }

        val analysisPool = monthTxAll.filter { it.type == analysisType }
        val analysisTotal = analysisPool.sumOf { it.amountPaise }
        val analysisRows = analysisPool
            .groupBy { it.categoryId }
            .map { (catId, list) ->
                val cat = catId?.let { catById[it] }
                val sum = list.sumOf { it.amountPaise }
                val pct = if (analysisTotal > 0L) (sum * 100f) / analysisTotal else 0f
                CategoryBreakdownRow(
                    category = cat,
                    categoryName = cat?.name ?: "Other",
                    iconKey = cat?.iconKey ?: "tag",
                    colorHex = cat?.colorHex ?: 0xFF7A7385,
                    amountPaise = sum,
                    sharePercent = pct,
                )
            }
            .sortedByDescending { it.amountPaise }

        val budgetRows = categories
            .filter { it.type == TransactionType.EXPENSE }
            .map { cat ->
                val spent = ExpenseCalculator.totalSpentForMonth(allTx, startDay, endDay, cat.id)
                BudgetRow(category = cat, spentPaise = spent, budgetPaise = cat.monthlyBudgetPaise)
            }
            .sortedWith(compareByDescending<BudgetRow> { it.budgetPaise != null }.thenByDescending { it.spentPaise })

        MoneyUiState(
            settings = settings,
            selectedMonth = month,
            selectedTab = tab,
            analysisType = analysisType,
            accounts = accountsWithBal,
            categories = categories,
            monthGroups = groups,
            monthIncomePaise = monthIncome,
            monthExpensePaise = monthExpense,
            netBalancePaise = netBalance,
            analysisRows = analysisRows,
            analysisTotalPaise = analysisTotal,
            budgetRows = budgetRows,
            searchQuery = uiParams[3] as String,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MoneyUiState(),
    )

    fun setTab(tab: MoneyTab) {
        selectedTabFlow.value = tab
    }

    fun previousMonth() {
        selectedMonthFlow.value = selectedMonthFlow.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(1)
    }

    fun setAnalysisType(type: TransactionType) {
        analysisTypeFlow.value = if (type == TransactionType.INCOME) TransactionType.INCOME else TransactionType.EXPENSE
    }

    fun onSearchChange(query: String) {
        searchQueryFlow.value = query
    }

    fun saveTransaction(tx: ExpenseTransaction) {
        viewModelScope.launch { repository.saveExpenseTransaction(tx) }
    }

    fun deleteTransaction(tx: ExpenseTransaction) {
        lastDeletedTx = tx
        viewModelScope.launch { repository.deleteExpenseTransaction(tx.id) }
    }

    fun undoDeleteTransaction() {
        val snap = lastDeletedTx ?: return
        lastDeletedTx = null
        viewModelScope.launch { repository.saveExpenseTransaction(snap.copy(id = 0L)) }
    }

    fun clearLastDeleted() {
        lastDeletedTx = null
    }

    fun saveAccount(
        id: String?,
        name: String,
        iconKey: String,
        colorHex: Long,
        initialBalancePaise: Long,
        isSystem: Boolean,
        sortOrder: Int,
    ) {
        viewModelScope.launch {
            val finalId = id ?: "acc_${UUID.randomUUID().toString().take(8)}"
            repository.saveExpenseAccount(
                ExpenseAccount(
                    id = finalId,
                    name = name.trim(),
                    iconKey = iconKey,
                    colorHex = colorHex,
                    initialBalancePaise = initialBalancePaise,
                    sortOrder = sortOrder,
                    isSystem = isSystem,
                ),
            )
        }
    }

    fun deleteAccount(id: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.deleteExpenseAccount(id)
            onResult(ok)
        }
    }

    fun saveCategory(
        id: String?,
        name: String,
        type: TransactionType,
        iconKey: String,
        colorHex: Long,
        budgetPaise: Long?,
        isSystem: Boolean,
        sortOrder: Int,
    ) {
        viewModelScope.launch {
            val finalId = id ?: "${if (type == TransactionType.INCOME) "inc" else "exp"}_${UUID.randomUUID().toString().take(8)}"
            repository.saveExpenseCategory(
                ExpenseCategory(
                    id = finalId,
                    name = name.trim(),
                    type = type,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    monthlyBudgetPaise = budgetPaise?.takeIf { it > 0L },
                    sortOrder = sortOrder,
                    isSystem = isSystem,
                ),
            )
        }
    }

    fun deleteCategory(id: String) {
        viewModelScope.launch { repository.deleteExpenseCategory(id) }
    }

    fun setCategoryBudget(categoryId: String, budgetPaise: Long?) {
        viewModelScope.launch { repository.setExpenseCategoryBudget(categoryId, budgetPaise) }
    }

    fun setMonthlyOverallBudget(budgetPaise: Long) {
        viewModelScope.launch { settingsRepository.setMonthlyBudgetPaise(budgetPaise) }
    }

    fun setCurrencySymbol(symbol: String) {
        viewModelScope.launch { settingsRepository.setCurrencySymbol(symbol) }
    }

    fun setShowDecimals(showDecimals: Boolean) {
        viewModelScope.launch { settingsRepository.setShowDecimals(showDecimals) }
    }
}
