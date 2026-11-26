package com.unicalculator.core.model

import java.math.BigDecimal

data class TaxBreakdown(
    val netBaseAmount: BigDecimal,
    val totalGstAmount: BigDecimal,
    val cgstAmount: BigDecimal,
    val sgstAmount: BigDecimal,
    val igstAmount: BigDecimal,
    val cessAmount: BigDecimal,
    val grossFinalAmount: BigDecimal,
    val ratePercentage: BigDecimal,
    val isInterState: Boolean = false,
    val isReverseGst: Boolean = false
)

enum class CalculationType {
    STANDARD_MATH,
    GST_FORWARD,
    GST_REVERSE,
    CASH_TALLY,
    MARGIN_MARKUP,
    DISCOUNT_STACK,
    LOAN_EMI,
    TOOLS_CONVERTER,
    BMI_CALCULATOR,
    DATE_AGE
}

data class DenominationItem(
    val faceValue: Int,
    val count: Int = 0,
    val isCoin: Boolean = false
) {
    val subtotal: BigDecimal
        get() = BigDecimal(faceValue).multiply(BigDecimal(count))
}

data class CashTallyState(
    val denominations: List<DenominationItem> = defaultDenominations(),
    val customCoinsAmount: BigDecimal = BigDecimal.ZERO,
    val shopName: String = "",
    val tallyTitle: String = "",
    val expectedAmount: BigDecimal? = null
) {
    val totalNotesCount: Int
        get() = denominations.filter { !it.isCoin }.sumOf { it.count }

    val totalCoinsCount: Int
        get() = denominations.filter { it.isCoin }.sumOf { it.count }

    val grandTotal: BigDecimal
        get() = denominations.fold(BigDecimal.ZERO) { acc, item -> acc.add(item.subtotal) }
            .add(customCoinsAmount)

    companion object {
        fun defaultDenominations(): List<DenominationItem> = listOf(
            DenominationItem(500),
            DenominationItem(200),
            DenominationItem(100),
            DenominationItem(50),
            DenominationItem(20, isCoin = false),
            DenominationItem(10, isCoin = false),
            DenominationItem(5, isCoin = true),
            DenominationItem(2, isCoin = true),
            DenominationItem(1, isCoin = true)
        )
    }
}

data class CalculationHistoryItem(
    val id: Long = 0,
    val timestamp: Long = System.currentTimeMillis(),
    val type: CalculationType,
    val formulaExpression: String,
    val primaryResult: String,
    val netBaseAmount: String? = null,
    val totalTaxAmount: String? = null,
    val cgstAmount: String? = null,
    val sgstAmount: String? = null,
    val igstAmount: String? = null,
    val memoNote: String? = null,
    val isPinned: Boolean = false
)

data class MarginMarkupResult(
    val costPrice: BigDecimal,
    val sellingPrice: BigDecimal,
    val grossProfit: BigDecimal,
    val profitMarginPercent: BigDecimal,
    val markupPercent: BigDecimal
)

data class LoanEmiResult(
    val principalAmount: BigDecimal,
    val annualInterestRate: BigDecimal,
    val tenureMonths: Int,
    val monthlyEmi: BigDecimal,
    val totalInterest: BigDecimal,
    val totalPayment: BigDecimal
)

data class AgeCalculationResult(
    val years: Int,
    val months: Int,
    val days: Int,
    val totalDays: Long,
    val totalWeeks: Long,
    val totalHours: Long,
    val totalMinutes: Long,
    val dayOfWeekBorn: String,
    val nextBirthdayMonths: Int,
    val nextBirthdayDays: Int,
    val nextBirthdayDayOfWeek: String,
    val zodiacSign: String,
    val formattedAgeString: String = "$years Years, $months Months, $days Days"
)
