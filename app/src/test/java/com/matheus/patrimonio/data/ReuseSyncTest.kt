package com.matheus.patrimonio.data

import com.matheus.patrimonio.domain.ItemInfo
import com.matheus.patrimonio.domain.ItemRef
import com.matheus.patrimonio.domain.SyncData
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ReuseSyncTest {
    private val today = LocalDate.parse("2026-12-22")
    private val start = LocalDate.parse("2026-06-01")
    private val refs = listOf(ItemRef("a"), ItemRef("b"))
    private val saved = SyncData(
        fetchedAt = "2026-12-22T12:00:00Z",
        windowStart = "2026-06-01",
        items = listOf(ItemInfo("a", "Nubank", "UPDATED", "t1"), ItemInfo("b", "Inter", "UPDATED", "t2")),
        complete = true,
        cardPayments = emptyList(),
    )
    private val a = PItem("a", "UPDATED", lastUpdatedAt = "t1")
    private val b = PItem("b", "UPDATED", lastUpdatedAt = "t2")

    @Test fun reusesSameDayCompleteSync() {
        assertTrue(SyncService.canReuse(saved, refs, start, today))
    }

    @Test fun downloadsWhenSavedDataDoesNotFit() {
        assertFalse(SyncService.canReuse(saved.copy(complete = false), refs, start, today))
        // Salva por versão antiga, sem os pagamentos de fatura
        assertFalse(SyncService.canReuse(saved.copy(cardPayments = null), refs, start, today))
        assertFalse(SyncService.canReuse(saved, refs + ItemRef("c"), start, today))
        assertFalse(SyncService.canReuse(saved, refs, LocalDate.parse("2026-07-01"), today))
        assertFalse(SyncService.canReuse(saved, refs, start, LocalDate.parse("2026-12-23")))
    }

    @Test fun dayIsCountedInBrazil() {
        // 01:00 UTC do dia 23 ainda é dia 22 em São Paulo
        assertTrue(SyncService.canReuse(saved.copy(fetchedAt = "2026-12-23T01:00:00Z"), refs, start, today))
    }

    @Test fun nothingNewOnlyWhenEveryBankIsTheSame() {
        assertTrue(SyncService.nothingNew(saved, listOf(a, b)))
        assertFalse(SyncService.nothingNew(saved, listOf(a, b.copy(lastUpdatedAt = "t3"))))
        assertFalse(SyncService.nothingNew(saved, listOf(a, b.copy(status = "LOGIN_ERROR"))))
        assertFalse(SyncService.nothingNew(saved, listOf(a, null)))
    }

    @Test fun missingDateCountsAsNew() {
        val noDate = saved.copy(items = listOf(ItemInfo("a", "Nubank", "UPDATED", null)))
        assertFalse(SyncService.nothingNew(noDate, listOf(a.copy(lastUpdatedAt = null))))
    }
}
