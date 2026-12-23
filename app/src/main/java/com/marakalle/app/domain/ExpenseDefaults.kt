package com.marakalle.app.domain

import java.util.Locale
import kotlin.math.abs

object ExpenseDefaults {
    const val ACCOUNT_CASH_ID = "cash"
    const val ACCOUNT_BANK_ID = "bank"
    const val ACCOUNT_CARD_ID = "card"
    const val ACCOUNT_SAVINGS_ID = "savings"

    const val CAT_FOOD_ID = "exp_food"
    const val CAT_GROCERIES_ID = "exp_groceries"
    const val CAT_TRANSPORT_ID = "exp_transport"
    const val CAT_BILLS_ID = "exp_bills"
    const val CAT_SHOPPING_ID = "exp_shopping"
    const val CAT_HEALTH_ID = "exp_health"
    const val CAT_ENTERTAINMENT_ID = "exp_entertainment"
    const val CAT_HOME_ID = "exp_home"
    const val CAT_EXP_OTHER_ID = "exp_other"

    const val CAT_SALARY_ID = "inc_salary"
    const val CAT_FREELANCE_ID = "inc_freelance"
    const val CAT_BUSINESS_ID = "inc_business"
    const val CAT_GIFT_ID = "inc_gift"
    const val CAT_INTEREST_ID = "inc_interest"
    const val CAT_INC_OTHER_ID = "inc_other"

    val currencyOptions = listOf("₹", "$", "€", "£", "AED", "SAR", "¥", "RM")

    val accounts: List<ExpenseAccount> = listOf(
        ExpenseAccount(ACCOUNT_CASH_ID, "Cash", "cash", 0xFFF6C324, 0L, 0, true),
        ExpenseAccount(ACCOUNT_BANK_ID, "Bank", "bank", 0xFF2854D8, 0L, 1, true),
        ExpenseAccount(ACCOUNT_CARD_ID, "Card", "card", 0xFFEE5626, 0L, 2, true),
        ExpenseAccount(ACCOUNT_SAVINGS_ID, "Savings", "savings", 0xFF07B596, 0L, 3, true),
    )

    val categories: List<ExpenseCategory> = listOf(
        // Expenses
        ExpenseCategory(CAT_FOOD_ID, "Food", TransactionType.EXPENSE, "food", 0xFFEE5626, null, 0, true),
        ExpenseCategory(CAT_GROCERIES_ID, "Groceries", TransactionType.EXPENSE, "shopping", 0xFF07B596, null, 1, true),
        ExpenseCategory(CAT_TRANSPORT_ID, "Transport", TransactionType.EXPENSE, "transport", 0xFF2854D8, null, 2, true),
        ExpenseCategory(CAT_BILLS_ID, "Bills", TransactionType.EXPENSE, "bills", 0xFFE64E6B, null, 3, true),
        ExpenseCategory(CAT_SHOPPING_ID, "Shopping", TransactionType.EXPENSE, "shopping", 0xFFF6C324, null, 4, true),
        ExpenseCategory(CAT_HEALTH_ID, "Health", TransactionType.EXPENSE, "health", 0xFF2A9D8F, null, 5, true),
        ExpenseCategory(CAT_ENTERTAINMENT_ID, "Fun", TransactionType.EXPENSE, "star", 0xFFFF8C42, null, 6, true),
        ExpenseCategory(CAT_HOME_ID, "Home", TransactionType.EXPENSE, "home", 0xFF6B5B95, null, 7, true),
        ExpenseCategory(CAT_EXP_OTHER_ID, "Other", TransactionType.EXPENSE, "tag", 0xFF7A7385, null, 8, true),
        // Income
        ExpenseCategory(CAT_SALARY_ID, "Salary", TransactionType.INCOME, "bank", 0xFF07B596, null, 10, true),
        ExpenseCategory(CAT_FREELANCE_ID, "Freelance", TransactionType.INCOME, "work", 0xFF2854D8, null, 11, true),
        ExpenseCategory(CAT_BUSINESS_ID, "Business", TransactionType.INCOME, "finance", 0xFFF6C324, null, 12, true),
        ExpenseCategory(CAT_GIFT_ID, "Gift", TransactionType.INCOME, "heart", 0xFFE64E6B, null, 13, true),
        ExpenseCategory(CAT_INTEREST_ID, "Interest", TransactionType.INCOME, "chart", 0xFF2A9D8F, null, 14, true),
        ExpenseCategory(CAT_INC_OTHER_ID, "Other", TransactionType.INCOME, "tag", 0xFF7A7385, null, 15, true),
    )

