package com.unicalculator.feature.cashtally

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unicalculator.core.common.format.IndianVedicFormatter
import com.unicalculator.core.common.words.IndianCurrencyWordConverter
import com.unicalculator.core.common.words.WordsLanguage
import com.unicalculator.core.model.CashTallyState
import com.unicalculator.core.model.DenominationItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

enum class TallyMatchStatus {
    NONE,
    MATCHED,
    SHORTAGE,
    EXCESS
}

data class CashTallyUiState(
    val state: CashTallyState = CashTallyState(),
    val totalCashFormatted: String = "₹ 0.00",
    val totalNotesCount: Int = 0,
    val totalCoinsCount: Int = 0,
    val totalPacketsCount: Int = 0,
    val totalBundlesCount: Int = 0,
    val looseNotesCount: Int = 0,
    val wordsEnglishText: String = "Zero Rupees Only",
    val wordsHindiText: String = "",
    val wordsText: String = "Zero Rupees Only",
    val inHindi: Boolean = false,
    val highestDenom: Int = 0,
    val lowestDenom: Int = 0,
    val tallyTitle: String = "",
    val expectedAmountInput: String = "",
    val hasExpectedTarget: Boolean = false,
    val expectedAmountFormatted: String = "",
    val varianceFormatted: String = "",
    val tallyMatchStatus: TallyMatchStatus = TallyMatchStatus.NONE
)

data class CashTallySlipRow(
    val denomLabel: String,
    val typeLabel: String,
    val qtyLabel: String,
    val amountFormatted: String
)

data class CashTallySlipData(
    val firmName: String,
    val cashierName: String,
    val tallyTitle: String,
    val dateTimeFormatted: String,
    val rows: List<CashTallySlipRow>,
    val totalNotesCount: Int,
    val totalCoinsCount: Int,
    val totalPacketsCount: Int,
    val looseNotesCount: Int,
    val grandTotalFormatted: String,
    val hasExpectedTarget: Boolean,
    val expectedFormatted: String,
    val matchStatus: TallyMatchStatus,
    val varianceFormatted: String,
    val amountInWords: String
)

class CashTallyViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(CashTallyUiState())
    val uiState: StateFlow<CashTallyUiState> = _uiState.asStateFlow()

    private var preferences: com.unicalculator.core.common.prefs.UniCalculatorPreferences? = null

    fun setPreferences(prefs: com.unicalculator.core.common.prefs.UniCalculatorPreferences) {
        this.preferences = prefs
        viewModelScope.launch {
            prefs.wordsLanguage.collect {
                recalculateTotals()
            }
        }
        recalculateTotals()
    }

    init {
        recalculateTotals()
    }

    fun updateTallyTitle(title: String) {
        _uiState.update { current ->
            current.copy(
                tallyTitle = title,
                state = current.state.copy(tallyTitle = title)
            )
        }
    }

    fun updateExpectedAmountInput(rawInput: String) {
        val sanitized = sanitizeDecimalInput(rawInput)
        val parsed = sanitized.toBigDecimalOrNull()?.takeIf { it > BigDecimal.ZERO }
        _uiState.update { current ->
            current.copy(
                expectedAmountInput = sanitized,
                state = current.state.copy(expectedAmount = parsed)
            )
        }
        recalculateTotals()
    }

    private fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var hasDot = false
        for (ch in raw) {
            when {
                ch.isDigit() -> sb.append(ch)
                ch == '.' && !hasDot -> {
                    if (sb.isEmpty()) sb.append('0')
                    sb.append('.')
                    hasDot = true
                }
            }
        }
        return sb.toString()
    }

    fun updateCount(faceValue: Int, newCount: Int) {
        val count = newCount.coerceAtLeast(0)
        _uiState.update { current ->
            val updated = current.state.denominations.map { item ->
                if (item.faceValue == faceValue) item.copy(count = count) else item
            }
            current.copy(state = current.state.copy(denominations = updated))
        }
        recalculateTotals()
    }

    fun increment(faceValue: Int) {
        val currentItem = _uiState.value.state.denominations.firstOrNull { it.faceValue == faceValue }
        val count = (currentItem?.count ?: 0) + 1
        updateCount(faceValue, count)
    }

    fun decrement(faceValue: Int) {
        val currentItem = _uiState.value.state.denominations.firstOrNull { it.faceValue == faceValue }
        val count = ((currentItem?.count ?: 0) - 1).coerceAtLeast(0)
        updateCount(faceValue, count)
    }

    fun clearDenomination(faceValue: Int) {
        updateCount(faceValue, 0)
    }

    fun toggleCoinMode(faceValue: Int) {
        _uiState.update { current ->
            val updated = current.state.denominations.map { item ->
                if (item.faceValue == faceValue) item.copy(isCoin = !item.isCoin) else item
            }
            current.copy(state = current.state.copy(denominations = updated))
        }
        recalculateTotals()
    }

    fun addCustomDenomination(faceValue: Int) {
        if (faceValue <= 0) return
        _uiState.update { current ->
            if (current.state.denominations.any { it.faceValue == faceValue }) {
                current
            } else {
                val updated = (current.state.denominations + DenominationItem(faceValue, 0))
                    .sortedByDescending { it.faceValue }
                current.copy(state = current.state.copy(denominations = updated))
            }
        }
        recalculateTotals()
    }

    fun resetAll() {
        _uiState.update { current ->
            val cleared = current.state.denominations.map { it.copy(count = 0) }
            current.copy(
                tallyTitle = "",
                expectedAmountInput = "",
                state = current.state.copy(
                    denominations = cleared,
                    customCoinsAmount = BigDecimal.ZERO,
                    tallyTitle = "",
                    expectedAmount = null
                )
            )
        }
        recalculateTotals()
    }

    fun toggleLanguage() {
        _uiState.update { it.copy(inHindi = !it.inHindi) }
        recalculateTotals()
    }

    fun buildSlipData(): CashTallySlipData {
        val ui = _uiState.value
        val state = ui.state
        val firm = preferences?.firmName?.value?.trim()?.takeIf { it.isNotBlank() } ?: state.shopName.trim()
        val cashier = preferences?.cashierName?.value?.trim().orEmpty()
        val now = java.time.LocalDateTime.now()
        val dtFormatted = try {
            now.format(
                java.time.format.DateTimeFormatter.ofPattern("dd MMM yyyy  •  hh:mm a", java.util.Locale.ENGLISH)
            ).uppercase(java.util.Locale.ENGLISH).replace("AM", "AM").replace("PM", "PM")
        } catch (_: Exception) {
            "${java.time.LocalDate.now()}"
        }

        val rows = state.denominations.filter { it.count > 0 }.map { item ->
            CashTallySlipRow(
                denomLabel = "₹ ${item.faceValue}",
                typeLabel = if (item.isCoin) "Coin" else "Note",
                qtyLabel = "× ${item.count}",
                amountFormatted = IndianVedicFormatter.formatCurrency(item.subtotal)
            )
        }.toMutableList()

        if (state.customCoinsAmount.compareTo(BigDecimal.ZERO) > 0) {
            rows.add(
                CashTallySlipRow(
                    denomLabel = "Coins",
                    typeLabel = "Misc",
                    qtyLabel = "-",
                    amountFormatted = IndianVedicFormatter.formatCurrency(state.customCoinsAmount)
                )
            )
        }

        val wordsLang = preferences?.wordsLanguage?.value ?: WordsLanguage.ENGLISH
        val inWords = IndianCurrencyWordConverter.convert(
            state.grandTotal,
            language = wordsLang,
            includeRupeesSuffix = true
        )

        return CashTallySlipData(
            firmName = firm,
            cashierName = cashier,
            tallyTitle = state.tallyTitle.trim(),
            dateTimeFormatted = dtFormatted,
            rows = rows,
            totalNotesCount = state.totalNotesCount,
            totalCoinsCount = state.totalCoinsCount,
            totalPacketsCount = ui.totalPacketsCount,
            looseNotesCount = ui.looseNotesCount,
            grandTotalFormatted = IndianVedicFormatter.formatCurrency(state.grandTotal),
            hasExpectedTarget = ui.hasExpectedTarget,
            expectedFormatted = ui.expectedAmountFormatted,
            matchStatus = ui.tallyMatchStatus,
            varianceFormatted = ui.varianceFormatted,
            amountInWords = inWords
        )
    }

    fun generateWhatsAppSlipText(): String {
        val slip = buildSlipData()
        val sb = StringBuilder()
        if (slip.firmName.isNotBlank()) {
            sb.append("*${slip.firmName.uppercase()}*\n")
        }
        sb.append("_Cash Tally • ${slip.dateTimeFormatted.replace("  •  ", ", ")}_\n")
        if (slip.cashierName.isNotBlank()) {
            sb.append("Cashier: ${slip.cashierName}\n")
        }
        if (slip.tallyTitle.isNotBlank()) {
            sb.append("Tally For: ${slip.tallyTitle}\n")
        }
        if (slip.rows.isNotEmpty()) {
            sb.append("\n")
            slip.rows.forEach { row ->
                val typeTag = if (row.typeLabel == "Coin") " (Coin)" else ""
                sb.append("• ${row.denomLabel}$typeTag ${row.qtyLabel} = *${row.amountFormatted}*\n")
            }
        }
        sb.append("\nNotes: *${slip.totalNotesCount}* | Coins: *${slip.totalCoinsCount}*\n")
        sb.append("Gaddi: *${slip.totalPacketsCount}* | Loose: *${slip.looseNotesCount}*\n\n")
        sb.append("*GRAND TOTAL: ${slip.grandTotalFormatted}*\n")
        if (slip.hasExpectedTarget) {
            sb.append("Target: ${slip.expectedFormatted}\n")
            val statusLabel = when (slip.matchStatus) {
                TallyMatchStatus.MATCHED -> "✅ *MATCHED (₹0)*"
                TallyMatchStatus.SHORTAGE -> "⚠️ *SHORTAGE (${slip.varianceFormatted} Kam)*"
                TallyMatchStatus.EXCESS -> "➕ *EXCESS (${slip.varianceFormatted} Zyada)*"
                TallyMatchStatus.NONE -> ""
            }
            if (statusLabel.isNotEmpty()) {
                sb.append("Status: $statusLabel\n")
            }
        }
        if (slip.amountInWords.isNotBlank()) {
            sb.append("_${slip.amountInWords}_\n")
        }
        sb.append("\n_Generated via UniCalculator_")
        return sb.toString()
    }

    private fun recalculateTotals() {
        val state = _uiState.value.state
        val total = state.grandTotal
        val wordsLang = preferences?.wordsLanguage?.value ?: WordsLanguage.ENGLISH
        val words = IndianCurrencyWordConverter.convert(total, language = wordsLang, includeRupeesSuffix = true)
        val activeDenoms = state.denominations.filter { it.count > 0 }
        val highest = activeDenoms.maxOfOrNull { it.faceValue } ?: 0
        val lowest = activeDenoms.minOfOrNull { it.faceValue } ?: 0
        val totalPackets = state.denominations.sumOf { it.count / 100 }
        val totalBundles = state.denominations.sumOf { it.count / 1000 }
        val looseNotes = state.denominations.sumOf { it.count % 100 }

        val expected = state.expectedAmount
        val hasExpected = expected != null && expected > BigDecimal.ZERO
        val matchStatus: TallyMatchStatus
        val expectedFormatted: String
        val varianceFormatted: String

        if (expected != null && expected > BigDecimal.ZERO) {
            expectedFormatted = IndianVedicFormatter.formatCurrency(expected)
            val diff = total.subtract(expected)
            val cmp = diff.compareTo(BigDecimal.ZERO)
            matchStatus = when {
                cmp == 0 -> TallyMatchStatus.MATCHED
                cmp < 0 -> TallyMatchStatus.SHORTAGE
                else -> TallyMatchStatus.EXCESS
            }
            varianceFormatted = IndianVedicFormatter.formatCurrency(diff.abs())
        } else {
            expectedFormatted = ""
            varianceFormatted = ""
            matchStatus = TallyMatchStatus.NONE
        }

        _uiState.update {
            it.copy(
                totalCashFormatted = IndianVedicFormatter.formatCurrency(total),
                totalNotesCount = state.totalNotesCount,
                totalCoinsCount = state.totalCoinsCount,
                totalPacketsCount = totalPackets,
                totalBundlesCount = totalBundles,
                looseNotesCount = looseNotes,
                wordsEnglishText = words,
                wordsHindiText = "",
                wordsText = words,
                highestDenom = highest,
                lowestDenom = lowest,
                hasExpectedTarget = hasExpected,
                expectedAmountFormatted = expectedFormatted,
                varianceFormatted = varianceFormatted,
                tallyMatchStatus = matchStatus
            )
        }
    }
}
