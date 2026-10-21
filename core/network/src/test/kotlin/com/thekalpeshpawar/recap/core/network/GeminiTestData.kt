package com.thekalpeshpawar.recap.core.network

import com.thekalpeshpawar.recap.core.network.model.interaction.GenerationConfig
import com.thekalpeshpawar.recap.core.network.model.interaction.InputPart
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.ResponseFormat
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
import java.io.File

object GeminiTestData {
    /** Files API URI of the audio uploaded in the 2026-10-17 spike, as returned in `upload_finalize.json`. */
    const val TEST_FILE_URI = "https://generativelanguage.googleapis.com/v1beta/files/1fnchtq4pez2"

    /** Transcript of the spike's action-items request: three tasks, one without an owner or date. */
    const val TEST_TRANSCRIPT =
        "Okay so sprint review. Login screen almost done hai, Rahul will finish it by Friday. " +
                "Priya, please send the budget report to the client, kal tak if possible. Aur haan, " +
                "I need to book the demo room for next Tuesday. We agreed to ship version one next month."

    /**
     * Bytes standing in for a recording, e.g. `fakeAudioBytes(10)` is `0, 1, 2, …, 9`. Byte `i` is `i % 251`; 251 is a
     * prime, so no chunk size repeats the pattern and chunks sent in the wrong order or at the wrong offset never
     * reassemble into the same bytes.
     */
    fun fakeAudioBytes(size: Int): ByteArray = ByteArray(size) { (it % 251).toByte() }

    /** A temporary `.m4a` file holding [fakeAudioBytes] of [size] bytes; deleted when the test JVM exits. */
    fun fakeAudioFile(size: Int): File =
        File.createTempFile("recording", ".m4a").apply {
            writeBytes(fakeAudioBytes(size))
            deleteOnExit()
        }

    /** Request that turns the uploaded audio at [fileUri] into a transcript, title and summary. */
    fun fakeProcessingRequest(
        fileUri: String = TEST_FILE_URI,
        model: String = "gemini-3.5-flash-lite",
    ): InteractionRequest = InteractionRequest(
        model = model,
        store = false,
        generationConfig = GenerationConfig(thinkingLevel = "low"),
        input = listOf(
            InputPart.text(
                "You are given a voice recording. First write the transcript: only the spoken words, verbatim, in the " +
                        "language they were spoken, with no greeting, heading, description of the voice, speaker or room. " +
                        "Then write a short English title and a two to three sentence English summary.",
            ),
            InputPart.audio(uri = fileUri),
        ),
        responseFormat = jsonResponseFormat(stringSchema("transcript", "title", "summary")),
    )

    /** Text-only request that writes a new title and summary from [transcript]. */
    fun fakeSummaryRequest(
        transcript: String = TEST_TRANSCRIPT,
        model: String = "gemini-3.8-flash",
    ): InteractionRequest = InteractionRequest(
        model = model,
        store = false,
        generationConfig = GenerationConfig(thinkingLevel = "low"),
        input = listOf(
            InputPart.text(
                "You are given the transcript of a voice recording. Write a short English title and a two to three " +
                        "sentence English summary. Do not list action items.\n\nTranscript:\n$transcript",
            ),
        ),
        responseFormat = jsonResponseFormat(stringSchema("title", "summary")),
    )

    /** Text-only request that lists the tasks in [transcript], with due dates worked out from [recordedOn]. */
    fun fakeActionItemsRequest(
        transcript: String = TEST_TRANSCRIPT,
        recordedOn: String = "2026-10-13",
        model: String = "gemini-3.8-flash",
    ): InteractionRequest = InteractionRequest(
        model = model,
        store = false,
        generationConfig = GenerationConfig(thinkingLevel = "low"),
        input = listOf(
            InputPart.text(
                "You are given the transcript of a voice recording. List every task someone committed to or was asked " +
                        "to do. Use owner \"Me\" for tasks the speaker takes on, the person's name when stated, otherwise " +
                        "null. Give dueDate as an ISO date YYYY-MM-DD worked out from the recording date, or null when no " +
                        "due date was stated.\n\nRecorded on: $recordedOn\n\nTranscript:\n$transcript",
            ),
        ),
        responseFormat = jsonResponseFormat(actionItemsSchema()),
    )

    /** Request for a model that does not exist, answered with HTTP 404 by the real API. */
    fun fakeUnknownModelRequest(): InteractionRequest = InteractionRequest(
        model = "gemini-does-not-exist",
        store = false,
        generationConfig = GenerationConfig(thinkingLevel = "low"),
        input = listOf(InputPart.text("hi")),
    )

    /** A `response_format` asking for JSON that follows [schema]. */
    private fun jsonResponseFormat(schema: JsonObject): ResponseFormat =
        ResponseFormat(type = "text", mimeType = "application/json", schema = schema)

    /** An object schema whose [fields] are all required strings, e.g. `transcript`, `title`, `summary`. */
    private fun stringSchema(vararg fields: String): JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            fields.forEach { field -> putJsonObject(field) { put("type", "string") } }
        }
        putJsonArray("required") { fields.forEach { add(it) } }
    }

    /** The action-items schema: `actionItems` of `task`, optional `owner`, optional `dueDate` as `YYYY-MM-DD`. */
    private fun actionItemsSchema(): JsonObject = buildJsonObject {
        put("type", "object")
        putJsonObject("properties") {
            putJsonObject("actionItems") {
                put("type", "array")
                putJsonObject("items") {
                    put("type", "object")
                    putJsonObject("properties") {
                        putJsonObject("task") { put("type", "string") }
                        putJsonObject("owner") { putJsonArray("type") { add("string"); add("null") } }
                        putJsonObject("dueDate") {
                            putJsonArray("type") { add("string"); add("null") }
                            put("description", "YYYY-MM-DD")
                        }
                    }
                    putJsonArray("required") { add("task") }
                }
            }
        }
        putJsonArray("required") { add("actionItems") }
    }

}
