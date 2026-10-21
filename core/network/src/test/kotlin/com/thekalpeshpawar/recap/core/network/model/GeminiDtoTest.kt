package com.thekalpeshpawar.recap.core.network.model

import com.thekalpeshpawar.recap.core.network.di.NetworkModule
import com.thekalpeshpawar.recap.core.network.model.file.UploadFileMetadata
import com.thekalpeshpawar.recap.core.network.model.file.UploadResponse
import com.thekalpeshpawar.recap.core.network.model.file.UploadStartRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.GenerationConfig
import com.thekalpeshpawar.recap.core.network.model.interaction.InputPart
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionRequest
import com.thekalpeshpawar.recap.core.network.model.interaction.InteractionResponse
import com.thekalpeshpawar.recap.core.network.model.interaction.ResponseFormat
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue


/** Decoding and encoding of the Gemini DTOs against responses recorded from the real API. */
class GeminiDtoTest {

    private val json = NetworkModule.provideJson()

    private fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("gemini/$name")) {
            "Missing test fixture gemini/$name"
        }.readText()

    @Test
    fun `processing response decodes with a thought step and a model output step`() {
        val response = json.decodeFromString<InteractionResponse>(fixture("interaction_processing.json"))

        assertEquals("completed", response.status)
        assertEquals("gemini-3.5-flash-lite", response.model)
        assertEquals(listOf("thought", "model_output"), response.steps.map { it.type })
        assertTrue(response.steps[0].content.isEmpty())
        assertTrue(response.steps[1].content.single().text!!.trimStart().startsWith("{"))
    }

    @Test
    fun `action items response decodes with the model that answered`() {
        val response = json.decodeFromString<InteractionResponse>(fixture("interaction_action_items.json"))

        assertEquals("completed", response.status)
        assertEquals("gemini-3.6-flash", response.model)
    }

    @Test
    fun `upload finalize response decodes the stored file`() {
        val file = json.decodeFromString<UploadResponse>(fixture("upload_finalize.json")).file

        assertEquals("files/1fnchtq4pez2", file.name)
        assertEquals("https://generativelanguage.googleapis.com/v1beta/files/1fnchtq4pez2", file.uri)
        assertEquals("audio/mp4", file.mimeType)
        assertEquals("193273", file.sizeBytes)
        assertEquals("2026-10-19T12:25:07.400781552Z", file.expirationTime)
        assertEquals("ACTIVE", file.state)
    }

    @Test
    fun `models list decodes one model`() {
        val response = json.decodeFromString<ModelListResponse>(fixture("models_list.json"))

        assertEquals(listOf("models/gemini-2.5-flash"), response.models.map { it.name })
    }

    @Test
    fun `interaction request encodes snake case names, store false and no null fields`() {
        val request = InteractionRequest(
            model = "gemini-3.5-flash-lite",
            store = false,
            generationConfig = GenerationConfig(thinkingLevel = "low"),
            input = listOf(
                InputPart.text("Transcribe this recording."),
                InputPart.audio("https://generativelanguage.googleapis.com/v1beta/files/1fnchtq4pez2"),
            ),
            responseFormat = ResponseFormat(
                type = "text",
                mimeType = "application/json",
                schema = buildJsonObject {
                    put("type", "object")
                    putJsonObject("properties") {
                        putJsonObject("title") { put("type", "string") }
                    }
                },
            ),
        )

        val encoded = json.encodeToString(request)

        assertTrue("\"store\":false" in encoded)
        assertTrue("\"generation_config\":{\"thinking_level\":\"low\"}" in encoded)
        assertTrue("\"mime_type\":\"audio/mp4\"" in encoded)
        assertTrue("\"response_format\"" in encoded)
        assertFalse("\"text\":null" in encoded)
        assertFalse("mimeType" in encoded)
    }

    @Test
    fun `interaction request without a response format leaves the field out`() {
        val request = InteractionRequest(
            model = "gemini-3.8-flash",
            store = false,
            generationConfig = GenerationConfig(thinkingLevel = "low"),
            input = listOf(InputPart.text("hi")),
        )

        assertFalse("response_format" in json.encodeToString(request))
    }

    @Test
    fun `upload start request encodes display name in snake case`() {
        val request =
            UploadStartRequest(file = UploadFileMetadata(displayName = "recap-test-recording"))

        assertEquals("""{"file":{"display_name":"recap-test-recording"}}""", json.encodeToString(request))
    }
}
