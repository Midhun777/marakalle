package com.marakalle.app.ui.money

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.marakalle.app.core.designsystem.IconContainer
import com.marakalle.app.core.designsystem.MarakalleIcons
import com.marakalle.app.core.designsystem.MarakalleTheme
import com.marakalle.app.core.designsystem.NeoButton
import com.marakalle.app.core.designsystem.NeoDatePickerDialog
import com.marakalle.app.core.designsystem.NeoFilterPill
import com.marakalle.app.core.designsystem.NeoSwitch
import com.marakalle.app.core.designsystem.NeoTextField
import com.marakalle.app.core.designsystem.NeoTimePickerDialog
import com.marakalle.app.core.designsystem.categoryColor
import com.marakalle.app.core.designsystem.readableInkOn
import com.marakalle.app.domain.AppSettings
import com.marakalle.app.domain.DateTimeFormatters
import com.marakalle.app.domain.ExpenseAccount
import com.marakalle.app.domain.ExpenseCategory
import com.marakalle.app.domain.ExpenseDefaults
import com.marakalle.app.domain.ExpenseTransaction
import com.marakalle.app.domain.MoneyFormatter
import com.marakalle.app.domain.TransactionType
import java.time.LocalDate
import java.time.LocalTime
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    existing: ExpenseTransaction?,
    accounts: List<ExpenseAccount>,
    categories: List<ExpenseCategory>,
    settings: AppSettings,
    onDismiss: () -> Unit,
    onSave: (ExpenseTransaction) -> Unit,
    onDelete: ((ExpenseTransaction) -> Unit)? = null,
    onQuickAddCategory: (TransactionType) -> Unit,
) {
    val colors = MarakalleTheme.colors
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var txType by remember(existing) { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var amountText by remember(existing) {
        mutableStateOf(
            if (existing != null) {
                val maj = existing.amountPaise / 100
                val min = existing.amountPaise % 100
                if (min == 0L) maj.toString() else String.format(Locale.ENGLISH, "%d.%02d", maj, min)
            } else "",
        )
    }
    var accountId by remember(existing, accounts) {
        mutableStateOf(existing?.accountId ?: accounts.firstOrNull()?.id ?: ExpenseDefaults.ACCOUNT_CASH_ID)
    }
    var toAccountId by remember(existing, accounts) {
        mutableStateOf(
            existing?.toAccountId
                ?: accounts.firstOrNull { it.id != accountId }?.id
                ?: accounts.firstOrNull()?.id,
        )
    }
    val typeCategories = remember(categories, txType) {
        categories.filter { it.type == txType }
    }
    var categoryId by remember(existing, txType, typeCategories) {
        val currentValid = typeCategories.any { it.id == existing?.categoryId }
        mutableStateOf(
            if (currentValid) existing?.categoryId
            else typeCategories.firstOrNull()?.id,
        )
    }
    var date by remember(existing) { mutableStateOf(existing?.date ?: LocalDate.now()) }
    var time by remember(existing) { mutableStateOf(existing?.time ?: LocalTime.now()) }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.canvas,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (existing == null) "Add Record" else "Edit Record",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
            )

            // Type Toggle
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { t ->
                    val col = when (t) {
                        TransactionType.EXPENSE -> colors.berry
                        TransactionType.INCOME -> colors.teal
                        TransactionType.TRANSFER -> colors.cobalt
                    }
                    NeoFilterPill(
                        label = t.label,
                        selected = txType == t,
                        selectedColor = col,
                        onClick = {
                            txType = t
                            if (t != TransactionType.TRANSFER) {
                                categoryId = categories.firstOrNull { it.type == t }?.id
                            } else if (toAccountId == accountId) {
                                toAccountId = accounts.firstOrNull { it.id != accountId }?.id
                            }
                            errorMsg = null
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Amount + quick increment chips
            NeoTextField(
                value = amountText,
                onValueChange = {
                    amountText = it
                    errorMsg = null
                },
                label = "Amount (${settings.currencySymbol}) · supports 120+45",
                placeholder = "0.00",
                isError = errorMsg != null,
                errorMessage = errorMsg,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(50, 100, 500, 1000).forEach { add ->
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                val current = MoneyFormatter.parseToPaise(amountText) ?: 0L
                                val next = current + add * 100L
                                val maj = next / 100
                                val min = next % 100
                                amountText = if (min == 0L) maj.toString() else String.format(Locale.ENGLISH, "%d.%02d", maj, min)
                                errorMsg = null
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = colors.surfaceButter,
                        border = BorderStroke(1.2.dp, colors.border),
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "+$add",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.ink,
                            )
                        }
                    }
                }
            }

            // Accounts
            Column {
                Text(
                    text = if (txType == TransactionType.TRANSFER) "FROM ACCOUNT" else "ACCOUNT",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.inkMuted,
                    modifier = Modifier.padding(bottom = 6.dp, start = 2.dp),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    accounts.forEach { acc ->
                        NeoFilterPill(
                            label = acc.name,
                            selected = accountId == acc.id,
                            selectedColor = categoryColor(acc.colorHex),
                            leadingIcon = MarakalleIcons.forCategory(acc.iconKey),
                            onClick = {
                                accountId = acc.id
                                if (toAccountId == acc.id) {
                                    toAccountId = accounts.firstOrNull { it.id != acc.id }?.id
                                }
                            },
                        )
                    }
                }
            }

            if (txType == TransactionType.TRANSFER) {
                Column {
                    Text(
                        text = "TO ACCOUNT",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.inkMuted,
                        modifier = Modifier.padding(bottom = 6.dp, start = 2.dp),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        accounts.filter { it.id != accountId }.forEach { acc ->
                            NeoFilterPill(
                                label = acc.name,
                                selected = toAccountId == acc.id,
                                selectedColor = categoryColor(acc.colorHex),
                                leadingIcon = MarakalleIcons.forCategory(acc.iconKey),
                                onClick = { toAccountId = acc.id },
                            )
                        }
                    }
                }
            } else {
                // Category Grid
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp, start = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CATEGORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.inkMuted,
                        )
                        Text(
                            text = "+ New category",
                            style = MaterialTheme.typography.labelSmall,
                            color = colors.vermilionDeep,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onQuickAddCategory(txType) }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        typeCategories.forEach { cat ->
                            val selected = categoryId == cat.id
                            val fill = categoryColor(cat.colorHex)
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { categoryId = cat.id },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) fill else colors.surface,
                                border = BorderStroke(if (selected) 1.8.dp else 1.2.dp, if (selected) Color(0xFF18171B) else colors.border),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        painter = painterResource(MarakalleIcons.forCategory(cat.iconKey)),
                                        contentDescription = null,
                                        tint = if (selected) readableInkOn(fill) else fill,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        text = cat.name,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (selected) readableInkOn(fill) else colors.ink,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Date + Time
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NeoFilterPill(
                    label = DateTimeFormatters.formatDueDate(date),
                    selected = false,
                    leadingIcon = MarakalleIcons.Calendar,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f),
                )
                NeoFilterPill(
                    label = DateTimeFormatters.formatTime(time, settings.use24HourClock),
                    selected = false,
                    leadingIcon = MarakalleIcons.Clock,
                    onClick = { showTimePicker = true },
                    modifier = Modifier.weight(1f),
                )
            }

            NeoTextField(
                value = note,
                onValueChange = { note = it },
                label = "Note (optional)",
                placeholder = "e.g., Lunch, petrol, rent...",
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (existing != null && onDelete != null) {
                    NeoButton(
                        text = "Delete",
                        onClick = { onDelete(existing) },
                        containerColor = colors.surfacePeach,
                        contentColor = colors.berry,
                        borderColor = colors.berry,
                        leadingIcon = MarakalleIcons.Delete,
                        shadowOffset = 0.dp,
                        modifier = Modifier.weight(0.45f),
                    )
                }
                NeoButton(
                    text = if (existing == null) "Save" else "Update",
                    onClick = {
                        val paise = MoneyFormatter.parseToPaise(amountText)
                        if (paise == null || paise <= 0L) {
                            errorMsg = "Enter a valid positive amount."
                            return@NeoButton
                        }
                        if (txType == TransactionType.TRANSFER && (toAccountId == null || toAccountId == accountId)) {
                            errorMsg = "Choose two different accounts for transfer."
                            return@NeoButton
                        }
                        onSave(
                            ExpenseTransaction(
                                id = existing?.id ?: 0L,
                                type = txType,
                                amountPaise = paise,
                                accountId = accountId,
                                toAccountId = if (txType == TransactionType.TRANSFER) toAccountId else null,
                                categoryId = if (txType == TransactionType.TRANSFER) null else categoryId,
                                dateEpochDay = date.toEpochDay(),
                                timeHour = time.hour,
                                timeMinute = time.minute,
                                note = note.trim(),
                                createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                            ),
                        )
                    },
                    containerColor = colors.ctaDark,
                    contentColor = colors.onCtaDark,
                    leadingIcon = MarakalleIcons.Check,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }

    if (showDatePicker) {
        NeoDatePickerDialog(
            initialDate = date,
            onDismiss = { showDatePicker = false },
            onConfirm = {
                date = it
                showDatePicker = false
            },
        )
    }
    if (showTimePicker) {
        NeoTimePickerDialog(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = settings.use24HourClock,
            onDismiss = { showTimePicker = false },
            onConfirm = { h, m ->
                time = LocalTime.of(h, m)
                showTimePicker = false
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountEditorDialog(
    existing: ExpenseAccount?,
    nextSortOrder: Int,
    currencySymbol: String,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (name: String, iconKey: String, colorHex: Long, initialBalancePaise: Long) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "cash") }
    var colorHex by remember(existing) { mutableStateOf(existing?.colorHex ?: ExpenseDefaults.swatchColors.first()) }
    var balanceText by remember(existing) {
        mutableStateOf(
            if (existing != null && existing.initialBalancePaise != 0L) {
                String.format(Locale.ENGLISH, "%.2f", existing.initialBalancePaise / 100.0)
            } else "",
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.canvas,
        title = {
            Text(
                text = if (existing == null) "New Account" else "Edit Account",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                NeoTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = "Account name",
                    placeholder = "e.g., UPI, Wallet, HDFC...",
                    isError = error != null,
                    errorMessage = error,
                )
                NeoTextField(
                    value = balanceText,
                    onValueChange = { balanceText = it },
                    label = "Starting balance ($currencySymbol)",
                    placeholder = "0.00",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                Text("ICON", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseDefaults.accountIconChoices.forEach { key ->
                        val active = iconKey == key
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) categoryColor(colorHex) else colors.surface)
                                .border(if (active) 1.8.dp else 1.2.dp, colors.borderStrong, RoundedCornerShape(10.dp))
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(MarakalleIcons.forCategory(key)),
                                contentDescription = key,
                                tint = if (active) readableInkOn(categoryColor(colorHex)) else colors.ink,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
                Text("COLOR", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseDefaults.swatchColors.forEach { hex ->
                        val active = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(categoryColor(hex))
                                .border(if (active) 2.5.dp else 1.2.dp, Color(0xFF18171B), CircleShape)
                                .clickable { colorHex = hex },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Enter an account name."
                        return@TextButton
                    }
                    val bal = MoneyFormatter.parseSignedToPaise(balanceText) ?: 0L
                    onSave(name.trim(), iconKey, colorHex, bal)
                },
            ) {
                Text("Save", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            Row {
                if (existing != null && canDelete && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = colors.berry)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryEditorDialog(
    initialType: TransactionType,
    existing: ExpenseCategory?,
    currencySymbol: String,
    onDismiss: () -> Unit,
    onSave: (name: String, type: TransactionType, iconKey: String, colorHex: Long, budgetPaise: Long?) -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    val colors = MarakalleTheme.colors
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var type by remember(existing, initialType) { mutableStateOf(existing?.type ?: initialType) }
    var iconKey by remember(existing) { mutableStateOf(existing?.iconKey ?: "tag") }
    var colorHex by remember(existing) { mutableStateOf(existing?.colorHex ?: ExpenseDefaults.swatchColors.first()) }
    var budgetText by remember(existing) {
        mutableStateOf(
            existing?.monthlyBudgetPaise?.let { String.format(Locale.ENGLISH, "%.0f", it / 100.0) } ?: "",
        )
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.canvas,
        title = {
            Text(
                text = if (existing == null) "New Category" else "Edit Category",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.ink,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { t ->
                        NeoFilterPill(
                            label = t.label,
                            selected = type == t,
                            selectedColor = if (t == TransactionType.EXPENSE) colors.berry else colors.teal,
                            onClick = { type = t },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                NeoTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        error = null
                    },
                    label = "Name",
                    placeholder = "e.g., Tea, Fuel, Rent...",
                    isError = error != null,
                    errorMessage = error,
                )
                if (type == TransactionType.EXPENSE) {
                    NeoTextField(
                        value = budgetText,
                        onValueChange = { budgetText = it },
                        label = "Monthly budget ($currencySymbol, optional)",
                        placeholder = "e.g., 5000",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    )
                }
                Text("ICON", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExpenseDefaults.categoryIconChoices.forEach { key ->
                        val active = iconKey == key
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (active) categoryColor(colorHex) else colors.surface)
                                .border(if (active) 1.8.dp else 1.2.dp, colors.borderStrong, RoundedCornerShape(9.dp))
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(MarakalleIcons.forCategory(key)),
                                contentDescription = key,
                                tint = if (active) readableInkOn(categoryColor(colorHex)) else colors.ink,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                Text("COLOR", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseDefaults.swatchColors.forEach { hex ->
                        val active = colorHex == hex
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(categoryColor(hex))
                                .border(if (active) 2.5.dp else 1.2.dp, Color(0xFF18171B), CircleShape)
                                .clickable { colorHex = hex },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.trim().isEmpty()) {
                        error = "Enter a category name."
                        return@TextButton
                    }
                    val budget = if (type == TransactionType.EXPENSE && budgetText.isNotBlank()) {
                        MoneyFormatter.parseToPaise(budgetText)
                    } else null
                    onSave(name.trim(), type, iconKey, colorHex, budget)
                },
            ) {
                Text("Save", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            Row {
                if (existing != null && !existing.isSystem && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text("Delete", color = colors.berry)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = colors.inkMuted)
                }
            }
        },
    )
}

@Composable
fun BudgetAmountDialog(
    title: String,
    currencySymbol: String,
    currentPaise: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    val colors = MarakalleTheme.colors
    var value by remember(currentPaise) {
        mutableStateOf(if (currentPaise > 0L) (currentPaise / 100L).toString() else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.canvas,
        title = { Text(title, style = MaterialTheme.typography.headlineMedium, color = colors.ink) },
        text = {
            NeoTextField(
                value = value,
                onValueChange = { value = it },
                label = "Monthly limit ($currencySymbol)",
                placeholder = "0 to remove limit",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val paise = if (value.isBlank()) 0L else (MoneyFormatter.parseToPaise(value) ?: 0L)
                    onSave(paise)
                },
            ) {
                Text("Save", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = colors.inkMuted)
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoneyPrefsDialog(
    settings: AppSettings,
    onDismiss: () -> Unit,
    onCurrencySelect: (String) -> Unit,
    onShowDecimalsChange: (Boolean) -> Unit,
    onManageCategories: () -> Unit,
) {
    val colors = MarakalleTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.canvas,
        title = { Text("Money Settings", style = MaterialTheme.typography.headlineMedium, color = colors.ink) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("CURRENCY SIGN", style = MaterialTheme.typography.labelSmall, color = colors.inkMuted)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExpenseDefaults.currencyOptions.forEach { sym ->
                        NeoFilterPill(
                            label = sym,
                            selected = settings.currencySymbol == sym,
                            selectedColor = colors.marigold,
                            onClick = { onCurrencySelect(sym) },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Show decimals", style = MaterialTheme.typography.titleSmall, color = colors.ink)
                        Text("e.g. ${settings.currencySymbol}120.50 vs ${settings.currencySymbol}120", style = MaterialTheme.typography.bodySmall, color = colors.inkMuted)
                    }
                    NeoSwitch(
                        checked = settings.showDecimals,
                        onCheckedChange = onShowDecimalsChange,
                        activeTrackColor = colors.teal,
                    )
                }
                NeoButton(
                    text = "Manage Categories",
                    onClick = {
                        onDismiss()
                        onManageCategories()
                    },
                    containerColor = colors.surfaceButter,
                    contentColor = colors.ink,
                    leadingIcon = MarakalleIcons.Tag,
                    minHeight = 44.dp,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = colors.vermilionDeep, style = MaterialTheme.typography.labelLarge)
            }
        },
    )
}
