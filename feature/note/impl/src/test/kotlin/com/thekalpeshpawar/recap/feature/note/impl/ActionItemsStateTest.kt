package com.thekalpeshpawar.recap.feature.note.impl

import com.thekalpeshpawar.recap.core.model.ActionItemStatus
import org.junit.Test
import kotlin.test.assertEquals

class ActionItemsStateTest {

    private fun section(status: ActionItemStatus, items: Int = 0, online: Boolean = true, reason: String? = null) =
        actionItemsSection(
            testNote().copy(actionItemStatus = status, actionItemFailureReason = reason),
            items,
            online,
        )

    @Test
    fun `never requested shows the generate action`() {
        assertEquals(ActionItemsSection.NotRequested, section(ActionItemStatus.NONE))
    }

    @Test
    fun `a queued request waits for the network only while offline`() {
        assertEquals(ActionItemsSection.InProgress, section(ActionItemStatus.PENDING))
        assertEquals(ActionItemsSection.WaitingForNetwork, section(ActionItemStatus.PENDING, online = false))
        assertEquals(ActionItemsSection.InProgress, section(ActionItemStatus.PROCESSING, online = false))
    }

    @Test
    fun `a ready result without items says none were found`() {
        assertEquals(ActionItemsSection.NoneFound, section(ActionItemStatus.READY))
        assertEquals(ActionItemsSection.Ready, section(ActionItemStatus.READY, items = 2))
    }

    @Test
    fun `a failure carries its reason`() {
        assertEquals(ActionItemsSection.Failed("busy"), section(ActionItemStatus.FAILED, reason = "busy"))
    }
}