    val accountIconChoices = listOf("cash", "bank", "card", "savings", "finance")
    val categoryIconChoices = listOf("food", "shopping", "transport", "bills", "health", "home", "work", "study", "family", "star", "heart", "bank", "finance", "tag")
    val swatchColors = listOf(
        0xFFEE5626L, 0xFF07B596L, 0xFF2854D8L, 0xFFF6C324L,
        0xFFE64E6BL, 0xFFFF8C42L, 0xFF2A9D8FL, 0xFF6B5B95L, 0xFF7A7385L,
    )
}

object MoneyFormatter {
    fun format(
        amountPaise: Long,
        symbol: String = AppSettings.DEFAULT_CURRENCY_SYMBOL,
        showDecimals: Boolean = true,
        signed: Boolean = false,
    ): String {
        val isNeg = amountPaise < 0L
        val absVal = abs(amountPaise)
        val major = absVal / 100L
        val minor = absVal % 100L
        val grouped = formatGrouped(major, symbol == "₹")
        val prefix = when {
            isNeg -> "-"
            signed && amountPaise > 0L -> "+"
            else -> ""
        }
        val spacer = if (symbol.length > 1) " " else ""
        return if (showDecimals && minor > 0L) {
            "$prefix$symbol$spacer$grouped.${String.format(Locale.ENGLISH, "%02d", minor)}"
        } else if (showDecimals) {
            "$prefix$symbol$spacer$grouped.00"
        } else {
            "$prefix$symbol$spacer$grouped"
        }
    }

    fun formatCompact(
        amountPaise: Long,
        symbol: String = AppSettings.DEFAULT_CURRENCY_SYMBOL,
        showDecimals: Boolean = false,
    ): String {
        val absVal = abs(amountPaise)
        val isNeg = amountPaise < 0L
        val minor = absVal % 100L
        return format(
            amountPaise = if (isNeg) -absVal else absVal,
            symbol = symbol,
            showDecimals = showDecimals || minor != 0L,
        )
    }

    fun parseToPaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return null
        // Support simple addition expression like "120+45.5"
        val parts = cleaned.split("+")
        var total = 0L
        for (part in parts) {
            val token = part.trim()
            if (token.isEmpty()) return null
            val decimal = token.toBigDecimalOrNull() ?: return null
            if (decimal.signum() < 0) return null
            val paise = decimal.movePointRight(2)
                .setScale(0, java.math.RoundingMode.HALF_UP)
                .toLong()
            total += paise
        }
        return if (total > 0L) total else null
    }

    fun parseSignedToPaise(raw: String): Long? {
        val cleaned = raw.trim().replace(",", "").replace(" ", "")
        if (cleaned.isEmpty()) return 0L
        val isNeg = cleaned.startsWith("-")
        val body = if (isNeg) cleaned.substring(1) else cleaned
        val decimal = body.toBigDecimalOrNull() ?: return null
        val paise = decimal.movePointRight(2)
            .setScale(0, java.math.RoundingMode.HALF_UP)
            .toLong()
        return if (isNeg) -paise else paise
    }

    private fun formatGrouped(value: Long, indianStyle: Boolean): String {
        val s = value.toString()
        if (s.length <= 3) return s
        if (!indianStyle) {
            return s.reversed().chunked(3).joinToString(",").reversed()
        }
        // Indian grouping: 12,34,567
        val last3 = s.takeLast(3)
        val rest = s.dropLast(3)
        val restGrouped = rest.reversed().chunked(2).joinToString(",").reversed()
        return "$restGrouped,$last3"
    }
}

object ExpenseCalculator {
    fun accountBalancePaise(
        account: ExpenseAccount,
        transactions: List<ExpenseTransaction>,
    ): Long {
        var balance = account.initialBalancePaise
        for (tx in transactions) {
            when (tx.type) {
                TransactionType.INCOME -> if (tx.accountId == account.id) balance += tx.amountPaise
                TransactionType.EXPENSE -> if (tx.accountId == account.id) balance -= tx.amountPaise
                TransactionType.TRANSFER -> {
                    if (tx.accountId == account.id) balance -= tx.amountPaise
                    if (tx.toAccountId == account.id) balance += tx.amountPaise
                }
            }
        }
        return balance
    }

    fun totalSpentForMonth(
        transactions: List<ExpenseTransaction>,
        startEpochDay: Long,
        endEpochDay: Long,
        categoryId: String? = null,
    ): Long = transactions.sumOf { tx ->
        if (tx.type == TransactionType.EXPENSE &&
            tx.dateEpochDay in startEpochDay..endEpochDay &&
            (categoryId == null || tx.categoryId == categoryId)
        ) tx.amountPaise else 0L
    }

    fun totalIncomeForMonth(
        transactions: List<ExpenseTransaction>,
        startEpochDay: Long,
        endEpochDay: Long,
    ): Long = transactions.sumOf { tx ->
        if (tx.type == TransactionType.INCOME && tx.dateEpochDay in startEpochDay..endEpochDay) {
            tx.amountPaise
        } else 0L
    }
}
