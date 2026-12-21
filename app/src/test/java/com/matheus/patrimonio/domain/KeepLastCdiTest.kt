package com.matheus.patrimonio.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class KeepLastCdiTest {
    private val old = SyncData(fetchedAt = "2026-12-18T12:00:00Z", windowStart = "2026-06-01", cdiAnnual = 13.65, cdiDate = "2026-12-18")
    private val failed = SyncData(fetchedAt = "2026-12-21T12:00:00Z", windowStart = "2026-06-01")

    @Test fun repeatsLastCdiWhenBcbFails() {
        val s = failed.keepLastCdi(old)
        assertEquals(13.65, s.cdiAnnual!!, 0.0)
        assertEquals("2026-12-18", s.cdiDate)
    }

    @Test fun keepsFreshCdi() {
        val fresh = failed.copy(cdiAnnual = 13.4, cdiDate = "2026-12-21")
        assertEquals(fresh, fresh.keepLastCdi(old))
    }

    @Test fun oldSyncWithoutDateUsesFetchDay() {
        assertEquals("2026-12-18", failed.keepLastCdi(old.copy(cdiDate = null)).cdiDate)
    }

    @Test fun noPreviousCdiStaysManual() {
        assertNull(failed.keepLastCdi(null).cdiAnnual)
    }
}
