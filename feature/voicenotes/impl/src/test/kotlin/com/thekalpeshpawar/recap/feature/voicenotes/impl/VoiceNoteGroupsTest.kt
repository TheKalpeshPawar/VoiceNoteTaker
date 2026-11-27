package com.thekalpeshpawar.recap.feature.voicenotes.impl

import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant

class VoiceNoteGroupsTest {

    private val zone = ZoneId.of("Asia/Kolkata")
    private val today = LocalDate.of(2026, 11, 27)

    private fun card(
        id: String,
        createdAt: String,
        status: ProcessingStatus = ProcessingStatus.READY,
        waitingReason: WaitingReason? = null,
    ) = VoiceNoteCard(
        recordingId = id,
        title = id,
        createdAt = Instant.parse(createdAt),
        duration = 10.seconds,
        waveform = emptyList(),
        audioPath = "/audio/$id.m4a",
        processingStatus = status,
        waitingReason = waitingReason,
    )

    private fun group(cards: List<VoiceNoteCard>, isOnline: Boolean = true) =
        groupVoiceNotes(cards, isOnline, today, zone) { AudioState.Available }

    @Test
    fun `cards are grouped under today, yesterday and their date, newest first`() {
        val groups = group(
            listOf(
                card("today-late", "2026-11-27T10:00:00Z"),
                card("today-early", "2026-11-26T19:00:00Z"),
                card("yesterday", "2026-11-26T05:00:00Z"),
                card("older", "2026-11-20T05:00:00Z"),
            ),
        )

        assertEquals(
            listOf(DateHeader.Today, DateHeader.Yesterday, DateHeader.Day(LocalDate.of(2026, 11, 20))),
            groups.map { it.header },
        )
        assertEquals(listOf("today-late", "today-early"), groups[0].items.map { it.card.recordingId })
    }

    @Test
    fun `a note waiting for a key shows No API key, online or not`() {
        val waiting = card("a", "2026-11-27T10:00:00Z", ProcessingStatus.PENDING, WaitingReason.NO_API_KEY)

        assertEquals(CardChip.NoApiKey, chipFor(waiting, isOnline = true))
        assertEquals(CardChip.NoApiKey, chipFor(waiting, isOnline = false))
    }

    @Test
    fun `a pending note shows Waiting for network only while offline`() {
        val pending = card("a", "2026-11-27T10:00:00Z", ProcessingStatus.PENDING)

        assertEquals(CardChip.WaitingForNetwork, chipFor(pending, isOnline = false))
        assertEquals(CardChip.None, chipFor(pending, isOnline = true))
    }

    @Test
    fun `other states carry no chip`() {
        val rateLimited = card("a", "2026-11-27T10:00:00Z", ProcessingStatus.PENDING, WaitingReason.RATE_LIMITED)
        val failed = card("b", "2026-11-27T10:00:00Z", ProcessingStatus.FAILED)

        assertEquals(CardChip.None, chipFor(rateLimited, isOnline = false))
        assertEquals(CardChip.None, chipFor(failed, isOnline = false))
    }

    @Test
    fun `each item carries its audio state`() {
        val groups = groupVoiceNotes(listOf(card("a", "2026-11-27T10:00:00Z")), true, today, zone) { AudioState.Missing }

        assertEquals(AudioState.Missing, groups.single().items.single().audioState)
    }
}
