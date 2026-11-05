package com.thekalpeshpawar.recap.core.network.gemini

/**
 * Instructions sent to Gemini at the start of each request.
 */
object GeminiPrompts {

    /** Asks for the verbatim transcript, an English title and an English summary of the attached audio. */
    const val PROCESSING =
        "You are given a voice recording. First write the transcript: only the spoken words, verbatim, in the language they were spoken (Hindi and English as spoken), with no greeting, heading, description of the voice, speaker or room. Then write a short English title and a two to three sentence English summary. If there is no speech, return an empty transcript, an empty title and an empty summary."

    /** Asks for an English title and summary of a transcript that follows it. */
    const val SUMMARY =
        "You are given the transcript of a voice recording. Write a short English title and a two to three sentence English summary. Do not list action items."

    /** Asks for the tasks in a transcript that follows it, with owners and ISO due dates. */
    const val ACTION_ITEMS =
        "You are given the transcript of a voice recording. List every task someone committed to or was asked to do. Use owner \"Me\" for tasks the speaker takes on, the person's name when stated, otherwise null. Give dueDate as an ISO date YYYY-MM-DD worked out from the recording date, or null when no due date was stated. Return an empty actionItems array when there are no tasks."
}
