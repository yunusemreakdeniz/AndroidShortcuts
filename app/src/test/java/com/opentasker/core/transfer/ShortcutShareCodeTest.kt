package com.opentasker.core.transfer

import com.opentasker.core.model.ActionSpec
import com.opentasker.core.model.Task
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortcutShareCodeTest {
    private val task = Task(
        id = 42,
        name = "Kahve mi çay mı",
        actions = listOf(
            ActionSpec(type = "menu.choose", args = mapOf("title" to "Ne içelim?", "items" to "Kahve\nÇay")),
            ActionSpec(type = "result.show", args = mapOf("text" to "{{ Choice }} hazırlanıyor")),
        ),
        projectId = 7,
    )

    @Test
    fun aSharedShortcutComesBackAsTheSameSteps() {
        val code = ShortcutShareCode.forTask(task, "test", exportedAtEpochMs = 0)
        assertTrue(code.startsWith(ShortcutShareCode.PREFIX))
        val bundle = OpenTaskerBundleTextImport.decode("Bak şuna: $code teşekkürler")
        val back = bundle.tasks.single()
        assertEquals(task.name, back.name)
        assertEquals(task.actions.map { it.type to it.args }, back.actions.map { it.type to it.args })
        assertTrue(OpenTaskerBundleCodec.validate(bundle).canImport)
    }

    @Test
    fun aSmallShortcutFitsInAQrCode() {
        assertTrue(ShortcutShareCode.forTask(task, "test", exportedAtEpochMs = 0).length < 1800)
    }

    @Test
    fun aDamagedCodeIsRefused() {
        assertNull(ShortcutShareCode.decodeOrNull("KISAYOL1:not-really-gzip"))
        assertNull(ShortcutShareCode.decodeOrNull("no code here"))
    }

    @Test
    fun anOversizePayloadIsRefused() {
        val code = ShortcutShareCode.encode("x".repeat(10_000))
        assertNull(ShortcutShareCode.decodeOrNull(code, maxBytes = 1_000))
    }
}
