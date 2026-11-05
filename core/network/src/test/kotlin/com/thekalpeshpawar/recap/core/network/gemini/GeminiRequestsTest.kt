package com.thekalpeshpawar.recap.core.network.gemini

import com.thekalpeshpawar.recap.core.network.di.NetworkModule
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Test
import java.time.LocalDate
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GeminiRequestsTest {

    private val json = NetworkModule.provideJson()

    private val model = "test-model"
    private val fileUri = "https://generativelanguage.googleapis.com/v1beta/files/test-file"
    private val transcript = "Rahul will finish the login screen by Friday."

    private fun encode(request: InteractionRequest): JsonObject = json.encodeToJsonElement(request).jsonObject

    private fun JsonObject.string(key: String): String = getValue(key).jsonPrimitive.content

    private fun JsonObject.inputText(index: Int = 0): String =
        getValue("input").jsonArray[index].jsonObject.string("text")

    private fun JsonObject.schema(): JsonObject =
        getValue("response_format").jsonObject.getValue("schema").jsonObject

    private fun JsonObject.required(): List<String> =
        getValue("required").jsonArray.map { it.jsonPrimitive.content }

    private fun assertCommonFields(encoded: JsonObject) {
        assertEquals(model, encoded.string("model"))
        assertEquals("false", encoded.string("store"))
        assertEquals("low", encoded.getValue("generation_config").jsonObject.string("thinking_level"))
        val responseFormat = encoded.getValue("response_format").jsonObject
        assertEquals("text", responseFormat.string("type"))
        assertEquals("application/json", responseFormat.string("mime_type"))
    }

    @Test
    fun `processing request sends the prompt and the audio file`() {
        val encoded = encode(GeminiRequests.processing(model, fileUri))

        assertCommonFields(encoded)
        assertEquals(GeminiPrompts.PROCESSING, encoded.inputText(0))
        val audio = encoded.getValue("input").jsonArray[1].jsonObject
        assertEquals("audio", audio.string("type"))
        assertEquals(fileUri, audio.string("uri"))
        assertEquals("audio/mp4", audio.string("mime_type"))
        assertEquals(listOf("transcript", "title", "summary"), encoded.schema().required())
    }

    @Test
    fun `summary request sends the prompt followed by the transcript`() {
        val encoded = encode(GeminiRequests.summary(model, transcript))

        assertCommonFields(encoded)
        assertEquals(1, encoded.getValue("input").jsonArray.size)
        assertEquals("${GeminiPrompts.SUMMARY}\n\nTranscript:\n$transcript", encoded.inputText())
        assertEquals(listOf("title", "summary"), encoded.schema().required())
    }

    @Test
    fun `action items request sends the recording date and requires only the task`() {
        val encoded = encode(GeminiRequests.actionItems(model, transcript, LocalDate.of(2026, 11, 5)))

        assertCommonFields(encoded)
        val text = encoded.inputText()
        assertTrue(text.startsWith(GeminiPrompts.ACTION_ITEMS))
        assertTrue("Recorded on: 2026-11-05" in text)
        assertTrue(text.endsWith("Transcript:\n$transcript"))
        val schema = encoded.schema()
        assertEquals(listOf("actionItems"), schema.required())
        val item = schema.getValue("properties").jsonObject
            .getValue("actionItems").jsonObject
            .getValue("items").jsonObject
        assertEquals(listOf("task"), item.required())
    }

    @Test
    fun `requests use the snake case names of the Interactions API`() {
        val encoded = encode(GeminiRequests.processing(model, fileUri))

        assertTrue("generation_config" in encoded && "response_format" in encoded)
        assertFalse("generationConfig" in encoded || "responseFormat" in encoded)
        assertTrue("mime_type" in encoded.getValue("response_format").jsonObject)
    }
}
