package com.thekalpeshpawar.recap.feature.voicenotes.impl

import com.thekalpeshpawar.recap.core.model.AudioState
import com.thekalpeshpawar.recap.core.model.ProcessingStatus
import com.thekalpeshpawar.recap.core.model.VoiceNoteCard
import com.thekalpeshpawar.recap.core.model.WaitingReason
import java.time.LocalDate
import java.time.ZoneId

/** Header above a group of cards: today, yesterday, or a calendar day. */
sealed interface DateHeader {
    /** Recordings made today. */
    data object Today : DateHeader

    /** Recordings made yesterday. */
    data object Yesterday : DateHeader

    /** Recordings made on [date], e.g. 2026-11-20. */
    data class Day(val date: LocalDate) : DateHeader
}

/** The only status chips a card can carry. */
enum class CardChip { None, NoApiKey, WaitingForNetwork }

/**
 * One card on the Voice notes tab.
 *
 * @property card the recording as stored.
 * @property chip the chip shown after its time and duration.
 * @property audioState whether its audio file still exists.
 */
data class VoiceNoteItem(
    val card: VoiceNoteCard,
    val chip: CardChip,
    val audioState: AudioState,
)

/**
 * Cards made on the same day.
 *
 * @property header the day the group stands for.
 * @property items its cards, newest first.
 */
data class VoiceNoteGroup(
    val header: DateHeader,
    val items: List<VoiceNoteItem>,
)

/** The chip for [card]: No API key, Waiting for network while offline, or none. */
fun chipFor(card: VoiceNoteCard, isOnline: Boolean): CardChip = when {
    card.waitingReason == WaitingReason.NO_API_KEY -> CardChip.NoApiKey
    card.processingStatus == ProcessingStatus.PENDING && card.waitingReason == null && !isOnline ->
        CardChip.WaitingForNetwork
    else -> CardChip.None
}

/** Groups [cards], already sorted newest first, under the day each was made in [zone]. */
fun groupVoiceNotes(
    cards: List<VoiceNoteCard>,
    isOnline: Boolean,
    today: LocalDate,
    zone: ZoneId,
    audioStateOf: (String?) -> AudioState,
): List<VoiceNoteGroup> = cards
    .groupBy { card ->
        java.time.Instant.ofEpochMilli(card.createdAt.toEpochMilliseconds()).atZone(zone).toLocalDate()
    }
    .map { (date, dayCards) ->
        VoiceNoteGroup(
            header = when (date) {
                today -> DateHeader.Today
                today.minusDays(1) -> DateHeader.Yesterday
                else -> DateHeader.Day(date)
            },
            items = dayCards.map { card ->
                VoiceNoteItem(card, chipFor(card, isOnline), audioStateOf(card.audioPath))
            },
        )
    }
