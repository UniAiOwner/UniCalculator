package com.unicalculator.feature.calculator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.unicalculator.core.common.format.IndianVedicFormatter
import com.unicalculator.core.common.words.IndianCurrencyWordConverter
import com.unicalculator.core.common.words.WordsLanguage
import com.unicalculator.core.database.LocalCalculationHistoryRepository
import com.unicalculator.core.math.ShuntingYardEvaluator
import com.unicalculator.core.model.CalculationHistoryItem
import com.unicalculator.core.model.CalculationType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.math.BigDecimal

import com.unicalculator.core.common.prefs.NumberFormatStyle
import com.unicalculator.core.common.prefs.UniCalculatorPreferences

data class CalculationTapeItem(
    val expression: String,
    val result: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class CalculatorUiState(
    val expression: String = "",
    val cursorPosition: Int = 0,
    val selectionStart: Int = -1,
    val selectionEnd: Int = -1,
    val displayResult: String = "0",
    val wordsText: String = "Zero",
    val memoryValue: BigDecimal = BigDecimal.ZERO,
    val tapeHistory: List<CalculationTapeItem> = emptyList()
)

class StandardCalculatorViewModel(
    private var historyRepository: LocalCalculationHistoryRepository? = null,
    private var preferences: UniCalculatorPreferences? = null
) : ViewModel() {
    private val _uiState = MutableStateFlow(CalculatorUiState())
    val uiState: StateFlow<CalculatorUiState> = _uiState.asStateFlow()

    fun setHistoryRepository(repo: LocalCalculationHistoryRepository) {
        this.historyRepository = repo
    }

    fun setPreferences(prefs: UniCalculatorPreferences) {
        this.preferences = prefs
        viewModelScope.launch {
            combine(
                prefs.wordsLanguage,
                prefs.showCurrencySymbol,
                prefs.numberFormat,
                prefs.decimalPrecision
            ) { _, _, _, _ -> }.collect {
                recalculateMath()
            }
        }
        recalculateMath()
    }

    private fun getIncludeCurrency(): Boolean {
        return preferences?.showCurrencySymbol?.value ?: false
    }

    private fun getWordsLanguage(): WordsLanguage {
        return preferences?.wordsLanguage?.value ?: WordsLanguage.ENGLISH
    }

    private fun getNumberFormat(): NumberFormatStyle {
        return preferences?.numberFormat?.value ?: NumberFormatStyle.INDIAN_VEDIC
    }

    private fun getDecimalPrecision(): Int {
        return preferences?.decimalPrecision?.value ?: -1
    }

    private fun getZeroDisplayResult(): String {
        return if (getIncludeCurrency()) "₹ 0" else "0"
    }

    private fun getZeroWords(): String {
        return IndianCurrencyWordConverter.convert(
            amount = BigDecimal.ZERO,
            language = getWordsLanguage(),
            includeRupeesSuffix = getIncludeCurrency()
        )
    }

    private var currentRawInput = StringBuilder()
    private var currentCursorPos = 0
    private var isJustCalculated = false

    fun onSetCursorPosition(pos: Int) {
        val clamped = pos.coerceIn(0, currentRawInput.length)
        currentCursorPos = clamped
        _uiState.update {
            it.copy(
                cursorPosition = clamped,
                selectionStart = -1,
                selectionEnd = -1
            )
        }
    }

    fun onSelectRange(start: Int, end: Int) {
        val s = start.coerceIn(0, currentRawInput.length)
        val e = end.coerceIn(0, currentRawInput.length)
        if (s < e) {
            currentCursorPos = e
            _uiState.update {
                it.copy(
                    cursorPosition = e,
                    selectionStart = s,
                    selectionEnd = e
                )
            }
        } else {
            onSetCursorPosition(s)
        }
    }

    fun onDigit(digit: String) {
        if (isJustCalculated) {
            isJustCalculated = false
            currentRawInput.clear()
            currentCursorPos = 0
            if (digit == ".") {
                currentRawInput.append("0.")
                currentCursorPos = 2
            } else {
                currentRawInput.append(digit)
                currentCursorPos = digit.length
            }
            recalculateMath()
            return
        }

        val state = _uiState.value
        if (state.selectionStart != -1 && state.selectionEnd > state.selectionStart) {
            // Replace selected slice
            currentRawInput.delete(state.selectionStart, state.selectionEnd)
            currentCursorPos = state.selectionStart
            _uiState.update { it.copy(selectionStart = -1, selectionEnd = -1) }
        }

        if (digit == ".") {
            val current = currentRawInput.toString()
            // Check current token around cursor
            val beforeCursor = current.substring(0, currentCursorPos)
            val afterCursor = current.substring(currentCursorPos)
            val tokenBefore = beforeCursor.split(Regex("""[+\-*×/÷−\s]""")).lastOrNull() ?: ""
            val tokenAfter = afterCursor.split(Regex("""[+\-*×/÷−\s]""")).firstOrNull() ?: ""
            if (tokenBefore.contains(".") || tokenAfter.contains(".")) {
                return // Prevent duplicate dot in operand
            }
            if (currentRawInput.isEmpty() || currentCursorPos == 0 || beforeCursor.endsWith(" ")) {
                currentRawInput.insert(currentCursorPos, "0.")
                currentCursorPos += 2
                recalculateMath()
                return
            }
        }

        if (currentRawInput.toString() == "0" && digit != ".") {
            currentRawInput.clear()
            currentCursorPos = 0
        }

        val insertIndex = currentCursorPos.coerceIn(0, currentRawInput.length)
        currentRawInput.insert(insertIndex, digit)
        currentCursorPos = insertIndex + digit.length
        recalculateMath()
    }

    fun onOperator(op: String) {
        if (currentRawInput.isEmpty()) {
            val formattedOp = " $op "
            currentRawInput.append("0").append(formattedOp)
            currentCursorPos = currentRawInput.length
            _uiState.update {
                it.copy(
                    expression = currentRawInput.toString(),
                    cursorPosition = currentCursorPos
                )
            }
            return
        }
        isJustCalculated = false
        val state = _uiState.value
        if (state.selectionStart != -1 && state.selectionEnd > state.selectionStart) {
            currentRawInput.delete(state.selectionStart, state.selectionEnd)
            currentCursorPos = state.selectionStart
            _uiState.update { it.copy(selectionStart = -1, selectionEnd = -1) }
        }

        val insertIndex = currentCursorPos.coerceIn(0, currentRawInput.length)
        val formattedOp = " $op "

        // If cursor is right after an operator or inside whitespace padding, replace the operator
        val text = currentRawInput.toString()
        val before = text.substring(0, insertIndex)
        val after = text.substring(insertIndex)

        val opBeforeRegex = Regex("""\s*[+\-*×/÷−]\s*$""")
        val matchBefore = opBeforeRegex.find(before)

        if (matchBefore != null) {
            val strippedBefore = before.substring(0, matchBefore.range.first)
            currentRawInput = StringBuilder(strippedBefore).append(formattedOp).append(after)
            currentCursorPos = (strippedBefore + formattedOp).length
        } else {
            currentRawInput.insert(insertIndex, formattedOp)
            currentCursorPos = insertIndex + formattedOp.length
        }

        _uiState.update {
            it.copy(
                expression = currentRawInput.toString(),
                cursorPosition = currentCursorPos
            )
        }
    }

    fun onDelete() {
        if (isJustCalculated) {
            isJustCalculated = false
            onClear()
            return
        }

        val state = _uiState.value
        if (state.selectionStart != -1 && state.selectionEnd > state.selectionStart) {
            currentRawInput.delete(state.selectionStart, state.selectionEnd)
            currentCursorPos = state.selectionStart
            _uiState.update {
                it.copy(
                    selectionStart = -1,
                    selectionEnd = -1,
                    cursorPosition = currentCursorPos
                )
            }
            recalculateMath()
            return
        }

        if (currentCursorPos > 0 && currentRawInput.isNotEmpty()) {
            val text = currentRawInput.toString()
            val before = text.substring(0, currentCursorPos)
            val after = text.substring(currentCursorPos)

            // Check if cursor is right after an operator like " + "
            val opBlockRegex = Regex("""\s*[+\-*×/÷−]\s*$""")
            val match = opBlockRegex.find(before)
            if (match != null && match.range.last == before.length - 1) {
                val newBefore = before.substring(0, match.range.first)
                currentRawInput = StringBuilder(newBefore).append(after)
                currentCursorPos = newBefore.length
            } else {
                currentRawInput.deleteCharAt(currentCursorPos - 1)
                currentCursorPos--
            }
            recalculateMath()
        }
    }

    fun onClear() {
        isJustCalculated = false
        currentRawInput.clear()
        currentCursorPos = 0
        _uiState.update {
            it.copy(
                expression = "",
                cursorPosition = 0,
                selectionStart = -1,
                selectionEnd = -1,
                displayResult = getZeroDisplayResult(),
                wordsText = getZeroWords()
            )
        }
    }

    fun onClearTape() {
        _uiState.update { it.copy(tapeHistory = emptyList()) }
    }

    fun getShareableSlip(): String {
        val lastItem = _uiState.value.tapeHistory.lastOrNull()
        val currentResult = _uiState.value.displayResult
        val words = _uiState.value.wordsText
        return if (lastItem != null) {
            "${lastItem.expression} = ${lastItem.result}\n($words)"
        } else {
            "$currentResult ($words)"
        }
    }

    fun onTapeRecall(item: CalculationTapeItem) {
        isJustCalculated = false
        val cleanNumber = item.result.replace("₹", "").replace(",", "").trim()
        currentRawInput = StringBuilder(cleanNumber)
        currentCursorPos = currentRawInput.length
        recalculateMath()
    }

    private var lastConstantOp: String? = null
    private var lastConstantOperand: String? = null

    fun onEquals() {
        try {
            val rawExpr = currentRawInput.toString().trim()
            if (rawExpr.isEmpty()) return

            if (isJustCalculated && lastConstantOp != null && lastConstantOperand != null) {
                // 🔄 Casio / Citizen Constant Arithmetic (= = = repeat)
                val prevResult = rawExpr
                val nextExpr = "$prevResult $lastConstantOp $lastConstantOperand"
                val eval = ShuntingYardEvaluator.evaluate(nextExpr)
                val showCurrency = getIncludeCurrency()
                val formatStyle = getNumberFormat()
                val precision = getDecimalPrecision()
                val formattedResult = IndianVedicFormatter.formatCurrency(
                    amount = eval,
                    includeSymbol = showCurrency,
                    showDecimalsAlways = false,
                    formatStyle = formatStyle,
                    decimalPrecision = precision
                )
                val inWords = IndianCurrencyWordConverter.convert(eval, language = getWordsLanguage(), includeRupeesSuffix = showCurrency)

                val newTapeItem = CalculationTapeItem(
                    expression = nextExpr,
                    result = formattedResult
                )

                historyRepository?.insert(
                    CalculationHistoryItem(
                        type = CalculationType.STANDARD_MATH,
                        formulaExpression = nextExpr,
                        primaryResult = formattedResult
                    )
                )

                currentRawInput = StringBuilder(eval.stripTrailingZeros().toPlainString())
                currentCursorPos = currentRawInput.length
                _uiState.update {
                    it.copy(
                        expression = "",
                        cursorPosition = 0,
                        displayResult = formattedResult,
                        wordsText = inWords,
                        tapeHistory = it.tapeHistory + newTapeItem
                    )
                }
                return
            }

            val exprToEvaluate = rawExpr.trimEnd('+', '-', '*', '/', '×', '÷', '%', ' ')
            if (exprToEvaluate.isEmpty()) return

            // Extract last operator and operand for Casio constant arithmetic buffer
            val lastOpRegex = Regex("""([+\-*×/÷−])\s*(\d+(?:\.\d+)?)\s*$""")
            val match = lastOpRegex.find(exprToEvaluate)
            if (match != null) {
                lastConstantOp = match.groupValues[1]
                lastConstantOperand = match.groupValues[2]
            } else {
                lastConstantOp = null
                lastConstantOperand = null
            }

            val showCurrency = getIncludeCurrency()
            val formatStyle = getNumberFormat()
            val precision = getDecimalPrecision()
            val eval = ShuntingYardEvaluator.evaluate(exprToEvaluate)
            val formattedResult = IndianVedicFormatter.formatCurrency(
                amount = eval,
                includeSymbol = showCurrency,
                showDecimalsAlways = false,
                formatStyle = formatStyle,
                decimalPrecision = precision
            )
            val inWords = IndianCurrencyWordConverter.convert(eval, language = getWordsLanguage(), includeRupeesSuffix = showCurrency)

            val newTapeItem = CalculationTapeItem(
                expression = exprToEvaluate,
                result = formattedResult
            )

            historyRepository?.insert(
                CalculationHistoryItem(
                    type = CalculationType.STANDARD_MATH,
                    formulaExpression = exprToEvaluate,
                    primaryResult = formattedResult
                )
            )

            currentRawInput = StringBuilder(eval.stripTrailingZeros().toPlainString())
            currentCursorPos = currentRawInput.length
            isJustCalculated = true
            _uiState.update {
                it.copy(
                    expression = "",
                    cursorPosition = 0,
                    displayResult = formattedResult,
                    wordsText = inWords,
                    tapeHistory = it.tapeHistory + newTapeItem
                )
            }
        } catch (e: ArithmeticException) {
            _uiState.update {
                it.copy(
                    displayResult = "Error",
                    wordsText = "Cannot divide by zero"
                )
            }
        } catch (_: Exception) {}
    }

    fun onPercentage() {
        try {
            if (currentRawInput.isEmpty()) return
            val raw = currentRawInput.toString().trim()
            val exprWithPercent = "$raw%"
            val showCurrency = getIncludeCurrency()
            val formatStyle = getNumberFormat()
            val precision = getDecimalPrecision()
            val eval = ShuntingYardEvaluator.evaluate(exprWithPercent)
            val formattedResult = IndianVedicFormatter.formatCurrency(
                amount = eval,
                includeSymbol = showCurrency,
                showDecimalsAlways = false,
                formatStyle = formatStyle,
                decimalPrecision = precision
            )
            val inWords = IndianCurrencyWordConverter.convert(eval, language = getWordsLanguage(), includeRupeesSuffix = showCurrency)

            val newTapeItem = CalculationTapeItem(
                expression = exprWithPercent,
                result = formattedResult
            )

            historyRepository?.insert(
                CalculationHistoryItem(
                    type = CalculationType.STANDARD_MATH,
                    formulaExpression = exprWithPercent,
                    primaryResult = formattedResult
                )
            )

            currentRawInput = StringBuilder(eval.stripTrailingZeros().toPlainString())
            currentCursorPos = currentRawInput.length
            isJustCalculated = true
            _uiState.update {
                it.copy(
                    expression = "",
                    cursorPosition = 0,
                    displayResult = formattedResult,
                    wordsText = inWords,
                    tapeHistory = it.tapeHistory + newTapeItem
                )
            }
        } catch (_: Exception) {}
    }

    fun onToggleSign() {
        if (isJustCalculated) {
            try {
                val eval = ShuntingYardEvaluator.evaluate(currentRawInput.toString())
                if (eval.compareTo(BigDecimal.ZERO) == 0) return
                val negated = eval.negate()
                val showCurrency = getIncludeCurrency()
                val formatStyle = getNumberFormat()
                val precision = getDecimalPrecision()
                val formattedResult = IndianVedicFormatter.formatCurrency(
                    amount = negated,
                    includeSymbol = showCurrency,
                    showDecimalsAlways = false,
                    formatStyle = formatStyle,
                    decimalPrecision = precision
                )
                val inWords = IndianCurrencyWordConverter.convert(negated, language = getWordsLanguage(), includeRupeesSuffix = showCurrency)
                currentRawInput = StringBuilder(negated.stripTrailingZeros().toPlainString())
                currentCursorPos = currentRawInput.length
                _uiState.update {
                    it.copy(
                        expression = "",
                        cursorPosition = 0,
                        displayResult = formattedResult,
                        wordsText = inWords
                    )
                }
            } catch (_: Exception) {}
            return
        }

        if (currentRawInput.isEmpty()) {
            currentRawInput.append("-")
            currentCursorPos = 1
            recalculateMath()
            return
        }

        val text = currentRawInput.toString()
        val singleNumberRegex = Regex("""^([+-]?\d+(?:\.\d+)?)$""")
        val singleMatch = singleNumberRegex.find(text.trim())
        if (singleMatch != null) {
            val numStr = singleMatch.groupValues[1]
            val newNumStr = if (numStr.startsWith("-")) {
                numStr.substring(1)
            } else if (numStr.startsWith("+")) {
                "-" + numStr.substring(1)
            } else {
                "-$numStr"
            }
            currentRawInput = StringBuilder(newNumStr)
            currentCursorPos = currentRawInput.length
            recalculateMath()
            return
        }

        val plusOpRegex = Regex("""\s*\+\s*(\d+(?:\.\d+)?)$""")
        val minusOpRegex = Regex("""\s*[-−]\s*(\d+(?:\.\d+)?)$""")
        if (plusOpRegex.find(text) != null) {
            currentRawInput = StringBuilder(text.replaceFirst(plusOpRegex, " - $1"))
            currentCursorPos = currentRawInput.length
            recalculateMath()
            return
        }
        if (minusOpRegex.find(text) != null) {
            currentRawInput = StringBuilder(text.replaceFirst(minusOpRegex, " + $1"))
            currentCursorPos = currentRawInput.length
            recalculateMath()
            return
        }

        val multDivRegex = Regex("""([*×/÷]\s*)(\d+(?:\.\d+)?)$""")
        val multDivMatch = multDivRegex.find(text)
        if (multDivMatch != null) {
            val opPart = multDivMatch.groupValues[1]
            val numPart = multDivMatch.groupValues[2]
            currentRawInput = StringBuilder(text.substring(0, multDivMatch.range.first) + "${opPart}-$numPart")
            currentCursorPos = currentRawInput.length
            recalculateMath()
            return
        }
    }

    fun onMemoryClear() {
        _uiState.update { it.copy(memoryValue = BigDecimal.ZERO) }
    }

    fun onMemoryRecall() {
        val mem = _uiState.value.memoryValue
        if (mem != BigDecimal.ZERO) {
            val memStr = mem.stripTrailingZeros().toPlainString()
            currentRawInput.insert(currentCursorPos, memStr)
            currentCursorPos += memStr.length
            recalculateMath()
        }
    }

    fun onMemoryAdd() {
        try {
            val eval = ShuntingYardEvaluator.evaluate(currentRawInput.toString())
            _uiState.update { it.copy(memoryValue = it.memoryValue.add(eval)) }
        } catch (_: Exception) {}
    }

    fun onMemorySubtract() {
        try {
            val eval = ShuntingYardEvaluator.evaluate(currentRawInput.toString())
            _uiState.update { it.copy(memoryValue = it.memoryValue.subtract(eval)) }
        } catch (_: Exception) {}
    }

    private fun recalculateMath() {
        try {
            val showCurrency = getIncludeCurrency()
            val formatStyle = getNumberFormat()
            val precision = getDecimalPrecision()
            if (currentRawInput.isEmpty()) {
                _uiState.update {
                    it.copy(
                        expression = "",
                        cursorPosition = 0,
                        displayResult = getZeroDisplayResult(),
                        wordsText = getZeroWords()
                    )
                }
                return
            }
            val raw = currentRawInput.toString()
            val eval = ShuntingYardEvaluator.evaluate(raw)
            var formatted = IndianVedicFormatter.formatCurrency(
                amount = eval,
                includeSymbol = showCurrency,
                showDecimalsAlways = false,
                formatStyle = formatStyle,
                decimalPrecision = precision
            )
            if (raw.endsWith(".") && !formatted.contains(".")) {
                formatted += "."
            }
            _uiState.update {
                it.copy(
                    expression = raw,
                    cursorPosition = currentCursorPos,
                    displayResult = formatted,
                    wordsText = IndianCurrencyWordConverter.convert(eval, language = getWordsLanguage(), includeRupeesSuffix = showCurrency)
                )
            }
        } catch (e: ArithmeticException) {
            _uiState.update {
                it.copy(
                    expression = currentRawInput.toString(),
                    cursorPosition = currentCursorPos,
                    displayResult = "Error",
                    wordsText = "Cannot divide by zero"
                )
            }
        } catch (_: Exception) {
            _uiState.update {
                it.copy(
                    expression = currentRawInput.toString(),
                    cursorPosition = currentCursorPos
                )
            }
        }
    }
}



