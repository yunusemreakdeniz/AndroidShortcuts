package com.opentasker.core.actions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TranslateTextTest {
    @Test
    fun theRequestCarriesTextAndLanguagesEncoded() {
        val url = TranslateTextAction.translationUrl("Günaydın & hoş geldin", "autodetect", "en")
        assertTrue(url.startsWith("https://api.mymemory.translated.net/get?"))
        assertTrue(url.contains("langpair=autodetect%7Cen"))
        assertTrue("& must not split the query", !url.contains("& hoş"))
    }

    @Test
    fun aGoodAnswerGivesTheTranslation() {
        val body = """{"responseData":{"translatedText":"Good morning","match":1},"responseStatus":200}"""
        assertEquals("Good morning", TranslateTextAction.parseTranslation(body))
    }

    @Test
    fun anErrorAnswerOrJunkGivesNothing() {
        assertNull(TranslateTextAction.parseTranslation("""{"responseData":{"translatedText":"INVALID LANGUAGE PAIR"},"responseStatus":"403"}"""))
        assertNull(TranslateTextAction.parseTranslation("<html>busy</html>"))
    }

    @Test
    fun languageCodesAreChecked() {
        assertEquals("pt-BR", TranslateTextAction.languageOrNull("pt-BR"))
        assertNull(TranslateTextAction.languageOrNull("English please"))
    }
}
