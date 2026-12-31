package org.fossify.math.data

import org.fossify.math.domain.AngleUnit
import org.fossify.math.models.History
import org.fossify.math.models.expressionForReuse
import org.fossify.math.models.resultForReuse
import org.fossify.math.models.trigAngleUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LegacyHistoryTest {
    @Test
    fun ambiguousLegacyNumbersRequireExplicitEditing() {
        val item = History(1, "1,000+25", "1,025", 1)
        assertNull(item.expressionForReuse())
        assertNull(item.resultForReuse())
    }

    @Test
    fun unambiguousLegacyCalculationsRemainReusable() {
        val item = History(1, "2,5+2", "4,5", 1)
        assertEquals("2.5+2", item.expressionForReuse())
        assertEquals("4.5", item.resultForReuse())
        assertEquals("100+25", item.copy(formula = "100+25").expressionForReuse())
        assertEquals("1234", item.copy(result = "1’234").resultForReuse())
        assertEquals("100000", item.copy(result = "1,00,000").resultForReuse())
        assertEquals("١٢.٥", item.copy(result = "١٢٫٥").resultForReuse())
    }

    @Test
    fun canonicalHistoryKeepsItsOriginalMeaning() {
        val item = History(1, "1.000+0.025", "1.025", 1, AngleUnit.DEGREES)
        assertEquals("1.000+0.025", item.expressionForReuse())
        assertEquals("1.025", item.resultForReuse())
        assertNull(item.trigAngleUnit)
        assertNull(item.copy(formula = "sinh(30)").trigAngleUnit)
        assertEquals(AngleUnit.DEGREES, item.copy(formula = "sin⁻¹(0.5)").trigAngleUnit)
    }
}
