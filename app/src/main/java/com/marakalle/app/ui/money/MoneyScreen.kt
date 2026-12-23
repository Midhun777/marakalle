package com.marakalle.app.ui.money

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.marakalle.app.R
import com.marakalle.app.core.designsystem.EmptyStateBlock
import com.marakalle.app.core.designsystem.IconContainer
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoBadge
import com.marakalle.app.core.designsystem.NeoButton
import com.marakalle.app.core.designsystem.NeoCard
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoIconButton
import com.marakalle.app.core.designsystem.NeoTextField
import com.marakalle.app.core.designsystem.SectionHeader
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.core.designsystem.readableInkOn
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.ExpenseAccount
import com.marakalle.app.domain.ExpenseCategory
import com.marakalle.app.domain.ExpenseTransaction
import com.marakalle.app.domain.MoneyFormatter
import com.marakalle.app.domain.MoneyTab
import com.marakalle.app.domain.TransactionType
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

@Composable
fun MoneyScreen(
    viewModel: MoneyViewModel,
    snackbarHostState: SnackbarHostState,
    openCreateSheetSignal: Int,
    onConsumedCreateSignal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = MarakalleTheme.colors
    val scope = rememberCoroutineScope()

    var editingTx by remember { mutableStateOf<ExpenseTransaction?>(null) }
    var showTxSheet by remember { mutableStateOf(false) }

    var editingAccount by remember { mutableStateOf<ExpenseAccount?>(null) }
    var showAccountDialog by remember { mutableStateOf(false) }

    var editingCategory by remember { mutableStateOf<ExpenseCategory?>(null) }
    var newCategoryInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var showCategoryDialog by remember { mutableStateOf(false) }
    var showCategoriesListDialog by remember { mutableStateOf(false) }

    var budgetDialogTarget by remember { mutableStateOf<Pair<String, BudgetRow?>?>(null) } // null key="overall"
    var showPrefsDialog by remember { mutableStateOf(false) }

    LaunchedEffect(openCreateSheetSignal) {
        if (openCreateSheetSignal > 0) {
            editingTx = null
            showTxSheet = true
            onConsumedCreateSignal()
        }
    }

    val accountsById = remember(state.accounts) { state.accounts.associate { it.account.id to it.account } }
    val catsById = remember(state.categories) { state.categories.associateBy { it.id } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(colors.canvas),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Money",
                    style = MaterialTheme.typography.displayMedium,
                    color = colors.ink,
                )
                Text(
                    text = "Simple expense, budget & accounts",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.inkMuted,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeoIconButton(
                    icon = MarakalleIcons.Palette,
                    contentDescription = "Money settings",
                    onClick = { showPrefsDialog = true },
                    size = 44.dp,
                )
                NeoIconButton(
                    icon = MarakalleIcons.Add,
                    contentDescription = "Add expense or income",
                    onClick = {
                        editingTx = null
                        showTxSheet = true
                    },
                    containerColor = colors.vermilionDeep,
                    iconTint = Color.White,
                    size = 46.dp,
                )
            }
        }

        // Month selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            NeoIconButton(
                icon = MarakalleIcons.ChevronLeft,
                contentDescription = "Previous month",
                onClick = viewModel::previousMonth,
                size = 36.dp,
                cornerRadius = 10.dp,
            )
            Text(
                text = state.selectedMonth.format(monthFormatter),
                style = MaterialTheme.typography.titleLarge,
                color = colors.ink,
            )
            NeoIconButton(
                icon = MarakalleIcons.ChevronRight,
                contentDescription = "Next month",
                onClick = viewModel::nextMonth,
                size = 36.dp,
                cornerRadius = 10.dp,
            )
        }

        Spacer(Modifier.height(10.dp))

        // MyMoney-style sub-tabs
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(MoneyTab.entries, key = { it.name }) { tab ->
                NeoFilterPill(
                    label = tab.label,
                    selected = state.selectedTab == tab,
                    selectedColor = colors.marigold,
                    onClick = { viewModel.setTab(tab) },
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.selectedTab) {
                MoneyTab.RECORDS -> {
                    item("summary_hero") {
                        val sym = state.settings.currencySymbol
                        val dec = state.settings.showDecimals
                        val monthBal = state.monthIncomePaise - state.monthExpensePaise
                        NeoCard(
                            backgroundColor = colors.surfaceButter,
                            borderColor = colors.borderStrong,
                            borderWidth = 1.8.dp,
                            shadowOffset = 3.dp,
                            cornerRadius = 22.dp,
                            contentPadding = PaddingValues(16.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                SummaryMiniCol("INCOME", MoneyFormatter.format(state.monthIncomePaise, sym, dec), colors.teal, Modifier.weight(1f))
                                SummaryMiniCol("EXPENSE", MoneyFormatter.format(state.monthExpensePaise, sym, dec), colors.berry, Modifier.weight(1f))
                                SummaryMiniCol(
                                    "BALANCE",
                                    MoneyFormatter.format(monthBal, sym, dec, signed = true),
                                    if (monthBal >= 0L) colors.ink else colors.berry,
                                    Modifier.weight(1f),
                                )
                            }
                        }
                    }

                    item("money_search") {
                        NeoTextField(
                            value = state.searchQuery,
                            onValueChange = viewModel::onSearchChange,
                            label = "",
                            placeholder = "Search expenses, categories, notes...",
                            leadingIcon = MarakalleIcons.Search,
                            trailingContent = if (state.searchQuery.isNotEmpty()) {
                                {
                                    Icon(
                                        painter = painterResource(MarakalleIcons.Close),
                                        contentDescription = "Clear",
                                        tint = colors.inkMuted,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { viewModel.onSearchChange("") },
                                    )
                                }
                            } else null,
                        )
                    }

                    if (state.monthGroups.isEmpty()) {
                        item("records_empty") {
                            NeoCard(contentPadding = PaddingValues(0.dp)) {
                                EmptyStateBlock(
                                    illustration = R.drawable.ill_empty_tasks,
                                    title = "No records this month",
                                    subtitle = "Track daily coffee, groceries, bills, salary, or transfers across your accounts.",
                                    actionLabel = "Add Record",
                                    onAction = {
                                        editingTx = null
                                        showTxSheet = true
                                    },
                                )
                            }
                        }
                    } else {
                        state.monthGroups.forEach { group ->
                            item(key = "day_hdr_${group.date.toEpochDay()}") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 6.dp, bottom = 2.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = DateTimeFormatters.formatDueDate(group.date) + " · " + DateTimeFormatters.formatShortDate(group.date),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.inkMuted,
                                    )
                                    Text(
                                        text = MoneyFormatter.format(group.netPaise, state.settings.currencySymbol, state.settings.showDecimals, signed = true),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (group.netPaise >= 0L) colors.teal else colors.berry,
                                    )
                                }
                            }
                            items(
                                items = group.transactions,
                                key = { "tx_${it.id}" },
                            ) { tx ->
                                val cat = tx.categoryId?.let { catsById[it] }
                                val acc = accountsById[tx.accountId]?.name ?: "Account"
                                val toAcc = tx.toAccountId?.let { accountsById[it]?.name }
                                val subtitle = when (tx.type) {
                                    TransactionType.TRANSFER -> "$acc → ${toAcc ?: "?"}" + if (tx.note.isNotBlank()) " · ${tx.note}" else ""
                                    else -> acc + if (tx.note.isNotBlank()) " · ${tx.note}" else ""
                                }
                                val amountText = when (tx.type) {
                                    TransactionType.EXPENSE -> "-" + MoneyFormatter.format(tx.amountPaise, state.settings.currencySymbol, state.settings.showDecimals)
                                    TransactionType.INCOME -> "+" + MoneyFormatter.format(tx.amountPaise, state.settings.currencySymbol, state.settings.showDecimals)
                                    TransactionType.TRANSFER -> MoneyFormatter.format(tx.amountPaise, state.settings.currencySymbol, state.settings.showDecimals)
                                }
                                val amountColor = when (tx.type) {
                                    TransactionType.EXPENSE -> colors.berry
                                    TransactionType.INCOME -> colors.teal
                                    TransactionType.TRANSFER -> colors.cobalt
                                }
                                NeoCard(
                                    contentPadding = PaddingValues(14.dp),
                                    onClick = {
                                        editingTx = tx
                                        showTxSheet = true
                                    },
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        IconContainer(
                                            icon = if (tx.type == TransactionType.TRANSFER) MarakalleIcons.Transfer else MarakalleIcons.forCategory(cat?.iconKey),
                                            backgroundColor = if (tx.type == TransactionType.TRANSFER) colors.cobalt else categoryColor(cat?.colorHex ?: 0xFF7A7385),
                                            size = 40.dp,
                                            iconSize = 19.dp,
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (tx.type == TransactionType.TRANSFER) "Transfer" else (cat?.name ?: "Other"),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = colors.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = colors.inkMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = amountText,
                                                style = MaterialTheme.typography.titleMedium,
                                                color = amountColor,
                                            )
                                            Text(
                                                text = DateTimeFormatters.formatTime(tx.time, state.settings.use24HourClock),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = colors.inkSubtle,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MoneyTab.ANALYSIS -> {
                    item("analysis_toggle") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            NeoFilterPill(
                                label = "Expense",
                                selected = state.analysisType == TransactionType.EXPENSE,
                                selectedColor = colors.berry,
                                onClick = { viewModel.setAnalysisType(TransactionType.EXPENSE) },
                                modifier = Modifier.weight(1f),
                            )
                            NeoFilterPill(
                                label = "Income",
                                selected = state.analysisType == TransactionType.INCOME,
                                selectedColor = colors.teal,
                                onClick = { viewModel.setAnalysisType(TransactionType.INCOME) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Cashflow bar comparison
                    item("cashflow") {
                        val maxVal = maxOf(state.monthIncomePaise, state.monthExpensePaise, 1L).toFloat()
                        NeoCard(contentPadding = PaddingValues(16.dp)) {
                            Text("INCOME VS EXPENSE", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                            Spacer(Modifier.height(10.dp))
                            ComparisonBar("Income", state.monthIncomePaise, state.monthIncomePaise / maxVal, colors.teal, state.settings)
                            Spacer(Modifier.height(8.dp))
                            ComparisonBar("Expense", state.monthExpensePaise, state.monthExpensePaise / maxVal, colors.berry, state.settings)
                        }
                    }

                    // Donut chart
                    item("donut") {
                        if (state.analysisRows.isEmpty()) {
                            NeoCard(contentPadding = PaddingValues(24.dp)) {
                                Text(
                                    text = "No ${state.analysisType.label.lowercase()} data for this month yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.inkMuted,
                                )
                            }
                        } else {
                            NeoCard(
                                backgroundColor = colors.surface,
                                borderColor = colors.borderStrong,
                                shadowOffset = 2.5.dp,
                                contentPadding = PaddingValues(18.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(210.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Canvas(modifier = Modifier.size(184.dp)) {
                                        val strokeWidth = 34.dp.toPx()
                                        val inset = strokeWidth / 2f
                                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                                        var startAngle = -90f
                                        state.analysisRows.forEach { row ->
                                            val sweep = (row.sharePercent / 100f) * 360f
                                            drawArc(
                                                color = categoryColor(row.colorHex),
                                                startAngle = startAngle,
                                                sweepAngle = sweep.coerceAtLeast(1f),
                                                useCenter = false,
                                                topLeft = Offset(inset, inset),
                                                size = arcSize,
                                                style = Stroke(width = strokeWidth, cap = StrokeCap.Butt),
                                            )
                                            startAngle += sweep
                                        }
                                        // Crisp Neo-Brutalist inner & outer rings
                                        drawCircle(
                                            color = Color(0xFF18171B),
                                            radius = size.width / 2f,
                                            style = Stroke(width = 1.6.dp.toPx()),
                                        )
                                        drawCircle(
                                            color = Color(0xFF18171B),
                                            radius = (size.width / 2f) - strokeWidth,
                                            style = Stroke(width = 1.6.dp.toPx()),
                                        )
                                    }
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = state.analysisType.label.uppercase(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = colors.inkMuted,
                                        )
                                        Text(
                                            text = MoneyFormatter.formatCompact(state.analysisTotalPaise, state.settings.currencySymbol),
                                            style = MaterialTheme.typography.titleLarge,
                                            color = colors.ink,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(state.analysisRows, key = { "an_${it.categoryName}" }) { row ->
                        val col = categoryColor(row.colorHex)
                        NeoCard(contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IconContainer(
                                    icon = MarakalleIcons.forCategory(row.iconKey),
                                    backgroundColor = col,
                                    size = 36.dp,
                                    iconSize = 17.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(row.categoryName, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                        Text(
                                            text = MoneyFormatter.format(row.amountPaise, state.settings.currencySymbol, state.settings.showDecimals),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = colors.ink,
                                        )
                                    }
                                    Spacer(Modifier.height(5.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(8.dp)
                                            .clip(CircleShape)
                                            .background(colors.surfaceMuted)
                                            .border(1.dp, colors.border, CircleShape),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth((row.sharePercent / 100f).coerceIn(0.04f, 1f))
                                                .height(8.dp)
                                                .clip(CircleShape)
                                                .background(col),
                                        )
                                    }
                                }
                                NeoBadge(
                                    text = "${row.sharePercent.toInt()}%",
                                    backgroundColor = colors.surfaceMuted,
                                    contentColor = colors.ink,
                                    borderColor = colors.divider,
                                )
                            }
                        }
                    }
                }

                MoneyTab.BUDGETS -> {
                    item("overall_budget") {
                        val limit = state.settings.monthlyBudgetPaise
                        val spent = state.monthExpensePaise
                        val pct = if (limit > 0L) (spent.toFloat() / limit.toFloat()) else 0f
                        val isOver = limit > 0L && spent > limit
                        val isWarn = limit > 0L && !isOver && pct >= 0.8f

                        NeoCard(
                            backgroundColor = if (isOver) colors.surfacePeach else colors.surfaceButter,
                            borderColor = if (isOver) colors.berry else colors.borderStrong,
                            borderWidth = 1.8.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(16.dp),
                            onClick = { budgetDialogTarget = "overall" to null },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("MONTHLY BUDGET", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                                    Text(
                                        text = if (limit > 0L) {
                                            "${MoneyFormatter.format(spent, state.settings.currencySymbol, false)} / ${MoneyFormatter.format(limit, state.settings.currencySymbol, false)}"
                                        } else {
                                            "Tap to set limit"
                                        },
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = colors.ink,
                                    )
                                }
                                if (isOver) {
                                    NeoBadge("OVER", colors.berry, colors.onBerry)
                                } else if (isWarn) {
                                    NeoBadge("NEAR LIMIT", colors.marigold, colors.onMarigold)
                                } else if (limit > 0L) {
                                    NeoBadge("${(pct * 100).toInt()}%", colors.teal, colors.onTeal)
                                }
                            }
                            if (limit > 0L) {
                                Spacer(Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(11.dp)
                                        .clip(CircleShape)
                                        .background(colors.surface)
                                        .border(1.4.dp, Color(0xFF18171B), CircleShape),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pct.coerceIn(0.03f, 1f))
                                            .height(11.dp)
                                            .clip(CircleShape)
                                            .background(if (isOver) colors.berry else if (isWarn) colors.marigold else colors.teal),
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                val rem = limit - spent
                                Text(
                                    text = if (rem >= 0L) {
                                        "Remaining: ${MoneyFormatter.format(rem, state.settings.currencySymbol, state.settings.showDecimals)}"
                                    } else {
                                        "Exceeded by ${MoneyFormatter.format(-rem, state.settings.currencySymbol, state.settings.showDecimals)}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (rem >= 0L) colors.inkMuted else colors.berry,
                                )
                            }
                        }
                    }

                    item("cat_budgets_hdr") {
                        SectionHeader(
                            title = "Category Budgets",
                            actionText = "Manage",
                            onActionClick = { showCategoriesListDialog = true },
                        )
                    }

                    items(state.budgetRows, key = { "b_${it.category.id}" }) { row ->
                        val cat = row.category
                        val col = categoryColor(cat.colorHex)
                        val limit = row.budgetPaise
                        val ratio = if (limit != null && limit > 0L) row.spentPaise.toFloat() / limit.toFloat() else 0f
                        val isOver = limit != null && limit > 0L && row.spentPaise > limit

                        NeoCard(
                            contentPadding = PaddingValues(14.dp),
                            borderColor = if (isOver) colors.berry else colors.border,
                            onClick = { budgetDialogTarget = cat.id to row },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                IconContainer(
                                    icon = MarakalleIcons.forCategory(cat.iconKey),
                                    backgroundColor = col,
                                    size = 36.dp,
                                    iconSize = 17.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(cat.name, style = MaterialTheme.typography.titleSmall, color = colors.ink)
                                        Text(
                                            text = if (limit != null && limit > 0L) {
                                                "${MoneyFormatter.formatCompact(row.spentPaise, state.settings.currencySymbol)} / ${MoneyFormatter.formatCompact(limit, state.settings.currencySymbol)}"
                                            } else {
                                                "Spent ${MoneyFormatter.formatCompact(row.spentPaise, state.settings.currencySymbol)} · Set limit"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isOver) colors.berry else colors.inkMuted,
                                        )
                                    }
                                    if (limit != null && limit > 0L) {
                                        Spacer(Modifier.height(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(8.dp)
                                                .clip(CircleShape)
                                                .background(colors.surfaceMuted)
                                                .border(1.dp, colors.border, CircleShape),
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio.coerceIn(0.04f, 1f))
                                                    .height(8.dp)
                                                    .clip(CircleShape)
                                                    .background(if (isOver) colors.berry else col),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                MoneyTab.ACCOUNTS -> {
                    item("net_balance") {
                        NeoCard(
                            backgroundColor = colors.surfaceMint,
                            borderColor = colors.borderStrong,
                            borderWidth = 1.8.dp,
                            shadowOffset = 3.dp,
                            contentPadding = PaddingValues(18.dp),
                        ) {
                            Text("TOTAL BALANCE", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = MoneyFormatter.format(state.netBalancePaise, state.settings.currencySymbol, state.settings.showDecimals),
                                style = MaterialTheme.typography.displayLarge,
                                color = colors.ink,
                            )
                            Text(
                                text = "${state.accounts.size} account${if (state.accounts.size == 1) "" else "s"} tracked offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.inkMuted,
                            )
                        }
                    }

                    item("acc_actions") {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeoButton(
                                text = "Add Account",
                                onClick = {
                                    editingAccount = null
                                    showAccountDialog = true
                                },
                                containerColor = colors.marigold,
                                contentColor = colors.onMarigold,
                                leadingIcon = MarakalleIcons.Add,
                                minHeight = 44.dp,
                                modifier = Modifier.weight(1f),
                            )
                            NeoButton(
                                text = "Categories",
                                onClick = { showCategoriesListDialog = true },
                                containerColor = colors.surface,
                                contentColor = colors.ink,
                                leadingIcon = MarakalleIcons.Tag,
                                minHeight = 44.dp,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    items(state.accounts, key = { "acc_${it.account.id}" }) { row ->
                        val acc = row.account
                        val col = categoryColor(acc.colorHex)
                        NeoCard(
                            contentPadding = PaddingValues(14.dp),
                            onClick = {
                                editingAccount = acc
                                showAccountDialog = true
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                IconContainer(
                                    icon = MarakalleIcons.forCategory(acc.iconKey),
                                    backgroundColor = col,
                                    size = 42.dp,
                                    iconSize = 20.dp,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(acc.name, style = MaterialTheme.typography.titleMedium, color = colors.ink)
                                    Text("Tap to edit", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                                }
                                Text(
                                    text = MoneyFormatter.format(row.balancePaise, state.settings.currencySymbol, state.settings.showDecimals),
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (row.balancePaise >= 0L) colors.ink else colors.berry,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTxSheet) {
        TransactionEditorSheet(
            existing = editingTx,
            accounts = state.accounts.map { it.account },
            categories = state.categories,
            settings = state.settings,
            onDismiss = {
                showTxSheet = false
                editingTx = null
            },
            onSave = { tx ->
                viewModel.saveTransaction(tx)
                showTxSheet = false
                editingTx = null
            },
            onDelete = { tx ->
                viewModel.deleteTransaction(tx)
                showTxSheet = false
                editingTx = null
                scope.launch {
                    val res = snackbarHostState.showSnackbar(
                        message = "Record deleted",
                        actionLabel = "Undo",
                        duration = SnackbarDuration.Short,
                    )
                    if (res == SnackbarResult.ActionPerformed) viewModel.undoDeleteTransaction()
                    else viewModel.clearLastDeleted()
                }
            },
            onQuickAddCategory = { t ->
                newCategoryInitialType = t
                editingCategory = null
                showCategoryDialog = true
            },
        )
    }

    if (showAccountDialog) {
        val current = editingAccount
        AccountEditorDialog(
            existing = current,
            nextSortOrder = state.accounts.size,
            currencySymbol = state.settings.currencySymbol,
            canDelete = current != null && !current.isSystem && state.accounts.size > 1,
            onDismiss = {
                showAccountDialog = false
                editingAccount = null
            },
            onSave = { name, iconKey, colorHex, initialBal ->
                viewModel.saveAccount(
                    id = current?.id,
                    name = name,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    initialBalancePaise = initialBal,
                    isSystem = current?.isSystem ?: false,
                    sortOrder = current?.sortOrder ?: state.accounts.size,
                )
                showAccountDialog = false
                editingAccount = null
            },
            onDelete = {
                if (current != null) {
                    viewModel.deleteAccount(current.id) { ok ->
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                if (ok) "Deleted account \"${current.name}\"."
                                else "Cannot delete an account that still has transactions.",
                            )
                        }
                    }
                }
                showAccountDialog = false
                editingAccount = null
            },
        )
    }

    if (showCategoriesListDialog) {
        AlertDialog(
            onDismissRequest = { showCategoriesListDialog = false },
            containerColor = colors.canvas,
            title = { Text("Expense & Income Categories", style = MaterialTheme.typography.titleLarge, color = colors.ink) },
            text = {
                LazyColumn(
                    modifier = Modifier.height(340.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(state.categories, key = { "mcat_${it.id}" }) { cat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.surface)
                                .border(1.2.dp, colors.border, RoundedCornerShape(12.dp))
                                .clickable {
                                    editingCategory = cat
                                    showCategoryDialog = true
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconContainer(
                                icon = MarakalleIcons.forCategory(cat.iconKey),
                                backgroundColor = categoryColor(cat.colorHex),
                                size = 30.dp,
                                iconSize = 15.dp,
                                cornerRadius = 8.dp,
                            )
                            Text(cat.name, style = MaterialTheme.typography.titleSmall, color = colors.ink, modifier = Modifier.weight(1f))
                            NeoBadge(
                                text = if (cat.type == TransactionType.EXPENSE) "EXP" else "INC",
                                backgroundColor = if (cat.type == TransactionType.EXPENSE) colors.surfacePeach else colors.surfaceMint,
                                contentColor = colors.ink,
                                borderColor = colors.divider,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        editingCategory = null
                        newCategoryInitialType = TransactionType.EXPENSE
                        showCategoryDialog = true
                    },
                ) {
                    Text("+ New", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCategoriesListDialog = false }) {
                    Text("Close", color = colors.inkMuted)
                }
            },
        )
    }

    if (showCategoryDialog) {
        val current = editingCategory
        CategoryEditorDialog(
            initialType = newCategoryInitialType,
            existing = current,
            currencySymbol = state.settings.currencySymbol,
            onDismiss = {
                showCategoryDialog = false
                editingCategory = null
            },
            onSave = { name, type, iconKey, colorHex, budget ->
                viewModel.saveCategory(
                    id = current?.id,
                    name = name,
                    type = type,
                    iconKey = iconKey,
                    colorHex = colorHex,
                    budgetPaise = budget,
                    isSystem = current?.isSystem ?: false,
                    sortOrder = current?.sortOrder ?: state.categories.size,
                )
                showCategoryDialog = false
                editingCategory = null
            },
            onDelete = {
                if (current != null) viewModel.deleteCategory(current.id)
                showCategoryDialog = false
                editingCategory = null
            },
        )
    }

    budgetDialogTarget?.let { (targetKey, row) ->
        BudgetAmountDialog(
            title = if (targetKey == "overall") "Overall Monthly Budget" else "${row?.category?.name ?: "Category"} Budget",
            currencySymbol = state.settings.currencySymbol,
            currentPaise = if (targetKey == "overall") state.settings.monthlyBudgetPaise else (row?.budgetPaise ?: 0L),
            onDismiss = { budgetDialogTarget = null },
            onSave = { paise ->
                if (targetKey == "overall") viewModel.setMonthlyOverallBudget(paise)
                else viewModel.setCategoryBudget(targetKey, paise.takeIf { it > 0L })
                budgetDialogTarget = null
            },
        )
    }

    if (showPrefsDialog) {
        MoneyPrefsDialog(
            settings = state.settings,
            onDismiss = { showPrefsDialog = false },
            onCurrencySelect = viewModel::setCurrencySymbol,
            onShowDecimalsChange = viewModel::setShowDecimals,
            onManageCategories = { showCategoriesListDialog = true },
        )
    }
}

@Composable
private fun SummaryMiniCol(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MarakalleTheme.colors.inkMuted)
        Spacer(Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ComparisonBar(
    label: String,
    amountPaise: Long,
    fraction: Float,
    color: Color,
    settings: com.marakalle.app.domain.AppSettings,
) {
    val colors = MarakalleTheme.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = colors.ink)
            Text(
                MoneyFormatter.format(amountPaise, settings.currencySymbol, settings.showDecimals),
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(CircleShape)
                .background(colors.surfaceMuted)
                .border(1.2.dp, colors.border, CircleShape),
        ) {
            if (amountPaise > 0L) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.04f, 1f))
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(color),
                )
            }
        }
    }
}
