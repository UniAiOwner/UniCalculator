package com.unicalculator.feature.cashtally

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CashTallyViewModelTest {

    @Test
    fun `expected amount computes MATCHED when counted equals expected`() {
        val vm = CashTallyViewModel()
        vm.updateTallyTitle("Counter Closing")
        vm.updateCount(500, 10) // 5000
        vm.updateExpectedAmountInput("5000")

        val state = vm.uiState.value
        assertTrue(state.hasExpectedTarget)
        assertEquals(TallyMatchStatus.MATCHED, state.tallyMatchStatus)
        assertEquals("Counter Closing", state.tallyTitle)
        val slip = vm.generateWhatsAppSlipText()
        assertTrue(slip.contains("Tally For: Counter Closing"))
        assertTrue(slip.contains("MATCHED"))
        assertTrue(slip.contains("Gaddi:"))
        assertFalse(slip.contains("```"))
    }

    @Test
    fun `expected amount computes SHORTAGE and EXCESS accurately`() {
        val vm = CashTallyViewModel()
        vm.updateCount(500, 9) // 4500
        vm.updateExpectedAmountInput("5000")

        assertEquals(TallyMatchStatus.SHORTAGE, vm.uiState.value.tallyMatchStatus)
        assertTrue(vm.uiState.value.varianceFormatted.contains("500"))

        vm.updateCount(500, 11) // 5500
        assertEquals(TallyMatchStatus.EXCESS, vm.uiState.value.tallyMatchStatus)
        assertTrue(vm.uiState.value.varianceFormatted.contains("500"))
    }

    @Test
    fun `resetAll clears counts, tallyTitle, and expectedAmount`() {
        val vm = CashTallyViewModel()
        vm.updateTallyTitle("Bank Deposit")
        vm.updateExpectedAmountInput("10000")
        vm.updateCount(500, 20)

        vm.resetAll()
        val state = vm.uiState.value
        assertEquals("", state.tallyTitle)
        assertEquals("", state.expectedAmountInput)
        assertFalse(state.hasExpectedTarget)
        assertEquals(TallyMatchStatus.NONE, state.tallyMatchStatus)
    }
}
