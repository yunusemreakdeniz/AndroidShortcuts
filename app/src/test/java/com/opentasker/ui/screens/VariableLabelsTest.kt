package com.opentasker.ui.screens

import com.opentasker.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VariableLabelsTest {
    @Test
    fun aMenuConditionReadsAsWords() {
        assertEquals(
            listOf(ConditionPart("Choice", variable = true), ConditionPart("", word = R.string.cond_eq), ConditionPart("Kahve")),
            conditionParts("{{ Choice }} == Kahve"),
        )
    }

    @Test
    fun theLongestOperatorWins() {
        assertEquals(R.string.cond_ge, conditionParts("{{ Battery }} >= 20")!![1].word)
        assertEquals(R.string.cond_not_matches_regex, conditionParts("{{ Input }} !~R ^a")!![1].word)
        assertEquals(R.string.cond_not_set, conditionParts("{{ Input }} not_set")!![1].word)
    }

    @Test
    fun complexConditionsStayAsTyped() {
        assertNull(conditionParts("{{ A }} == 1 && {{ B }} == 2"))
        assertNull(conditionParts("{{ A }}+1 == 2"))
        assertNull(conditionParts("just text"))
    }

    @Test
    fun defaultNamesHaveLabelsAndIndexForms() {
        assertEquals(R.string.var_label_choice to true, variableLabelRes("Choice_index"))
        assertEquals(R.string.var_label_item to false, variableLabelRes("item"))
        assertNull(variableLabelRes("Kahvem"))
    }
}
