package com.thekalpeshpawar.recap.core.network.gemini

import com.thekalpeshpawar.recap.core.network.model.interaction.GenerationConfig
import com.thekalpeshpawar.recap.core.network.model.interaction.InputPart
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.ResponseFormat
import kotlinx.serialization.json.JsonObject
import java.time.LocalDate

/**
 * Builds the Gemini requests Recap sends; every request is unstored, low-thinking and answers with schema JSON.
 */
object GeminiRequests {

    private const val THINKING_LEVEL = "low"
    private const val RESPONSE_TYPE = "text"
    private const val RESPONSE_MIME_TYPE = "application/json"

    /** Transcript, title and summary of the audio uploaded at [fileUri], answered by [model]. */
    fun processing(model: String, fileUri: String): InteractionRequest = request(
        model = model,
        input = listOf(InputPart.text(GeminiPrompts.PROCESSING), InputPart.audio(fileUri)),
        schema = GeminiSchemas.PROCESSING,
    )

    /** Title and summary of [transcript], answered by [model]. */
    fun summary(model: String, transcript: String): InteractionRequest = request(
        model = model,
        input = listOf(InputPart.text("${GeminiPrompts.SUMMARY}\n\nTranscript:\n$transcript")),
        schema = GeminiSchemas.SUMMARY,
    )

    /** Action items in [transcript] of a recording made on [recordedOn], answered by [model]. */
    fun actionItems(model: String, transcript: String, recordedOn: LocalDate): InteractionRequest = request(
        model = model,
        input = listOf(
            InputPart.text("${GeminiPrompts.ACTION_ITEMS}\n\nRecorded on: $recordedOn\n\nTranscript:\n$transcript")
        ),
        schema = GeminiSchemas.ACTION_ITEMS,
    )

    private fun request(model: String, input: List<InputPart>, schema: JsonObject) = InteractionRequest(
        model = model,
        store = false,
        generationConfig = GenerationConfig(thinkingLevel = THINKING_LEVEL),
        input = input,
        responseFormat = ResponseFormat(type = RESPONSE_TYPE, mimeType = RESPONSE_MIME_TYPE, schema = schema),
    )
}
