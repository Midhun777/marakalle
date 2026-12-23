package com.marakalle.app.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseAndMoneyTest {

    @Test
    fun `formats Indian rupees and USD correctly`() {
        assertEquals("₹1,23,456.50", MoneyFormatter.format(12_345_650L, "₹", true))
        assertEquals("₹1,23,456", MoneyFormatter.format(12_345_650L, "₹", false))
        assertEquals("-$1,234.00", MoneyFormatter.format(-123_400L, "$", true))
        assertEquals("+₹500.00", MoneyFormatter.format(50_000L, "₹", true, signed = true))
    }

    @Test
    fun `parses simple addition expression and decimals`() {
        assertEquals(16_550L, MoneyFormatter.parseToPaise("120 + 45.5"))
        assertEquals(25_000L, MoneyFormatter.parseToPaise("250"))
        assertEquals(-5_025L, MoneyFormatter.parseSignedToPaise("-50.25"))
        assertNull(MoneyFormatter.parseToPaise("abc"))
        assertNull(MoneyFormatter.parseToPaise("0"))
    }

    @Test
    fun `computes account balances across income expense and transfer`() {
        val cash = ExpenseAccount("cash", "Cash", "cash", 0L, initialBalancePaise = 100_000L)
        val bank = ExpenseAccount("bank", "Bank", "bank", 0L, initialBalancePaise = 500_000L)
        val txs = listOf(
            ExpenseTransaction(1, TransactionType.INCOME, 200_000L, "bank", dateEpochDay = 100),
            ExpenseTransaction(2, TransactionType.EXPENSE, 25_000L, "cash", dateEpochDay = 100),
            ExpenseTransaction(3, TransactionType.TRANSFER, 50_000L, "bank", toAccountId = "cash", dateEpochDay = 101),
        )
        assertEquals(125_000L, ExpenseCalculator.accountBalancePaise(cash, txs))
        assertEquals(650_000L, ExpenseCalculator.accountBalancePaise(bank, txs))
        assertEquals(25_000L, ExpenseCalculator.totalSpentForMonth(txs, 100, 110))
        assertEquals(200_000L, ExpenseCalculator.totalIncomeForMonth(txs, 100, 110))
    }
}
