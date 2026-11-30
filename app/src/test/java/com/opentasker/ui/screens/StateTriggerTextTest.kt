package com.opentasker.ui.screens

import com.opentasker.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StateTriggerTextTest {
    @Test
    fun wizardTriggersReadAsSentences() {
        assertEquals(R.string.automation_battery_below to "20", stateTriggerText(batteryTrigger(20)))
        assertEquals(R.string.automation_charging_on to "", stateTriggerText(chargingTrigger(true)))
        assertEquals(R.string.automation_charging_off to "", stateTriggerText(chargingTrigger(false)))
    }

    @Test
    fun otherStatesKeepTheGenericTitle() {
        assertNull(stateTriggerText(com.opentasker.core.model.ContextSpec(type = com.opentasker.core.model.ContextType.STATE, config = mapOf("key" to "wifi"))))
    }
}
